package io.github.masteryoga1.bleach.race;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * What a player has done in the ring races: its best time on each track, in thousandths of a second and by the track's key, and how
 * many races it has been through to the end.
 */
public record RaceRecord(Map<String, Integer> best, int races) {
    public static final RaceRecord NONE = new RaceRecord(Map.of(), 0);
    public static final Codec<RaceRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).lenientOptionalFieldOf("best", Map.of()).forGetter(RaceRecord::best),
            Codec.INT.lenientOptionalFieldOf("races", 0).forGetter(RaceRecord::races)
    ).apply(instance, RaceRecord::new));

    /** Its best time there, or -1 if it has none. */
    public int best(RaceTrack track) {
        int time = best.getOrDefault(track.key(), -1);
        return time > 0 ? time : -1;
    }

    /** With one more race done, in this time. */
    public RaceRecord done(RaceTrack track, int time) {
        Map<String, Integer> now = new HashMap<>(best);
        now.put(track.key(), best(track) < 0 ? time : Math.min(time, best(track)));
        return new RaceRecord(Map.copyOf(now), races + 1);
    }

    /** A time as it is read: 1:02.35. */
    public static String read(int time) {
        int hundredths = time / 10;
        return String.format(Locale.ROOT, "%d:%02d.%02d", hundredths / 6000, hundredths / 100 % 60, hundredths % 100);
    }
}
