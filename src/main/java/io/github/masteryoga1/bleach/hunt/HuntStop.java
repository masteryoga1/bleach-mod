package io.github.masteryoga1.bleach.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

/**
 * One thing to find in a hunt: a note with the next clue, or at last the treasure.
 *
 * @param place the place the riddle is about ({@link HuntPlace}), or nothing where the clue is so many steps some way
 * @param at    where it lies
 * @param steps how many steps from the last one, in blocks; none for one that lies right there
 * @param way   which way: 0 north, 1 north-east, and on round with the sun
 */
public record HuntStop(String place, BlockPos at, int steps, int way) {
    public static final Codec<HuntStop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("place", "").forGetter(HuntStop::place),
            BlockPos.CODEC.fieldOf("at").forGetter(HuntStop::at),
            Codec.INT.optionalFieldOf("steps", 0).forGetter(HuntStop::steps),
            Codec.intRange(0, 7).optionalFieldOf("way", 0).forGetter(HuntStop::way)).apply(instance, HuntStop::new));
    /** In how many ways the steps are told, on the sand in as many others. */
    public static final int TELLINGS = 3;

    /** What there is to read about it. */
    public MutableComponent clue(HuntLand land) {
        HuntPlace known = HuntPlace.of(place);
        if (known != null) {
            return known.riddle();
        }
        return here() ? Component.translatable("hunt.bleach.steps.here")
                : Component.translatable("hunt.bleach.steps." + (land == HuntLand.SANDS ? "sands." : "") + (steps + way) % TELLINGS, steps, way(way));
    }

    /** The place in plain words; the clue itself where it is no riddle. */
    public MutableComponent answer() {
        HuntPlace known = HuntPlace.of(place);
        return known == null ? clue(HuntLand.WILD) : known.answer();
    }

    /** Whether it is hidden at a place with a riddle about it. */
    public boolean riddle() {
        return HuntPlace.of(place) != null;
    }

    /** Whether it lies right where the last one was: where no land leads on, the hunt ends. */
    public boolean here() {
        return place.isEmpty() && steps == 0;
    }

    public static MutableComponent way(int way) {
        return Component.translatable("hunt.bleach.way." + Math.floorMod(way, 8));
    }

    /** The way from here to there, the nearest of the eight. */
    public static int towards(BlockPos from, BlockPos to) {
        return looking((float) Math.toDegrees(Mth.atan2(to.getZ() - from.getZ(), to.getX() - from.getX())) - 90.0F);
    }

    /** The way one looks whose head is turned so far, in degrees as the game counts them. */
    public static int looking(float yaw) {
        return Math.floorMod(Math.round((yaw + 180.0F) / 45.0F), 8);
    }
}
