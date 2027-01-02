package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: what this player made its Hollow up as, or none, to look as it did at first; {@link OwnDesignAnswerPayload} answers. */
public record OwnHollowPayload(Optional<HollowDesign> design) implements CustomPacketPayload {
    public static final Type<OwnHollowPayload> TYPE = new Type<>(BleachMod.id("own_hollow"));
    public static final StreamCodec<ByteBuf, OwnHollowPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(HollowDesign.STREAM_CODEC),
            OwnHollowPayload::design, OwnHollowPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OwnHollowPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            SoulData data = player.getData(SoulAttachments.SOUL);
            String no = OwnHollows.make(player, data, payload.design);
            if (no == null && payload.design.isPresent()) {
                Milestones.grant(player, Milestones.OWN_HOLLOW);
            }
            BleachNetwork.answerOwnDesign(player, OwnDesignAnswerPayload.HOLLOW, Optional.ofNullable(no).map(why -> OwnHollows.told(why, data, player.level().getGameTime())), payload.design.isPresent());
        }
    }
}
