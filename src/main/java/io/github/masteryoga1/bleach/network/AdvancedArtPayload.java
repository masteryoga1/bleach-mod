package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the advanced art key was pressed. The server decides which art, if any ({@link AdvancedArt#onKey}). */
public record AdvancedArtPayload() implements CustomPacketPayload {
    public static final AdvancedArtPayload INSTANCE = new AdvancedArtPayload();
    public static final Type<AdvancedArtPayload> TYPE = new Type<>(BleachMod.id("advanced_art"));
    public static final StreamCodec<ByteBuf, AdvancedArtPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(AdvancedArtPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            AdvancedArt.onKey(player);
        }
    }
}
