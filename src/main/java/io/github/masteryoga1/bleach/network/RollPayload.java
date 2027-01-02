package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Snowman;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the player has rolled this big ball of snow to here ({@link Snowman#rolledBy}).
 *
 * @param ball the ball's id
 */
public record RollPayload(int ball, double x, double z) implements CustomPacketPayload {
    public static final Type<RollPayload> TYPE = new Type<>(BleachMod.id("roll"));
    public static final StreamCodec<ByteBuf, RollPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, RollPayload::ball, ByteBufCodecs.DOUBLE, RollPayload::x, ByteBufCodecs.DOUBLE, RollPayload::z,
            RollPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RollPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.level().getEntity(payload.ball) instanceof Snowman ball) {
            ball.rolledBy(player, payload.x, payload.z);
        }
    }
}
