package io.github.masteryoga1.bleach.camera;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** What makes a printed picture the one it is: which picture, and its frame. It is but a sign to one of the world's ({@link PictureStore}), so a copy takes no room. */
public record Print(Photo photo, PictureFrame frame) {
    public static final Codec<Print> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Photo.CODEC.fieldOf("photo").forGetter(Print::photo),
            PictureFrame.CODEC.optionalFieldOf("frame", PictureFrame.PAPER).forGetter(Print::frame)).apply(instance, Print::new));
    public static final StreamCodec<ByteBuf, Print> STREAM_CODEC = StreamCodec.composite(Photo.STREAM_CODEC, Print::photo, PictureFrame.STREAM_CODEC, Print::frame, Print::new);

    /** What is printed on this, or null if nothing is. */
    @Nullable
    public static Print of(ItemStack stack) {
        return stack.get(ModComponents.PRINT);
    }

    public Print in(PictureFrame other) {
        return new Print(photo, other);
    }
}
