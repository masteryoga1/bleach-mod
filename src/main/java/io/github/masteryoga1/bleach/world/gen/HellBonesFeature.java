package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.world.Hell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The bones of something vast that died in Hell: a spine half sunk in the ground, pairs of ribs that curve up and in over
 * it, highest in the middle, and as a rule its skull at one end. It lies only on dry ground that is near level along it.
 */
public final class HellBonesFeature extends Feature<NoneFeatureConfiguration> {
    /** Blocks from one pair of ribs to the next, and the fewest pairs and the most. */
    private static final int APART = 3, FEWEST = 4, MOST = 6;
    /** How far the ground at its ends may lie over or under that at its middle. */
    private static final int LEVEL = 3;
    /** The skull's half width, its height and its length. */
    private static final int SKULL_HALF = 3, SKULL_HEIGHT = 6, SKULL_LONG = 7;
    /** How far to a rib's tip it goes in a quarter of a circle and a bit, in steps of this many parts of one. */
    private static final int STEPS = 40;

    public HellBonesFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin().below();
        Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int pairs = Mth.nextInt(random, FEWEST, MOST), half = (pairs - 1) * APART / 2;
        if (middle.getY() < Hell.SEA_LEVEL || !lies(level, middle, along, half + SKULL_LONG) || !lies(level, middle, along, -half)) {
            return false;
        }
        for (int i = -half - 1; i <= half + 1; i++) {
            bone(level, middle.relative(along, i), along.getAxis());
        }
        int reach = Mth.nextInt(random, 5, 8);
        for (int i = 0; i < pairs; i++) {
            BlockPos root = middle.relative(along, i * APART - half);
            // The ribs of the middle reach furthest, those of the ends a little over half as far.
            double far = reach * (1.0 - 0.45 * Math.abs(2.0 * i / (pairs - 1) - 1.0));
            rib(level, root, along.getClockWise(), far);
            rib(level, root, along.getCounterClockWise(), far);
        }
        if (random.nextInt(4) != 0) {
            skull(level, middle.relative(along, half + 2), along);
        }
        return true;
    }

    /** Whether the ground so far along is dry and about as high as in the middle. */
    private static boolean lies(WorldGenLevel level, BlockPos middle, Direction along, int far) {
        BlockPos end = middle.relative(along, far);
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, end.getX(), end.getZ()) - 1;
        return ground >= Hell.SEA_LEVEL && Math.abs(ground - middle.getY()) <= LEVEL;
    }

    /** One rib from the spine out to this side, up, and in over it again: most of a half circle, a little taller than wide. */
    private void rib(WorldGenLevel level, BlockPos root, Direction side, double far) {
        for (int step = 0; step <= STEPS; step++) {
            double angle = Math.PI * 0.86 * step / STEPS;
            int out = Mth.floor(Math.sin(angle) * far + 0.5), up = Mth.floor((1.0 - Math.cos(angle)) * far * 0.65 + 0.5);
            // Upright bone where it climbs, and lying bone where it goes out and in.
            bone(level, root.relative(side, out).above(up),
                    Math.abs(Math.cos(angle)) < 0.7 ? Direction.Axis.Y : side.getAxis());
        }
    }

    /** The skull, its jaw on the ground and its face away from the spine: a hollow box of bone, two eyes and a row of teeth. */
    private void skull(WorldGenLevel level, BlockPos nape, Direction along) {
        Direction side = along.getClockWise();
        for (int deep = 0; deep < SKULL_LONG; deep++) {
            for (int across = -SKULL_HALF; across <= SKULL_HALF; across++) {
                for (int up = 0; up < SKULL_HEIGHT; up++) {
                    boolean face = deep == SKULL_LONG - 1, wide = Math.abs(across) == SKULL_HALF;
                    boolean shell = face || wide || deep == 0 || up == SKULL_HEIGHT - 1;
                    // Its corners are rounded off, it has no floor, its eyes are holes, and every other tooth is gone.
                    boolean corner = wide && (face || deep == 0) || up == SKULL_HEIGHT - 1 && (wide || face || deep == 0);
                    boolean eye = face && (up == 3 || up == 2) && (Math.abs(across) == 1 || Math.abs(across) == 2);
                    boolean gap = face && up == 0 && (across & 1) == 0;
                    if (shell && !corner && !eye && !gap) {
                        bone(level, nape.relative(along, deep).relative(side, across).above(up), Direction.Axis.Y);
                    }
                }
            }
        }
    }

    private void bone(WorldGenLevel level, BlockPos pos, Direction.Axis axis) {
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        setBlock(level, pos, bone);
    }
}
