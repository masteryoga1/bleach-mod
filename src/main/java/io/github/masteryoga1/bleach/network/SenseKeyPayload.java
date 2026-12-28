package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Sensing;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the Sense key went down, or came up. The server decides everything ({@link Sensing#onKey}). */
public record SenseKeyPayload(boolean down) implements CustomPacketPayload {
    public static final Type<SenseKeyPayload> TYPE = new Type<>(BleachMod.id("sense_key"));
    public static final StreamCodec<ByteBuf, SenseKeyPayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(SenseKeyPayload::new, SenseKeyPayload::down);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SenseKeyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Sensing.onKey(player, payload.down());
        }
    }
}
