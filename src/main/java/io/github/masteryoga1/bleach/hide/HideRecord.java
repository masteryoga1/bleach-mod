package io.github.masteryoga1.bleach.hide;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * What a player has done in hide-and-seek: its stars on each playground as one that hides and as one that seeks, and how many games it
 * has played to the end. Each game won gives the next star, and those the computer plays are as good as it takes to earn that.
 *
 * @param stars how many it has, by the playground's key and what it was there
 * @param paid  how many of those it has had the prize for
 */
public record HideRecord(Map<String, Integer> stars, Map<String, Integer> paid, int games) {
    public static final HideRecord NONE = new HideRecord(Map.of(), Map.of(), 0);
    /** So many may be had for one thing on one playground, and in all. */
    public static final int MOST = 3, ALL = MOST * 2 * HidePlace.values().length;
    private static final Codec<Map<String, Integer>> STARS = Codec.unboundedMap(Codec.STRING, Codec.INT);
    public static final Codec<HideRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            STARS.lenientOptionalFieldOf("stars", Map.of()).forGetter(HideRecord::stars),
            STARS.lenientOptionalFieldOf("paid", Map.of()).forGetter(HideRecord::paid),
            Codec.INT.lenientOptionalFieldOf("games", 0).forGetter(HideRecord::games)
    ).apply(instance, HideRecord::new));

    private static String key(HidePlace place, boolean seeks) {
        return place.key() + (seeks ? ".seek" : ".hide");
    }

    private static int of(Map<String, Integer> what, HidePlace place, boolean seeks) {
        return Mth.clamp(what.getOrDefault(key(place, seeks), 0), 0, MOST);
    }

    /** How many it has there, as one that seeks or as one that hides. */
    public int stars(HidePlace place, boolean seeks) {
        return of(stars, place, seeks);
    }

    /** All it has, as one that seeks or as one that hides. */
    public int stars(boolean seeks) {
        return Arrays.stream(HidePlace.values()).mapToInt(place -> stars(place, seeks)).sum();
    }

    /** With one more game played to its end. */
    public HideRecord played() {
        return new HideRecord(stars, paid, games + 1);
    }

    /** With one more star there, if it has not all of them. */
    public HideRecord won(HidePlace place, boolean seeks) {
        Map<String, Integer> now = new HashMap<>(stars);
        now.put(key(place, seeks), Math.min(MOST, stars(place, seeks) + 1));
        return new HideRecord(Map.copyOf(now), paid, games);
    }

    /** What the stars are worth that it has had no prize for: the first of each three one, the second two and the third three. */
    public int due() {
        int worth = 0;
        for (HidePlace place : HidePlace.values()) {
            for (boolean seeks : new boolean[] {false, true}) {
                for (int star = of(paid, place, seeks) + 1; star <= stars(place, seeks); star++) {
                    worth += star;
                }
            }
        }
        return worth;
    }

    /** With the prizes for all it has won. */
    public HideRecord settled() {
        return new HideRecord(stars, stars, games);
    }
}
