package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.RacePage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: the races' page as it stands, whether to open it, and why what was last asked for was not done. */
public record RacePagePayload(RacePage.Board board, boolean open, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<RacePagePayload> TYPE = new Type<>(BleachMod.id("race_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RacePagePayload> STREAM_CODEC = StreamCodec.composite(RacePage.Board.STREAM_CODEC, RacePagePayload::board,
            ByteBufCodecs.BOOL, RacePagePayload::open, ComponentSerialization.OPTIONAL_STREAM_CODEC, RacePagePayload::answer, RacePagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(RacePagePayload payload, IPayloadContext context) {
        ClientPayloads.racePage(payload);
    }
}
