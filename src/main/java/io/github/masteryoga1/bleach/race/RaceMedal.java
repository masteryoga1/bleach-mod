package io.github.masteryoga1.bleach.race;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;
import javax.annotation.Nullable;

/** What a fast race on a track is worth, the slowest first ({@link RaceTrack#limit}). Each is won once on each track. */
public enum RaceMedal {
    BRONZE(0xD98F4E), SILVER(0xD3DAE6), GOLD(0xFFD23C);

    private final int colour;

    RaceMedal(int colour) {
        this.colour = colour;
    }

    /** The best one that such a time is good for, or null; no time is none. */
    @Nullable
    public static RaceMedal of(RaceTrack track, int time) {
        RaceMedal best = null;
        for (RaceMedal each : values()) {
            best = time > 0 && time <= track.limit(each) ? each : best;
        }
        return best;
    }

    /** The one to try for next with such a best time, or null for one who has them all. */
    @Nullable
    public static RaceMedal after(RaceTrack track, int time) {
        RaceMedal has = of(track, time);
        return has == GOLD ? null : values()[has == null ? 0 : has.ordinal() + 1];
    }

    /** What it is worth, from 1. */
    public int worth() {
        return ordinal() + 1;
    }

    public int colour() {
        return colour;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("race_medal.bleach." + key()).withColor(colour);
    }
}
