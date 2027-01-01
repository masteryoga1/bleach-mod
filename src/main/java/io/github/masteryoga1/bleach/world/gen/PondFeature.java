package io.github.masteryoga1.bleach.world.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A pond in level ground, 8 to 13 blocks wide and up to 3 deep, with a bed of sand and clay, lily pads and some reeds: large enough for
 * every spirit fish. Its water lies no higher than the lowest ground about it, so that none runs off. Vanilla's lake can't be of water:
 * it asks for biomes beyond what a chunk may look at while it is made.
 */
public final class PondFeature extends Feature<NoneFeatureConfiguration> {
    private static final int LEAST = 4, MOST = 6;
    /** How much the ground under one may go up and down. */
    private static final int UNEVEN = 2;
    /** How many waves its edge goes in and out by, and how far. */
    private static final double WAVES = 3.0, BENDS = 0.12;

    public PondFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return dig(context.level(), context.origin(), Mth.nextDouble(context.random(), LEAST, MOST), context.random());
    }

    /** Digs one with its middle on the ground here, and about so far from there to its edge; whether the ground was fit for it. */
    public static boolean dig(WorldGenLevel level, BlockPos middle, double wide, RandomSource random) {
        double turn = random.nextDouble() * Math.PI * 2.0;
        int reach = Mth.ceil(wide * (1.0 + BENDS)) + 1, lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int top = top(level, middle.offset(x, 0, z));
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);
                if (highest - lowest > UNEVEN || !level.getBlockState(new BlockPos(middle.getX() + x, top, middle.getZ() + z)).is(BlockTags.DIRT)) {
                    return false;
                }
            }
        }
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double in = Math.sqrt(x * x + z * z) / (wide * (1.0 + BENDS * Math.sin(Math.atan2(z, x) * WAVES + turn)));
                BlockPos at = new BlockPos(middle.getX() + x, lowest, middle.getZ() + z);
                if (in < 1.0) {
                    column(level, at, top(level, at), in < 0.45 ? 3 : in < 0.75 ? 2 : 1, random);
                }
            }
        }
        for (int i = 0; i < 24; i++) {
            BlockPos at = new BlockPos(middle.getX() + Mth.nextInt(random, -reach, reach), lowest, middle.getZ() + Mth.nextInt(random, -reach, reach));
            boolean wet = level.getBlockState(at).is(Blocks.WATER);
            if (wet && i % 3 == 0 && level.isEmptyBlock(at.above())) {
                level.setBlock(at.above(), Blocks.LILY_PAD.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (!wet && level.isEmptyBlock(at.above()) && Direction.Plane.HORIZONTAL.stream().anyMatch(side -> level.getBlockState(at.relative(side)).is(Blocks.WATER))) {
                for (int j = 1; j <= 1 + random.nextInt(3); j++) {
                    level.setBlock(at.above(j), Blocks.SUGAR_CANE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    /** The highest solid block of a column near this height; what is far over it is not looked at. */
    private static int top(WorldGenLevel level, BlockPos at) {
        int y = at.getY() + UNEVEN + 1;
        while (y > at.getY() - UNEVEN - 2 && !level.getBlockState(at.atY(y)).isSolid()) {
            y--;
        }
        return y;
    }

    private static void column(WorldGenLevel level, BlockPos surface, int top, int deep, RandomSource random) {
        for (int y = top; y > surface.getY(); y--) {
            level.setBlock(surface.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int i = 0; i < deep; i++) {
            level.setBlock(surface.below(i), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState bed = (random.nextInt(4) == 0 ? Blocks.CLAY : random.nextInt(4) == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState();
        level.setBlock(surface.below(deep), bed, Block.UPDATE_CLIENTS);
    }
}
