package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.squad.Badges;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: whose squad's badges this player wears, and where. */
public record SquadWornPayload(UUID player, Badges.Worn worn) implements CustomPacketPayload {
    public static final Type<SquadWornPayload> TYPE = new Type<>(BleachMod.id("squad_worn"));
    public static final StreamCodec<ByteBuf, SquadWornPayload> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, SquadWornPayload::player, Badges.Worn.STREAM_CODEC, SquadWornPayload::worn,
            SquadWornPayload::new);

    @Override
    public Type<SquadWornPayload> type() {
        return TYPE;
    }

    static void handle(SquadWornPayload payload, IPayloadContext context) {
        ClientPayloads.squadWorn(payload);
    }
}
