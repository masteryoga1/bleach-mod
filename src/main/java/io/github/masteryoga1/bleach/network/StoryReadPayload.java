package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.Stories;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: this player has read what was said to it under this number ({@link StoryTalkPayload}), or has shut it. */
public record StoryReadPayload(int id) implements CustomPacketPayload {
    public static final Type<StoryReadPayload> TYPE = new Type<>(BleachMod.id("story_read"));
    public static final StreamCodec<ByteBuf, StoryReadPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, StoryReadPayload::id, StoryReadPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(StoryReadPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Stories.read(player, payload.id());
        }
    }
}
