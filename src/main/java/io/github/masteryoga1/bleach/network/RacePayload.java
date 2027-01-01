package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.race.RaceView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: how the race stands that this player is in, or that it is in none any more. */
public record RacePayload(Optional<RaceView> view) implements CustomPacketPayload {
    public static final Type<RacePayload> TYPE = new Type<>(BleachMod.id("race"));
    public static final StreamCodec<ByteBuf, RacePayload> STREAM_CODEC = ByteBufCodecs.optional(RaceView.STREAM_CODEC).map(RacePayload::new, RacePayload::view);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RacePayload payload, IPayloadContext context) {
        ClientPayloads.race(payload);
    }
}
