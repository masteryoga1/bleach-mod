package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the player looks through its camera; its album has this many pictures of as many as it holds. */
public record OpenCameraPayload(int have, int most) implements CustomPacketPayload {
    public static final Type<OpenCameraPayload> TYPE = new Type<>(BleachMod.id("open_camera"));
    public static final StreamCodec<ByteBuf, OpenCameraPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, OpenCameraPayload::have,
            ByteBufCodecs.VAR_INT, OpenCameraPayload::most, OpenCameraPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OpenCameraPayload payload, IPayloadContext context) {
        ClientPayloads.openCamera(payload);
    }
}
