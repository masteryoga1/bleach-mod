package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.snow.SnowPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the page of snow days, or a mere look at it; {@link SnowPagePayload} answers. */
public record SnowActPayload(SnowPage.Act act) implements CustomPacketPayload {
    public static final Type<SnowActPayload> TYPE = new Type<>(BleachMod.id("snow_act"));
    public static final StreamCodec<ByteBuf, SnowActPayload> STREAM_CODEC = SnowPage.Act.STREAM_CODEC.map(SnowActPayload::new, SnowActPayload::act);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SnowActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SnowPage.act(player, payload.act());
        }
    }
}
