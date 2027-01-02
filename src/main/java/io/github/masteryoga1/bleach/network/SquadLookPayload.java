package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.squad.Squad;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** How a player's squad looks now, or that there is none. */
public record SquadLookPayload(UUID owner, Optional<Squad> squad) implements CustomPacketPayload {
    public static final Type<SquadLookPayload> TYPE = new Type<>(BleachMod.id("squad_look"));
    public static final StreamCodec<ByteBuf, SquadLookPayload> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, SquadLookPayload::owner, ByteBufCodecs.optional(Squad.STREAM_CODEC), SquadLookPayload::squad,
            SquadLookPayload::new);

    @Override
    public Type<SquadLookPayload> type() {
        return TYPE;
    }

    static void handle(SquadLookPayload payload, IPayloadContext context) {
        ClientPayloads.squadLook(payload);
    }
}
