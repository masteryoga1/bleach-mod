package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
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

/** The Hollow arena's page, on its machine and with {@code /arena}: how far a player has come, the world's best, and the ways in. The server's side of it. */
public final class ArenaPage {
    /** What a player's page asks for: a mere look, a game from a wave, the way into a friend's, or the end of its own. */
    public enum Act {
        LOOK, START, JOIN, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /**
     * How far it has come itself.
     *
     * @param treasure the next wave with a treasure it has not had
     * @param playing  whether it is in a game now
     */
    public record Own(int alone, int helped, int treasure, boolean playing) {
        static final StreamCodec<ByteBuf, Own> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Own::alone, ByteBufCodecs.VAR_INT, Own::helped,
                ByteBufCodecs.VAR_INT, Own::treasure, ByteBufCodecs.BOOL, Own::playing, Own::new);
    }

    /** One of its team who is in a game, one for each game, and the wave of that. */
    public record Mate(UUID id, String name, int wave) {
        static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, ByteBufCodecs.VAR_INT, Mate::wave, Mate::new);
    }

    /** One of the world's best: who, the wave, and whether this player was one of them. */
    public record Line(String names, int wave, boolean own) {
        static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Line::names, ByteBufCodecs.VAR_INT, Line::wave, ByteBufCodecs.BOOL, Line::own, Line::new);
    }

    /**
     * All of it.
     *
     * @param not why it may not play now, in words, or empty
     */
    public record Board(Own own, List<Mate> mates, List<Line> best, Optional<Component> not) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(new Own(0, 0, ArenaWaves.GREAT_EVERY, false), List.of(), List.of(), Optional.of(Component.empty()));
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Own.STREAM_CODEC, Board::own,
                Mate.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::mates, Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::best,
                ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::not, Board::new);

        public Board {
            mates = List.copyOf(mates);
            best = List.copyOf(best);
        }

        /** The waves it may begin with. */
        public List<Integer> beginnings() {
            return ArenaWaves.beginnings(Math.max(own.alone, own.helped));
        }
    }

    private ArenaPage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        ArenaRecord record = WaveArena.record(player);
        boolean playing = WaveArena.of(player) != null;
        int treasure = ArenaWaves.GREAT_EVERY;
        while (record.prized().contains(treasure)) {
            treasure += ArenaWaves.GREAT_EVERY;
        }
        List<Mate> mates = new ArrayList<>();
        List<WaveArena> games = new ArrayList<>();
        for (ServerPlayer mate : Friends.mates(player)) {
            WaveArena game = WaveArena.of(mate);
            if (game != null && !games.contains(game)) {
                games.add(game);
                mates.add(new Mate(mate.getUUID(), mate.getGameProfile().getName(), game.wave()));
            }
        }
        String not = playing ? null : WaveArena.refusal(player);
        return new Board(new Own(record.alone(), record.helped(), treasure, playing), playing ? List.of() : mates,
                ArenaScores.get(player.server).best().stream().map(score -> new Line(String.join(", ", score.names()), score.wave(), score.souls().contains(player.getUUID()))).toList(),
                Optional.ofNullable(not == null ? null : words("not." + not)));
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        makeAhead(player);
        BleachNetwork.sendArena(player, of(player), true, null);
    }

    /** Has the stage the next game would be played on made while this one looks at the page, or all in the world stand still as it begins. */
    private static void makeAhead(ServerPlayer player) {
        ServerLevel games = BleachWorlds.level(player.server, BleachWorlds.DIGITAL_SPACE);
        GameStage stage = WaveArena.free(games);
        if (stage != null) {
            TravelEvents.makeAhead(games, Vec3.atCenterOf(stage.middle()), 2);
        }
    }

    /** Does what a player's page asks for, and sends the page back as it stands then, unless the player is off to a game. */
    public static void act(ServerPlayer player, Act act, int wave, UUID friend) {
        ServerPlayer mate = act == Act.JOIN ? player.server.getPlayerList().getPlayer(friend) : null;
        Component not = switch (act) {
            case LOOK -> {
                makeAhead(player);
                yield null;
            }
            case START -> start(player, wave);
            case JOIN -> mate == null ? words("gone") : join(player, mate);
            case STOP -> stop(player);
        };
        if (act == Act.LOOK || not != null) {
            BleachNetwork.sendArena(player, of(player), false, not);
        }
    }

    /** Begins a game with this wave; or why not, in words. */
    @Nullable
    public static Component start(ServerPlayer player, int wave) {
        String why = WaveArena.refusal(player);
        return why != null ? words("not." + why)
                : !ArenaWaves.beginnings(WaveArena.record(player).best()).contains(wave) ? wave % ArenaWaves.STEP == 1 ? words("not_yet", wave - 1) : words("no_beginning")
                : WaveArena.begin(player, wave) ? null : words("no_stage");
    }

    /** Goes into the game this friend of its team is in; or why not, in words. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String why = WaveArena.refusal(player);
        return why != null ? words("not." + why)
                : !Friends.get(player.server).together(player.getUUID(), friend.getUUID()) ? words("no_friend", friend.getDisplayName())
                : WaveArena.of(friend) == null ? words("not_there", friend.getDisplayName())
                : WaveArena.join(player, friend) ? null : words("no_stage");
    }

    /** Ends its own part in a game and takes it home; or why not, in words. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        return WaveArena.of(player) != null && XcutionGame.leave(player) ? null : words("none");
    }

    private static Component words(String last, Object... about) {
        return Component.translatable("message.bleach.arena." + last, about);
    }
}
