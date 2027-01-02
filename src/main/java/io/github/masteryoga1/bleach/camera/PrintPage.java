package io.github.masteryoga1.bleach.camera;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/** What goes between the page of one printed picture and the server ({@link Prints}). */
public final class PrintPage {
    /** Where a picture is that its player holds; one on a wall is told by its entity's number. */
    public static final int IN_HAND = -1;

    /** What is asked for there: another frame, another size, or the picture for one's own album. */
    public enum Act {
        FRAME, BIGGER, SMALLER, KEEP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /**
     * The page.
     *
     * @param where {@link #IN_HAND}, or the number of the entity on the wall
     * @param print what it is
     * @param kept  whether the player has it in its album
     * @param said  why what was asked for last could not be done, or what came of it
     */
    public record Board(int where, Print print, boolean kept, Optional<Component> said) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Board::where, Print.STREAM_CODEC, Board::print,
                ByteBufCodecs.BOOL, Board::kept, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::said, Board::new);

        public boolean held() {
            return where == IN_HAND;
        }
    }

    private PrintPage() {
    }
}
