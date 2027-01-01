package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.fish.FishPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what spirit fish this player has caught; and whether the page is to open, should it not be. */
public record FishPagePayload(FishPage.Board board, boolean opens) implements CustomPacketPayload {
    public static final Type<FishPagePayload> TYPE = new Type<>(BleachMod.id("fish_page"));
    public static final StreamCodec<ByteBuf, FishPagePayload> STREAM_CODEC = StreamCodec.composite(FishPage.Board.STREAM_CODEC, FishPagePayload::board, ByteBufCodecs.BOOL, FishPagePayload::opens, FishPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FishPagePayload payload, IPayloadContext context) {
        ClientPayloads.fish(payload);
    }
}
