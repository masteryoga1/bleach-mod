package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: what of the things its squad has won the player wants on its flag. */
public record SquadStylePayload(FlagStyle style) implements CustomPacketPayload {
    public static final Type<SquadStylePayload> TYPE = new Type<>(BleachMod.id("squad_style"));
    public static final StreamCodec<ByteBuf, SquadStylePayload> STREAM_CODEC = StreamCodec.composite(FlagStyle.STREAM_CODEC, SquadStylePayload::style, SquadStylePayload::new);

    @Override
    public Type<SquadStylePayload> type() {
        return TYPE;
    }

    static void handle(SquadStylePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SquadPage.style(player, payload.style());
        }
    }
}
