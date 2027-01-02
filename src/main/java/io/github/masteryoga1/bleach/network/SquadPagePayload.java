package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.squad.SquadPage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the page of the player's squad as it stands, and whether to open it. */
public record SquadPagePayload(SquadPage.Board board, boolean opens) implements CustomPacketPayload {
    public static final Type<SquadPagePayload> TYPE = new Type<>(BleachMod.id("squad_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SquadPagePayload> STREAM_CODEC = StreamCodec.composite(SquadPage.Board.STREAM_CODEC, SquadPagePayload::board,
            ByteBufCodecs.BOOL, SquadPagePayload::opens, SquadPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SquadPagePayload payload, IPayloadContext context) {
        ClientPayloads.squadPage(payload);
    }
}
