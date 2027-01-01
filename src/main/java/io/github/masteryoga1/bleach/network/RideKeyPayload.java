package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.ride.Rides;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player whistles for the beast it rides, or climbs on the one beside it ({@link Rides#whistle}). */
public record RideKeyPayload() implements CustomPacketPayload {
    public static final Type<RideKeyPayload> TYPE = new Type<>(BleachMod.id("ride_key"));
    public static final StreamCodec<ByteBuf, RideKeyPayload> STREAM_CODEC = StreamCodec.unit(new RideKeyPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RideKeyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Rides.pressed(player);
        }
    }
}
