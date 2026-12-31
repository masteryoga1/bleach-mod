package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.MissionPage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: today's missions as they stand for this player. */
public record MissionPagePayload(MissionPage.Board board) implements CustomPacketPayload {
    public static final Type<MissionPagePayload> TYPE = new Type<>(BleachMod.id("mission_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MissionPagePayload> STREAM_CODEC = MissionPage.Board.STREAM_CODEC.map(MissionPagePayload::new, MissionPagePayload::board);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(MissionPagePayload payload, IPayloadContext context) {
        ClientPayloads.missions(payload);
    }
}
