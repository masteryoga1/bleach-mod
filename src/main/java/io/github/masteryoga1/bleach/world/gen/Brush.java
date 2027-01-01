package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.block.FridgeBlock;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Paints a building into one chunk of the world as it is made: whoever draws it draws the whole of it, the same in each
 * chunk it reaches into, and only what lies in this chunk is laid. It draws in a square of ground's own terms: x and z from
 * its north-west corner, y from its height, the whole of it turned as asked.
 */
public final class Brush {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final WorldGenLevel level;
    private final ChunkPos chunk;
    private final int x, y, z, width, depth;
    private final Rotation rotation;
    /** Where it laid a block that takes its shape from those about it in a chunk already made; shared by all drawn from one. */
    private final LongSet shaped;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    private Brush(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, int width, int depth, Rotation rotation,
                  LongSet shaped) {
        this.level = level;
        this.chunk = chunk;
        this.x = x;
        this.y = y;
        this.z = z;
        this.width = width;
        this.depth = depth;
        this.rotation = rotation;
        this.shaped = shaped;
    }

    /** One that draws in the world's own x and z, and y from this height. */
    public static Brush of(WorldGenLevel level, ChunkPos chunk, int height) {
        return of(level, chunk, 0, height, 0);
    }

    /** One that draws in terms of its own, from this corner of the world. */
    public static Brush of(WorldGenLevel level, ChunkPos chunk, int x, int height, int z) {
        return new Brush(level, chunk, x, height, z, 0, 0, Rotation.NONE, new LongOpenHashSet());
    }

    /** One for the same chunk that draws in the terms of this square of the world, turned so about its middle. */
    public Brush at(int x, int z, int size, Rotation rotation) {
        return new Brush(level, chunk, x, y, z, size, size, rotation, shaped);
    }

    /**
     * One that draws in the terms of this oblong of what this one draws in, so wide and deep there: turned a half turn or not
     * at all, about its middle. Only for one that is not turned itself.
     */
    public Brush lot(int x, int z, int width, int depth, boolean turned) {
        return new Brush(level, chunk, this.x + x, y, this.z + z, width, depth, turned ? Rotation.CLOCKWISE_180 : Rotation.NONE,
                shaped);
    }

    /** This one, drawing from so much higher. */
    public Brush up(int by) {
        return new Brush(level, chunk, x, y + by, z, width, depth, rotation, shaped);
    }

    /** This one, drawing turned so about the middle of its square. */
    public Brush turned(Rotation rotation) {
        return new Brush(level, chunk, x, y, z, width, depth, this.rotation.getRotated(rotation), shaped);
    }

    private int worldX(int x, int z) {
        return this.x + switch (rotation) {
            case NONE -> x;
            case CLOCKWISE_90 -> depth - 1 - z;
            case CLOCKWISE_180 -> width - 1 - x;
            case COUNTERCLOCKWISE_90 -> z;
        };
    }

    private int worldZ(int x, int z) {
        return this.z + switch (rotation) {
            case NONE -> z;
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> depth - 1 - z;
            case COUNTERCLOCKWISE_90 -> width - 1 - x;
        };
    }

    /** Whether any of this box of columns, corner to corner, lies in the chunk. */
    public boolean touches(int x0, int z0, int x1, int z1) {
        int ax = worldX(x0, z0), az = worldZ(x0, z0), bx = worldX(x1, z1), bz = worldZ(x1, z1);
        return Math.min(ax, bx) <= chunk.getMaxBlockX() && Math.max(ax, bx) >= chunk.getMinBlockX()
                && Math.min(az, bz) <= chunk.getMaxBlockZ() && Math.max(az, bz) >= chunk.getMinBlockZ();
    }

    public void set(int x, int y, int z, BlockState state) {
        lay(worldX(x, z), this.y + y, worldZ(x, z), state.rotate(rotation));
    }

    public void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    /** Fills the box between these two corners, both in it. */
    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        int ax = worldX(x0, z0), az = worldZ(x0, z0), bx = worldX(x1, z1), bz = worldZ(x1, z1);
        int minX = Math.max(Math.min(ax, bx), chunk.getMinBlockX()), maxX = Math.min(Math.max(ax, bx), chunk.getMaxBlockX());
        int minZ = Math.max(Math.min(az, bz), chunk.getMinBlockZ()), maxZ = Math.min(Math.max(az, bz), chunk.getMaxBlockZ());
        BlockState turned = state.rotate(rotation);
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                for (int cy = y0; cy <= y1; cy++) {
                    lay(cx, y + cy, cz, turned);
                }
            }
        }
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    /** The four walls of this box, with neither floor nor ceiling. */
    public void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z0, block);
        fill(x0, y0, z1, x1, y1, z1, block);
        fill(x0, y0, z0, x0, y1, z1, block);
        fill(x1, y0, z0, x1, y1, z1, block);
    }

    /** One course of a disc about the middle of this column, or of its rim so thick; whatever lies in the chunk of it. */
    public void disc(int x, int y, int z, double radius, double thick, Block block) {
        int reach = Mth.ceil(radius);
        if (!touches(x - reach, z - reach, x + reach, z + reach)) {
            return;
        }
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double out = Math.sqrt(dx * dx + dz * dz);
                if (out < radius && out >= radius - thick) {
                    set(x + dx, y, z + dz, block);
                }
            }
        }
    }

    /** A cone of so many courses, from this radius to a point: a shell, as nobody looks in. */
    public void cone(int x, int y, int z, double radius, int height, Block block) {
        for (int up = 0; up < height; up++) {
            double at = radius * (height - up) / height;
            disc(x, y + up, z, Math.max(at, 0.5), Math.max(2.0, radius / height + 1.5), block);
        }
    }

    // ---- Furniture ----

    /** A door of these two halves, its outer side to the way it faces from. */
    public void door(int x, int y, int z, Block door, Direction facing) {
        BlockState lower = door.defaultBlockState().setValue(DoorBlock.FACING, facing);
        set(x, y, z, lower);
        set(x, y + 1, z, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** A bed whose head lies this way from its foot. */
    public void bed(int x, int y, int z, Block bed, Direction head) {
        BlockState foot = bed.defaultBlockState().setValue(BedBlock.FACING, head);
        set(x, y, z, foot);
        set(x + head.getStepX(), y, z + head.getStepZ(), foot.setValue(BedBlock.PART, BedPart.HEAD));
    }

    public void stairs(int x, int y, int z, Block stairs, Direction facing, Half half) {
        set(x, y, z, stairs.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half));
    }

    /** A ladder up from y0 to y1, both in it, against the wall it faces away from. */
    public void ladder(int x, int y0, int y1, int z, Direction facing) {
        fill(x, y0, z, x, y1, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing));
    }

    /** A chest that is filled from this table as it is first opened. */
    public void chest(int x, int y, int z, Direction facing, ResourceKey<LootTable> table, long seed) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        stock(x, y, z, table, seed);
    }

    /** A fridge, both its halves, that is filled from this table as it is first opened or cooked from. */
    public void fridge(int x, int y, int z, Direction facing, ResourceKey<LootTable> table, long seed) {
        BlockState lower = facing(ModBlocks.FRIDGE.get(), facing);
        set(x, y, z, lower);
        set(x, y + 1, z, lower.setValue(FridgeBlock.HALF, DoubleBlockHalf.UPPER));
        // All is in the lower half: a chunk being made would look for more in the upper one, and complain.
        pos.set(worldX(x, z), this.y + y + 1, worldZ(x, z));
        if (chunk.equals(new ChunkPos(pos))) {
            level.getChunk(pos).removeBlockEntity(pos);
        }
        stock(x, y, z, table, seed);
    }

    /** A stove, a counter or another thing with a front, turned this way. */
    public static BlockState facing(Block block, Direction facing) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    private void stock(int x, int y, int z, ResourceKey<LootTable> table, long seed) {
        pos.set(worldX(x, z), this.y + y, worldZ(x, z));
        if (chunk.equals(new ChunkPos(pos)) && level.getBlockEntity(pos) instanceof RandomizableContainer container) {
            container.setLootTable(table, seed);
        }
    }

    /** A sign on the wall it faces away from, with these lines, that nobody can write over. */
    public void sign(int x, int y, int z, Block sign, Direction facing, DyeColor colour, boolean glows, Component... lines) {
        set(x, y, z, sign.defaultBlockState().setValue(WallSignBlock.FACING, facing));
        pos.set(worldX(x, z), this.y + y, worldZ(x, z));
        if (chunk.equals(new ChunkPos(pos)) && level.getBlockEntity(pos) instanceof SignBlockEntity at) {
            SignText text = new SignText().setColor(colour).setHasGlowingText(glows);
            for (int line = 0; line < lines.length; line++) {
                text = text.setMessage(line, lines[line]);
            }
            at.setText(text, true);
            at.setWaxed(true);
        }
    }

    private void lay(int x, int y, int z, BlockState state) {
        if (x < chunk.getMinBlockX() || x > chunk.getMaxBlockX() || z < chunk.getMinBlockZ() || z > chunk.getMaxBlockZ()) {
            return;
        }
        level.setBlock(pos.set(x, y, z), state, FLAGS);
        // Panes, stairs and walls take their shape from what is about them once all of that is laid.
        Block block = state.getBlock();
        if (block instanceof CrossCollisionBlock || block instanceof StairBlock || block instanceof WallBlock) {
            ChunkAccess at = level.getChunk(pos);
            if (at instanceof ProtoChunk) {
                at.markPosForPostprocessing(pos.immutable());
            } else {
                shaped.add(pos.asLong());
            }
        }
    }

    /**
     * In a chunk already made, gives each pane, stair and wall laid the shape that what is about it now asks for. A chunk
     * being made does so by itself as it is finished.
     */
    public void join() {
        for (long at : shaped) {
            shape(level, pos.set(at));
        }
    }

    /** Gives a pane, stair or wall here the shape that what is about it asks for; anything else is let be. */
    public static void shape(WorldGenLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof StairBlock
                || state.getBlock() instanceof WallBlock) {
            BlockState now = Block.updateFromNeighbourShapes(state, level, at);
            if (now != state) {
                level.setBlock(at, now, FLAGS);
            }
        }
    }
}
