package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.world.KarakuraPlan;
import net.minecraft.util.Mth;

/**
 * How a snow day goes, in ticks since it began, and how deep the snow then lies on each column of the town. All of it follows from the
 * hour and the place alone, so the server and every client see the same snow without a word between them, and there is not one block of
 * it: nothing of the town is changed, and once it has melted nothing is left to clear away.
 */
public final class SnowCourse {
    /** How long it snows, when everything is white, how long the snow takes to melt once no more falls, and when it is all gone. */
    public static final int FALLS = 10000, COVERED = 1400, MELTS = 1600, END = FALLS + MELTS;
    /** In how many steps it grows and melts. */
    public static final int STEPS = 12;
    /** How far out of the town there is still some, and how deep it is at most, in sixteenths of a block. */
    public static final int REACH = 24, DEEPEST = 3;
    private static final int COMES = 200, GOES = 400;

    private SnowCourse() {
    }

    /** How thick the flakes fall, 0 to 1: now a little more, now a little less. */
    public static float flakes(float age) {
        return gloom(age) * (0.8F + 0.2F * Mth.sin(age / 240.0F));
    }

    /** How grey the sky is over it, 0 to 1. */
    public static float gloom(float age) {
        return Mth.clamp(Math.min(age / COMES, (FALLS - age) / GOES), 0.0F, 1.0F);
    }

    /** How far the snow has come at this age, 0 for none up to {@link #STEPS}. */
    public static int step(int age) {
        return age <= 0 || age >= END ? 0 : Mth.ceil(Mth.clamp(Math.min((float) age / COVERED, (float) (END - age) / MELTS), 0.0F, 1.0F) * STEPS);
    }

    /**
     * How deep it lies on a column of the town at this step, in sixteenths of a block. It comes in specks and patches that grow together,
     * lies deeper in drifts, goes as it came, and thins out round the town.
     */
    public static int depth(int x, int z, int step) {
        int out = KarakuraPlan.out(x, z);
        if (step <= 0 || out > REACH) {
            return 0;
        }
        float drift = drift(x / 9.0F, z / 9.0F);
        float got = 1.35F * step / STEPS - 0.425F * (speck(x, z) + 1.0F - drift) - (float) out / REACH;
        return got <= 0.0F ? 0 : Math.min(drift > 0.6F ? DEEPEST : DEEPEST - 1, 1 + (int) (got * 2.4F));
    }

    /** A number from 0 to 1 for each place, as if at random. */
    private static float speck(int x, int z) {
        long mixed = x * 73428767L ^ z * 912931L * 31L;
        mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
        return ((mixed ^ mixed >>> 31) & 0xFFFF) / 65535.0F;
    }

    /** The same, in soft hills. */
    private static float drift(float x, float z) {
        int left = Mth.floor(x), back = Mth.floor(z);
        float along = (float) Mth.smoothstep(x - left), across = (float) Mth.smoothstep(z - back);
        return Mth.lerp(across, Mth.lerp(along, speck(left, back), speck(left + 1, back)), Mth.lerp(along, speck(left, back + 1), speck(left + 1, back + 1)));
    }
}
