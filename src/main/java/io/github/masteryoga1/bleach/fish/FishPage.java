package io.github.masteryoga1.bleach.fish;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The fish book as the server knows it: what a player has caught of each kind, and what could bite where it stands. */
public final class FishPage {
    /**
     * One kind.
     *
     * @param count how many were caught
     * @param best  the longest of them, in centimetres
     * @param now   whether it is its hour where the player is
     */
    public record Seen(int count, int best, boolean now) {
        public static final StreamCodec<ByteBuf, Seen> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Seen::count, ByteBufCodecs.VAR_INT, Seen::best, ByteBufCodecs.BOOL, Seen::now, Seen::new);
    }

    /**
     * All of it.
     *
     * @param fish one for each kind, in their order
     * @param here whose fish live where the player is, if any do
     */
    public record Board(List<Seen> fish, Optional<FishLand> here) {
        private static final StreamCodec<ByteBuf, FishLand> LAND = ByteBufCodecs.idMapper(index -> FishLand.values()[Mth.clamp(index, 0, FishLand.values().length - 1)], FishLand::ordinal);
        public static final StreamCodec<ByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Seen.STREAM_CODEC.apply(ByteBufCodecs.list(SpiritFish.values().length)), Board::fish,
                ByteBufCodecs.optional(LAND), Board::here, Board::new);

        public Board {
            fish = List.copyOf(fish);
        }

        public Seen of(SpiritFish kind) {
            return kind.ordinal() < fish.size() ? fish.get(kind.ordinal()) : new Seen(0, 0, false);
        }

        /** How many kinds were caught. */
        public int kinds() {
            return (int) fish.stream().filter(seen -> seen.count() > 0).count();
        }
    }

    private FishPage() {
    }

    public static Board of(ServerPlayer player) {
        FishRecord record = Fishing.record(player);
        BlockPos pos = player.blockPosition();
        return new Board(Arrays.stream(SpiritFish.values()).map(fish -> new Seen(record.count(fish), record.of(fish).best(), fish.when().is(player.level(), pos))).toList(),
                Optional.ofNullable(FishLand.here(player.serverLevel(), pos)));
    }

    /** Sends a player its book, and opens it there if it is to. */
    public static void show(ServerPlayer player, boolean opens) {
        BleachNetwork.sendFish(player, of(player), opens);
    }
}
