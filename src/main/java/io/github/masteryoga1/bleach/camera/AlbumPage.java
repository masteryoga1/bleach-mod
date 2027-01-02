package io.github.masteryoga1.bleach.camera;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/** What goes between a player's album on its screen and the server ({@link Album}). */
public final class AlbumPage {
    /** What is asked for there: how things stand, to throw this picture away, or to print it. */
    public enum Act {
        LOOK, FORGET, PRINT;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /**
     * The album.
     *
     * @param photos all in it, the newest first
     * @param most   how many it holds
     * @param shown  the one to open it at
     * @param said   why what was asked for last could not be done, or what came of it
     */
    public record Board(List<Photo> photos, int most, Optional<UUID> shown, Optional<Component> said) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Photo.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::photos,
                ByteBufCodecs.VAR_INT, Board::most, ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Board::shown, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::said, Board::new);

        public Board {
            photos = List.copyOf(photos);
        }
    }

    private AlbumPage() {
    }
}
