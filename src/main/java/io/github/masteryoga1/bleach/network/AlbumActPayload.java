package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press in the album, for this picture, or a mere look at it; {@link AlbumPagePayload} answers. */
public record AlbumActPayload(AlbumPage.Act act, UUID picture) implements CustomPacketPayload {
    public static final Type<AlbumActPayload> TYPE = new Type<>(BleachMod.id("album_act"));
    public static final StreamCodec<ByteBuf, AlbumActPayload> STREAM_CODEC = StreamCodec.composite(AlbumPage.Act.STREAM_CODEC, AlbumActPayload::act,
            UUIDUtil.STREAM_CODEC, AlbumActPayload::picture, AlbumActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(AlbumActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Album.act(player, payload.act(), payload.picture());
        }
    }
}
