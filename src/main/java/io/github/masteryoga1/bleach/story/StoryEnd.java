package io.github.masteryoga1.bleach.story;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * What a player is told as a chapter is over.
 *
 * @param chapter which one, by its place ({@link Chapter#number} less 1)
 * @param gifts   what it has for it, if this was the first time
 * @param next    whether there is another chapter it does not know
 * @param home    whether a dream door can take it back to where it came from
 */
public record StoryEnd(int chapter, List<Component> gifts, boolean next, boolean home) {
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryEnd> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, StoryEnd::chapter,
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(16)), StoryEnd::gifts, ByteBufCodecs.BOOL, StoryEnd::next, ByteBufCodecs.BOOL, StoryEnd::home, StoryEnd::new);

    public Chapter which() {
        return Chapter.values()[Mth.clamp(chapter, 0, Chapter.values().length - 1)];
    }
}
