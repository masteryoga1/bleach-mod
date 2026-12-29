package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What the Royal Guard have given this soul: the day ({@link KidoLogic#lessonDay}) it last ate at Kirio Hikifune's table, how
 * many of its meals there have made it grow, and whether Ōetsu Nimaiya has reforged its blade. Saved and kept through death
 * but never sent, every field lenient, so a save from before reads as {@link #NONE}.
 */
public record RoyalRecord(long mealDay, int meals, boolean reforged) {
    public static final RoyalRecord NONE = new RoyalRecord(-1L, 0, false);
    public static final Codec<RoyalRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.lenientOptionalFieldOf("meal_day", -1L).forGetter(RoyalRecord::mealDay),
            Codec.INT.lenientOptionalFieldOf("meals", 0).forGetter(RoyalRecord::meals),
            Codec.BOOL.lenientOptionalFieldOf("reforged", false).forGetter(RoyalRecord::reforged))
            .apply(instance, RoyalRecord::new));

    public RoyalRecord {
        meals = Math.max(0, meals);
    }

    /** After a meal on this day, which made the soul grow or not. */
    public RoyalRecord withMeal(long day, boolean grew) {
        return new RoyalRecord(day, meals + (grew ? 1 : 0), reforged);
    }

    public RoyalRecord withReforged(boolean now) {
        return new RoyalRecord(mealDay, meals, now);
    }
}
