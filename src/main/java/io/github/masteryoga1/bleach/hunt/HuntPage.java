package io.github.masteryoga1.bleach.hunt;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The page of the treasure hunts, off the page of fun things, with {@code /treasure} and by the map: the hunt one is in, or the ways into one, and the little treasures one has had. The server's side of it. */
public final class HuntPage {
    /** What a player's page asks for: a mere look, a hunt alone, its friends to come to one, the way into a friend's, help, a map, or the end of it. */
    public enum Act {
        LOOK, ALONE, FRIENDS, JOIN, HELP, MAP, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One whose hunt others may come to. */
    public record Mate(UUID id, String name, HuntLand land) {
        static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, HuntLand.STREAM_CODEC, Mate::land, Mate::new);
    }

    /**
     * The hunt one is in.
     *
     * @param help  how much help there is with the clue, up to 2, or {@link #OPENED}
     * @param names those in it with this player
     */
    public record Now(HuntLand land, int clue, Component read, Optional<Component> hint, int help, List<String> names) {
        /** What help is once the chest is open: there is no more of it, and nobody else may come. */
        public static final int OPENED = 3;

        static final StreamCodec<RegistryFriendlyByteBuf, Now> STREAM_CODEC = StreamCodec.composite(HuntLand.STREAM_CODEC, Now::land, ByteBufCodecs.VAR_INT, Now::clue, ComponentSerialization.STREAM_CODEC, Now::read,
                ComponentSerialization.OPTIONAL_STREAM_CODEC, Now::hint, ByteBufCodecs.VAR_INT, Now::help, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Now::names, Now::new);

        public Now {
            names = List.copyOf(names);
        }
    }

    /**
     * All of it.
     *
     * @param land the land it is in, or empty where there is nothing to hunt for
     * @param not  why no hunt can begin here, in words, or empty
     * @param had  which of the little treasures it has had, one bit each
     * @param map  whether it has a map
     */
    public record Board(Optional<HuntLand> land, Optional<Component> not, Optional<Now> now, List<Mate> mates, int had, boolean map) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(Optional.empty(), Optional.of(Component.empty()), Optional.empty(), List.of(), 0, true);
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(HuntLand.STREAM_CODEC), Board::land, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::not,
                ByteBufCodecs.optional(Now.STREAM_CODEC), Board::now, Mate.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::mates, ByteBufCodecs.VAR_INT, Board::had, ByteBufCodecs.BOOL, Board::map, Board::new);

        public Board {
            mates = List.copyOf(mates);
        }

        public boolean has(Curio curio) {
            return (had >> curio.ordinal() & 1) != 0;
        }
    }

    private HuntPage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        Hunt hunt = Hunts.of(player);
        List<Mate> mates = new ArrayList<>();
        if (hunt == null && BleachConfig.get(BleachConfig.HUNTS)) {
            Friends friends = Friends.get(player.server);
            for (Hunt each : Hunts.open(player.server)) {
                // One of its own team, if one is in it, and else the first who is in the game.
                List<ServerPlayer> there = each.souls().stream().map(player.server.getPlayerList()::getPlayer).filter(one -> one != null).toList();
                there.stream().min(Comparator.comparing(one -> !friends.together(player.getUUID(), one.getUUID()))).ifPresent(host -> mates.add(new Mate(host.getUUID(), host.getGameProfile().getName(), each.land())));
            }
            // The page has room for a few: its own team's come first.
            mates.sort(Comparator.comparing(mate -> !friends.together(player.getUUID(), mate.id())));
        }
        HuntRecord record = Hunts.record(player);
        int had = Arrays.stream(Curio.values()).filter(record::has).mapToInt(curio -> 1 << curio.ordinal()).sum();
        return new Board(Optional.ofNullable(HuntLand.at(player)), Optional.ofNullable(hunt == null ? Hunts.refusal(player) : null), Optional.ofNullable(hunt).map(each -> new Now(each.land(), each.clue(), Hunts.reads(each), Hunts.hint(each), each.opened() ? Now.OPENED : each.help(), each.names())),
                mates, had, player.getInventory().contains(stack -> stack.is(ModItems.TREASURE_MAP)));
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        BleachNetwork.sendHuntPage(player, of(player), true, null);
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act, UUID friend) {
        ServerPlayer mate = act == Act.JOIN ? player.server.getPlayerList().getPlayer(friend) : null;
        Component not = switch (act) {
            case LOOK -> null;
            case ALONE -> Hunts.begin(player, false);
            case FRIENDS -> Hunts.of(player) == null ? Hunts.begin(player, true) : Hunts.call(player);
            case JOIN -> mate == null ? Component.translatable("message.bleach.hunt.not.gone") : Hunts.join(player, mate);
            case HELP -> Hunts.help(player);
            case MAP -> {
                if (Hunts.of(player) != null) {
                    Hunts.giveMap(player);
                }
                yield null;
            }
            case STOP -> Hunts.stop(player);
        };
        BleachNetwork.sendHuntPage(player, of(player), false, not);
    }
}
