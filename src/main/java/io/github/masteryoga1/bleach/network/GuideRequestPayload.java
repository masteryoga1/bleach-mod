package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.guide.GuideBook;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player looks at the guide's page and asks what it says now. */
public record GuideRequestPayload() implements CustomPacketPayload {
    public static final GuideRequestPayload INSTANCE = new GuideRequestPayload();
    public static final Type<GuideRequestPayload> TYPE = new Type<>(BleachMod.id("guide_request"));
    public static final StreamCodec<ByteBuf, GuideRequestPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(GuideRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && SoulLogic.hasSoul(player)) {
            BleachNetwork.sendGuide(player, GuideBook.page(player));
        }
    }
}
