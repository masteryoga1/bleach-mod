package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the page of its squad, or a mere look at it; {@link SquadPagePayload} answers. */
public record SquadActPayload(SquadPage.Act act) implements CustomPacketPayload {
    public static final Type<SquadActPayload> TYPE = new Type<>(BleachMod.id("squad_act"));
    public static final StreamCodec<ByteBuf, SquadActPayload> STREAM_CODEC = SquadPage.Act.STREAM_CODEC.map(SquadActPayload::new, SquadActPayload::act);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SquadActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SquadPage.act(player, payload.act());
        }
    }
}
