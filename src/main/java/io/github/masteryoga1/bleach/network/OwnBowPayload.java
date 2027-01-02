package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: what this player made its spirit bow up as, or none, to draw the one it had at first; {@link OwnDesignAnswerPayload} answers. */
public record OwnBowPayload(Optional<BowDesign> design) implements CustomPacketPayload {
    public static final Type<OwnBowPayload> TYPE = new Type<>(BleachMod.id("own_bow"));
    public static final StreamCodec<ByteBuf, OwnBowPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(BowDesign.STREAM_CODEC),
            OwnBowPayload::design, OwnBowPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OwnBowPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            SoulData data = player.getData(SoulAttachments.SOUL);
            String no = OwnBows.make(player, data, payload.design);
            if (no == null && payload.design.isPresent()) {
                Milestones.grant(player, Milestones.OWN_BOW);
            }
            BleachNetwork.answerOwnDesign(player, OwnDesignAnswerPayload.BOW, Optional.ofNullable(no).map(why -> OwnBows.told(why, data, player.level().getGameTime())), payload.design.isPresent());
        }
    }
}
