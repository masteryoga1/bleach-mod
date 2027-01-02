package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.TournamentView;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: how the tournament stands that this player is in, or that it is in none any more. */
public record TournamentPayload(Optional<TournamentView> view) implements CustomPacketPayload {
    public static final Type<TournamentPayload> TYPE = new Type<>(BleachMod.id("tournament"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TournamentPayload> STREAM_CODEC = ByteBufCodecs.optional(TournamentView.STREAM_CODEC).map(TournamentPayload::new, TournamentPayload::view);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(TournamentPayload payload, IPayloadContext context) {
        ClientPayloads.tournament(payload);
    }
}
