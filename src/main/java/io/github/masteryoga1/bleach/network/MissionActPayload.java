package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.MissionPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the Missions page about one of them, or a mere look at it; {@link MissionPagePayload} answers. */
public record MissionActPayload(MissionPage.Act act, Mission mission) implements CustomPacketPayload {
    public static final Type<MissionActPayload> TYPE = new Type<>(BleachMod.id("mission_act"));
    public static final StreamCodec<ByteBuf, MissionActPayload> STREAM_CODEC = StreamCodec.composite(
            MissionPage.Act.STREAM_CODEC, MissionActPayload::act, Mission.STREAM_CODEC, MissionActPayload::mission, MissionActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(MissionActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            MissionPage.act(player, payload.act(), payload.mission());
        }
    }
}
