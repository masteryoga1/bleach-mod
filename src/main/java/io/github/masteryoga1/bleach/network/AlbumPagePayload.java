package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: this player's album as it is; and whether it is to open, should it not be. */
public record AlbumPagePayload(AlbumPage.Board board, boolean opens) implements CustomPacketPayload {
    public static final Type<AlbumPagePayload> TYPE = new Type<>(BleachMod.id("album_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AlbumPagePayload> STREAM_CODEC = StreamCodec.composite(AlbumPage.Board.STREAM_CODEC, AlbumPagePayload::board,
            ByteBufCodecs.BOOL, AlbumPagePayload::opens, AlbumPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(AlbumPagePayload payload, IPayloadContext context) {
        ClientPayloads.album(payload);
    }
}
