package io.github.masteryoga1.bleach.story;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a player in a chapter reads on its screen.
 *
 * @param title what the chapter is called
 * @param read  what to do now
 * @param done  how much of that is done, of so many; 0 of 0 where nothing is counted
 * @param who   the entity the arrow points to, or -1; where that is not to be seen, and for none, {@code at} is where it points
 * @param at    the block it points to, or {@link #NOWHERE}
 */
public record StoryView(Component title, Component read, int done, int of, int who, BlockPos at) {
    public static final BlockPos NOWHERE = new BlockPos(0, -2000, 0);
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryView> STREAM_CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, StoryView::title, ComponentSerialization.STREAM_CODEC, StoryView::read,
            ByteBufCodecs.VAR_INT, StoryView::done, ByteBufCodecs.VAR_INT, StoryView::of, ByteBufCodecs.VAR_INT, StoryView::who, BlockPos.STREAM_CODEC, StoryView::at, StoryView::new);

    /** Whether there is a way to point out. */
    public boolean leads() {
        return who >= 0 || !at.equals(NOWHERE);
    }
}
