package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.world.KarakuraPlan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * The hill for sleds on the bank of the river, in the town's own terms ({@link KarakuraPlan}): a floor of snow from the path on top of
 * the bank out over the grass, from there down to the north, a jump at its foot, and a run through flags and under the bridge to the
 * finish. It is as high as said here on both sides of the game; what stands there is {@link io.github.masteryoga1.bleach.entity.SnowHill}.
 */
public final class SnowSlope {
    /** The height of the grass one stands on, and how much higher the path is. */
    public static final int GRASS = -4, HIGH = 6;
    /** The run's sides, where its floor begins in the south, where it goes down, and where it has come down. */
    public static final double WEST = 17.25, EAST = 21.75, SOUTH = 142.0, TOP = 137.0, FOOT = 118.0;
    /** The path, to which the floor reaches. */
    private static final int PATH = 33;
    /** Where the jump begins and ends, and how high it is. */
    public static final double JUMP_FROM = 113.5, JUMP_TO = 109.5, JUMP_HIGH = 0.75;
    /** The line at which it is won, and how far to the sides that counts. */
    public static final double FINISH = 66.0, FINISH_WEST = 16.5, FINISH_EAST = 27.5;
    /** When it grows and is there, and when it sinks and is gone, as the snow's age. */
    public static final int GROWS = 700, STANDS = SnowCourse.COVERED, SINKS = SnowCourse.FALLS, GONE = SnowCourse.FALLS + 700;

    /** Two flags to ride through, the middle between them. */
    public record Flags(double x, double z) {
        /** How far each is from the middle. */
        public static final double HALF = 2.0;
    }

    public static final List<Flags> FLAGS = List.of(new Flags(19.8, 107.0), new Flags(22.8, 95.0), new Flags(20.0, 82.0));
    /** Where the sleds stand that wait for riders. */
    public static final List<double[]> WAITING = List.of(new double[] {18.3, 138.6}, new double[] {20.7, 138.6}, new double[] {19.5, 140.9});

    private static final int SLICES = 24;
    /** What of it bears those who walk on it, while it stands. */
    public static final List<AABB> PARTS = parts();
    /** All of it. */
    public static final AABB ALL = new AABB(WEST, GRASS, JUMP_TO, PATH, GRASS + HIGH, SOUTH);

    private SnowSlope() {
    }

    /** How high it is over the grass at this place while it stands, or 0 where there is none of it. */
    public static double high(double x, double z) {
        if (x < WEST || x > PATH || z > SOUTH || z < JUMP_TO) {
            return 0.0;
        }
        if (z >= TOP) {
            return HIGH;
        }
        if (x > EAST) {
            return 0.0;
        }
        if (z >= FOOT) {
            return HIGH * Mth.smoothstep((z - FOOT) / (TOP - FOOT));
        }
        return z <= JUMP_FROM ? JUMP_HIGH * (JUMP_FROM - z) / (JUMP_FROM - JUMP_TO) : 0.0;
    }

    /** How much of its height it has, from 0 to 1, at this age of the snow. */
    public static float grown(float age) {
        return age < SINKS ? Mth.clamp((age - GROWS) / (STANDS - GROWS), 0.0F, 1.0F) : Mth.clamp((GONE - age) / (GONE - SINKS), 0.0F, 1.0F);
    }

    private static List<AABB> parts() {
        List<AABB> parts = new ArrayList<>();
        // The floor, over the bank's own steps too.
        parts.add(new AABB(WEST, GRASS, TOP, 28.0, GRASS + HIGH, SOUTH));
        for (int x = 28; x < PATH; x++) {
            int ground = KarakuraPlan.ground(x, (int) TOP) + 1;
            if (ground < GRASS + HIGH) {
                parts.add(new AABB(x, ground, TOP, x + 1.0, GRASS + HIGH, SOUTH));
            }
        }
        slices(parts, FOOT, TOP, SLICES);
        slices(parts, JUMP_TO, JUMP_FROM, 4);
        return List.copyOf(parts);
    }

    private static void slices(List<AABB> parts, double from, double to, int slices) {
        for (int slice = 0; slice < slices; slice++) {
            double z = Mth.lerp((double) slice / slices, from, to), next = Mth.lerp((slice + 1.0) / slices, from, to);
            parts.add(new AABB(WEST, GRASS, z, EAST, GRASS + high(WEST + 1.0, (z + next) / 2.0), next));
        }
    }
}
