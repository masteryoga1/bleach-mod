package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.HidePage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: the page of hide-and-seek as it stands, whether to open it, and why what was last asked for was not done. */
public record HidePagePayload(HidePage.Board board, boolean open, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<HidePagePayload> TYPE = new Type<>(BleachMod.id("hide_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HidePagePayload> STREAM_CODEC = StreamCodec.composite(HidePage.Board.STREAM_CODEC, HidePagePayload::board,
            ByteBufCodecs.BOOL, HidePagePayload::open, ComponentSerialization.OPTIONAL_STREAM_CODEC, HidePagePayload::answer, HidePagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(HidePagePayload payload, IPayloadContext context) {
        ClientPayloads.hidePage(payload);
    }
}
