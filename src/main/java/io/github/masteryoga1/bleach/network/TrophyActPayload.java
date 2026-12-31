package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.TrophyPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the Trophies page about one of them, or a mere look at it; {@link TrophyPagePayload} answers. */
public record TrophyActPayload(TrophyPage.Act act, Trophy trophy) implements CustomPacketPayload {
    public static final Type<TrophyActPayload> TYPE = new Type<>(BleachMod.id("trophy_act"));
    public static final StreamCodec<ByteBuf, TrophyActPayload> STREAM_CODEC = StreamCodec.composite(
            TrophyPage.Act.STREAM_CODEC, TrophyActPayload::act, Trophy.STREAM_CODEC, TrophyActPayload::trophy, TrophyActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(TrophyActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            TrophyPage.act(player, payload.act(), payload.trophy());
        }
    }
}
