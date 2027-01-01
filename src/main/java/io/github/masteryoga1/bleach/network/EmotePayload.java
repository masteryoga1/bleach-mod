package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.emote.Emote;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the pose or the dance of a player this client sees, or its own, and the game time it began; none once it is over. */
public record EmotePayload(int entityId, Optional<Emote> emote, long since) implements CustomPacketPayload {
    public static final Type<EmotePayload> TYPE = new Type<>(BleachMod.id("emote"));
    public static final StreamCodec<ByteBuf, EmotePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, EmotePayload::entityId,
            ByteBufCodecs.optional(Emote.STREAM_CODEC), EmotePayload::emote, ByteBufCodecs.VAR_LONG, EmotePayload::since, EmotePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(EmotePayload payload, IPayloadContext context) {
        ClientPayloads.emote(payload);
    }
}
