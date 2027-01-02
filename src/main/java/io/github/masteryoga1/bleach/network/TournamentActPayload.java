package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the tournaments' page, with the cup to play for or the friend to join, or a mere look at it; {@link TournamentPagePayload} answers. */
public record TournamentActPayload(TournamentPage.Act act, Cup cup, UUID friend) implements CustomPacketPayload {
    public static final Type<TournamentActPayload> TYPE = new Type<>(BleachMod.id("tournament_act"));
    public static final StreamCodec<ByteBuf, TournamentActPayload> STREAM_CODEC = StreamCodec.composite(TournamentPage.Act.STREAM_CODEC, TournamentActPayload::act,
            Cup.STREAM_CODEC, TournamentActPayload::cup, UUIDUtil.STREAM_CODEC, TournamentActPayload::friend, TournamentActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(TournamentActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            TournamentPage.act(player, payload.act(), payload.cup(), payload.friend());
        }
    }
}
