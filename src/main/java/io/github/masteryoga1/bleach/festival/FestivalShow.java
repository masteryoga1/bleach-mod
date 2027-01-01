package io.github.masteryoga1.bleach.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The fireworks of the festival, by how long it has been on: a greeting as it begins, one now and then once it is dark, a few
 * together every minute, and then the great ones, more and more of them, and five of gold at the very end. All go up from behind
 * the far bank, so that who stands on the grass sees them over the water. Nothing is launched where nobody is to see it.
 */
public final class FestivalShow {
    /** Where they go up, in the town's terms: how far west, and between which rows. */
    private static final double NEAREST = -14.0, FURTHEST = -34.0, NORTH = 88.0, SOUTH = 134.0, GROUND = -1.0;
    private static final Firework[] BALLS = {Firework.CHRYSANTHEMUM, Firework.PEONY, Firework.SATURN, Firework.PALM, Firework.CRACKLE, Firework.MEADOW, Firework.WILLOW},
            PICTURES = {Firework.HEART, Firework.BUTTERFLY, Firework.STAR, Firework.CAT, Firework.HOLLOW_MASK, Firework.CRESCENT};

    private FestivalShow() {
    }

    static void tick(ServerLevel level, BlockPos corner, int age) {
        int great = age - Festival.FINALE;
        boolean time = age < 100 ? age % 30 == 10 : age < Festival.DARK || great >= Festival.FINALE_TICKS ? false : great < 0 ? great > -260 ? false
                : age % 150 == 0 || age % 1200 < 60 && age % 12 == 0 : great < 320 ? great % 22 == 0 : great < 620 ? great % 16 == 0 : great < 840 ? great % 7 == 0 : great == 870;
        if (!time || !watched(level, corner)) {
            return;
        }
        RandomSource random = level.getRandom();
        if (great == 870) {
            for (int i = 0; i < 5; i++) {
                up(level, corner, 92.0 + i * 9.5, 46.0 - 3.0 * Math.abs(i - 2), i % 2 == 0 ? Firework.WILLOW : Firework.CHRYSANTHEMUM, 34, i == 2 ? 2.4F : 1.9F);
            }
        } else if (great >= 320 && great < 620 && great / 16 % 3 == 0) {
            // Two alike, side by side, and now and then a picture between them.
            Firework kind = pick(random, BALLS);
            up(level, corner, 96.0, 34.0, kind, 28, 1.25F);
            up(level, corner, 126.0, 34.0, kind, 28, 1.25F);
        } else {
            boolean picture = great < 620 && random.nextInt(great >= 0 ? 2 : 3) == 0;
            up(level, corner, NORTH + random.nextDouble() * (SOUTH - NORTH), 27.0 + random.nextDouble() * 18.0, pick(random, picture ? PICTURES : BALLS), 24 + random.nextInt(10),
                    picture ? 1.15F : great >= 620 ? 1.2F + random.nextFloat() * 0.5F : 1.0F + random.nextFloat() * 0.35F);
        }
    }

    private static Firework pick(RandomSource random, Firework[] of) {
        return of[random.nextInt(of.length)];
    }

    /** One that bursts over this row of the town, so high over its streets. */
    private static void up(ServerLevel level, BlockPos corner, double row, double high, Firework kind, int ticks, float size) {
        RandomSource random = level.getRandom();
        double west = NEAREST + random.nextDouble() * (FURTHEST - NEAREST);
        Vec3 from = new Vec3(corner.getX() + west, corner.getY() + GROUND, corner.getZ() + row), to = from.add(random.nextDouble() * 6.0 - 3.0, high - GROUND, random.nextDouble() * 6.0 - 3.0);
        Fireworks.launch(level, from, to, kind, ticks, size);
    }

    /** Whether anybody is near enough to see them. */
    private static boolean watched(ServerLevel level, BlockPos corner) {
        Vec3 over = new Vec3(corner.getX() + NEAREST, corner.getY(), corner.getZ() + (NORTH + SOUTH) / 2.0);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(over) < Fireworks.SEEN * Fireworks.SEEN) {
                return true;
            }
        }
        return false;
    }
}
