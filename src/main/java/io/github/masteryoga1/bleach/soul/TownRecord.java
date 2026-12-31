package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * What this soul has done in Karakura Town: the day it last had each favour that is had once a day, whom the parcel it carries
 * is for (empty for none), how many it has brought in all, and how many on the day of its last; how often it kept the town safe
 * from Hollows ({@link TownTrouble}), and how many of its people that saved; and how many of the town's little stories it has been
 * through ({@link TownStories}). Saved and kept through death but never sent, every field lenient, so a save from before reads as {@link #NONE}.
 */
public record TownRecord(Map<String, Long> days, String parcel, int errands, int errandsToday, int guarded, int saved,
                         int stories) {
    public static final TownRecord NONE = new TownRecord(Map.of(), "", 0, 0, 0, 0, 0);
    public static final Codec<TownRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG).lenientOptionalFieldOf("days", Map.of()).forGetter(TownRecord::days),
            Codec.STRING.lenientOptionalFieldOf("parcel", "").forGetter(TownRecord::parcel),
            Codec.INT.lenientOptionalFieldOf("errands", 0).forGetter(TownRecord::errands),
            Codec.INT.lenientOptionalFieldOf("errands_today", 0).forGetter(TownRecord::errandsToday),
            Codec.INT.lenientOptionalFieldOf("guarded", 0).forGetter(TownRecord::guarded),
            Codec.INT.lenientOptionalFieldOf("saved", 0).forGetter(TownRecord::saved),
            Codec.INT.lenientOptionalFieldOf("stories", 0).forGetter(TownRecord::stories)).apply(instance, TownRecord::new));
    /** The errands' own entry among the days. */
    private static final String ERRANDS = "errands";

    public TownRecord {
        days = Map.copyOf(days);
    }

    /** Whether it has had this favour on this day. */
    public boolean had(String favour, long day) {
        return days.getOrDefault(favour, Long.MIN_VALUE) == day;
    }

    public TownRecord withHad(String favour, long day) {
        Map<String, Long> now = new HashMap<>(days);
        now.put(favour, day);
        return new TownRecord(now, parcel, errands, errandsToday, guarded, saved, stories);
    }

    /** How many parcels it has brought on this day. */
    public int errandsOn(long day) {
        return had(ERRANDS, day) ? errandsToday : 0;
    }

    public TownRecord withParcel(String person) {
        return new TownRecord(days, person, errands, errandsToday, guarded, saved, stories);
    }

    /** With its parcel brought on this day. */
    public TownRecord withBrought(long day) {
        int today = errandsOn(day) + 1;
        TownRecord dated = withHad(ERRANDS, day);
        return new TownRecord(dated.days, "", errands + 1, today, guarded, saved, stories);
    }

    /** With the town kept safe once more, and this many of its people alive after it. */
    public TownRecord withGuarded(int alive) {
        return new TownRecord(days, parcel, errands, errandsToday, guarded + 1, saved + alive, stories);
    }

    /** With so many of the town's stories known. */
    public TownRecord withStories(int known) {
        return new TownRecord(days, parcel, errands, errandsToday, guarded, saved, known);
    }
}
