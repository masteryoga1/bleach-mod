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

/** Server to client: the Friends page as it stands for this player, and whether it leads its team. */
public record FriendsPagePayload(List<FriendsPage.Row> rows, boolean leads) implements CustomPacketPayload {
    public static final Type<FriendsPagePayload> TYPE = new Type<>(BleachMod.id("friends_page"));
    public static final StreamCodec<ByteBuf, FriendsPagePayload> STREAM_CODEC = StreamCodec.composite(
            FriendsPage.Row.STREAM_CODEC.apply(ByteBufCodecs.list(FriendsPage.MAX_ROWS)), FriendsPagePayload::rows,
            ByteBufCodecs.BOOL, FriendsPagePayload::leads, FriendsPagePayload::new);

    public FriendsPagePayload {
        rows = List.copyOf(rows);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FriendsPagePayload payload, IPayloadContext context) {
        ClientPayloads.friends(payload);
    }
}
