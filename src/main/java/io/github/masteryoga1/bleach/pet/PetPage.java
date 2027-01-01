package io.github.masteryoga1.bleach.pet;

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

/** The Little Friends page as the server knows it: how a player's little spirits are ({@link Pets}), and what may be pressed there. */
public final class PetPage {
    /** What is asked for on the page: how things stand, to have one come along or go home, or to give it a name. */
    public enum Act {
        LOOK, CALL, HOME, RENAME;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One's name, bond and ribbon, and none of its times, which mean nothing to a client. */
    private static final StreamCodec<ByteBuf, Pet> SEEN = StreamCodec.composite(ByteBufCodecs.stringUtf8(Pet.NAME_LENGTH), Pet::name, ByteBufCodecs.VAR_INT, Pet::bond,
            ByteBufCodecs.INT, Pet::ribbon, (name, bond, ribbon) -> new Pet(name, bond, 0L, 0L, 0L, ribbon, 0L));

    /**
     * One kind.
     *
     * @param pet      the player's own of the kind, if it has one
     * @param fullness the share of its last meal that is left
     */
    public record Card(PetKind kind, Optional<Pet> pet, float fullness) {
        public static final StreamCodec<ByteBuf, Card> STREAM_CODEC = StreamCodec.composite(PetKind.STREAM_CODEC, Card::kind, ByteBufCodecs.optional(SEEN), Card::pet,
                ByteBufCodecs.FLOAT, Card::fullness, Card::new);
    }

    /**
     * All of it.
     *
     * @param along which comes along, if any
     * @param said  why what was asked for last could not be done, if so
     */
    public record Board(List<Card> cards, Optional<PetKind> along, Optional<Component> said) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Card.STREAM_CODEC.apply(ByteBufCodecs.list(PetKind.values().length)), Board::cards,
                ByteBufCodecs.optional(PetKind.STREAM_CODEC), Board::along, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::said, Board::new);

        public Board {
            cards = List.copyOf(cards);
        }
    }

    private PetPage() {
    }

    /** This player's little spirits as they are now. */
    public static Board of(ServerPlayer player, Optional<Component> said) {
        PetRecord record = Pets.record(player);
        long now = player.level().getGameTime();
        return new Board(Arrays.stream(PetKind.values()).map(kind -> new Card(kind, Optional.ofNullable(record.pet(kind)), record.has(kind) ? record.pet(kind).fullness(now) : 0.0F)).toList(),
                Optional.ofNullable(record.company()), said);
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act, PetKind kind, String name) {
        Component not = switch (act) {
            case LOOK -> null;
            case CALL -> Pets.call(player, kind);
            case HOME -> Pets.sendHome(player);
            case RENAME -> Pets.rename(player, kind, name);
        };
        BleachNetwork.sendPets(player, of(player, Optional.ofNullable(not)), false);
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        BleachNetwork.sendPets(player, of(player, Optional.empty()), true);
    }
}
