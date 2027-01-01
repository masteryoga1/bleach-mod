package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.ride.RidePage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: how this player's beasts to ride are; and whether the page is to open, should it not be. */
public record RidePagePayload(RidePage.Board board, boolean opens) implements CustomPacketPayload {
    public static final Type<RidePagePayload> TYPE = new Type<>(BleachMod.id("ride_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RidePagePayload> STREAM_CODEC = StreamCodec.composite(RidePage.Board.STREAM_CODEC, RidePagePayload::board,
            ByteBufCodecs.BOOL, RidePagePayload::opens, RidePagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RidePagePayload payload, IPayloadContext context) {
        ClientPayloads.rides(payload);
    }
}
