package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.race.RaceScores;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The races' page, off the page of fun things and with {@code /race}: each track with this player's best time, its medals and the world's fastest, and the ways in. The server's side of it. */
public final class RacePage {
    /** What a player's page asks for: a mere look, a race alone, one with its friends, the way into one that waits for it, or home. */
    public enum Act {
        LOOK, ALONE, FRIENDS, JOIN, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One of the world's fastest on a track, and whether that is this player. */
    public record Line(String name, int time, boolean own) {
        static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Line::name, ByteBufCodecs.VAR_INT, Line::time, ByteBufCodecs.BOOL, Line::own, Line::new);
    }

    /** How a track stands for this player: its best time there, or 0, and the world's. */
    public record Lane(int best, List<Line> fastest) {
        static final StreamCodec<ByteBuf, Lane> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Lane::best, Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Lane::fastest, Lane::new);

        public Lane {
            fastest = List.copyOf(fastest);
        }
    }

    /** One who waits for others at the start of a track. */
    public record Mate(UUID id, String name, RaceTrack track) {
        static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, RaceTrack.STREAM_CODEC, Mate::track, Mate::new);
    }

    /**
     * All of it.
     *
     * @param lanes  one for each track, in their order
     * @param racing whether it is in a race now
     * @param not    why it may not race now, in words, or empty
     */
    public record Board(List<Lane> lanes, List<Mate> mates, boolean racing, Optional<Component> not) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(Arrays.stream(RaceTrack.values()).map(track -> new Lane(0, List.of())).toList(), List.of(), false, Optional.of(Component.empty()));
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Lane.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::lanes,
                Mate.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::mates, ByteBufCodecs.BOOL, Board::racing, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::not, Board::new);

        public Board {
            lanes = List.copyOf(lanes);
            mates = List.copyOf(mates);
        }

        public Lane lane(RaceTrack track) {
            return track.ordinal() < lanes.size() ? lanes.get(track.ordinal()) : new Lane(0, List.of());
        }
    }

    private RacePage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        RaceRecord record = Race.record(player);
        RaceScores scores = RaceScores.get(player.server);
        for (RaceTrack track : RaceTrack.values()) {
            // One who was so fast before there was a list stands on it too.
            scores.enter(track, player.getUUID(), player.getGameProfile().getName(), record.best(track));
        }
        boolean racing = Race.of(player) != null;
        List<Mate> mates = new ArrayList<>();
        if (!racing) {
            Friends friends = Friends.get(player.server);
            for (Race race : Race.open()) {
                // One of its own team, if one is in it, and else whoever called everybody.
                ServerPlayer host = race.host(each -> friends.together(player.getUUID(), each.getUUID()));
                if (host != null) {
                    mates.add(new Mate(host.getUUID(), host.getGameProfile().getName(), race.track()));
                }
            }
            // The page has room for a few: its own team's come first.
            mates.sort(Comparator.comparing(mate -> !friends.together(player.getUUID(), mate.id())));
        }
        String not = racing ? null : Race.refusal(player);
        return new Board(Arrays.stream(RaceTrack.values()).map(track -> new Lane(Math.max(0, record.best(track)),
                scores.best(track).stream().map(score -> new Line(score.name(), score.time(), score.soul().equals(player.getUUID()))).toList())).toList(),
                mates, racing, Optional.ofNullable(not == null ? null : words("not." + not)));
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        makeAhead(player);
        BleachNetwork.sendRacePage(player, of(player), true, null);
    }

    /** Has the land where each track starts made while this one looks at the page, or all in the world stand still as it begins. */
    private static void makeAhead(ServerPlayer player) {
        ServerLevel games = BleachWorlds.level(player.server, BleachWorlds.DIGITAL_SPACE);
        for (RaceTrack track : RaceTrack.values()) {
            TravelEvents.makeAhead(games, track.start(0), 1);
        }
    }

    /** Does what a player's page asks for, and sends the page back as it stands then, unless the player is off to a race. */
    public static void act(ServerPlayer player, Act act, RaceTrack track, UUID friend) {
        ServerPlayer mate = act == Act.JOIN ? player.server.getPlayerList().getPlayer(friend) : null;
        Component not = switch (act) {
            case LOOK -> {
                makeAhead(player);
                yield null;
            }
            case ALONE, FRIENDS -> start(player, track, act == Act.FRIENDS);
            case JOIN -> mate == null ? words("gone") : join(player, mate);
            case STOP -> stop(player);
        };
        if (act == Act.LOOK || not != null) {
            BleachNetwork.sendRacePage(player, of(player), false, not);
        }
    }

    /** Begins a race for this one; or why not, in words. */
    @Nullable
    public static Component start(ServerPlayer player, RaceTrack track, boolean friends) {
        String not = Race.refusal(player);
        return not != null ? words("not." + not) : Race.begin(player, track, friends) ? null : words("not.full");
    }

    /** Takes this one into the race its friend is in; or why not, in words. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String not = Race.refusal(player);
        Race race = Race.of(friend);
        return not != null ? words("not." + not) : race == null ? words("no_race", friend.getDisplayName()) : race.running() ? words("running", friend.getDisplayName())
                : Race.join(player, friend) ? null : words("not.full");
    }

    /** Races once more; or why not, in words. One who is home already gets the page to choose from. */
    @Nullable
    public static Component again(ServerPlayer player) {
        if (Race.of(player) == null) {
            open(player);
            return null;
        }
        return Race.again(player) ? null : words("off".equals(Race.refusal(player)) ? "not.off" : "not_over");
    }

    /** Takes this one home from its race; or why not, in words. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        return Race.of(player) != null && XcutionGame.leave(player) ? null : words("none");
    }

    private static Component words(String last, Object... about) {
        return Component.translatable("message.bleach.race." + last, about);
    }
}
