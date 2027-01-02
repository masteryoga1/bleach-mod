package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.soul.HidePage;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client to server: a press on the page of hide-and-seek, with the playground and what one wants to be there or the friend to join, or a mere look at it; {@link HidePagePayload} answers. */
public record HideActPayload(HidePage.Act act, HidePlace place, HideWish wish, UUID friend) implements CustomPacketPayload {
    public static final Type<HideActPayload> TYPE = new Type<>(BleachMod.id("hide_act"));
    public static final StreamCodec<ByteBuf, HideActPayload> STREAM_CODEC = StreamCodec.composite(HidePage.Act.STREAM_CODEC, HideActPayload::act,
            HidePlace.STREAM_CODEC, HideActPayload::place, HideWish.STREAM_CODEC, HideActPayload::wish, UUIDUtil.STREAM_CODEC, HideActPayload::friend, HideActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(HideActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            HidePage.act(player, payload.act(), payload.place(), payload.wish(), payload.friend());
        }
    }
}
