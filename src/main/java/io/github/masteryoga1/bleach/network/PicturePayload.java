package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what a picture shows, as {@link PictureCode} writes it, or no bytes at all if there is no such picture any more. */
public record PicturePayload(UUID picture, byte[] bytes) implements CustomPacketPayload {
    public static final Type<PicturePayload> TYPE = new Type<>(BleachMod.id("picture"));
    public static final StreamCodec<ByteBuf, PicturePayload> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, PicturePayload::picture,
            ByteBufCodecs.byteArray(PictureCode.MOST_BYTES), PicturePayload::bytes, PicturePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PicturePayload payload, IPayloadContext context) {
        ClientPayloads.picture(payload);
    }
}
