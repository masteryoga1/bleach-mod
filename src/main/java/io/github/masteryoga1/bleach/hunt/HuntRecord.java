package io.github.masteryoga1.bleach.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What a player has found in its treasure hunts.
 *
 * @param curios the names of the little treasures it has had ({@link Curio})
 * @param hunts  how many treasures it has dug up
 * @param clever how many of them without any help
 * @param day    the day it dug up its last
 * @param today  how many it dug up that day
 */
public record HuntRecord(List<String> curios, int hunts, int clever, long day, int today) {
    public static final HuntRecord NONE = new HuntRecord(List.of(), 0, 0, 0L, 0);
    public static final Codec<HuntRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().lenientOptionalFieldOf("curios", List.of()).forGetter(HuntRecord::curios),
            Codec.INT.lenientOptionalFieldOf("hunts", 0).forGetter(HuntRecord::hunts),
            Codec.INT.lenientOptionalFieldOf("clever", 0).forGetter(HuntRecord::clever),
            Codec.LONG.lenientOptionalFieldOf("day", 0L).forGetter(HuntRecord::day),
            Codec.INT.lenientOptionalFieldOf("today", 0).forGetter(HuntRecord::today)).apply(instance, HuntRecord::new));

    public HuntRecord {
        curios = List.copyOf(curios);
    }

    public boolean has(Curio curio) {
        return curios.contains(curio.getSerializedName());
    }

    /** How many of all there are it has had. */
    public int had() {
        return (int) Arrays.stream(Curio.values()).filter(this::has).count();
    }

    /** How many it has dug up this day. */
    public int todayOn(long on) {
        return day == on ? today : 0;
    }

    /** With one more treasure dug up this day, and this in it. */
    public HuntRecord found(Curio curio, boolean alone, long on) {
        List<String> now = new ArrayList<>(curios);
        if (!has(curio)) {
            now.add(curio.getSerializedName());
        }
        return new HuntRecord(now, hunts + 1, clever + (alone ? 1 : 0), on, todayOn(on) + 1);
    }
}
