package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a picture the player has taken and wants to keep, as {@link PictureCode} writes it, and what it calls it; {@link AlbumPagePayload} answers. */
public record PictureTakePayload(byte[] picture, String name) implements CustomPacketPayload {
    public static final Type<PictureTakePayload> TYPE = new Type<>(BleachMod.id("picture_take"));
    public static final StreamCodec<ByteBuf, PictureTakePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.byteArray(PictureCode.MOST_BYTES), PictureTakePayload::picture,
            ByteBufCodecs.stringUtf8(Photo.NAME_LENGTH), PictureTakePayload::name, PictureTakePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PictureTakePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Album.take(player, payload.picture(), payload.name());
        }
    }
}
