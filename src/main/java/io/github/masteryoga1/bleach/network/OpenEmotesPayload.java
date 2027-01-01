package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: opens the page of poses and dances, as {@code /emote} asks. */
public record OpenEmotesPayload() implements CustomPacketPayload {
    public static final OpenEmotesPayload INSTANCE = new OpenEmotesPayload();
    public static final Type<OpenEmotesPayload> TYPE = new Type<>(BleachMod.id("open_emotes"));
    public static final StreamCodec<ByteBuf, OpenEmotesPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OpenEmotesPayload payload, IPayloadContext context) {
        ClientPayloads.openEmotes();
    }
}
