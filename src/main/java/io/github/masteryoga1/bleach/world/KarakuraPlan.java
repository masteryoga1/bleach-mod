package io.github.masteryoga1.bleach.world;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Karakura Town's map: a square of {@link #SIZE} columns a side in terms of its own, x to the east and z to the south from its
 * north-west corner, y 0 the lowest block over its streets. Its river runs down the west side between two banks, the railway
 * down the east, and between them three roads each way cut it into blocks, each with what stands on it ({@link Lot}). About
 * it a strip {@link #MARGIN} columns wide runs from its level to the land's own.
 */
public final class KarakuraPlan {
    /** How many chunks a side the town is without its margin, and how many columns. */
    public static final int CHUNKS = 9, SIZE = CHUNKS * 16;
    /** How wide the strip about it is. */
    public static final int MARGIN = 16;
    /** The highest and lowest its own blocks reach over and under its streets. */
    public static final int TOP = 34, BOTTOM = -10;

    /** Where the bridge's street runs, south of its first column and north of its last, both in it. */
    public static final int MAIN_FROM = 70, MAIN_TO = 78;
    /** The first column east of the river's bank, the avenue's, the third road's and the railway's first. */
    public static final int RIVER_ROAD = 36, AVENUE = 79, STATION_ROAD = 126, RAILWAY = 133;
    /** The two lesser streets' first rows. */
    public static final int NORTH_STREET = 34, SOUTH_STREET = 108;
    /** The river's surface: its topmost block of water. */
    public static final int WATER = -6;

    /** The height of the ground's topmost block by the column, from the west edge to the river road. */
    private static final int[] BANKS = {1, 1, 1, 1, 0, -1, -2, -3, -5, -8, -8, -8, -8, -8, -8, -8, -5, -5, -5, -5, -5, -5, -5, -5,
            -5, -5, -5, -5, -4, -3, -2, -1, 0, 1, 1, 0};
    /** The first and last columns of the river's bed. */
    public static final int BED_FROM = 9, BED_TO = 15;

    /** What stands on a piece of the town's ground, its front to the south unless the lot is turned. */
    public enum Kind {
        PARK, SCHOOL, HOUSE, CLINIC, MART, APARTMENTS, BAKERY, ODD_JOBS, RAMEN, BOOKS, DOJO, HOSPITAL, SHRINE, OLD_HOSPITAL
    }

    /** One piece of ground, from its north-west corner, so wide and deep, its front to the north if turned. */
    public record Lot(Kind kind, int x, int z, int width, int depth, boolean turned) {
        /** Where this place, told in the lot's own terms, lies in the town's. */
        public BlockPos at(int x, int y, int z) {
            return turned ? new BlockPos(this.x + width - 1 - x, y, this.z + depth - 1 - z)
                    : new BlockPos(this.x + x, y, this.z + z);
        }
    }

    public static final List<Lot> LOTS = List.of(
            new Lot(Kind.PARK, 43, 0, 36, 34, false),
            new Lot(Kind.SCHOOL, 90, 0, 36, 34, false),
            new Lot(Kind.HOUSE, 43, 41, 12, 14, true),
            new Lot(Kind.HOUSE, 55, 41, 12, 14, true),
            new Lot(Kind.HOUSE, 67, 41, 12, 14, true),
            new Lot(Kind.CLINIC, 43, 56, 19, 14, false),
            new Lot(Kind.MART, 62, 56, 17, 14, false),
            new Lot(Kind.APARTMENTS, 90, 41, 24, 14, true),
            new Lot(Kind.HOUSE, 114, 41, 12, 14, true),
            new Lot(Kind.BAKERY, 90, 56, 9, 14, false),
            new Lot(Kind.ODD_JOBS, 99, 56, 9, 14, false),
            new Lot(Kind.RAMEN, 108, 56, 9, 14, false),
            new Lot(Kind.BOOKS, 117, 56, 9, 14, false),
            new Lot(Kind.DOJO, 43, 79, 12, 14, true),
            new Lot(Kind.HOUSE, 55, 79, 12, 14, true),
            new Lot(Kind.HOUSE, 67, 79, 12, 14, true),
            new Lot(Kind.HOUSE, 43, 94, 12, 14, false),
            new Lot(Kind.HOUSE, 55, 94, 12, 14, false),
            new Lot(Kind.HOUSE, 67, 94, 12, 14, false),
            new Lot(Kind.HOSPITAL, 90, 79, 36, 29, true),
            new Lot(Kind.SHRINE, 43, 115, 36, 29, true),
            new Lot(Kind.OLD_HOSPITAL, 90, 115, 36, 29, true));

    private KarakuraPlan() {
    }

    /** The one lot of this kind; the first where there are more. */
    public static Lot lot(Kind kind) {
        return LOTS.stream().filter(lot -> lot.kind() == kind).findFirst().orElseThrow();
    }

    /** Whether this column lies in the town itself, not its margin. */
    public static boolean inTown(int x, int z) {
        return x >= 0 && x < SIZE && z >= 0 && z < SIZE;
    }

    /** The height of the ground's topmost block at this column of the town: under the river its bed, under the bridge the bank. */
    public static int ground(int x, int z) {
        if (x >= BANKS.length || z >= MAIN_FROM && z <= MAIN_TO && (x < 8 || x > 30)) {
            return -1;
        }
        return BANKS[x];
    }

    /** The height the margin sets out from beside this column of the town's edge: over the river's ends, the bank's. */
    public static int edge(int x, int z) {
        return x < BANKS.length && (z == 0 || z == SIZE - 1) ? 1 : ground(x, z);
    }

    /** How far out of the town this column of the margin lies: 1 beside it, {@link #MARGIN} at its outer edge, 0 in the town. */
    public static int out(int x, int z) {
        return Math.max(0, Math.max(Math.max(-x, x - SIZE + 1), Math.max(-z, z - SIZE + 1)));
    }

    /** The town and its margin about this corner, over the whole height it may change. */
    public static BoundingBox box(BlockPos corner, int minY, int maxY) {
        return new BoundingBox(corner.getX() - MARGIN, minY, corner.getZ() - MARGIN,
                corner.getX() + SIZE + MARGIN - 1, maxY, corner.getZ() + SIZE + MARGIN - 1);
    }

    /** The chunks it covers with its margin about this corner, which is a chunk's. */
    public static List<ChunkPos> chunks(BlockPos corner) {
        int x = corner.getX() >> 4, z = corner.getZ() >> 4;
        return ChunkPos.rangeClosed(new ChunkPos(x - 1, z - 1), new ChunkPos(x + CHUNKS, z + CHUNKS)).toList();
    }
}
