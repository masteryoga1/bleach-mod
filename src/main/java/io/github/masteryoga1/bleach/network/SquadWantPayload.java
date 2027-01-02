package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.SquadFlags;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A client sees flags of these players' squads, and wants to know how they look. */
public record SquadWantPayload(List<UUID> owners) implements CustomPacketPayload {
    public static final int MOST = 16;
    public static final Type<SquadWantPayload> TYPE = new Type<>(BleachMod.id("squad_want"));
    public static final StreamCodec<ByteBuf, SquadWantPayload> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)), SquadWantPayload::owners, SquadWantPayload::new);

    @Override
    public Type<SquadWantPayload> type() {
        return TYPE;
    }

    static void handle(SquadWantPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SquadFlags.tell(player, payload.owners());
        }
    }
}
