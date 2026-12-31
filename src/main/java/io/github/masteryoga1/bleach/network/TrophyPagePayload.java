package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.TrophyPage;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: how each trophy stands for this player, in the order of {@link Trophy}, and what came of its last press. */
public record TrophyPagePayload(List<TrophyPage.Stand> stands, TrophyPage.Answer answer) implements CustomPacketPayload {
    public static final Type<TrophyPagePayload> TYPE = new Type<>(BleachMod.id("trophy_page"));
    public static final StreamCodec<ByteBuf, TrophyPagePayload> STREAM_CODEC = StreamCodec.composite(
            TrophyPage.Stand.STREAM_CODEC.apply(ByteBufCodecs.list(Trophy.values().length)), TrophyPagePayload::stands,
            TrophyPage.Answer.STREAM_CODEC, TrophyPagePayload::answer, TrophyPagePayload::new);

    public TrophyPagePayload {
        stands = List.copyOf(stands);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(TrophyPagePayload payload, IPayloadContext context) {
        ClientPayloads.trophies(payload);
    }
}
