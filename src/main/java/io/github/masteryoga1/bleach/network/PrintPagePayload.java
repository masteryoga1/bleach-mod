package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the page of one printed picture, to open it, or only how it stands for the one that is open. */
public record PrintPagePayload(PrintPage.Board board, boolean opens) implements CustomPacketPayload {
    public static final Type<PrintPagePayload> TYPE = new Type<>(BleachMod.id("print_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrintPagePayload> STREAM_CODEC = StreamCodec.composite(PrintPage.Board.STREAM_CODEC, PrintPagePayload::board,
            ByteBufCodecs.BOOL, PrintPagePayload::opens, PrintPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PrintPagePayload payload, IPayloadContext context) {
        ClientPayloads.print(payload.board(), payload.opens());
    }
}
