package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.hunt.Curio;
import io.github.masteryoga1.bleach.hunt.HuntView;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: how the treasure hunt stands that this player is in, or that it is in none any more, and the little treasure it has just dug up. */
public record HuntPayload(Optional<HuntView> view, Optional<Curio> found) implements CustomPacketPayload {
    public static final Type<HuntPayload> TYPE = new Type<>(BleachMod.id("hunt"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HuntPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(HuntView.STREAM_CODEC), HuntPayload::view, ByteBufCodecs.optional(Curio.STREAM_CODEC), HuntPayload::found, HuntPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(HuntPayload payload, IPayloadContext context) {
        ClientPayloads.hunt(payload);
    }
}
