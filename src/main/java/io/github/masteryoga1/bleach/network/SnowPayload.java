package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: on which town it snows, and since when, or that it snows on none. All else a client works out by itself. */
public record SnowPayload(Optional<SnowGround.Fall> fall) implements CustomPacketPayload {
    public static final Type<SnowPayload> TYPE = new Type<>(BleachMod.id("snow"));
    public static final StreamCodec<ByteBuf, SnowPayload> STREAM_CODEC = ByteBufCodecs.optional(SnowGround.Fall.STREAM_CODEC).map(SnowPayload::new, SnowPayload::fall);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SnowPayload payload, IPayloadContext context) {
        ClientPayloads.snow(payload);
    }
}
