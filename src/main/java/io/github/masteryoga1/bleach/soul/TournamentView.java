package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Contender;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How a {@link Tournament} stands, for the screen of one who is in it: who meets whom and who has won so far.
 *
 * @param entries the eight in their places, players by their name alone
 * @param winners the place of who has won each match, or -1
 * @param match   the match that is fought now, or -1
 * @param own     this player's own place, or -1 for one who looks on
 * @param fights  whether it fights just now, and so has no eye for this
 */
public record TournamentView(Cup cup, List<Bracket.Entry> entries, List<Integer> winners, int match, int own, boolean fights) {
    /** No name is longer than a player's. */
    private static final int NAME = 16;
    private static final StreamCodec<RegistryFriendlyByteBuf, Bracket.Entry> ENTRY = StreamCodec.composite(ByteBufCodecs.VAR_INT, entry -> entry.contender() == null ? 0 : entry.contender().ordinal() + 1,
            ByteBufCodecs.stringUtf8(NAME), Bracket.Entry::name, (contender, name) -> new Bracket.Entry(null, contender == 0 ? null : Contender.of(contender - 1), name));
    public static final StreamCodec<RegistryFriendlyByteBuf, TournamentView> STREAM_CODEC = StreamCodec.composite(Cup.STREAM_CODEC, TournamentView::cup,
            ENTRY.apply(ByteBufCodecs.list(Bracket.SIZE)), TournamentView::entries, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(Bracket.MATCHES)), TournamentView::winners,
            ByteBufCodecs.VAR_INT, TournamentView::match, ByteBufCodecs.VAR_INT, TournamentView::own, ByteBufCodecs.BOOL, TournamentView::fights, TournamentView::new);

    public TournamentView {
        entries = List.copyOf(entries);
        winners = List.copyOf(winners);
    }

    /** The bracket it shows. */
    public Bracket bracket() {
        return new Bracket(entries, winners);
    }
}
