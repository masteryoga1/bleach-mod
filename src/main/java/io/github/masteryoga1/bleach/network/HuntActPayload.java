package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.hunt.HuntPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client to server: a press on the page of the treasure hunts, with the friend to go along with, or a mere look at it; {@link HuntPagePayload} answers. */
public record HuntActPayload(HuntPage.Act act, UUID friend) implements CustomPacketPayload {
    public static final Type<HuntActPayload> TYPE = new Type<>(BleachMod.id("hunt_act"));
    public static final StreamCodec<ByteBuf, HuntActPayload> STREAM_CODEC = StreamCodec.composite(HuntPage.Act.STREAM_CODEC, HuntActPayload::act, UUIDUtil.STREAM_CODEC, HuntActPayload::friend, HuntActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(HuntActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            HuntPage.act(player, payload.act(), payload.friend());
        }
    }
}
