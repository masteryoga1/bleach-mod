package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import java.util.Arrays;

/**
 * What the Royal Guard have given this soul: the day ({@link KidoLogic#lessonDay}) it last ate at Kirio Hikifune's table, how
 * many of its meals there have made it grow, whether Ōetsu Nimaiya has reforged its blade, and whom of the five it has beaten in
 * a bout, a bit for each by its place, and whether the Soul King has regarded it. Saved and kept through death
 * but never sent, every field lenient, so a save from before reads as {@link #NONE}.
 */
public record RoyalRecord(long mealDay, int meals, boolean reforged, int beaten, boolean regarded) {
    public static final RoyalRecord NONE = new RoyalRecord(-1L, 0, false, 0, false);
    public static final Codec<RoyalRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.lenientOptionalFieldOf("meal_day", -1L).forGetter(RoyalRecord::mealDay),
            Codec.INT.lenientOptionalFieldOf("meals", 0).forGetter(RoyalRecord::meals),
            Codec.BOOL.lenientOptionalFieldOf("reforged", false).forGetter(RoyalRecord::reforged),
            Codec.INT.lenientOptionalFieldOf("beaten", 0).forGetter(RoyalRecord::beaten),
            Codec.BOOL.lenientOptionalFieldOf("regarded", false).forGetter(RoyalRecord::regarded))
            .apply(instance, RoyalRecord::new));

    public RoyalRecord {
        meals = Math.max(0, meals);
    }

    /** After a meal on this day, which made the soul grow or not. */
    public RoyalRecord withMeal(long day, boolean grew) {
        return new RoyalRecord(day, meals + (grew ? 1 : 0), reforged, beaten, regarded);
    }

    public RoyalRecord withReforged(boolean now) {
        return new RoyalRecord(mealDay, meals, now, beaten, regarded);
    }

    public boolean hasBeaten(RoyalGuard.Person person) {
        return (beaten & 1 << person.ordinal()) != 0;
    }

    public RoyalRecord withBeaten(RoyalGuard.Person person) {
        return new RoyalRecord(mealDay, meals, reforged, beaten | 1 << person.ordinal(), regarded);
    }

    public RoyalRecord withRegard() {
        return new RoyalRecord(mealDay, meals, reforged, beaten, true);
    }

    /** How many of the five it has beaten. */
    public int victories() {
        return (int) Arrays.stream(RoyalGuard.Person.values()).filter(this::hasBeaten).count();
    }
}
