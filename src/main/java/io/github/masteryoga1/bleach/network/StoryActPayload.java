package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.StoryPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client to server: a press on the page of the story adventure, with the chapter or the friend it is about, or a mere look at it; {@link StoryPagePayload} answers. */
public record StoryActPayload(StoryPage.Act act, int chapter, UUID friend) implements CustomPacketPayload {
    public static final Type<StoryActPayload> TYPE = new Type<>(BleachMod.id("story_act"));
    public static final StreamCodec<ByteBuf, StoryActPayload> STREAM_CODEC = StreamCodec.composite(StoryPage.Act.STREAM_CODEC, StoryActPayload::act, ByteBufCodecs.VAR_INT, StoryActPayload::chapter,
            UUIDUtil.STREAM_CODEC, StoryActPayload::friend, StoryActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(StoryActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            StoryPage.act(player, payload.act(), payload.chapter(), payload.friend());
        }
    }
}
