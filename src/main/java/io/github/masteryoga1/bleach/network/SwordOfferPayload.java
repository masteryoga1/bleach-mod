package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.zanpakuto.SwordOffer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the soul may make up a sword of its own, or change the one it has, as long as this sitting lasts. */
public record SwordOfferPayload(int session, SwordOffer offer) implements CustomPacketPayload {
    public static final Type<SwordOfferPayload> TYPE = new Type<>(BleachMod.id("sword_offer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SwordOfferPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SwordOfferPayload::session,
            SwordOffer.STREAM_CODEC, SwordOfferPayload::offer,
            SwordOfferPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SwordOfferPayload payload, IPayloadContext context) {
        ClientPayloads.swordOffer(payload);
    }
}
