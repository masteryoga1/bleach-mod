package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.guide.GuideBook;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The Missions page as the server knows it: today's board of a soul ({@link Missions}), and what may be pressed there. */
public final class MissionPage {
    /** What is asked for on the page: how things stand, to start one, or to let the one under way rest. */
    public enum Act {
        LOOK, START, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** How one on the board stands. */
    public enum Stand {
        OPEN, RUNNING, FINISHED;

        public static final StreamCodec<ByteBuf, Stand> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Stand::ordinal);
    }

    /**
     * One on the board.
     *
     * @param done how many of its deeds are done
     * @param pays what it gives this soul, in words
     * @param way  the way to where it is done, where that is one place and this soul is not there ({@link GuideBook#wayTo})
     */
    public record Card(Mission mission, Stand stand, int done, List<Component> pays, Optional<Component> way) {
        /** More kinds of pay than any mission has. */
        private static final int MOST = 8;
        public static final StreamCodec<RegistryFriendlyByteBuf, Card> STREAM_CODEC = StreamCodec.composite(Mission.STREAM_CODEC, Card::mission,
                Stand.STREAM_CODEC, Card::stand, ByteBufCodecs.VAR_INT, Card::done,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)), Card::pays,
                ComponentSerialization.OPTIONAL_STREAM_CODEC, Card::way, Card::new);

        public Card {
            pays = List.copyOf(pays);
        }
    }

    /**
     * All of it.
     *
     * @param none  the last part of the words for why there is nothing on it, or empty
     * @param total how many this soul has ever done
     */
    public record Board(List<Card> cards, String none, int total) {
        public static final Board EMPTY = new Board(List.of(), "", 0);
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(
                Card.STREAM_CODEC.apply(ByteBufCodecs.list(Mission.values().length)), Board::cards, ByteBufCodecs.stringUtf8(32), Board::none,
                ByteBufCodecs.VAR_INT, Board::total, Board::new);

        public Board {
            cards = List.copyOf(cards);
        }
    }

    private MissionPage() {
    }

    /** This soul's board as it stands now. */
    public static Board of(ServerPlayer player) {
        SoulData data = SoulLogic.get(player);
        String refusal = SoulLogic.hasSoul(player) ? Missions.refusal(player, data) : "no_power";
        if (refusal != null) {
            return new Board(List.of(), refusal, Missions.record(player).total());
        }
        MissionRecord record = Missions.board(player, data);
        Mission running = record.onIt();
        return new Board(record.offers().stream().map(offer -> new Card(offer.what(), offer.finished() ? Stand.FINISHED : offer.what() == running ? Stand.RUNNING : Stand.OPEN,
                offer.done(), Missions.pays(player, data, offer.what()), offer.finished() ? Optional.empty() : Optional.ofNullable(GuideBook.wayTo(player, offer.what())))).toList(), record.offers().isEmpty() ? "nothing" : "", record.total());
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act, Mission mission) {
        SoulData data = SoulLogic.get(player);
        switch (act) {
            case LOOK -> {
            }
            case START -> Missions.start(player, data, mission);
            case STOP -> Missions.stop(player);
        }
        BleachNetwork.sendMissions(player, of(player));
    }
}
