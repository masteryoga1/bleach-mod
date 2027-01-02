package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Contender;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Who fights whom in a {@link Tournament}: eight in a row, each of whom meets the one beside it, the winners of two matches each
 * other, and so on until one is left. Matches are numbered in the order they are fought: four, two and one.
 */
public final class Bracket {
    public static final int SIZE = 8, MATCHES = SIZE - 1, ROUNDS = 3;
    /** Where players are put, so that they meet as late as may be. */
    private static final int[] APART = {0, 4, 2, 6, 1, 5, 3, 7};
    private static final int NOBODY = -1;

    /** One who fights: a player, or a contender. */
    public record Entry(@Nullable UUID soul, @Nullable Contender contender, String name) {
        public static Entry of(Contender contender) {
            return new Entry(null, contender, "");
        }

        /** What it is called on a bracket. */
        public Component called() {
            return contender == null ? Component.literal(name) : contender.called();
        }

        /** All of its name. */
        public Component title() {
            return contender == null ? Component.literal(name) : contender.title();
        }
    }

    private final List<Entry> entries;
    /** Who has won each match, by its place in the row, or nobody yet. */
    private final int[] winners = new int[MATCHES];

    Bracket(List<Entry> entries) {
        this.entries = List.copyOf(entries);
        Arrays.fill(winners, NOBODY);
    }

    /** As it stands with these winners, by the numbers of the matches. */
    Bracket(List<Entry> entries, List<Integer> winners) {
        this(entries);
        for (int match = 0; match < Math.min(MATCHES, winners.size()); match++) {
            this.winners[match] = Mth.clamp(winners.get(match), NOBODY, SIZE - 1);
        }
    }

    /** These players, no more than there is room for, drawn into places far from each other, and contenders out of these in all others. */
    public static Bracket draw(List<Entry> souls, List<Contender> from, RandomSource random) {
        List<Entry> players = shuffled(souls, random), row = new ArrayList<>(Collections.nCopies(SIZE, (Entry) null));
        for (int i = 0; i < players.size(); i++) {
            row.set(APART[i], players.get(i));
        }
        List<Contender> others = shuffled(from, random);
        int next = 0;
        for (int place = 0; place < SIZE; place++) {
            if (row.get(place) == null) {
                row.set(place, Entry.of(others.get(next++ % others.size())));
            }
        }
        return new Bracket(row);
    }

    private static <T> List<T> shuffled(List<T> all, RandomSource random) {
        List<T> shuffled = new ArrayList<>(all);
        for (int i = shuffled.size() - 1; i > 0; i--) {
            Collections.swap(shuffled, i, random.nextInt(i + 1));
        }
        return shuffled;
    }

    /** All eight, in their places. */
    public List<Entry> entries() {
        return entries;
    }

    public Entry entry(int place) {
        return entries.get(place);
    }

    /** The place of this player, or -1. */
    public int place(UUID soul) {
        for (int place = 0; place < SIZE; place++) {
            if (soul.equals(entries.get(place).soul())) {
                return place;
            }
        }
        return NOBODY;
    }

    /** The place of one of the two of this match, or -1 if that is not known yet. */
    public int side(int match, boolean first) {
        int from = 2 * match + (first ? 0 : 1);
        return from < SIZE ? from : winners[from - SIZE];
    }

    /** Which round this match is of, from 0. */
    public static int round(int match) {
        return match < SIZE / 2 ? 0 : match < SIZE / 2 + SIZE / 4 ? 1 : 2;
    }

    /** The place of who has won this match, or -1. */
    public int winner(int match) {
        return winners[match];
    }

    /** The same of every match. */
    public List<Integer> winners() {
        return Arrays.stream(winners).boxed().toList();
    }

    /** Whether the one of this place has lost a match. */
    public boolean out(int place) {
        for (int match = 0; match < MATCHES; match++) {
            if (winners[match] != NOBODY && winners[match] != place && (side(match, true) == place || side(match, false) == place)) {
                return true;
            }
        }
        return false;
    }

    /** The first match that nobody has won yet, or -1 if the last is over. */
    public int next() {
        for (int match = 0; match < MATCHES; match++) {
            if (winners[match] == NOBODY) {
                return match;
            }
        }
        return NOBODY;
    }

    /** The one of this place has won this match. */
    public void won(int match, int place) {
        if (place == NOBODY || place != side(match, true) && place != side(match, false)) {
            throw new IllegalArgumentException(place + " does not fight match " + match);
        }
        winners[match] = place;
    }

    /** The one of this place has lost this match. */
    public void lost(int match, int place) {
        won(match, side(match, side(match, true) != place));
    }

    /** Settles this match between two whom nobody sees fight: the better of them wins it oftener. */
    public void settle(int match, RandomSource random) {
        int one = side(match, true), two = side(match, false);
        float chance = Mth.clamp(0.5F + 0.12F * (rank(one) - rank(two)), 0.1F, 0.9F);
        won(match, random.nextFloat() < chance ? one : two);
    }

    private int rank(int place) {
        Contender contender = entries.get(place).contender();
        return contender == null ? 0 : contender.rank();
    }

    /** Who has won the last match, or null. */
    @Nullable
    public Entry champion() {
        int place = winners[MATCHES - 1];
        return place == NOBODY ? null : entries.get(place);
    }
}
