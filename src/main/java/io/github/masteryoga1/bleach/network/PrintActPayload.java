package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.camera.Prints;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the page of a printed picture, held or on a wall ({@link PrintPage.Board#where}); {@link PrintPagePayload} answers. */
public record PrintActPayload(int where, PrintPage.Act act) implements CustomPacketPayload {
    public static final Type<PrintActPayload> TYPE = new Type<>(BleachMod.id("print_act"));
    public static final StreamCodec<ByteBuf, PrintActPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PrintActPayload::where,
            PrintPage.Act.STREAM_CODEC, PrintActPayload::act, PrintActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PrintActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Prints.act(player, payload.where(), payload.act());
        }
    }
}
