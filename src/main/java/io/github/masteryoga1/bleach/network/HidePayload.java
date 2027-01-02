package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.hide.HideView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: how the game of hide-and-seek stands that this player is in, or that it is in none any more. */
public record HidePayload(Optional<HideView> view) implements CustomPacketPayload {
    public static final Type<HidePayload> TYPE = new Type<>(BleachMod.id("hide"));
    public static final StreamCodec<ByteBuf, HidePayload> STREAM_CODEC = ByteBufCodecs.optional(HideView.STREAM_CODEC).map(HidePayload::new, HidePayload::view);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(HidePayload payload, IPayloadContext context) {
        ClientPayloads.hide(payload);
    }
}
