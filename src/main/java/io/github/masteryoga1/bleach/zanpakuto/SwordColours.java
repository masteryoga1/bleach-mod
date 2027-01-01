package io.github.masteryoga1.bleach.zanpakuto;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * What a sword of a player's own making is coloured in, as plain RGB: its model is drawn in white, one layer for each.
 *
 * @param might what its Bankai brings, some of which is seen on its wielder, and a client has nothing else to know it by
 */
public record SwordColours(int blade, int power, int hilt, int metal, SwordDesign.Might might) {
    private static final int WHITE = 0xFFFFFF;
    public static final Codec<SwordColours> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("blade", WHITE).forGetter(SwordColours::blade),
            Codec.INT.lenientOptionalFieldOf("power", WHITE).forGetter(SwordColours::power),
            Codec.INT.lenientOptionalFieldOf("hilt", WHITE).forGetter(SwordColours::hilt),
            Codec.INT.lenientOptionalFieldOf("metal", WHITE).forGetter(SwordColours::metal),
            StringRepresentable.fromEnum(SwordDesign.Might::values).lenientOptionalFieldOf("might", SwordDesign.Might.STORM)
                    .forGetter(SwordColours::might)
    ).apply(instance, SwordColours::new));
    public static final StreamCodec<ByteBuf, SwordColours> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SwordColours::blade, ByteBufCodecs.INT, SwordColours::power,
            ByteBufCodecs.INT, SwordColours::hilt, ByteBufCodecs.INT, SwordColours::metal,
            ByteBufCodecs.BYTE.map(each -> SwordDesign.Might.values()[Math.floorMod(each, SwordDesign.Might.values().length)],
                    might -> (byte) might.ordinal()), SwordColours::might, SwordColours::new);

    /** Keeps only the RGB, so that equal ones always compare equal. */
    public SwordColours {
        blade &= WHITE;
        power &= WHITE;
        hilt &= WHITE;
        metal &= WHITE;
    }

    /** The colour of this layer of its model, from the lowest: hilt, blade, edge, guard; opaque, as an item's tint is. */
    public int layer(int layer) {
        return 0xFF000000 | switch (layer) {
            case 0 -> hilt;
            case 1 -> blade;
            case 2 -> power;
            case 3 -> metal;
            default -> WHITE;
        };
    }
}
