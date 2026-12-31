package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** How a player's practice duels have gone ({@link Duel}), and the day it last learnt something from one, or -1. */
public record DuelRecord(int won, int lost, int drawn, long day) {
    public static final DuelRecord NONE = new DuelRecord(0, 0, 0, -1L);
    public static final Codec<DuelRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("won", 0).forGetter(DuelRecord::won),
            Codec.INT.optionalFieldOf("lost", 0).forGetter(DuelRecord::lost),
            Codec.INT.optionalFieldOf("drawn", 0).forGetter(DuelRecord::drawn),
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(DuelRecord::day)).apply(instance, DuelRecord::new));

    public int fought() {
        return won + lost + drawn;
    }

    DuelRecord withWon() {
        return new DuelRecord(won + 1, lost, drawn, day);
    }

    DuelRecord withLost() {
        return new DuelRecord(won, lost + 1, drawn, day);
    }

    DuelRecord withDrawn() {
        return new DuelRecord(won, lost, drawn + 1, day);
    }

    DuelRecord learnt(long today) {
        return new DuelRecord(won, lost, drawn, today);
    }
}
