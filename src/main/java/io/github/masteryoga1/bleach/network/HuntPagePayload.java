package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.hunt.HuntPage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Server to client: the page of the treasure hunts as it stands, whether to open it, and why what was last asked for was not done. */
public record HuntPagePayload(HuntPage.Board board, boolean open, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<HuntPagePayload> TYPE = new Type<>(BleachMod.id("hunt_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HuntPagePayload> STREAM_CODEC = StreamCodec.composite(HuntPage.Board.STREAM_CODEC, HuntPagePayload::board,
            ByteBufCodecs.BOOL, HuntPagePayload::open, ComponentSerialization.OPTIONAL_STREAM_CODEC, HuntPagePayload::answer, HuntPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(HuntPagePayload payload, IPayloadContext context) {
        ClientPayloads.huntPage(payload);
    }
}
