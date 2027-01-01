package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordOffer;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: what the soul that sits asks for about a sword of its own making. The server judges it, and answers
 * with the next page of the sitting, or with why not.
 *
 * @param design what it has drawn, which only {@link SwordOffer.Act#MAKE} looks at
 */
public record SwordActPayload(int session, SwordOffer.Act act, SwordDesign design) implements CustomPacketPayload {
    public static final Type<SwordActPayload> TYPE = new Type<>(BleachMod.id("sword_act"));
    public static final StreamCodec<ByteBuf, SwordActPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SwordActPayload::session,
            SwordOffer.Act.STREAM_CODEC, SwordActPayload::act,
            SwordDesign.STREAM_CODEC, SwordActPayload::design,
            SwordActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SwordActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            JinzenLogic.sword(player, SoulLogic.get(player), payload.session(), payload.act(), payload.design(),
                    player.level().getGameTime());
        }
    }
}
