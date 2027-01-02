package io.github.masteryoga1.bleach.camera;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/** What a printed picture has round it. Sent by number and saved by name: a new one goes to the end, with a texture ({@code textures/entity/picture/<name>.png}) and words. */
public enum PictureFrame implements StringRepresentable {
    PAPER, WOOD, DARK, GOLD, RED, BLUE, PINK, BONE;

    public static final Codec<PictureFrame> CODEC = StringRepresentable.fromEnum(PictureFrame::values);
    public static final StreamCodec<ByteBuf, PictureFrame> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], PictureFrame::ordinal);

    /** The one so many after this, round and round. */
    public PictureFrame next(int by) {
        return values()[Math.floorMod(ordinal() + by, values().length)];
    }

    public Component title() {
        return Component.translatable("picture_frame.bleach." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
