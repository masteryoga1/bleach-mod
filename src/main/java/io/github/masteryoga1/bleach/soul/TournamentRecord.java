package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * What a player has done in tournaments ({@link Tournament}).
 *
 * @param entered how many it has been in to its own end
 * @param wins    how many matches it has won
 * @param cups    how often it has won each {@link Cup}, by its place
 * @param day     the day it last had a champion's prize, as {@link KidoLogic#lessonDay} counts them
 */
public record TournamentRecord(int entered, int wins, List<Integer> cups, long day) {
    public static final TournamentRecord NONE = new TournamentRecord(0, 0, List.of(), -1L);
    public static final Codec<TournamentRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("entered", 0).forGetter(TournamentRecord::entered),
            Codec.INT.lenientOptionalFieldOf("wins", 0).forGetter(TournamentRecord::wins),
            Codec.INT.listOf().lenientOptionalFieldOf("cups", List.of()).forGetter(TournamentRecord::cups),
            Codec.LONG.lenientOptionalFieldOf("day", -1L).forGetter(TournamentRecord::day)).apply(instance, TournamentRecord::new));

    public TournamentRecord {
        cups = List.copyOf(cups);
    }

    /** How often it has won this cup. */
    public int won(Cup cup) {
        return cup.ordinal() < cups.size() ? cups.get(cup.ordinal()) : 0;
    }

    /** Whether it may fight for this one. */
    public boolean open(Cup cup) {
        return cup.before() == null || won(cup) > 0 || won(cup.before()) > 0;
    }

    TournamentRecord withEntered() {
        return new TournamentRecord(entered + 1, wins, cups, day);
    }

    TournamentRecord withWin() {
        return new TournamentRecord(entered, wins + 1, cups, day);
    }

    TournamentRecord withCup(Cup cup) {
        List<Integer> more = new ArrayList<>(cups);
        while (more.size() <= cup.ordinal()) {
            more.add(0);
        }
        more.set(cup.ordinal(), more.get(cup.ordinal()) + 1);
        return new TournamentRecord(entered, wins, more, day);
    }

    TournamentRecord prized(long today) {
        return new TournamentRecord(entered, wins, cups, today);
    }
}
