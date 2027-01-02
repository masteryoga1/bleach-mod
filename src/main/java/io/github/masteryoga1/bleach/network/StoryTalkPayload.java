package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.story.StoryLine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Server to client: what somebody of the story adventure says, line after line; {@link StoryReadPayload} tells that it is read. With no lines at all, that one is over. */
public record StoryTalkPayload(int id, List<StoryLine> lines) implements CustomPacketPayload {
    public static final Type<StoryTalkPayload> TYPE = new Type<>(BleachMod.id("story_talk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryTalkPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, StoryTalkPayload::id,
            StoryLine.STREAM_CODEC.apply(ByteBufCodecs.list(32)), StoryTalkPayload::lines, StoryTalkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(StoryTalkPayload payload, IPayloadContext context) {
        ClientPayloads.storyTalk(payload);
    }
}
