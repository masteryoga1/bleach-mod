package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.world.KarakuraPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Levels the land Karakura Town stands on, a chunk at a time: in the town whatever is over its ground goes, trees too, and
 * what is missing under it is filled; about it the land runs from the town's height to its own.
 */
public final class KarakuraGround {
    /** No neighbour hears of it, or a bed, sign or door built in the chunk beside, half of it to come yet, would fall. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** Further out in the margin they do, so that leaves whose trunk went fall in their time. */
    private static final int HEARD = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;
    /** How far down holes under the town are filled, and how deep its earth is. */
    private static final int FILL = 40, EARTH = 3;
    /** From this far out trees may stand. */
    private static final int TREES = 11;

    private KarakuraGround() {
    }

    /** Levels this chunk of the town whose corner is here. */
    public static void level(ServerLevel level, ChunkPos chunk, BlockPos corner) {
        RandomSource random = RandomSource.create(chunk.toLong() ^ corner.asLong());
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int townX = x - corner.getX(), townZ = z - corner.getZ();
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, surface, z);
                if (KarakuraPlan.inTown(townX, townZ)) {
                    town(level, at, surface, corner.getY() + KarakuraPlan.ground(townX, townZ));
                } else if (KarakuraPlan.out(townX, townZ) <= KarakuraPlan.MARGIN) {
                    margin(level, at, surface, corner.getY(), townX, townZ, random);
                }
            }
        }
    }

    private static void town(ServerLevel level, BlockPos.MutableBlockPos at, int surface, int top) {
        for (int y = surface; y > top; y--) {
            clear(level, at.setY(y), FLAGS);
        }
        for (int y = top; y > Math.max(top - FILL, level.getMinBuildHeight()); y--) {
            BlockState state = level.getBlockState(at.setY(y));
            if (y == top) {
                level.setBlock(at, Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
            } else if (!holds(level, at, state) || state.is(Blocks.GRASS_BLOCK)) {
                level.setBlock(at, (y >= top - EARTH ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), FLAGS);
            } else if (y < top - EARTH) {
                return;
            }
        }
    }

    private static void margin(ServerLevel level, BlockPos.MutableBlockPos at, int surface, int streets, int x, int z, RandomSource random) {
        int out = KarakuraPlan.out(x, z), flags = out > 1 ? HEARD : FLAGS;
        int nearX = Mth.clamp(x, 0, KarakuraPlan.SIZE - 1), nearZ = Mth.clamp(z, 0, KarakuraPlan.SIZE - 1);
        int land = surface;
        while (land > level.getMinBuildHeight() && passes(level.getBlockState(at.setY(land)))) {
            land--;
        }
        BlockState top = level.getBlockState(at.setY(land));
        boolean wet = !top.getFluidState().isEmpty();
        double part = out / (KarakuraPlan.MARGIN + 1.0);
        int target = Mth.floor(Mth.lerp(part * part * (3.0 - 2.0 * part), streets + KarakuraPlan.edge(nearX, nearZ), land) + 0.5);
        if (wet && target <= land) {
            if (out > 3) {
                return;
            }
            target = land + 1; // A dike, or the lake would run into the streets.
        }
        BlockState cover = wet || !top.isCollisionShapeFullBlock(level, at) || top.is(BlockTags.LOGS)
                ? Blocks.GRASS_BLOCK.defaultBlockState() : top;
        boolean road = out <= 12 && road(nearX, nearZ, x, z) && random.nextInt(14) >= out;
        if (target == land && !road && out >= TREES) {
            return;
        }
        for (int y = surface; y > target; y--) {
            BlockState state = level.getBlockState(at.setY(y));
            boolean tree = state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
            if (tree ? out < TREES : y <= land || target != land || road) {
                clear(level, at, flags);
            }
        }
        for (int y = target; y > target - FILL && y > level.getMinBuildHeight(); y--) {
            BlockState state = level.getBlockState(at.setY(y));
            if (y == target) {
                level.setBlock(at, road ? (out < 5 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState() : cover, flags);
            } else if (!holds(level, at, state) || state.is(Blocks.GRASS_BLOCK)) {
                level.setBlock(at, Blocks.DIRT.defaultBlockState(), flags);
            } else if (y < land - EARTH || y < target - EARTH) {
                return;
            }
        }
    }

    /** Whether a road of the town runs out over this column of the margin, straight on from its edge. */
    private static boolean road(int nearX, int nearZ, int x, int z) {
        if (x == nearX) {
            return x > KarakuraPlan.RIVER_ROAD && x < KarakuraPlan.RIVER_ROAD + 6 || x > KarakuraPlan.AVENUE + 1
                    && x < KarakuraPlan.AVENUE + 9 || x > KarakuraPlan.STATION_ROAD && x < KarakuraPlan.STATION_ROAD + 6;
        }
        return z == nearZ && z > KarakuraPlan.MAIN_FROM && z < KarakuraPlan.MAIN_TO;
    }

    /** Whether the look down for the land goes on past this: air, trees, plants and snow, all dry. */
    private static boolean passes(BlockState state) {
        return state.getFluidState().isEmpty() && (state.isAir() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
                || state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.BAMBOO)
                || state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.RED_MUSHROOM_BLOCK)
                || state.is(Blocks.CACTUS) || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON));
    }

    /** Whether a street may rest on this: a whole dry block, not a tree. */
    private static boolean holds(ServerLevel level, BlockPos at, BlockState state) {
        return state.getFluidState().isEmpty() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                && state.isCollisionShapeFullBlock(level, at);
    }

    private static void clear(ServerLevel level, BlockPos at, int flags) {
        if (!level.getBlockState(at).isAir()) {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), flags);
        }
    }
}
