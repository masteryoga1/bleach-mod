package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the Friends page about somebody, or a mere look at it; {@link FriendsPagePayload} answers. */
public record FriendsActPayload(FriendsPage.Act act, UUID about) implements CustomPacketPayload {
    public static final Type<FriendsActPayload> TYPE = new Type<>(BleachMod.id("friends_act"));
    public static final StreamCodec<ByteBuf, FriendsActPayload> STREAM_CODEC = StreamCodec.composite(
            FriendsPage.Act.STREAM_CODEC, FriendsActPayload::act, UUIDUtil.STREAM_CODEC, FriendsActPayload::about, FriendsActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FriendsActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            FriendsPage.act(player, payload.act(), payload.about());
        }
    }
}
