package io.github.masteryoga1.bleach.world.gen;

import static io.github.masteryoga1.bleach.world.ReiokyuPlan.*;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Lays an island of the Soul King Palace: its rock, its ground and rim, its daises, and what stands on the front approach
 * and on Ichibē's mountain. Each is drawn from its own middle, every height from its own ground.
 */
final class Reiokyu {
    static final Block STONE = ModBlocks.REIOKYU_STONE.get(), TILES = ModBlocks.REIOKYU_TILES.get(),
            PILLAR = ModBlocks.REIOKYU_PILLAR.get(), CREST = ModBlocks.REIOKYU_CREST.get(),
            STAIRS = ModBlocks.REIOKYU_STONE_STAIRS.get(), SLAB = ModBlocks.REIOKYU_STONE_SLAB.get(),
            PLASTER = ModBlocks.WHITE_PLASTER.get(), ROOF = ModBlocks.ROOF_TILES.get(),
            ROOF_STAIRS = ModBlocks.ROOF_TILE_STAIRS.get(), AIR = Blocks.AIR;
    private static final BlockState LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true),
            NEEDLES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    /** The front approach's plain: a pillar or a tree in the middle of every square this wide. */
    private static final int PLAIN = 14;
    /** Where the great torii stands over the avenue, how far its posts stand from the axis, and how high it is. */
    private static final int TORII = 24, TORII_HALF = 9, TORII_HEIGHT = 17;

    private final Brush brush;
    private final Island island;

    private Reiokyu(Brush brush, Island island) {
        this.brush = brush;
        this.island = island;
    }

    /** Lays what of this island lies in this chunk. */
    static void draw(Brush brush, ChunkPos chunk, Island island) {
        Reiokyu here = new Reiokyu(brush, island);
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                if (island.holds(x, z)) {
                    here.column(x - island.x, z - island.z, x, z);
                }
            }
        }
        switch (island) {
            case APPROACH -> here.approach();
            case ICHIBE -> {
                here.mountain();
                ReiokyuHalls.dojo(brush.up(MOUNTAIN_UP));
            }
            case KIRINDEN -> ReiokyuHalls.kirinden(brush.turned(island.front()));
            case GATONDEN -> ReiokyuHalls.gatonden(brush.turned(island.front()));
            case HOODEN -> ReiokyuHalls.hooden(brush.turned(island.front()));
            case SENJUMARU -> ReiokyuHalls.senjumaru(brush.turned(island.front()));
            case GREAT_PALACE -> ReiokyuKeep.draw(brush, chunk);
            default -> { }
        }
        for (Dais dais : DAISES) {
            if (dais.on() == island) {
                here.dais(dais);
            }
        }
    }

    private void fill(int x, int y0, int y1, int z, Block block) {
        if (y0 <= y1) {
            brush.fill(x, y0, z, x, y1, z, block);
        }
    }

    // ---- Every island ----

    /** The rock under this column and the ground on it: x and z from the island's middle, and the world's. */
    private void column(int x, int z, int worldX, int worldZ) {
        double out = Math.hypot(x, z);
        int hangs = ReiokyuPlan.hangs(island, worldX, worldZ);
        for (int down = 4; down <= hangs; down++) {
            int vein = Math.floorMod(worldX * 5 + worldZ * 3 + (int) (Math.sin(down * 0.5) * 6.0) + down * 7, 19);
            brush.set(x, -1 - down, z, vein < 9 ? Blocks.CALCITE : vein < 15 ? Blocks.DIORITE : Blocks.STONE);
        }
        boolean rim = out >= island.radius - RIM, paved = rim || paves(x, z, worldX, worldZ);
        fill(x, -4, -2, z, paved ? STONE : Blocks.DIRT);
        brush.set(x, -1, z, !paved ? Blocks.GRASS_BLOCK : rim && out < island.radius - RIM + 1 ? STONE : TILES);
        if (out >= island.radius - 1) {
            // A low wall about the edge, a lantern on a post in it every so often.
            brush.set(x, 0, z, STONE);
            int part = Mth.floor((Math.atan2(z, x) / (Math.PI * 2.0) + 0.5) * 40.0);
            double next = (Math.atan2(z + (x > 0 ? 1 : -1), x) / (Math.PI * 2.0) + 0.5) * 40.0;
            if (part != Mth.floor(next)) {
                brush.set(x, 1, z, PILLAR);
                brush.set(x, 2, z, Blocks.LANTERN);
            }
        } else if (!paved) {
            int flower = Math.floorMod(worldX * 31 + worldZ * 57 + worldX * worldZ, 41);
            if (flower < 3) {
                brush.set(x, 0, z, flower == 0 ? Blocks.PINK_PETALS : flower == 1 ? Blocks.WHITE_TULIP : Blocks.SHORT_GRASS);
            }
        }
    }

    /** Whether this column of the island's ground is paved. */
    private boolean paves(int x, int z, int worldX, int worldZ) {
        if (island == Island.APPROACH) {
            return paved(x, z);
        }
        if (Math.hypot(x, z) < 11.0 || toDais(island, worldX, worldZ, island.y) < 5.5) {
            return true;
        }
        // A path from the dais to the middle.
        for (Dais dais : DAISES) {
            double toX = dais.block().getX() - island.x, toZ = dais.block().getZ() - island.z;
            if (dais.on() == island && dais.block().getY() == island.y - 1) {
                double along = Mth.clamp((x * toX + z * toZ) / (toX * toX + toZ * toZ), 0.0, 1.0);
                if (Math.hypot(x - toX * along, z - toZ * along) < 3.0) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A dais: its block in a round of tiles, with four posts about it. */
    private void dais(Dais dais) {
        int x = dais.block().getX() - island.x, y = dais.block().getY() - island.y, z = dais.block().getZ() - island.z;
        brush.disc(x, y, z, 5.3, 5.3, TILES);
        brush.disc(x, y, z, 2.3, 1.2, CREST);
        brush.disc(x, y, z, 1.5, 1.5, STONE);
        for (int side : new int[] {-3, 3}) {
            for (int other : new int[] {-3, 3}) {
                brush.fill(x + side, y + 1, z + other, x + side, y + 4, z + other, PILLAR);
                brush.set(x + side, y + 5, z + other, Blocks.LANTERN);
            }
        }
        brush.set(x, y, z, ModBlocks.REIOKYU_DAIS.get());
    }

    // ---- What is built with ----

    /** A roof hipped to all four sides over this box of columns, its eaves at y and two blocks past it, up to its ridge. */
    static void roof(Brush brush, int x0, int y, int z0, int x1, int z1) {
        roof(brush, x0, y, z0, x1, z1, Integer.MAX_VALUE);
    }

    /** One that is cut off flat after so many courses, for a smaller storey to stand on. */
    static void roof(Brush brush, int x0, int y, int z0, int x1, int z1, int most) {
        int ax = x0 - 2, az = z0 - 2, bx = x1 + 2, bz = z1 + 2, up = 0;
        for (; ax <= bx && az <= bz && up < most; ax++, az++, bx--, bz--, up++) {
            brush.fill(ax, y + up, az, bx, y + up, bz, ROOF);
            for (int x = ax + 1; x < bx; x++) {
                brush.stairs(x, y + up, az, ROOF_STAIRS, Direction.SOUTH, Half.BOTTOM);
                brush.stairs(x, y + up, bz, ROOF_STAIRS, Direction.NORTH, Half.BOTTOM);
            }
            for (int z = az + 1; z < bz; z++) {
                brush.stairs(ax, y + up, z, ROOF_STAIRS, Direction.EAST, Half.BOTTOM);
                brush.stairs(bx, y + up, z, ROOF_STAIRS, Direction.WEST, Half.BOTTOM);
            }
        }
        // Its corners turn up, and a golden ridge lies on it.
        for (int x : new int[] {x0 - 2, x1 + 2}) {
            for (int z : new int[] {z0 - 2, z1 + 2}) {
                brush.set(x, y + 1, z, Blocks.GOLD_BLOCK);
            }
        }
        if (up < most) {
            brush.fill(ax - 1, y + up, az - 1, bx + 1, y + up, bz + 1, Blocks.GOLD_BLOCK);
        }
    }

    /** A cherry tree in bloom. */
    static void cherry(Brush brush, int x, int y, int z, int tall) {
        for (int up = 0; up < 5; up++) {
            double wide = up == 0 ? 2.4 : up == 1 ? 3.7 : up == 2 ? 3.9 : up == 3 ? 3.0 : 1.8;
            blob(brush, x, y + tall - 3 + up, z, wide, LEAVES);
        }
        brush.fill(x, y, z, x, y + tall - 1, z, Blocks.CHERRY_LOG);
    }

    /** A pine, for the mountain. */
    static void pine(Brush brush, int x, int y, int z, int tall) {
        for (int up = 2; up <= tall; up++) {
            blob(brush, x, y + up, z, up == tall ? 0.8 : (up % 2 == 0 ? 1.3 : 0.4) + (tall - up) * 0.28, NEEDLES);
        }
        brush.fill(x, y, z, x, y + tall - 1, z, Blocks.SPRUCE_LOG);
    }

    private static void blob(Brush brush, int x, int y, int z, double radius, BlockState leaves) {
        int reach = Mth.ceil(radius);
        if (!brush.touches(x - reach, z - reach, x + reach, z + reach)) {
            return;
        }
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (Math.hypot(dx, dz) < radius) {
                    brush.set(x + dx, y, z + dz, leaves);
                }
            }
        }
    }

    // ---- The front approach ----

    private void approach() {
        plain();
        torii();
        stair();
        gatehouse();
    }

    /** The pillared plain: by turns a tall red pillar and a cherry tree, wherever no way lies. */
    private void plain() {
        for (int i = -5; i < 5; i++) {
            for (int j = -5; j < 5; j++) {
                int x = i * PLAIN + PLAIN / 2, z = j * PLAIN + PLAIN / 2;
                if (!brush.touches(x - 4, z - 4, x + 4, z + 4) || !island.holds(x + 9 * Integer.signum(x), z + 9 * Integer.signum(z))
                        || built(x, z, 3)) {
                    continue;
                }
                int tall = 11 + Math.floorMod(i * 7 + j * 5, 3) * 3;
                if (Math.floorMod(i + j, 2) == 0) {
                    brush.fill(x - 1, -1, z - 1, x + 2, -1, z + 2, STONE);
                    brush.fill(x - 1, 0, z - 1, x + 2, 0, z + 2, SLAB);
                    brush.fill(x, 0, z, x + 1, tall - 1, z + 1, PILLAR);
                    brush.fill(x, tall, z, x + 1, tall, z + 1, CREST);
                    brush.fill(x, tall + 1, z, x + 1, tall + 1, z + 1, SLAB);
                } else {
                    cherry(brush, x, 0, z, 6 + Math.floorMod(i * 3 + j, 3));
                }
            }
        }
    }

    /** Whether a way, a dais, the terrace or its stair lies within so many columns of this one. */
    private static boolean built(int x, int z, int near) {
        for (int dx = -near; dx <= near + 1; dx++) {
            for (int dz = -near; dz <= near + 1; dz++) {
                if (paved(x + dx, z + dz) || terrace(x + dx, z + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The great gate of two red posts and two beams over the avenue. */
    private void torii() {
        for (int side : new int[] {-TORII_HALF - 1, TORII_HALF}) {
            brush.fill(side - 1, -1, TORII - 1, side + 2, 0, TORII + 2, STONE);
            brush.fill(side, 0, TORII, side + 1, TORII_HEIGHT - 1, TORII + 1, PILLAR);
        }
        brush.fill(-TORII_HALF - 3, TORII_HEIGHT - 5, TORII, TORII_HALF + 3, TORII_HEIGHT - 4, TORII + 1, PILLAR.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        brush.fill(-TORII_HALF - 4, TORII_HEIGHT, TORII, TORII_HALF + 4, TORII_HEIGHT, TORII + 1, PILLAR.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        brush.fill(-TORII_HALF - 5, TORII_HEIGHT + 1, TORII - 1, TORII_HALF + 5, TORII_HEIGHT + 1, TORII + 2, ROOF);
        brush.fill(-TORII_HALF - 4, TORII_HEIGHT + 2, TORII, TORII_HALF + 4, TORII_HEIGHT + 2, TORII + 1, ROOF);
        for (int end : new int[] {-TORII_HALF - 6, TORII_HALF + 5}) {
            brush.fill(end, TORII_HEIGHT + 2, TORII - 1, end + 1, TORII_HEIGHT + 2, TORII + 2, Blocks.GOLD_BLOCK);
        }
        brush.fill(-1, TORII_HEIGHT - 3, TORII, 1, TORII_HEIGHT - 1, TORII + 1, CREST);
    }

    /** The great stair, a step to a block, and the terrace it leads up to. */
    private void stair() {
        for (int up = 0; up < TERRACE_UP; up++) {
            int z = STAIR_FOOT - up;
            brush.fill(-STAIR_HALF_WIDTH, 0, z, STAIR_HALF_WIDTH, up - 1, z, STONE);
            for (int x = -STAIR_HALF_WIDTH; x <= STAIR_HALF_WIDTH; x++) {
                brush.stairs(x, up, z, STAIRS, Direction.NORTH, Half.BOTTOM);
            }
            for (int x : new int[] {-STAIR_HALF_WIDTH - 1, STAIR_HALF_WIDTH + 1}) {
                brush.fill(x, 0, z, x, up + 1, z, STONE);
                if (up % 6 == 2) {
                    brush.fill(x, up + 2, z, x, up + 3, z, PILLAR);
                    brush.set(x, up + 4, z, Blocks.LANTERN);
                }
            }
        }
        for (int x = -TERRACE_HALF_WIDTH; x <= TERRACE_HALF_WIDTH; x++) {
            for (int z = STAIR_HEAD; z > -island.radius; z--) {
                if (!terrace(x, z)) {
                    continue;
                }
                boolean edge = !terrace(x - 1, z) || !terrace(x + 1, z) || !terrace(x, z - 1) || !terrace(x, z + 1);
                boolean post = edge && Math.floorMod(x, 6) == 0 && Math.floorMod(z, 4) == 0;
                fill(x, 0, TERRACE_UP - 2, z, post ? PILLAR : edge ? PLASTER : Blocks.DIORITE);
                brush.set(x, TERRACE_UP - 1, z, edge ? STONE : TILES);
                if (edge && !(z == STAIR_HEAD && Math.abs(x) <= STAIR_HALF_WIDTH)) {
                    brush.set(x, TERRACE_UP, z, STONE);
                    if (post) {
                        brush.set(x, TERRACE_UP + 1, z, Blocks.LANTERN);
                    }
                }
            }
        }
    }

    /** The gatehouse at the stair's head: six red posts, a beam with the crest over the way, and a roof. */
    private void gatehouse() {
        int near = STAIR_HEAD - 2, far = STAIR_HEAD - 5, floor = TERRACE_UP, tall = 9;
        for (int x : new int[] {-11, -5, 5, 11}) {
            brush.fill(x, floor, near, x, floor + tall - 1, near, PILLAR);
            brush.fill(x, floor, far, x, floor + tall - 1, far, PILLAR);
        }
        for (int side : new int[] {-1, 1}) {
            brush.fill(side * 6, floor, near - 1, side * 10, floor + tall - 1, near - 1, PLASTER);
            brush.fill(side * 6, floor, near - 1, side * 10, floor, near - 1, ModBlocks.BLACK_PLASTER.get());
        }
        brush.fill(-11, floor + tall, far, 11, floor + tall, near, TILES);
        brush.fill(-1, floor + tall - 1, near, 1, floor + tall - 1, near, CREST);
        for (int x : new int[] {-3, 3}) {
            hang(brush, x, floor + tall - 1, near - 1);
        }
        roof(brush, -11, floor + tall + 1, far, 11, near);
    }

    static void hang(Brush brush, int x, int y, int z) {
        brush.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ---- Ichibē's mountain ----

    /** Three round terraces of rock, each on the last, with pines on them, and a stair straight up their south side. */
    private void mountain() {
        for (int x = -MOUNTAIN[0]; x <= MOUNTAIN[0]; x++) {
            for (int z = -MOUNTAIN[0]; z <= MOUNTAIN[0]; z++) {
                int up = mountainUp(x, z);
                if (up == 0 || !brush.touches(x, z, x, z)) {
                    continue;
                }
                for (int y = 0; y < up - 1; y++) {
                    int vein = Math.floorMod(x * 5 + z * 3 + y * 7, 17);
                    brush.set(x, y, z, vein < 9 ? Blocks.STONE : vein < 14 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE);
                }
                brush.set(x, up - 1, z, up == MOUNTAIN_UP && Math.hypot(x, z) < MOUNTAIN[2] - 2 ? TILES : Blocks.GRASS_BLOCK);
            }
        }
        for (int up = 0; up < MOUNTAIN_UP; up++) {
            int z = MOUNTAIN[0] - up;
            for (int x = -4; x <= 4; x++) {
                if (Math.abs(x) == 4) {
                    brush.fill(x, 0, z, x, up + 1, z, STONE);
                    if (up % 8 == 3) {
                        brush.set(x, up + 2, z, Blocks.LANTERN);
                    }
                    continue;
                }
                brush.fill(x, 0, z, x, up - 1, z, STONE);
                brush.stairs(x, up, z, STAIRS, Direction.NORTH, Half.BOTTOM);
                brush.fill(x, up + 1, z, x, up + MOUNTAIN_STEP, z, AIR);
            }
        }
        for (int i = 0; i < 26; i++) {
            double angle = Math.PI * 2.0 * (i * 0.618), out = i % 2 == 0 ? 32.0 : 24.0;
            int x = (int) Math.round(Math.cos(angle) * out), z = (int) Math.round(Math.sin(angle) * out);
            if (Math.abs(x) > 8 || z < 0) {
                pine(brush, x, mountainUp(x, z), z, 7 + i % 4);
            }
        }
    }

    /** How high the mountain is on this column: 0 off it. */
    private static int mountainUp(int x, int z) {
        double out = Math.hypot(x, z) + Math.sin(x * 0.7) * 0.6 + Math.cos(z * 0.6) * 0.6;
        int up = 0;
        for (int radius : MOUNTAIN) {
            up += out < radius ? MOUNTAIN_STEP : 0;
        }
        return up;
    }
}
