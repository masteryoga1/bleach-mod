package io.github.masteryoga1.bleach.hide;

import io.github.masteryoga1.bleach.race.RacePlan;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * What a playground of hide-and-seek is built with: every block of it, as of a race's track, written from its middle, whose floor is one
 * under 0; and the places in it worth hiding at, which whoever builds it names as it goes.
 */
final class Scenery {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    final RacePlan plan;
    private final BlockPos middle;
    private final List<HidePlace.Spot> spots = new ArrayList<>();

    Scenery(BlockPos middle) {
        this.middle = middle;
        plan = new RacePlan(middle);
    }

    List<HidePlace.Spot> spots() {
        return List.copyOf(spots);
    }

    /** One may hide with its feet here, and looks out that way. A computer player does so too, if it can walk there and stand up. */
    void spot(int x, int y, int z, Direction out, boolean roomy) {
        spots.add(new HidePlace.Spot(Vec3.atBottomCenterOf(middle.offset(x, y, z)), out.toYRot(), roomy));
    }

    void spot(int x, int y, int z, Direction out) {
        spot(x, y, z, out, true);
    }

    // ---- Blocks ----

    static BlockState of(Block block) {
        return block.defaultBlockState();
    }

    void set(int x, int y, int z, BlockState state) {
        plan.set(x, y, z, state);
    }

    void set(int x, int y, int z, Block block) {
        plan.set(x, y, z, block.defaultBlockState());
    }

    void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, Block block) {
        plan.fill(Math.min(fromX, toX), Math.min(fromY, toY), Math.min(fromZ, toZ), Math.max(fromX, toX), Math.max(fromY, toY), Math.max(fromZ, toZ), block.defaultBlockState());
    }

    /** Takes out all that was put here. */
    void clear(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        fill(fromX, fromY, fromZ, toX, toY, toZ, Blocks.AIR);
    }

    /** From 0 to 15, always the same for the same place. */
    static int grain(int x, int y, int z) {
        int mixed = x * 73428767 ^ z * 91278341 ^ y * 42317861;
        return (mixed ^ mixed >>> 13) >>> 5 & 15;
    }

    /** The ground all over, each block of it as this says, on rock that comes apart further down. */
    void ground(int half, BiFunction<Integer, Integer, Block> top) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                set(x, -1, z, top.apply(x, z));
                for (int down = 2; down <= 7; down++) {
                    if (down <= 3 || grain(x, down, z) >= (down - 3) * 3) {
                        set(x, -down, z, Blocks.DEEPSLATE);
                    }
                }
            }
        }
    }

    /** A wall all round the edge, so high, and over it one that nobody sees and nobody gets over. */
    void round(int half, int high, BiFunction<Integer, Integer, Block> wall) {
        for (int along = -half; along <= half; along++) {
            for (int y = 0; y <= 15; y++) {
                for (int side = -half; side <= half; side += 2 * half) {
                    Block block = y < high ? wall.apply(along, y) : Blocks.BARRIER;
                    set(along, y, side, block);
                    set(side, y, along, block);
                }
            }
        }
    }

    static BlockState stairs(Block block, Direction up, boolean upsideDown) {
        return block.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    static BlockState slab(Block block, boolean high) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, high ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState log(Block block, Direction.Axis along) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
    }

    /** Leaves that never fall. */
    static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1);
    }

    /** A screen of paper that goes on along x, or along z. */
    static BlockState paper(boolean alongX) {
        BlockState paper = ModBlocks.SHOJI.get().defaultBlockState();
        return paper.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(alongX ? Direction.EAST : Direction.NORTH), true)
                .setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(alongX ? Direction.WEST : Direction.SOUTH), true);
    }

    static BlockState hung(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** A plant two blocks tall, which one walks into and is not seen in. */
    void tall(int x, int y, int z, Block plant) {
        set(x, y, z, plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }

    // ---- Things ----

    /** A big bush that is hollow: one goes in on the one side and sits in the middle. */
    void bush(int x, int z, Block leaves, Direction in) {
        BlockState green = leaves(leaves);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = 0; y <= 2; y++) {
                    boolean inside = y < 2 && (dx == 0 && dz == 0 || dx == in.getStepX() && dz == in.getStepZ()), corner = y == 2 && dx != 0 && dz != 0;
                    set(x + dx, y, z + dz, inside || corner ? AIR : green);
                }
            }
        }
        set(x, 3, z, green);
        spot(x, 0, z, in);
    }

    /** A tree: a trunk so high, and a round crown about its top. */
    void tree(int x, int z, int high, int wide, Block trunk, Block leaves) {
        BlockState green = leaves(leaves);
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -wide; dz <= wide; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    double out = dx * dx + dz * dz + dy * dy * 2.2;
                    if (out <= wide * wide + 0.5 - (grain(x + dx, dy, z + dz) >> 2)) {
                        set(x + dx, high + dy, z + dz, green);
                    }
                }
            }
        }
        fill(x, 0, z, x, high, z, trunk);
    }

    /** A post with a light on an arm. */
    void post(int x, int z, Direction arm, Block light) {
        fill(x, 0, z, x, 3, z, Blocks.DARK_OAK_LOG);
        set(x + arm.getStepX(), 3, z + arm.getStepZ(), log(Blocks.DARK_OAK_LOG, arm.getAxis()));
        set(x + arm.getStepX(), 2, z + arm.getStepZ(), hung(light));
    }

    /** A roof of tiles over all from there to there, its eaves one further out, each step in from them half a block higher. */
    void roof(int fromX, int fromZ, int toX, int toZ, int y, int steps) {
        for (int x = fromX - 1; x <= toX + 1; x++) {
            for (int z = fromZ - 1; z <= toZ + 1; z++) {
                int in = Math.min(Math.min(x - fromX + 1, toX + 1 - x), Math.min(z - fromZ + 1, toZ + 1 - z)), high = Math.min(in, steps);
                if ((high & 1) == 0) {
                    set(x, y + high / 2, z, slab(ModBlocks.ROOF_TILE_SLAB.get(), false));
                    if (high > 0) {
                        set(x, y + high / 2 - 1, z, ModBlocks.ROOF_TILES.get());
                    }
                } else {
                    set(x, y + high / 2, z, ModBlocks.ROOF_TILES.get());
                }
            }
        }
    }

    /** Four white walls in a dark frame, with the first and the last block at their corners there, so high from this floor. */
    void walls(int fromX, int fromZ, int toX, int toZ, int floor, int high) {
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                boolean edgeX = x == fromX || x == toX, edgeZ = z == fromZ || z == toZ;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                int along = edgeX ? z - fromZ : x - fromX;
                for (int y = 0; y < high; y++) {
                    boolean frame = edgeX && edgeZ || along % 4 == 0 || y == high - 1;
                    set(x, floor + y, z, frame ? ModBlocks.BLACK_PLASTER.get() : ModBlocks.WHITE_PLASTER.get());
                }
            }
        }
    }
}
