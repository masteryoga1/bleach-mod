package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.Badges;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: where the player wants to wear its squad's badges, as the bits of {@link Badges}. */
public record SquadWearPayload(int where) implements CustomPacketPayload {
    public static final Type<SquadWearPayload> TYPE = new Type<>(BleachMod.id("squad_wear"));
    public static final StreamCodec<ByteBuf, SquadWearPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SquadWearPayload::where, SquadWearPayload::new);

    @Override
    public Type<SquadWearPayload> type() {
        return TYPE;
    }

    static void handle(SquadWearPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Badges.wear(player, payload.where());
        }
    }
}
