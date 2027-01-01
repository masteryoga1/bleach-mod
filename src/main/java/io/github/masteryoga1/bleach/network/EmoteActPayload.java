package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player strikes this pose or dances this dance, or with none, stops. */
public record EmoteActPayload(Optional<Emote> emote) implements CustomPacketPayload {
    public static final Type<EmoteActPayload> TYPE = new Type<>(BleachMod.id("emote_act"));
    public static final StreamCodec<ByteBuf, EmoteActPayload> STREAM_CODEC = ByteBufCodecs.optional(Emote.STREAM_CODEC).map(EmoteActPayload::new, EmoteActPayload::emote);

    /** How long after one the next may come, in ticks. */
    private static final int LEAST = 4;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(EmoteActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            payload.emote().ifPresentOrElse(emote -> {
                // No hand is so quick, and all who see it are told of each.
                if (player.getData(SoulAttachments.EMOTE_ASKED) + LEAST > player.level().getGameTime()) {
                    return;
                }
                player.setData(SoulAttachments.EMOTE_ASKED, player.level().getGameTime());
                Component not = Emotes.start(player, emote);
                if (not != null) {
                    player.displayClientMessage(not, true);
                }
            }, () -> Emotes.stop(player));
        }
    }
}
