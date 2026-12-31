package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: what a player chose on the page of the closet here. */
public record ClosetActPayload(BlockPos closet, Closet.Act act) implements CustomPacketPayload {
    public static final Type<ClosetActPayload> TYPE = new Type<>(BleachMod.id("closet_act"));
    public static final StreamCodec<ByteBuf, ClosetActPayload> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, ClosetActPayload::closet,
            Closet.Act.STREAM_CODEC, ClosetActPayload::act, ClosetActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(ClosetActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Closet.act(player, payload.closet(), payload.act());
        }
    }
}
