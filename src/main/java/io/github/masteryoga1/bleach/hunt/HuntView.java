package io.github.masteryoga1.bleach.hunt;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How a treasure hunt stands for one who holds the map, which is all its side is told of it.
 *
 * @param clue   which clue it is at, from 1
 * @param read   the clue
 * @param hint   what help there is with it, if it was asked for
 * @param way    which way the steps go that it tells of ({@link HuntStop#way}), or -1 for a riddle
 * @param heat   how near it is, from 0, far off, to {@link #HOTTEST}; -1 in another world
 * @param trend  1 as it gets nearer, -1 as it goes further off
 * @param target where it is, once it was asked for that much help
 */
public record HuntView(HuntLand land, int clue, Component read, Optional<Component> hint, int way, int heat, int trend, Optional<BlockPos> target) {
    public static final int HOTTEST = 40;
    /** How near it has to be for the map to be that warm: burning, hot, warm and cool, and colder past that, in blocks. */
    private static final double[] WARMTH = {7.0, 16.0, 34.0, 70.0, 140.0};
    /** From how far off the map tells of any warmth, and how near is as near as can be. */
    private static final double FAR = 1024.0, NEAR = 4.0;

    public static final StreamCodec<RegistryFriendlyByteBuf, HuntView> STREAM_CODEC = StreamCodec.of((buffer, view) -> {
        HuntLand.STREAM_CODEC.encode(buffer, view.land);
        buffer.writeByte(view.clue);
        ComponentSerialization.STREAM_CODEC.encode(buffer, view.read);
        ComponentSerialization.OPTIONAL_STREAM_CODEC.encode(buffer, view.hint);
        buffer.writeByte(view.way);
        buffer.writeByte(view.heat);
        buffer.writeByte(view.trend);
        ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buffer, view.target);
    }, buffer -> new HuntView(HuntLand.STREAM_CODEC.decode(buffer), buffer.readByte(), ComponentSerialization.STREAM_CODEC.decode(buffer),
            ComponentSerialization.OPTIONAL_STREAM_CODEC.decode(buffer), buffer.readByte(), buffer.readByte(), buffer.readByte(), ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buffer)));

    /** The heat so far off: each time it is half as far, it is as much warmer, so that it moves near by as well as far away. */
    public static int heat(double far) {
        double halvings = Math.log(FAR / Math.clamp(far, NEAR, FAR)) / Math.log(FAR / NEAR);
        return (int) Math.round(halvings * HOTTEST);
    }

    /** The words for this heat, from 0, burning hot, to 5, ice cold. */
    public static int warmth(int heat) {
        for (int i = 0; i < WARMTH.length; i++) {
            if (heat >= heat(WARMTH[i])) {
                return i;
            }
        }
        return WARMTH.length;
    }

    public boolean elsewhere() {
        return heat < 0;
    }
}
