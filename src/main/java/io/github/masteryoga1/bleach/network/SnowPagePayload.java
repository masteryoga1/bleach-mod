package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.snow.SnowPage;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the page of snow days as it stands, whether to open it, and why what was last asked for was not done. */
public record SnowPagePayload(SnowPage.Board board, boolean open, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<SnowPagePayload> TYPE = new Type<>(BleachMod.id("snow_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SnowPagePayload> STREAM_CODEC = StreamCodec.composite(SnowPage.Board.STREAM_CODEC, SnowPagePayload::board,
            ByteBufCodecs.BOOL, SnowPagePayload::open, ComponentSerialization.OPTIONAL_STREAM_CODEC, SnowPagePayload::answer, SnowPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SnowPagePayload payload, IPayloadContext context) {
        ClientPayloads.snowPage(payload);
    }
}
