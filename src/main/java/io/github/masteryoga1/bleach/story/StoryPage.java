package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The page of the story adventure, off the page of fun things: its chapters, the one that goes on, and friends to go along with. The server's side of it. */
public final class StoryPage {
    /** What a player's page asks for: a mere look, a chapter, or the door to where it goes on, its friends to come, the way into a friend's, a door home, or the end of it. */
    public enum Act {
        LOOK, PLAY, FRIENDS, JOIN, HOME, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One in whose adventure there is room for this player. */
    public record Mate(UUID id, String name, int chapter) {
        static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, ByteBufCodecs.VAR_INT, Mate::chapter, Mate::new);
    }

    /**
     * The one it is in.
     *
     * @param chapter which one, by its place
     * @param read    what there is to do now
     * @param far     whether that is so far off that a dream door leads there
     * @param names   those who play it with this player, without it
     */
    public record Now(int chapter, Component read, boolean far, List<String> names) {
        static final StreamCodec<RegistryFriendlyByteBuf, Now> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Now::chapter, ComponentSerialization.STREAM_CODEC, Now::read, ByteBufCodecs.BOOL, Now::far,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Now::names, Now::new);

        public Now {
            names = List.copyOf(names);
        }
    }

    /**
     * All of it.
     *
     * @param done which chapters it has been through, one bit each
     * @param home whether a dream door can take it back to where it came from
     * @param not  why no chapter can begin now, in words, or empty
     */
    public record Board(int done, Optional<Now> now, List<Mate> mates, boolean home, Optional<Component> not) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(0, Optional.empty(), List.of(), false, Optional.of(Component.empty()));
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Board::done, ByteBufCodecs.optional(Now.STREAM_CODEC), Board::now,
                Mate.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::mates, ByteBufCodecs.BOOL, Board::home, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::not, Board::new);

        public Board {
            mates = List.copyOf(mates);
        }

        public boolean has(Chapter chapter) {
            return (done >> chapter.ordinal() & 1) != 0;
        }

        /** Whether this one can be played: it knows it already, or all before it. */
        public boolean opens(Chapter chapter) {
            return has(chapter) || Arrays.stream(Chapter.values()).limit(chapter.ordinal()).allMatch(this::has);
        }

        public boolean all() {
            return Arrays.stream(Chapter.values()).allMatch(this::has);
        }
    }

    /** How many friends' adventures there is room for on the page. */
    public static final int MATES = 2;

    private StoryPage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        StoryRecord record = Stories.record(player);
        StoryRun run = Stories.of(player);
        Friends friends = Friends.get(player.server);
        List<Mate> mates = run != null || !Stories.enabled() ? List.of() : player.server.getPlayerList().getPlayers().stream().filter(each -> each != player && Stories.open(each, player))
                // Its own team's come first.
                .sorted(Comparator.comparing(each -> !friends.together(player.getUUID(), each.getUUID()))).limit(MATES).map(each -> new Mate(each.getUUID(), each.getGameProfile().getName(), Stories.of(each).chapter().ordinal())).toList();
        int done = Arrays.stream(Chapter.values()).filter(record::has).mapToInt(chapter -> 1 << chapter.ordinal()).sum();
        return new Board(done, Optional.ofNullable(run).map(one -> new Now(one.chapter().ordinal(), one.scene().tells(one), one.isFar(player), one.members.entrySet().stream().filter(mate -> !mate.getKey().equals(player.getUUID())).map(Map.Entry::getValue).toList())),
                mates, record.home().isPresent(), Optional.ofNullable(run == null ? Stories.refusal(player) : null));
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act, int chapter, UUID friend) {
        ServerPlayer mate = act == Act.JOIN ? player.server.getPlayerList().getPlayer(friend) : null;
        Component not = switch (act) {
            case LOOK -> null;
            case PLAY -> Stories.begin(player, Chapter.values()[Mth.clamp(chapter, 0, Chapter.values().length - 1)]);
            case FRIENDS -> called(player);
            case JOIN -> mate == null ? Stories.words("not.gone") : Stories.join(player, mate);
            case HOME -> Stories.home(player);
            case STOP -> Stories.leave(player);
        };
        BleachNetwork.sendStoryPage(player, of(player), not);
    }

    /** Asks its friends along, and says so, as nothing else on the page would show it. */
    private static Component called(ServerPlayer player) {
        Component not = Stories.call(player);
        return not != null ? not : player.server.getPlayerCount() > 1 ? Stories.words("called").withStyle(ChatFormatting.GREEN) : Stories.words("not.alone");
    }
}
