package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.story.StoryView;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: what there is to do now in the story adventure this player is in, or that it is in none. */
public record StoryPayload(Optional<StoryView> view) implements CustomPacketPayload {
    public static final Type<StoryPayload> TYPE = new Type<>(BleachMod.id("story"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoryPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(StoryView.STREAM_CODEC), StoryPayload::view, StoryPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(StoryPayload payload, IPayloadContext context) {
        ClientPayloads.story(payload);
    }
}
