package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: a Quincy this client sees, or its own, holds the bow it made drawn for so many ticks, as it does that bow's move. */
public record BowOutPayload(int entityId, int ticks) implements CustomPacketPayload {
    public static final Type<BowOutPayload> TYPE = new Type<>(BleachMod.id("bow_out"));
    public static final StreamCodec<ByteBuf, BowOutPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BowOutPayload::entityId,
            ByteBufCodecs.VAR_INT, BowOutPayload::ticks, BowOutPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(BowOutPayload payload, IPayloadContext context) {
        ClientPayloads.bowOut(payload);
    }
}
