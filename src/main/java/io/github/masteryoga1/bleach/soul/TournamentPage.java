package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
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
import net.minecraft.world.phys.Vec3;

/** The tournaments' page, off the page of fun things and with {@code /tournament}: each cup, who has won it in this world, and the ways in. The server's side of it. */
public final class TournamentPage {
    /** How many champions of a cup the page is told. */
    private static final int TOLD = 5;

    /** What a player's page asks for: a mere look, a tournament alone, one with its friends, the way into one that goes on, or home. */
    public enum Act {
        LOOK, ALONE, FRIENDS, JOIN, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One who has won a cup, how often, and whether that is this player. */
    public record Line(String name, int wins, boolean own) {
        static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Line::name, ByteBufCodecs.VAR_INT, Line::wins, ByteBufCodecs.BOOL, Line::own, Line::new);
    }

    /** How a cup stands for this player: how often it has won it, whether it may play for it, and who has won it here. */
    public record Lane(int won, boolean open, List<Line> champions) {
        private static final Lane NONE = new Lane(0, false, List.of());
        static final StreamCodec<ByteBuf, Lane> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Lane::won, ByteBufCodecs.BOOL, Lane::open, Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Lane::champions, Lane::new);

        public Lane {
            champions = List.copyOf(champions);
        }
    }

    /** One who is in a tournament that this player may come to, to fight or to look on. */
    public record Mate(UUID id, String name, Cup cup, boolean fights) {
        static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, Cup.STREAM_CODEC, Mate::cup, ByteBufCodecs.BOOL, Mate::fights, Mate::new);
    }

    /**
     * All of it.
     *
     * @param lanes   one for each cup, in their order
     * @param playing whether it is in a tournament now
     * @param not     why it may not play now, in words, or empty
     */
    public record Board(List<Lane> lanes, List<Mate> mates, boolean playing, Optional<Component> not) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(List.of(), List.of(), false, Optional.of(Component.empty()));
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Lane.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::lanes,
                Mate.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::mates, ByteBufCodecs.BOOL, Board::playing, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::not, Board::new);

        public Board {
            lanes = List.copyOf(lanes);
            mates = List.copyOf(mates);
        }

        public Lane lane(Cup cup) {
            return cup.ordinal() < lanes.size() ? lanes.get(cup.ordinal()) : Lane.NONE;
        }
    }

    private TournamentPage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        TournamentRecord record = Tournament.record(player);
        TournamentChampions champions = TournamentChampions.get(player.server);
        boolean playing = Tournament.of(player) != null;
        List<Mate> mates = new ArrayList<>();
        if (!playing) {
            Friends friends = Friends.get(player.server);
            for (Tournament game : Tournament.all()) {
                ServerPlayer host = game.host(each -> friends.together(player.getUUID(), each.getUUID()));
                if (host != null && game.phase() != Tournament.Phase.CHEER) {
                    mates.add(new Mate(host.getUUID(), host.getGameProfile().getName(), game.cup(), game.hasPlace()));
                }
            }
            // The page has room for a few: its own team's come first.
            mates.sort(Comparator.comparing(mate -> !friends.together(player.getUUID(), mate.id())));
        }
        String not = playing ? null : Tournament.refusal(player);
        return new Board(Arrays.stream(Cup.values()).map(cup -> new Lane(record.won(cup), record.open(cup),
                champions.of(cup).stream().limit(TOLD).map(each -> new Line(each.name(), each.wins(), each.soul().equals(player.getUUID()))).toList())).toList(),
                mates, playing, Optional.ofNullable(not == null ? null : words("not." + not)));
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        makeAhead(player);
        BleachNetwork.sendTournamentPage(player, of(player), true, null);
    }

    /** Has the stage the next one would be fought on made while this one looks at the page, or all in the world stand still as it begins. */
    private static void makeAhead(ServerPlayer player) {
        ServerLevel games = BleachWorlds.level(player.server, BleachWorlds.DIGITAL_SPACE);
        GameStage stage = Tournament.free(games);
        if (stage != null) {
            TravelEvents.makeAhead(games, Vec3.atCenterOf(stage.middle()), 2);
        }
    }

    /** Does what a player's page asks for, and sends the page back as it stands then, unless the player is off to a tournament. */
    public static void act(ServerPlayer player, Act act, Cup cup, UUID friend) {
        ServerPlayer mate = act == Act.JOIN ? player.server.getPlayerList().getPlayer(friend) : null;
        Component not = switch (act) {
            case LOOK -> {
                makeAhead(player);
                yield null;
            }
            case ALONE, FRIENDS -> start(player, cup, act == Act.FRIENDS);
            case JOIN -> mate == null ? words("gone") : join(player, mate);
            case STOP -> stop(player);
        };
        if (act == Act.LOOK || not != null) {
            BleachNetwork.sendTournamentPage(player, of(player), false, not);
        }
    }

    /** Begins one for this cup; or why not, in words. */
    @Nullable
    public static Component start(ServerPlayer player, Cup cup, boolean friends) {
        String not = Tournament.refusal(player);
        return not != null ? words("not." + not) : !Tournament.record(player).open(cup) ? words("not.closed", cup.before().title())
                : Tournament.begin(player, cup, friends) ? null : words("not.full");
    }

    /** Takes this one into the one its friend is in; or why not, in words. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String not = Tournament.refusal(player);
        Tournament game = Tournament.of(friend);
        return not != null ? words("not." + not) : game == null ? words("not_in", friend.getDisplayName())
                : game.phase() == Tournament.Phase.CHEER ? words("over", friend.getDisplayName()) : Tournament.join(player, friend) ? null : words("not.full");
    }

    /** Begins the one it waits in at once; or why not, in words. */
    @Nullable
    public static Component go(ServerPlayer player) {
        return Tournament.go(player) ? null : words("not_waiting");
    }

    /** Takes this one home; or why not, in words. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        return Tournament.of(player) != null && XcutionGame.leave(player) ? null : words("none");
    }

    private static Component words(String last, Object... about) {
        return Tournament.words(last, about);
    }
}
