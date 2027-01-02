package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.story.StoryEnd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: a chapter of the story adventure is over, and what one may do now. */
public record StoryEndPayload(StoryEnd end) implements CustomPacketPayload {
    public static final Type<StoryEndPayload> TYPE = new Type<>(BleachMod.id("story_end"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryEndPayload> STREAM_CODEC = StoryEnd.STREAM_CODEC.map(StoryEndPayload::new, StoryEndPayload::end);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(StoryEndPayload payload, IPayloadContext context) {
        ClientPayloads.storyEnd(payload);
    }
}
