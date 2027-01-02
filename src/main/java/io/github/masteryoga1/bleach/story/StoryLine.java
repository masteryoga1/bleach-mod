package io.github.masteryoga1.bleach.story;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

/** One thing said in the story adventure, and by whom. */
public record StoryLine(StoryFace who, Component words) {
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryLine> STREAM_CODEC = StreamCodec.composite(StoryFace.STREAM_CODEC.cast(), StoryLine::who, ComponentSerialization.STREAM_CODEC, StoryLine::words, StoryLine::new);
}
