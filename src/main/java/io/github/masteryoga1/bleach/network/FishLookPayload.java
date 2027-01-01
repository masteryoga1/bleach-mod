package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.fish.FishPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a look at the fish book, which {@link FishPagePayload} answers. */
public record FishLookPayload() implements CustomPacketPayload {
    public static final Type<FishLookPayload> TYPE = new Type<>(BleachMod.id("fish_look"));
    public static final StreamCodec<ByteBuf, FishLookPayload> STREAM_CODEC = StreamCodec.unit(new FishLookPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FishLookPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            FishPage.show(player, false);
        }
    }
}
