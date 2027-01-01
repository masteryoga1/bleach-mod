package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player joins this other one in its pose or dance. */
public record EmoteJoinPayload(int entityId) implements CustomPacketPayload {
    public static final Type<EmoteJoinPayload> TYPE = new Type<>(BleachMod.id("emote_join"));
    public static final StreamCodec<ByteBuf, EmoteJoinPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(EmoteJoinPayload::new, EmoteJoinPayload::entityId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(EmoteJoinPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.level().getEntity(payload.entityId()) instanceof ServerPlayer other && Emotes.asks(player)
                && Emotes.join(player, other) instanceof Component not) {
            player.displayClientMessage(not, true);
        }
    }
}
