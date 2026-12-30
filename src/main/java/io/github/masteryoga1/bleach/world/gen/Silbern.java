package io.github.masteryoga1.bleach.world.gen;

import static io.github.masteryoga1.bleach.world.SilbernPlan.*;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

/** Lays Silbern as {@link SilbernPlan} has it, column by column, each from its own place alone; every height is from the city's ground. */
public final class Silbern {
    public static final ResourceKey<LootTable> TREASURY_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("chests/silbern_treasury"));
    private static final Block STONE = SchattenHouses.STONE, TILES = SchattenHouses.TILES, PILLAR = SchattenHouses.PILLAR,
            CREST = SchattenHouses.CREST, ICE = SchattenHouses.ROOF, BLUE = SchattenHouses.RIDGE, AIR = Blocks.AIR,
            GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS;
    /** How many spikes of ice stand about the lake, and how far each stands from the avenues at least. */
    private static final int SPIKES = 44, SPIKES_CLEAR = 13;
    /** How high the great cross hangs behind the throne, and the half-width of the wall it hangs on. */
    private static final int CROSS_UP = 17, SCREEN = 11, SCREEN_AT = 32;

    private final Brush brush;

    private Silbern(Brush brush) {
        this.brush = brush;
    }

    /** Lays what of the palace lies in this chunk. */
    static void draw(Brush brush, ChunkPos chunk) {
        if (!brush.touches(-SchattenPlan.PRECINCT, -SchattenPlan.PRECINCT, SchattenPlan.PRECINCT - 1, SchattenPlan.PRECINCT - 1)) {
            return;
        }
        Silbern palace = new Silbern(brush);
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                palace.column(x, z);
            }
        }
        palace.spikes();
        for (Chamber chamber : CHAMBERS) {
            palace.furnish(chamber);
        }
        palace.throne();
        palace.council();
        palace.treasury();
    }

    private void fill(int x, int y0, int y1, int z, Block block) {
        if (y0 <= y1) {
            brush.fill(x, y0, z, x, y1, z, block);
        }
    }

    // ---- Every column ----

    private void column(int x, int z) {
        double cx = x + 0.5, cz = z + 0.5, out = Math.hypot(cx, cz), axis = Math.min(Math.abs(cx), Math.abs(cz));
        boolean avenue = axis < SchattenPlan.AVENUE_HALF_WIDTH;
        if (out >= LAKE_OUTER) {
            return;
        }
        if (out >= LAKE_INNER) {
            // The avenues cross the ice on their own ground, between low walls.
            if (!avenue) {
                fill(x, -1, -1, z, (x * 7 + z * 13 & 15) < 5 ? BLUE : ICE);
            } else if (axis > SchattenPlan.AVENUE_HALF_WIDTH - 1) {
                fill(x, 0, 0, z, STONE);
                if (Math.floorMod((int) Math.floor(out), 4) == 1) {
                    fill(x, 1, 1, z, PILLAR);
                    brush.set(x, 2, z, Blocks.SOUL_LANTERN);
                }
            }
            return;
        }
        if (!avenue) {
            fill(x, -1, -1, z, Mth.floor(out) % 8 == 0 ? STONE : TILES);
        }
        curtain(x, z, out, axis);
        keep(x, z, cx, cz, out, axis);
        for (int tower = 0; tower < 8; tower++) {
            tower(x, z, cx - towerX(tower), cz - towerZ(tower), hasStairs(tower));
        }
        if (out < KEEP) {
            stages(x, z, cx, cz, out, axis);
        }
        for (Chamber chamber : CHAMBERS) {
            chamber(x, z, chamber);
        }
    }

    /** A wall's block at this height: ice has grown up it from the ground, higher here than there, and hangs from its top. */
    private static Block clad(int x, int y, int z, int top) {
        double wave = Math.sin(x * 0.45) + Math.sin(z * 0.37) + Math.sin((x - z) * 0.21);
        if (y < 5.0 + 3.0 * wave || y > top - 3.0 - 2.0 * wave) {
            return (x + y * 3 + z & 7) < 2 ? BLUE : ICE;
        }
        return STONE;
    }

    /** A clad wall from one height to another. */
    private void wall(int x, int y0, int y1, int z, int top) {
        for (int y = y0; y <= y1; y++) {
            brush.set(x, y, z, clad(x, y, z, top));
        }
    }

    /** Every other block of a rim so far out, about two blocks each. */
    private static boolean high(double cx, double cz, double out) {
        return Math.floorMod((int) Math.floor(Math.atan2(cz, cx) * out / 2.0), 2) == 0;
    }

    /** Half the way a pointed arch this wide at its foot and this high is open so far over its sill. */
    static double arch(int half, int height, int up) {
        return up >= height ? 0.0 : Math.min(half, (height - up) * 0.9);
    }

    private void curtain(int x, int z, double out, double axis) {
        if (out < CURTAIN_INNER || out >= CURTAIN_OUTER) {
            return;
        }
        boolean outer = out >= CURTAIN_OUTER - 1;
        for (int y = 0; y < CURTAIN_HEIGHT; y++) {
            if (axis >= arch(SchattenPlan.GATE_HALF_WIDTH, SchattenPlan.GATE_HEIGHT, y)) {
                brush.set(x, y, z, y == CURTAIN_HEIGHT - 4 ? TILES : outer ? clad(x, y, z, CURTAIN_HEIGHT) : STONE);
            }
        }
        if (axis < 1 && outer) {
            fill(x, SchattenPlan.GATE_HEIGHT + 1, SchattenPlan.GATE_HEIGHT + 2, z, CREST);
        }
        if (outer || out < CURTAIN_INNER + 1) {
            fill(x, CURTAIN_HEIGHT, CURTAIN_HEIGHT + (high(x + 0.5, z + 0.5, out) ? 1 : 0), z, STONE);
        }
    }

    /** The keep: its floor, wall, windows, doors, ceiling and roof, and the ring of pillars that bears it. */
    private void keep(int x, int z, double cx, double cz, double out, double axis) {
        if (out >= KEEP + 1.5) {
            return;
        }
        if (out >= KEEP) {
            // A ledge about its top, and icicles from that.
            fill(x, KEEP_ROOF - 1, KEEP_ROOF - 1, z, TILES);
            fill(x, KEEP_ROOF - 2 - Math.floorMod(x * 5 + z * 11, 4), KEEP_ROOF - 2, z, ICE);
            return;
        }
        fill(x, -1, -1, z, out < 6 || Mth.floor(out) % 9 == 0 ? STONE : TILES);
        fill(x, KEEP_ROOF - 2, KEEP_ROOF - 1, z, TILES);
        if (out >= KEEP_INNER) {
            double angle = Math.toDegrees(Math.atan2(Math.min(Math.abs(cx), Math.abs(cz)), Math.max(Math.abs(cx), Math.abs(cz))));
            boolean window = Math.abs(angle - 10.5) < 1.2 || Math.abs(angle - 35.0) < 1.2 || Math.abs(angle - 45.0) < 1.2;
            boolean south = cz > 0 && Math.abs(cx) < cz, north = cz < 0 && Math.abs(cx) < -cz;
            for (int y = 0; y < KEEP_ROOF - 2; y++) {
                double open = north ? 0.0 : south ? arch(5, 15, y) : arch(2, 7, y);
                if (axis >= open) {
                    brush.set(x, y, z, window && y >= 8 && y < 29 ? out >= KEEP_INNER + 1 && out < KEEP_INNER + 2 ? GLASS : AIR
                            : out >= KEEP - 1 ? clad(x, y, z, KEEP_ROOF) : y % 12 == 6 ? TILES : STONE);
                }
            }
            if (out >= KEEP - 1) {
                fill(x, KEEP_ROOF, KEEP_ROOF + (high(cx, cz, out) ? 1 : 0), z, STONE);
            }
            return;
        }
        // Sixteen pillars, each two blocks through, joined under the ceiling, but for the two that would hide the throne.
        double part = Math.PI / 8.0, off = (Mth.positiveModulo(Math.atan2(cz, cx), part) - part / 2.0) * out;
        if (Math.abs(out - 28.0) < 1.2 && !(cz < 0 && Math.abs(cx) < 14.0)) {
            if (Math.abs(off) < 1.2) {
                fill(x, 0, KEEP_ROOF - 3, z, PILLAR);
                fill(x, 0, 0, z, CREST);
            } else {
                int hang = Mth.floor(6.0 - Math.sqrt(Math.max(0.0, 36.0 - off * off)) + 1.5);
                fill(x, KEEP_ROOF - 2 - hang, KEEP_ROOF - 3, z, STONE);
            }
        }
        if (Math.abs(cx) < 3.0 && cz > -DAIS && cz < KEEP_INNER - 1) {
            fill(x, 0, 0, z, Math.abs(cx) < 2.0 ? Blocks.BLUE_CARPET : Blocks.LIGHT_BLUE_CARPET);
        }
        // Lanterns on long chains, in a ring.
        if (Math.abs(out - 17.0) < 0.5 && Math.abs(off) < 0.5 && cz > -DAIS + 2) {
            brush.fill(x, KEEP_ROOF - 12, z, x, KEEP_ROOF - 3, z, Blocks.CHAIN);
            SchattenHouses.hang(brush, x, KEEP_ROOF - 13, z);
        }
    }

    /** A tower by the keep, about its own middle: a shell with a cone of ice, and in two of them stairs from the hall to the roof. */
    private void tower(int x, int z, double dx, double dz, boolean stairs) {
        double out = Math.hypot(dx, dz);
        if (out >= TOWER + 1.5) {
            return;
        }
        if (out >= TOWER) {
            fill(x, TOWER_HEIGHT, TOWER_HEIGHT, z, TILES);
            fill(x, TOWER_HEIGHT - 1 - Math.floorMod(x * 5 + z * 11, 3), TOWER_HEIGHT - 1, z, ICE);
        } else if (out >= TOWER_INNER) {
            wall(x, 0, TOWER_HEIGHT - 1, z, TOWER_HEIGHT);
            fill(x, KEEP_ROOF + 8, KEEP_ROOF + 8, z, TILES);
            if (Math.min(Math.abs(dx), Math.abs(dz)) < 0.6) {
                fill(x, TOWER_HEIGHT - 9, TOWER_HEIGHT - 5, z, GLASS);
            }
            // Out of the hall, and on to the roof.
            if (stairs && dz > 0 && Math.abs(dx) < 1.6) {
                fill(x, 0, 3, z, AIR);
                fill(x, KEEP_ROOF, KEEP_ROOF + 3, z, AIR);
            }
        } else if (stairs) {
            fill(x, 0, KEEP_ROOF + 5, z, AIR);
            fill(x, KEEP_ROOF + 6, KEEP_ROOF + 6, z, TILES);
            stair(x, z, dx, dz, 0, KEEP_ROOF, 1.1);
        }
        // The cone.
        int from = TOWER_HEIGHT + 1, tall = 24;
        double top = (1.0 - out / (TOWER + 1.5)) * tall, under = top - 5.0;
        fill(x, from + Math.max(0, Mth.floor(under)), from + Mth.floor(top), z, Mth.floor(top) % 6 == 5 ? BLUE : ICE);
        if (out < 0.8) {
            fill(x, from + Mth.floor(top) + 1, from + tall + 1, z, BLUE);
        }
    }

    /** This column of a winding stair about its middle from one height to another, a pillar so far through at its heart. */
    private void stair(int x, int z, double dx, double dz, int from, int to, double heart) {
        if (Math.hypot(dx, dz) < heart) {
            fill(x, from, to + 3, z, PILLAR);
            return;
        }
        for (int turn = 0; turn * TURN < to - from + TURN; turn++) {
            int halves = Math.min(stepHalves(dx, dz, turn), 2 * (to - from));
            if (halves > 0 && turn * TURN < to - from) {
                int y = from + Math.floorDiv(halves - 1, 2);
                brush.set(x, y, z, halves % 2 == 0 ? STONE.defaultBlockState()
                        : SchattenHouses.SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
    }

    /** What stands on the keep's roof: the second stage with its three floors about a winding stair, the third, and the spire. */
    private void stages(int x, int z, double cx, double cz, double out, double axis) {
        if (out < SECOND + 1.5 && out >= SECOND) {
            fill(x, SECOND_TOP, SECOND_TOP, z, TILES);
            fill(x, SECOND_TOP - 1 - Math.floorMod(x * 3 + z * 7, 5), SECOND_TOP - 1, z, ICE);
        } else if (out < SECOND && out >= SECOND_INNER) {
            double part = Math.PI / 12.0, off = Math.abs(Mth.positiveModulo(Math.atan2(cz, cx), part) - part / 2.0) * out;
            for (int y = KEEP_ROOF; y < SECOND_TOP; y++) {
                boolean shell = out < SECOND - 1 && out >= SECOND_INNER + 1;
                boolean window = off < 1.0 && (y >= KEEP_ROOF + 7 && y < TREASURY - 3 || y >= TREASURY + 4 && y < LOOKOUT - 4)
                        || off < 2.4 && y >= LOOKOUT + 1 && y < SECOND_TOP - 4;
                if (y >= KEEP_ROOF + 5 || axis >= arch(2, 5, y - KEEP_ROOF)) {
                    brush.set(x, y, z, window ? shell ? GLASS : AIR : y == TREASURY - 1 || y == LOOKOUT - 1 ? TILES
                            : out >= SECOND - 1 ? clad(x, y - KEEP_ROOF, z, SECOND_TOP - KEEP_ROOF) : STONE);
                }
            }
        } else if (out < SECOND_INNER) {
            for (int floor : new int[] {TREASURY, LOOKOUT}) {
                fill(x, floor - 1, floor - 1, z, out < 7 ? STONE : TILES);
            }
            if (out < 5.0) {
                fill(x, KEEP_ROOF, LOOKOUT + 3, z, AIR);
                stair(x, z, cx, cz, KEEP_ROOF, LOOKOUT, 1.5);
            } else if (out < 6.0) {
                // A rail about the well, open where the stair comes by: north on the middle floor, south on the top one.
                if (!(cz < 0 && Math.abs(cx) < 2.0)) {
                    fill(x, TREASURY, TREASURY, z, PILLAR);
                }
                if (!(cz > 0 && Math.abs(cx) < 2.0)) {
                    fill(x, LOOKOUT, LOOKOUT, z, PILLAR);
                }
            }
            fill(x, SECOND_TOP - 1, SECOND_TOP - 1, z, TILES);
        }
        if (out < SECOND + 1.5) {
            // Its roof slopes in to the third stage.
            int slope = Mth.floor((SECOND + 1.5 - out) * 0.9);
            fill(x, SECOND_TOP, SECOND_TOP + Math.min(slope, 12), z, slope > 0 && slope <= 12 ? ICE : TILES);
        }
        if (out < THIRD && out >= THIRD - 3) {
            wall(x, SECOND_TOP, THIRD_TOP - 1, z, THIRD_TOP);
            // A cross of light on each of its four sides.
            if (axis < 1.0) {
                fill(x, SECOND_TOP + 14, THIRD_TOP - 6, z, Blocks.SEA_LANTERN);
            }
            if (axis < 5.0) {
                fill(x, THIRD_TOP - 13, THIRD_TOP - 12, z, Blocks.SEA_LANTERN);
            }
        }
        if (out < THIRD + 2) {
            if (out >= THIRD) {
                fill(x, THIRD_TOP - 1 - Math.floorMod(x * 3 + z * 7, 6), THIRD_TOP - 1, z, ICE);
            }
            fill(x, THIRD_TOP, THIRD_TOP, z, TILES);
            double top = (1.0 - out / (THIRD + 2.0)) * SPIRE;
            fill(x, THIRD_TOP + 1 + Math.max(0, Mth.floor(top - 6.0)), THIRD_TOP + 1 + Mth.floor(top), z, Mth.floor(top) % 9 >= 7 ? BLUE : ICE);
            if (out < 1.0) {
                fill(x, THIRD_TOP + SPIRE - 2, THIRD_TOP + SPIRE + 4, z, BLUE);
                brush.set(x, THIRD_TOP + SPIRE + 5, z, Blocks.END_ROD);
            }
        }
    }

    // ---- The chambers ----

    /** A round chamber's column: floor with a star of the crest's blue, wall, windows, door, four pillars, ceiling and spire. */
    private void chamber(int x, int z, Chamber chamber) {
        int dx = x - chamber.x(), dz = z - chamber.z();
        double out = Math.hypot(dx, dz);
        if (out >= CHAMBER + 1.5) {
            return;
        }
        Direction door = chamber.door();
        int to = dx * door.getStepX() + dz * door.getStepZ(), across = Math.abs(dx * door.getStepZ() + dz * door.getStepX());
        if (out >= CHAMBER) {
            fill(x, CHAMBER_HEIGHT + 2, CHAMBER_HEIGHT + 2, z, TILES);
            fill(x, CHAMBER_HEIGHT + 1 - Math.floorMod(x * 5 + z * 11, 4), CHAMBER_HEIGHT + 1, z, ICE);
        } else {
            fill(x, -1, -1, z, star(dx, dz, 9.0) ? BLUE : Math.abs(out - 11.0) < 0.6 ? STONE : TILES);
            if (out >= CHAMBER_INNER) {
                boolean window = Math.abs(dx) == Math.abs(dz) || to < 0 && across == 0 || to == 0;
                for (int y = 0; y < CHAMBER_HEIGHT; y++) {
                    if (to <= 0 || across >= arch(3, 8, y)) {
                        brush.set(x, y, z, window && y >= 5 && y < CHAMBER_HEIGHT - 4 ? GLASS
                                : out >= CHAMBER - 1 ? clad(x, y, z, CHAMBER_HEIGHT + 2) : STONE);
                    }
                }
            } else if (Math.abs(Math.abs(dx) - 8) <= 1 && Math.abs(Math.abs(dz) - 8) <= 1) {
                fill(x, 0, CHAMBER_HEIGHT - 1, z, PILLAR);
                fill(x, 0, 0, z, CREST);
            }
            fill(x, CHAMBER_HEIGHT, CHAMBER_HEIGHT + 1, z, TILES);
        }
        int tall = 34;
        double top = (1.0 - out / (CHAMBER + 1.5)) * tall;
        fill(x, CHAMBER_HEIGHT + 3 + Math.max(0, Mth.floor(top - 4.0)), CHAMBER_HEIGHT + 3 + Mth.floor(top), z,
                Mth.floor(top) % 8 >= 6 ? BLUE : ICE);
        if (out < 0.5) {
            fill(x, CHAMBER_HEIGHT + tall, CHAMBER_HEIGHT + tall + 6, z, BLUE);
            brush.set(x, CHAMBER_HEIGHT + tall + 7, z, Blocks.END_ROD);
        }
    }

    /** Whether this place lies in the Quincy's five-pointed star of this radius, a point of it to the north. */
    static boolean star(double dx, double dz, double radius) {
        double out = Math.hypot(dx, dz), part = Math.PI * 2.0 / 5.0;
        double off = Math.abs(Mth.positiveModulo(Math.atan2(dz, dx) + Math.PI / 2.0 + part / 2.0, part) - part / 2.0) / (part / 2.0);
        return out < radius * (1.0 - 0.62 * off);
    }

    private void furnish(Chamber chamber) {
        Direction in = chamber.door().getOpposite();
        int x = chamber.x(), z = chamber.z();
        // Four lanterns over the floor, and opposite the door its knight's seat.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int lx = x + side.getStepX() * 7, lz = z + side.getStepZ() * 7;
            brush.fill(lx, CHAMBER_HEIGHT - 7, lz, lx, CHAMBER_HEIGHT - 1, lz, Blocks.CHAIN);
            SchattenHouses.hang(brush, lx, CHAMBER_HEIGHT - 8, lz);
        }
        int sx = x + in.getStepX() * 14, sz = z + in.getStepZ() * 14;
        brush.fill(sx + in.getStepX(), 0, sz + in.getStepZ(), sx + in.getStepX(), 3, sz + in.getStepZ(), STONE);
        brush.set(sx + in.getStepX(), 3, sz + in.getStepZ(), CREST);
        brush.stairs(sx, 0, sz, SchattenHouses.STAIRS, in, Half.BOTTOM);
        for (Direction side : new Direction[] {in.getClockWise(), in.getCounterClockWise()}) {
            int px = sx + side.getStepX() * 2, pz = sz + side.getStepZ() * 2;
            brush.fill(px, 0, pz, px, 1, pz, PILLAR);
            brush.set(px, 2, pz, Blocks.SOUL_LANTERN);
        }
        // What tells whose it is, to either hand of the seat, in the order of the chambers; the others wait for theirs.
        int knight = CHAMBERS.indexOf(chamber);
        for (Direction side : new Direction[] {in.getClockWise(), in.getCounterClockWise()}) {
            int px = x + in.getStepX() * 12 + side.getStepX() * 6, pz = z + in.getStepZ() * 12 + side.getStepZ() * 6;
            switch (knight) {
                case 0 -> {
                    brush.set(px, 0, pz, STONE);
                    brush.set(px, 1, pz, Blocks.CAMPFIRE);
                }
                case 1 -> {
                    brush.set(px, 0, pz, STONE);
                    brush.set(px, 1, pz, Blocks.PINK_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true));
                }
                case 2 -> {
                    brush.fill(px, 0, pz, px, 2, pz, Blocks.BONE_BLOCK);
                    brush.set(px, 3, pz, Blocks.SKELETON_SKULL);
                }
                case 3 -> {
                    brush.fill(px, 0, pz, px, 1, pz, Blocks.RED_WOOL);
                    brush.set(px, 2, pz, Blocks.GOLD_BLOCK);
                }
                case 4 -> {
                    brush.fill(px, 0, pz, px, 1, pz, Blocks.WAXED_COPPER_BLOCK);
                    brush.set(px, 2, pz, Blocks.LIGHTNING_ROD);
                }
                case 5 -> {
                    brush.fill(px, 0, pz, px, 1, pz, Blocks.PURPUR_PILLAR);
                    brush.set(px, 2, pz, Blocks.POTTED_WITHER_ROSE);
                }
                case 6 -> {
                    // What is left of him when he imagines nothing: a brain in a case.
                    brush.set(px, 0, pz, Blocks.SMOOTH_STONE);
                    brush.set(px, 1, pz, Blocks.DEAD_BRAIN_CORAL_BLOCK);
                    brush.set(px, 2, pz, Blocks.GLASS);
                }
                case 7 -> {
                    // Fingers out of the floor.
                    brush.fill(px, 0, pz, px, 3, pz, Blocks.CALCITE);
                    brush.fill(px + side.getStepX(), 0, pz + side.getStepZ(), px + side.getStepX(), 2, pz + side.getStepZ(), Blocks.CALCITE);
                    brush.fill(px - side.getStepX(), 0, pz - side.getStepZ(), px - side.getStepX(), 1, pz - side.getStepZ(), Blocks.CALCITE);
                }
                default -> {
                }
            }
        }
    }

    // ---- The halls ----

    /** The dais at the north of the hall, the emperor's empty throne on it, and behind it the great cross on a wall of its own. */
    private void throne() {
        for (int step = 0; step < DAIS_STEPS; step++) {
            int front = -DAIS - 1 - step * DAIS_STEP, half = 13 - step * 2;
            brush.fill(-half, 0, -SCREEN_AT, half - 1, step, front, step == DAIS_STEPS - 1 ? TILES : STONE);
            for (int x = -half; x < half; x++) {
                brush.stairs(x, step, front, SchattenHouses.STAIRS, Direction.NORTH, Half.BOTTOM);
            }
        }
        int floor = DAIS_STEPS, seat = -DAIS - DAIS_STEPS * DAIS_STEP - 2;
        brush.fill(-2, floor, -DAIS - 2 * DAIS_STEP - 2, 1, floor, seat + 1, Blocks.BLUE_CARPET);
        brush.fill(-3, floor, seat - 1, 2, floor + 1, seat - 1, STONE);
        for (int x = -1; x <= 0; x++) {
            brush.stairs(x, floor, seat, SchattenHouses.STAIRS, Direction.NORTH, Half.BOTTOM);
            brush.fill(x, floor, seat - 1, x, floor + 6, seat - 1, PILLAR);
            brush.set(x, floor + 5, seat - 1, CREST);
            brush.set(x, floor + 7, seat - 1, Blocks.END_ROD);
        }
        for (int side : new int[] {-2, 1}) {
            brush.fill(side, floor, seat, side, floor, seat, STONE);
            brush.fill(side, floor, seat - 1, side, floor + 5, seat - 1, STONE);
        }
        for (int side : new int[] {-8, 7}) {
            brush.fill(side, floor, seat, side, floor + 3, seat, PILLAR);
            brush.set(side, floor + 4, seat, Blocks.SOUL_CAMPFIRE);
        }
        brush.set(CUP.getX(), floor, CUP.getZ(), PILLAR);
        brush.set(CUP.getX(), floor + 1, CUP.getZ(), ModBlocks.EMPERORS_CUP.get());
        // The cross: a star in a ring, of light behind blue glass.
        brush.fill(-SCREEN, 0, -SCREEN_AT - 1, SCREEN - 1, CROSS_UP + SCREEN + 1, -SCREEN_AT, STONE);
        for (int x = -SCREEN; x < SCREEN; x++) {
            for (int y = CROSS_UP - SCREEN; y < CROSS_UP + SCREEN; y++) {
                double dx = x + 0.5, dy = y + 0.5 - CROSS_UP, out = Math.hypot(dx, dy);
                if (star(dx, -dy, 9.6) || out >= 9.6 && out < 10.8) {
                    brush.set(x, y, -SCREEN_AT, GLASS);
                    brush.set(x, y, -SCREEN_AT - 1, Blocks.SEA_LANTERN);
                }
            }
        }
    }

    /** The second stage's lowest floor: the Sternritter's round table, open to its four sides, with their seats. */
    private void council() {
        for (int part = 0; part < 64; part++) {
            double angle = Math.PI * 2.0 * (part + 0.5) / 64.0;
            int x = Mth.floor(Math.cos(angle) * 13.0), z = Mth.floor(Math.sin(angle) * 13.0);
            if (Math.min(Math.abs(x + 0.5), Math.abs(z + 0.5)) > 2.0) {
                brush.set(x, KEEP_ROOF, z, SchattenHouses.SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            }
        }
        for (int seat = 0; seat < 16; seat++) {
            double angle = Math.PI * 2.0 * (seat + 0.5) / 16.0;
            int x = Mth.floor(Math.cos(angle) * 16.0), z = Mth.floor(Math.sin(angle) * 16.0);
            BlockState chair = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.getNearest(Math.cos(angle), 0.0, Math.sin(angle)));
            brush.set(x, KEEP_ROOF, z, chair);
        }
        for (int floor : new int[] {TREASURY, LOOKOUT, SECOND_TOP}) {
            for (int part = 0; part < 8; part++) {
                double angle = Math.PI * 2.0 * (part + 0.5) / 8.0;
                SchattenHouses.hang(brush, Mth.floor(Math.cos(angle) * 11.0), floor - 2, Mth.floor(Math.sin(angle) * 11.0));
            }
        }
    }

    /** The floor over it: shelves about the wall, and four chests on stands. */
    private void treasury() {
        for (int part = 0; part < 144; part++) {
            double angle = Math.PI * 2.0 * part / 144.0;
            int x = Mth.floor(Math.cos(angle) * 21.8), z = Mth.floor(Math.sin(angle) * 21.8);
            if (Math.min(Math.abs(x + 0.5), Math.abs(z + 0.5)) > 4.0) {
                brush.fill(x, TREASURY, z, x, TREASURY + 2, z, Blocks.BOOKSHELF);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX() * 19, z = side.getStepZ() * 19;
            brush.fill(x - 1, TREASURY, z - 1, x + 1, TREASURY, z + 1, SchattenHouses.SLAB.defaultBlockState());
            brush.set(x, TREASURY, z, CREST);
            brush.chest(x, TREASURY + 1, z, side.getOpposite(), TREASURY_LOOT, RandomSource.create(side.get2DDataValue() * 7919L + 17L).nextLong());
        }
    }

    // ---- The ice ----

    /** Spikes of ice about the lake, each leaning out from the palace. */
    private void spikes() {
        for (int i = 0; i < SPIKES; i++) {
            RandomSource random = RandomSource.create(Mth.getSeed(i, 53, i * 31));
            random.nextInt();
            double angle = Math.PI * 2.0 * (i + random.nextDouble() * 0.6) / SPIKES, out = LAKE_OUTER + 3 + random.nextDouble() * 10.0;
            double x = Math.cos(angle) * out, z = Math.sin(angle) * out, radius = 1.6 + random.nextDouble() * 2.2;
            int height = 9 + random.nextInt(20);
            double lean = 0.15 + random.nextDouble() * 0.2;
            if (Math.min(Math.abs(x), Math.abs(z)) < SPIKES_CLEAR) {
                continue;
            }
            for (int up = -1; up < height; up++) {
                brush.disc((int) Math.round(x + Math.cos(angle) * lean * up), up, (int) Math.round(z + Math.sin(angle) * lean * up),
                        Math.max(0.6, radius * (height - up) / height), 9.0, up > height * 2 / 3 || (i + up) % 9 == 0 ? BLUE : ICE);
            }
        }
    }
}
