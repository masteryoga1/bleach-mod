package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.soul.RacePage;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client to server: a press on the races' page, with the track to race on or the friend to join, or a mere look at it; {@link RacePagePayload} answers. */
public record RaceActPayload(RacePage.Act act, RaceTrack track, UUID friend) implements CustomPacketPayload {
    public static final Type<RaceActPayload> TYPE = new Type<>(BleachMod.id("race_act"));
    public static final StreamCodec<ByteBuf, RaceActPayload> STREAM_CODEC = StreamCodec.composite(RacePage.Act.STREAM_CODEC, RaceActPayload::act,
            RaceTrack.STREAM_CODEC, RaceActPayload::track, UUIDUtil.STREAM_CODEC, RaceActPayload::friend, RaceActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RaceActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            RacePage.act(player, payload.act(), payload.track(), payload.friend());
        }
    }
}
