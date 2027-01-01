package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.pet.PetPage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: how this player's little spirits are; and whether the page is to open, should it not be. */
public record PetPagePayload(PetPage.Board board, boolean opens) implements CustomPacketPayload {
    public static final Type<PetPagePayload> TYPE = new Type<>(BleachMod.id("pet_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PetPagePayload> STREAM_CODEC = StreamCodec.composite(PetPage.Board.STREAM_CODEC, PetPagePayload::board,
            ByteBufCodecs.BOOL, PetPagePayload::opens, PetPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PetPagePayload payload, IPayloadContext context) {
        ClientPayloads.pets(payload);
    }
}
