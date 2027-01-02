package io.github.masteryoga1.bleach.camera;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringUtil;

/**
 * What is known of a picture without looking at it: which one it is, for the world's {@link PictureStore} to find, and what is told of it.
 *
 * @param name what its taker called it, or empty
 * @param by   who took it, by the name it had then
 * @param day  the day of the world it was taken on, the first being 1
 * @param tall whether it stands
 */
public record Photo(UUID id, String name, String by, long day, boolean tall) {
    public static final int NAME_LENGTH = 28;
    private static final int BY_LENGTH = 64;
    public static final Codec<Photo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Photo::id),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Photo::name),
            Codec.STRING.optionalFieldOf("by", "").forGetter(Photo::by),
            Codec.LONG.optionalFieldOf("day", 1L).forGetter(Photo::day),
            Codec.BOOL.optionalFieldOf("tall", false).forGetter(Photo::tall)).apply(instance, Photo::new));
    public static final StreamCodec<ByteBuf, Photo> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Photo::id, ByteBufCodecs.stringUtf8(NAME_LENGTH), Photo::name,
            ByteBufCodecs.stringUtf8(BY_LENGTH), Photo::by, ByteBufCodecs.VAR_LONG, Photo::day, ByteBufCodecs.BOOL, Photo::tall, Photo::new);

    /** No longer than it may be sent, wherever it comes from: a file or a command may say anything. */
    public Photo {
        name = clean(name);
        by = StringUtil.truncateStringIfNecessary(by, BY_LENGTH, false);
    }

    /** A name as it may be: on one line, with nothing in it that is no letter or sign. */
    public static String clean(String name) {
        return StringUtil.truncateStringIfNecessary(StringUtil.filterText(name).strip(), NAME_LENGTH, false).strip();
    }

    /** What it is called, or "Picture" if its taker gave it no name. */
    public Component title() {
        return name.isEmpty() ? Component.translatable("picture.bleach.unnamed") : Component.literal(name);
    }

    /** Who took it, and when. */
    public Component line() {
        return Component.translatable("picture.bleach.by", by, day);
    }
}
