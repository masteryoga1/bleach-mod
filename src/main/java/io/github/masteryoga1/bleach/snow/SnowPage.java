package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The page of snow days, off the page of fun things and with {@code /snow}: when it snows next, who is the fastest down the hill, and who has won most snowball fights. The server's side of it. */
public final class SnowPage {
    /** So many of the best are on it. */
    public static final int BEST = 8;

    /** What a player's page asks for: a mere look, or snow there and then, for a Snow Doll out of its bag. */
    public enum Act {
        LOOK, DOLL;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One of the best: its name, how long it took in ticks or how many it has won, and whether it is the one who looks. */
    public record Line(String name, int much, boolean own) {
        static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Line::name, ByteBufCodecs.VAR_INT, Line::much, ByteBufCodecs.BOOL, Line::own, Line::new);
    }

    /**
     * When it is.
     *
     * @param age  how long the one that is on has been, in ticks, or -1
     * @param next in how many days it snows again, or -1 if it does not by itself
     * @param town the middle of the town, or nothing in a world without it
     * @param doll whether the one who looks has a Snow Doll
     * @param had  whether it has snowed today already, and so can't again
     */
    public record When(int age, int next, Optional<BlockPos> town, boolean doll, boolean had) {
        static final StreamCodec<ByteBuf, When> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, When::age, ByteBufCodecs.VAR_INT, When::next, ByteBufCodecs.optional(BlockPos.STREAM_CODEC), When::town,
                ByteBufCodecs.BOOL, When::doll, ByteBufCodecs.BOOL, When::had, When::new);
    }

    /**
     * All of it.
     *
     * @param best its own best time down the hill, in ticks, or 0
     * @param won  how many snowball fights it has won
     */
    public record Board(When when, int best, List<Line> rides, int won, List<Line> winners) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(new When(-1, -1, Optional.empty(), false, false), 0, List.of(), 0, List.of());
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(When.STREAM_CODEC, Board::when, ByteBufCodecs.VAR_INT, Board::best, Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::rides,
                ByteBufCodecs.VAR_INT, Board::won, Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::winners, Board::new);

        public Board {
            rides = List.copyOf(rides);
            winners = List.copyOf(winners);
        }
    }

    private SnowPage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        SnowMark mark = SnowMark.get(overworld);
        BlockPos corner = KarakuraTown.corner(overworld);
        UUID own = player.getUUID();
        return new Board(new When(SnowDay.age(overworld), SnowDay.next(overworld), Optional.ofNullable(corner).map(at -> at.offset(KarakuraPlan.SIZE / 2, 1, KarakuraPlan.SIZE / 2)), doll(player) != null, SnowDay.had(overworld)),
                mark.best(player), mark.fastest(BEST, own), mark.won(player), mark.winners(BEST, own));
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        BleachNetwork.sendSnowPage(player, of(player), true, null);
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act) {
        Component not = act == Act.DOLL ? call(player) : null;
        BleachNetwork.sendSnowPage(player, of(player), false, not);
    }

    /** Has it snow for a Snow Doll out of this player's bag; or why not, in words. Public for tests. */
    @Nullable
    public static Component call(ServerPlayer player) {
        ItemStack doll = player.isAlive() && !player.isSpectator() ? doll(player) : null;
        Component not = doll == null ? Component.translatable("screen.bleach.snow.no_doll") : SnowDay.call(player);
        if (not == null) {
            doll.consume(1, player);
        }
        return not;
    }

    @Nullable
    private static ItemStack doll(ServerPlayer player) {
        Inventory bag = player.getInventory();
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            if (bag.getItem(slot).is(ModItems.SNOW_DOLL.get())) {
                return bag.getItem(slot);
            }
        }
        return null;
    }
}
