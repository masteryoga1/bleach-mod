package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.ride.Ride;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.RidePage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the page of the animals to ride about one of them, or a mere look at it; {@link RidePagePayload} answers. */
public record RideActPayload(RidePage.Act act, RideKind kind, String name) implements CustomPacketPayload {
    public static final Type<RideActPayload> TYPE = new Type<>(BleachMod.id("ride_act"));
    public static final StreamCodec<ByteBuf, RideActPayload> STREAM_CODEC = StreamCodec.composite(RidePage.Act.STREAM_CODEC, RideActPayload::act,
            RideKind.STREAM_CODEC, RideActPayload::kind, ByteBufCodecs.stringUtf8(Ride.NAME_LENGTH), RideActPayload::name, RideActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RideActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            RidePage.act(player, payload.act(), payload.kind(), payload.name());
        }
    }
}
