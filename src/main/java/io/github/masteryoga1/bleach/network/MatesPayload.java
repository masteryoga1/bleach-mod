package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: how this player's friends in the game are now, twice a second; none once the last has gone. */
public record MatesPayload(List<FriendsPage.Mate> mates) implements CustomPacketPayload {
    public static final Type<MatesPayload> TYPE = new Type<>(BleachMod.id("mates"));
    public static final StreamCodec<ByteBuf, MatesPayload> STREAM_CODEC = StreamCodec.composite(
            FriendsPage.Mate.STREAM_CODEC.apply(ByteBufCodecs.list(FriendsPage.MAX_ROWS)), MatesPayload::mates, MatesPayload::new);

    public MatesPayload {
        mates = List.copyOf(mates);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(MatesPayload payload, IPayloadContext context) {
        ClientPayloads.mates(payload);
    }
}
