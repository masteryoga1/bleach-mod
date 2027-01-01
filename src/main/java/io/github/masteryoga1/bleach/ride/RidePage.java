package io.github.masteryoga1.bleach.ride;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The page of the animals to ride as the server knows it: how a player's beasts are ({@link Rides}), and what may be pressed there. */
public final class RidePage {
    /** What is asked for on the page: how things stand, to have one come or go home, or to give it a name. */
    public enum Act {
        LOOK, CALL, HOME, RENAME;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One's name, bond and cloth, and none of its times, which mean nothing to a client. */
    private static final StreamCodec<ByteBuf, Ride> SEEN = StreamCodec.composite(ByteBufCodecs.stringUtf8(Ride.NAME_LENGTH), Ride::name, ByteBufCodecs.VAR_INT, Ride::bond,
            ByteBufCodecs.INT, Ride::cloth, (name, bond, cloth) -> new Ride(name, bond, 0L, 0L, cloth));

    /**
     * One kind.
     *
     * @param ride  the player's own of the kind, if it has one
     * @param rests for how many seconds yet it rests at home
     */
    public record Card(RideKind kind, Optional<Ride> ride, int rests) {
        public static final StreamCodec<ByteBuf, Card> STREAM_CODEC = StreamCodec.composite(RideKind.STREAM_CODEC, Card::kind, ByteBufCodecs.optional(SEEN), Card::ride,
                ByteBufCodecs.VAR_INT, Card::rests, Card::new);
    }

    /**
     * All of it.
     *
     * @param out  which is out in the world, if any
     * @param said why what was asked for last could not be done, if so
     */
    public record Board(List<Card> cards, Optional<RideKind> out, Optional<Component> said) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Card.STREAM_CODEC.apply(ByteBufCodecs.list(RideKind.values().length)), Board::cards,
                ByteBufCodecs.optional(RideKind.STREAM_CODEC), Board::out, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::said, Board::new);

        public Board {
            cards = List.copyOf(cards);
        }
    }

    private RidePage() {
    }

    /** This player's beasts as they are now. */
    public static Board of(ServerPlayer player, Optional<Component> said) {
        RideRecord record = Rides.record(player);
        return new Board(Arrays.stream(RideKind.values()).map(kind -> new Card(kind, Optional.ofNullable(record.ride(kind)), record.has(kind) ? Rides.restsFor(player, record.ride(kind)) : 0)).toList(),
                Optional.ofNullable(record.company()), said);
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act, RideKind kind, String name) {
        Component not = switch (act) {
            case LOOK -> null;
            case CALL -> Rides.call(player, kind);
            case HOME -> Rides.sendHome(player);
            case RENAME -> Rides.rename(player, kind, name);
        };
        BleachNetwork.sendRides(player, of(player, Optional.ofNullable(not)), false);
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        BleachNetwork.sendRides(player, of(player, Optional.empty()), true);
    }
}
