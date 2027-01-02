package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the tournaments' page as it stands, whether to open it, and why what was last asked for was not done. */
public record TournamentPagePayload(TournamentPage.Board board, boolean open, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<TournamentPagePayload> TYPE = new Type<>(BleachMod.id("tournament_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TournamentPagePayload> STREAM_CODEC = StreamCodec.composite(TournamentPage.Board.STREAM_CODEC, TournamentPagePayload::board,
            ByteBufCodecs.BOOL, TournamentPagePayload::open, ComponentSerialization.OPTIONAL_STREAM_CODEC, TournamentPagePayload::answer, TournamentPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(TournamentPagePayload payload, IPayloadContext context) {
        ClientPayloads.tournamentPage(payload);
    }
}
