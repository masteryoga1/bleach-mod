package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the Hollow arena's page as it stands, whether to open it, and why what was last asked for was not done. */
public record ArenaPagePayload(ArenaPage.Board board, boolean open, Optional<Component> answer) implements CustomPacketPayload {
    public static final Type<ArenaPagePayload> TYPE = new Type<>(BleachMod.id("arena_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArenaPagePayload> STREAM_CODEC = StreamCodec.composite(ArenaPage.Board.STREAM_CODEC, ArenaPagePayload::board,
            ByteBufCodecs.BOOL, ArenaPagePayload::open, ComponentSerialization.OPTIONAL_STREAM_CODEC, ArenaPagePayload::answer, ArenaPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(ArenaPagePayload payload, IPayloadContext context) {
        ClientPayloads.arena(payload);
    }
}
