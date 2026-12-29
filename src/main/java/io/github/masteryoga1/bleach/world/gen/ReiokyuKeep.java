package io.github.masteryoga1.bleach.world.gen;

import static io.github.masteryoga1.bleach.world.ReiokyuPlan.*;
import static io.github.masteryoga1.bleach.world.gen.Reiokyu.*;

import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The Great Palace: a round white keep of three stages, each under a skirt of dark tiles, its door to the north, where a
 * soul comes. Within is one hall as high as the two lower stages, and over its middle hangs the crystal that holds the Soul
 * King. Drawn column by column, every height from its island's ground.
 */
final class ReiokyuKeep {
    /** Each stage's radius, where its wall begins and where it ends; the skirt of roof over it reaches three blocks past it. */
    private static final int[][] STAGES = {{28, 0, 25}, {20, 31, 46}, {13, 52, 63}};
    /** How thick its walls are, the posts in them, and the half-width and height of its door. */
    private static final int WALL = 2, POSTS = 24, DOOR = 3, DOOR_HEIGHT = 10;
    /** The way between the lowest hall and the stage over it, and where the hall's ring of pillars stands. */
    private static final int WELL = 11, RING_OF_PILLARS = 18, PILLARS = 12;
    /** How steeply its roofs rise, and how high the last of them is. */
    private static final double SLOPE = 0.62, SPIRE = 1.5;

    private final Brush brush;

    private ReiokyuKeep(Brush brush) {
        this.brush = brush;
    }

    /** Lays what of it lies in this chunk. */
    static void draw(Brush brush, ChunkPos chunk) {
        ReiokyuKeep keep = new ReiokyuKeep(brush);
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                keep.column(x - Island.GREAT_PALACE.x, z - Island.GREAT_PALACE.z);
            }
        }
        keep.furnish();
    }

    private void fill(int x, int y0, int y1, int z, Block block) {
        if (y0 <= y1) {
            brush.fill(x, y0, z, x, y1, z, block);
        }
    }

    private void column(int x, int z) {
        int dz = z - KEEP_Z;
        double out = Math.hypot(x, dz);
        if (out >= STAGES[0][0] + 3) {
            return;
        }
        // How far along its ring this column lies from the nearest post's middle.
        double part = Math.PI * 2.0 / POSTS, turn = Math.atan2(dz, x);
        double post = Math.abs(Mth.positiveModulo(turn + part / 2.0, part) - part / 2.0) * out;
        if (out < STAGES[0][0]) {
            fill(x, 0, 0, z, AIR);
            brush.set(x, -1, z, Mth.floor(out) % 7 == 0 ? CREST : Mth.floor(out) % 7 == 1 ? STONE : TILES);
        }
        for (int i = 0; i < STAGES.length; i++) {
            stage(x, z, dz, out, post, STAGES[i][0], STAGES[i][1], STAGES[i][2], i);
        }
        hall(x, z, dz, out, turn);
        crystal(x, z, out);
    }

    private void stage(int x, int z, int dz, double out, double post, int radius, int from, int to, int stage) {
        if (out < radius && out >= radius - WALL) {
            boolean outer = out >= radius - 1.0, door = stage == 0 && dz < 0 && Math.abs(x) <= DOOR;
            for (int y = from; y < to; y++) {
                if (door && y < DOOR_HEIGHT) {
                    continue;
                }
                boolean window = post > part(radius) - 1.4 && y >= from + 6 && y < to - 6;
                Block block = outer && post < 0.75 ? PILLAR : y < from + 2 ? STONE : y >= to - 2 ? CREST
                        : window ? outer ? Blocks.WHITE_STAINED_GLASS : AIR : PLASTER;
                brush.set(x, y, z, block);
            }
            if (door) {
                fill(x, DOOR_HEIGHT, DOOR_HEIGHT + 1, z, CREST);
            }
        }
        // The skirt over it, from three blocks past its wall in to the next stage's, or the spire over the last.
        boolean last = stage == STAGES.length - 1;
        double in = last ? -1.0 : STAGES[stage + 1][0] - WALL, eaves = radius + 3.0;
        if (out < eaves && out >= in) {
            int up = to + Mth.floor((eaves - out) * (last ? SPIRE : SLOPE));
            fill(x, last ? up - 2 : up, up, z, post < 0.6 && out > in + WALL + 1 ? Blocks.GOLD_BLOCK : ROOF);
            // What lies between the roof and the wall's top, and the ceiling under it.
            if (out < radius) {
                fill(x, to, up - 1, z, out >= radius - WALL ? PLASTER : AIR);
            }
            if (last && out < 0.5) {
                fill(x, up + 1, up + 9, z, Blocks.GOLD_BLOCK);
                brush.set(x, up + 10, z, Blocks.END_ROD);
            }
        }
        if (last && out < radius - WALL) {
            fill(x, from - 1, from - 1, z, TILES);
        }
    }

    /** Half the way from one post to the next on a wall of this radius. */
    private static double part(int radius) {
        return Math.PI * radius / POSTS;
    }

    /** What stands in the hall: its ring of pillars, the lanterns between them, the ceiling about the well, and the steps in the middle. */
    private void hall(int x, int z, int dz, double out, double turn) {
        int top = STAGES[0][2];
        if (out < STAGES[0][0] - WALL && out >= WELL) {
            fill(x, top - 1, top - 1, z, out < WELL + 1 ? CREST : Blocks.SPRUCE_PLANKS);
        }
        double part = Math.PI * 2.0 / PILLARS, off = Math.abs(Mth.positiveModulo(turn, part) - part / 2.0) * out;
        if (Math.abs(out - RING_OF_PILLARS) < 1.3 && off < 1.3) {
            fill(x, 0, top - 2, z, PILLAR);
            fill(x, 0, 0, z, CREST);
        }
        if (out < 9.0) {
            brush.set(x, 0, z, out >= 8.0 ? STONE : TILES);
        }
        if (out < 7.0) {
            brush.set(x, 1, z, out >= 6.0 ? STONE : TILES);
        }
    }

    /** The crystal: a point above, a point below, clear within, and clear before the face of the one in it, to the north. */
    private void crystal(int x, int z, double out) {
        for (int y = CRYSTAL_Y - CRYSTAL_TALL; y <= CRYSTAL_Y + CRYSTAL_TALL; y++) {
            double wide = CRYSTAL_WIDE * (1.0 - Math.abs(y - CRYSTAL_Y) / (CRYSTAL_TALL + 1.0)) + 0.4;
            if (out < wide) {
                boolean shell = out >= wide - 1.2 || Math.abs(y - CRYSTAL_Y) > CRYSTAL_TALL - 3;
                boolean pane = z < KEEP_Z && Math.abs(x) <= 2 && Math.abs(y - CRYSTAL_Y) <= 5;
                brush.set(x, y, z, shell ? pane ? Blocks.GLASS : (x * 3 + y * 5 + z * 7 & 7) == 0 ? Blocks.WHITE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.LIGHT);
            }
        }
    }

    /** Lanterns in two rings under the ceiling, and cherry trees about the keep. */
    private void furnish() {
        int ceiling = STAGES[0][2] - 2;
        for (int i = 0; i < PILLARS; i++) {
            double angle = Math.PI * 2.0 * i / PILLARS;
            int x = (int) Math.round(Math.cos(angle) * 22.0), z = KEEP_Z + (int) Math.round(Math.sin(angle) * 22.0);
            brush.fill(x, ceiling - 5, z, x, ceiling, z, Blocks.CHAIN);
            hang(brush, x, ceiling - 6, z);
            x = (int) Math.round(Math.cos(angle) * 14.0);
            z = KEEP_Z + (int) Math.round(Math.sin(angle) * 14.0);
            brush.fill(x, ceiling - 1, z, x, ceiling, z, Blocks.CHAIN);
            hang(brush, x, ceiling - 2, z);
        }
        // Two rows of posts lead from the dais to the door.
        for (int side : new int[] {-1, 1}) {
            brush.fill(side * 6, 0, -31, side * 6, 4, -31, PILLAR);
            brush.set(side * 6, 5, -31, Blocks.LANTERN);
        }
        for (int i = 1; i < 10; i++) {
            double angle = -Math.PI / 2.0 + Math.PI * 2.0 * i / 10.0;
            cherry(brush, (int) Math.round(Math.cos(angle) * 37.0), 0, (int) Math.round(Math.sin(angle) * 37.0), 6 + i % 3);
        }
    }
}
