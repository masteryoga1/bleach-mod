package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: a snowball has hit this player, and there is snow in its face. */
public record SplatPayload() implements CustomPacketPayload {
    public static final Type<SplatPayload> TYPE = new Type<>(BleachMod.id("splat"));
    public static final StreamCodec<ByteBuf, SplatPayload> STREAM_CODEC = StreamCodec.unit(new SplatPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SplatPayload payload, IPayloadContext context) {
        ClientPayloads.splat();
    }
}
