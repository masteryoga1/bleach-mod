package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Album;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player's camera clicks (0), or counts down and is at this. */
public record CameraSoundPayload(int count) implements CustomPacketPayload {
    public static final Type<CameraSoundPayload> TYPE = new Type<>(BleachMod.id("camera_sound"));
    public static final StreamCodec<ByteBuf, CameraSoundPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(CameraSoundPayload::new, CameraSoundPayload::count);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(CameraSoundPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Album.sound(player, payload.count());
        }
    }
}
