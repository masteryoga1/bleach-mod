package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.story.StoryPage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: the page of the story adventure as it stands, and why what was last asked for was not done. */
public record StoryPagePayload(StoryPage.Board board, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<StoryPagePayload> TYPE = new Type<>(BleachMod.id("story_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryPagePayload> STREAM_CODEC = StreamCodec.composite(StoryPage.Board.STREAM_CODEC, StoryPagePayload::board,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, StoryPagePayload::answer, StoryPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(StoryPagePayload payload, IPayloadContext context) {
        ClientPayloads.storyPage(payload);
    }
}
