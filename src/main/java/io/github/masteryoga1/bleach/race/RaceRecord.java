package io.github.masteryoga1.bleach.race;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * What a player has done in the ring races: its best time on each track, in thousandths of a second and by the track's key, and how
 * many races it has been through to the end.
 *
 * @param prized the medals it has had the prize for, each by its track's key and its own
 */
public record RaceRecord(Map<String, Integer> best, int races, List<String> prized) {
    public static final RaceRecord NONE = new RaceRecord(Map.of(), 0, List.of());
    public static final Codec<RaceRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).lenientOptionalFieldOf("best", Map.of()).forGetter(RaceRecord::best),
            Codec.INT.lenientOptionalFieldOf("races", 0).forGetter(RaceRecord::races),
            Codec.STRING.listOf().lenientOptionalFieldOf("prized", List.of()).forGetter(RaceRecord::prized)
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
        return new RaceRecord(Map.copyOf(now), races + 1, prized);
    }

    /** The best medal it has there, or null. */
    @Nullable
    public RaceMedal medal(RaceTrack track) {
        return RaceMedal.of(track, best(track));
    }

    /** The medals there that it has won and has had no prize for. */
    public List<RaceMedal> due(RaceTrack track) {
        return Arrays.stream(RaceMedal.values()).filter(medal -> best(track) > 0 && best(track) <= track.limit(medal) && !prized.contains(name(track, medal))).toList();
    }

    /** With the prizes for all it has won. */
    public RaceRecord paid() {
        List<String> now = new ArrayList<>(prized);
        for (RaceTrack track : RaceTrack.values()) {
            due(track).forEach(medal -> now.add(name(track, medal)));
        }
        return new RaceRecord(best, races, List.copyOf(now));
    }

    private static String name(RaceTrack track, RaceMedal medal) {
        return track.key() + "." + medal.key();
    }

    /** A time as it is read: 1:02.35. */
    public static String read(int time) {
        int hundredths = time / 10;
        return String.format(Locale.ROOT, "%d:%02d.%02d", hundredths / 6000, hundredths / 100 % 60, hundredths % 100);
    }
}
