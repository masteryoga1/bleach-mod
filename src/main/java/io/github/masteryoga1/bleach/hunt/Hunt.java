package io.github.masteryoga1.bleach.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.entity.HuntMark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;

/** One treasure hunt that goes on, and those who are in it. {@link Hunts} leads it; this is what the world remembers of it. */
public final class Hunt {
    /** How many things there are to find: three notes, and the treasure. */
    public static final int STOPS = 4;
    /** How often the red cross has to be dug at, where a spade counts for two. */
    public static final int DIGS = 8;
    /** How many may be in one. */
    public static final int MOST = 8;

    /** One who is in it, by id and by the name it had. */
    private record Member(UUID soul, String name) {
        private static final Codec<Member> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("soul").forGetter(Member::soul),
                Codec.STRING.optionalFieldOf("name", "?").forGetter(Member::name)).apply(instance, Member::new));
    }

    static final Codec<Hunt> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            HuntLand.CODEC.fieldOf("land").forGetter(hunt -> hunt.land),
            HuntStop.CODEC.listOf(1, STOPS).fieldOf("stops").forGetter(hunt -> hunt.stops),
            Member.CODEC.listOf().fieldOf("members").forGetter(hunt -> hunt.members.entrySet().stream().map(each -> new Member(each.getKey(), each.getValue())).toList()),
            Codec.STRING.xmap(UUID::fromString, UUID::toString).listOf().optionalFieldOf("paid", List.of()).forGetter(hunt -> List.copyOf(hunt.paid)),
            Codec.BOOL.optionalFieldOf("called", false).forGetter(hunt -> hunt.called),
            Codec.BOOL.optionalFieldOf("helped", false).forGetter(hunt -> hunt.helped),
            Codec.intRange(0, 2).optionalFieldOf("help", 0).forGetter(hunt -> hunt.help),
            Codec.LONG.optionalFieldOf("opened", 0L).forGetter(hunt -> hunt.openedAt),
            Codec.INT.optionalFieldOf("digs", 0).forGetter(hunt -> hunt.digs)).apply(instance, Hunt::new));

    final HuntLand land;
    /** All it has led to so far; the last of them is the one to be found now. */
    final List<HuntStop> stops;
    final Map<UUID, String> members = new LinkedHashMap<>();
    /** Those who have had their treasure. */
    final Set<UUID> paid = new HashSet<>();
    /** Whether others were called to it, and may come. */
    boolean called;
    /** Whether any help was asked for in all of it, and how much with the clue there is now: 1 what place it is, 2 an arrow to it. */
    boolean helped;
    int help;
    int digs;
    /** The world's time the chest was first opened at, or 0. */
    long openedAt;

    // What the world need not remember.
    @Nullable
    HuntMark mark;
    /** How far off each of them was when last looked at, and whether that was nearer or further than before. */
    final Map<UUID, Double> far = new HashMap<>();
    final Map<UUID, Integer> trend = new HashMap<>();
    final Map<UUID, HuntView> told = new HashMap<>();
    long dugAt;

    Hunt(HuntLand land, HuntStop first) {
        this.land = land;
        stops = new ArrayList<>(List.of(first));
    }

    private Hunt(HuntLand land, List<HuntStop> stops, List<Member> members, List<UUID> paid, boolean called, boolean helped, int help, long openedAt, int digs) {
        this.land = land;
        this.stops = new ArrayList<>(stops);
        members.forEach(each -> this.members.put(each.soul, each.name));
        this.paid.addAll(paid);
        this.called = called;
        this.helped = helped;
        this.help = help;
        this.openedAt = openedAt;
        this.digs = digs;
    }

    public HuntLand land() {
        return land;
    }

    /** What is to be found now. */
    public HuntStop stop() {
        return stops.getLast();
    }

    /** Which clue they are at, from 1. */
    public int clue() {
        return stops.size();
    }

    /** Whether the clue there is now is the last, the one to the treasure. */
    public boolean last() {
        return stops.size() >= STOPS;
    }

    public boolean opened() {
        return openedAt != 0;
    }

    public boolean called() {
        return called;
    }

    public boolean helped() {
        return helped;
    }

    public int help() {
        return help;
    }

    public List<String> names() {
        return List.copyOf(members.values());
    }

    /** What stands there now, or null. */
    @Nullable
    public HuntMark mark() {
        return mark != null && mark.isRemoved() ? null : mark;
    }

    /** For tests only: has the clue there is now lead here, or the chest wait since then. */
    public void lead(HuntStop stop) {
        stops.set(stops.size() - 1, stop);
    }

    public void openedAt(long time) {
        openedAt = time;
    }

    public Set<UUID> souls() {
        return Set.copyOf(members.keySet());
    }

    public int digs() {
        return digs;
    }

    public boolean has(UUID soul) {
        return members.containsKey(soul);
    }

    /** Whether others may still come. */
    public boolean open() {
        return called && !opened() && members.size() < MOST;
    }

    /** What stands where the clue leads to now. */
    public HuntMark.Kind kind() {
        return !last() ? HuntMark.Kind.NOTE : opened() || digs >= DIGS ? HuntMark.Kind.CHEST : HuntMark.Kind.CROSS;
    }

    /** The places it has led to that had a riddle. */
    Set<String> been() {
        return stops.stream().map(HuntStop::place).filter(place -> !place.isEmpty()).collect(Collectors.toSet());
    }
}
