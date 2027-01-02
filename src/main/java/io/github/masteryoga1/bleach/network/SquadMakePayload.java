package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the name and the flag the player gives its own squad; {@link SquadPagePayload} answers. */
public record SquadMakePayload(SquadLook look) implements CustomPacketPayload {
    public static final Type<SquadMakePayload> TYPE = new Type<>(BleachMod.id("squad_make"));
    public static final StreamCodec<ByteBuf, SquadMakePayload> STREAM_CODEC = SquadLook.STREAM_CODEC.map(SquadMakePayload::new, SquadMakePayload::look);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SquadMakePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SquadPage.make(player, payload.look());
        }
    }
}
