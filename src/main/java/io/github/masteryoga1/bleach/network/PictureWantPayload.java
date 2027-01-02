package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Album;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player's game has to draw this picture, and does not have it yet; {@link PicturePayload} answers. */
public record PictureWantPayload(UUID picture) implements CustomPacketPayload {
    public static final Type<PictureWantPayload> TYPE = new Type<>(BleachMod.id("picture_want"));
    public static final StreamCodec<ByteBuf, PictureWantPayload> STREAM_CODEC = UUIDUtil.STREAM_CODEC.map(PictureWantPayload::new, PictureWantPayload::picture);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PictureWantPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Album.want(player, payload.picture());
        }
    }
}
