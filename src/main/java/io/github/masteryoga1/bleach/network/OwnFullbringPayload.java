package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: what this player made its Fullbring up as, or none, to have the one it had at first; {@link OwnDesignAnswerPayload} answers. */
public record OwnFullbringPayload(Optional<FullbringDesign> design) implements CustomPacketPayload {
    public static final Type<OwnFullbringPayload> TYPE = new Type<>(BleachMod.id("own_fullbring"));
    public static final StreamCodec<ByteBuf, OwnFullbringPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(FullbringDesign.STREAM_CODEC),
            OwnFullbringPayload::design, OwnFullbringPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OwnFullbringPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            SoulData data = player.getData(SoulAttachments.SOUL);
            String no = OwnFullbrings.make(player, data, payload.design);
            if (no == null && payload.design.isPresent()) {
                Milestones.grant(player, Milestones.OWN_FULLBRING);
            }
            BleachNetwork.answerOwnDesign(player, OwnDesignAnswerPayload.FULLBRING, Optional.ofNullable(no).map(why -> OwnFullbrings.told(why, data, player.level().getGameTime())), payload.design.isPresent());
        }
    }
}
