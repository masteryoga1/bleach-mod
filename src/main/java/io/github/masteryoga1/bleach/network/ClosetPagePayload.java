package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import io.netty.buffer.ByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: open the page of the closet here. What the player has on, its own game knows. */
public record ClosetPagePayload(BlockPos closet) implements CustomPacketPayload {
    public static final Type<ClosetPagePayload> TYPE = new Type<>(BleachMod.id("closet_page"));
    public static final StreamCodec<ByteBuf, ClosetPagePayload> STREAM_CODEC = BlockPos.STREAM_CODEC.map(ClosetPagePayload::new, ClosetPagePayload::closet);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(ClosetPagePayload payload, IPayloadContext context) {
        ClientPayloads.closet(payload);
    }
}
