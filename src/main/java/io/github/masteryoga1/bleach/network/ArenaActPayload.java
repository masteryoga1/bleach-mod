package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the Hollow arena's page, with the wave to begin with or the friend to join, or a mere look at it; {@link ArenaPagePayload} answers. */
public record ArenaActPayload(ArenaPage.Act act, int wave, UUID friend) implements CustomPacketPayload {
    public static final Type<ArenaActPayload> TYPE = new Type<>(BleachMod.id("arena_act"));
    public static final StreamCodec<ByteBuf, ArenaActPayload> STREAM_CODEC = StreamCodec.composite(ArenaPage.Act.STREAM_CODEC, ArenaActPayload::act,
            ByteBufCodecs.VAR_INT, ArenaActPayload::wave, UUIDUtil.STREAM_CODEC, ArenaActPayload::friend, ArenaActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(ArenaActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ArenaPage.act(player, payload.act(), payload.wave(), payload.friend());
        }
    }
}
