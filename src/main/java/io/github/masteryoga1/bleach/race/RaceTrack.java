package io.github.masteryoga1.bleach.race;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/**
 * The race tracks, each a round course over nothing in Yukio's world, far from his stages: where its rings are, which both sides
 * know, and every block of it ({@link #plan}). The first ring is the gate that a race starts and each lap ends at; whoever goes
 * through all of them in turn, {@link #LAPS} times round, is done. All is written from the middle of a track, whose height is 0.
 */
public enum RaceTrack {
    /** Over the roofs of Seireitei: wide rings, and gaps that a good jump or one step crosses. */
    ROOFS(3.0, 120, 90, 68) {
        /** Each house: its middle, how far it goes from that to the east and west and to the north and south, and where its ridge is. */
        private static final int[][] HOUSES = {{-8, -36, 6, 5, 1}, {10, -33, 6, 5, 3}, {29, -37, 6, 5, 2}, {50, -33, 7, 8, 4}, {54, -11, 5, 6, 6}, {50, 12, 6, 6, 9},
                {46, 35, 8, 7, 2}, {25, 38, 7, 5, 4}, {-24, 33, 7, 6, 7}, {-49, 30, 8, 8, 4}, {-55, 7, 5, 6, 7}, {-50, -14, 6, 6, 3}, {-47, -33, 6, 6, 2}};

        @Override
        void rings(List<Ring> rings) {
            gate(rings, -22, 0, -36);
            ring(rings, 1.5, 3.8, -34.5, -8, 1, -36);
            ring(rings, 29, 4.0, -37, 29, 2, -37);
            ring(rings, 50, 6.0, -32, 50, 4, -33);
            ring(rings, 52.5, 7.0, -20.5, 50, 4, -28);
            ring(rings, 50, 11.0, 12, 50, 9, 12);
            ring(rings, 48, 8.0, 23.5, 50, 9, 12);
            ring(rings, 25, 6.0, 38, 25, 4, 38);
            ring(rings, 0, 7.0, 36, 0, 5, 36);
            ring(rings, -36, 8.0, 31.5, -24, 7, 33);
            ring(rings, -55, 9.0, 7, -55, 7, 7);
            ring(rings, -52.5, 6.5, -4, -55, 7, 7);
        }

        @Override
        void lay(RacePlan plan) {
            deck(plan, -22, 0, -36, block(ModBlocks.WHITE_PLASTER.get()), block(ModBlocks.BLACK_PLASTER.get()));
            for (int[] house : HOUSES) {
                house(plan, house[0], house[1], house[2], house[3], house[4], 5);
            }
            // The top of a long wall, between two of them.
            for (int x = -12; x <= 12; x++) {
                for (int z = 35; z <= 37; z++) {
                    plan.set(x, 4, z, block(ModBlocks.ROOF_TILES.get()));
                    for (int y = 3; y > -6; y--) {
                        put(plan, x, y, z, 3 - y, 5, block(y == 3 || (x + 12) % 6 == 0 ? ModBlocks.BLACK_PLASTER.get() : ModBlocks.WHITE_PLASTER.get()));
                    }
                }
            }
            // The white tower in the middle, which is seen from everywhere.
            for (int floor = 0; floor < 5; floor++) {
                int half = 9 - floor;
                house(plan, 0, 0, half, half, 10 + floor * 8, 5);
            }
        }

        /** A white house with a dark frame, a tiled roof that falls half a block at each step from its ridge, and lit windows. */
        private static void house(RacePlan plan, int atX, int atZ, int halfX, int halfZ, int top, int walls) {
            BlockState tiles = block(ModBlocks.ROOF_TILES.get()), slab = block(ModBlocks.ROOF_TILE_SLAB.get()), white = block(ModBlocks.WHITE_PLASTER.get()),
                    black = block(ModBlocks.BLACK_PLASTER.get()), window = block(Blocks.OCHRE_FROGLIGHT);
            for (int x = -halfX; x <= halfX; x++) {
                for (int z = -halfZ; z <= halfZ; z++) {
                    int in = Math.min(halfX - Math.abs(x), halfZ - Math.abs(z)), high = 2 * top - 4 + Math.min(in, 4), over = high >> 1;
                    if ((high & 1) == 1) {
                        plan.set(atX + x, over, atZ + z, slab);
                    }
                    plan.set(atX + x, over - 1, atZ + z, tiles);
                    if (in == 2) {
                        boolean corner = halfX - Math.abs(x) == 2 && halfZ - Math.abs(z) == 2;
                        int along = halfX - Math.abs(x) == 2 ? z : x;
                        for (int y = over - 2; y > top - 4 - walls - 7; y--) {
                            int down = top - 4 - y;
                            put(plan, atX + x, y, atZ + z, down, walls, corner || down < 0 || down == walls ? black
                                    : (down == 1 || down == 2) && Math.floorMod(along, 3) == 1 ? window : white);
                        }
                    }
                }
            }
        }
    },
    /** Over the white sands of Hueco Mundo: round its pillars, over its chasms, and through what is left of its arches. */
    DUNES(2.6, 140, 102, 78) {
        private static final double LONG = 54.0, SHORT = 38.0, WIDE = 8.0;
        /** Where the sand is broken off, in degrees round from the gate. */
        private static final double[][] CHASMS = {{63, 74}, {129, 141}, {205, 217}, {290, 301}};
        /** Each ring: how far round, how far out of the middle of the way, and how high over the sand. */
        private static final double[][] RINGS = {{16, 4.5, 2}, {34, -4.5, 2}, {52, 4, 2}, {68.5, 0, 4.5}, {92, -4.5, 2}, {112, 4.5, 2}, {135, 0, 3.5}, {157, 0, 8}, {180, -4.5, 2},
                {210.5, 0, 4}, {236, 4.5, 2}, {262, 0, 8}, {296, 0, 3.5}, {328, -3, 2}};
        /** Each pillar that stands in the way: how far round, how far out, and how high. */
        private static final int[][] PILLARS = {{25, 0, 11}, {43, 0, 8}, {81, 3, 13}, {102, 0, 9}, {121, -4, 12}, {169, 1, 10}, {189, 4, 13}, {225, 0, 9}, {246, -3, 12}, {277, 4, 8},
                {314, 1, 11}, {340, 5, 7}};

        @Override
        void rings(List<Ring> rings) {
            gate(rings, 0, 3, -38);
            for (double[] each : RINGS) {
                double before = each[0];
                for (double[] chasm : CHASMS) {
                    before = each[0] > chasm[0] && each[0] < chasm[1] ? chasm[0] - 5.0 : before;
                }
                Vec3 at = along(each[0], each[1]), back = along(before, before == each[0] ? each[1] : 0.0);
                ring(rings, at.x, ground(each[0]) + each[2], at.z, back.x, ground(before) + 1.0, back.z);
            }
        }

        /** The place so far round and so far out of the middle of the way. */
        private static Vec3 along(double round, double out) {
            double sin = Math.sin(Math.toRadians(round)), cos = -Math.cos(Math.toRadians(round));
            return new Vec3(LONG * sin, 0.0, SHORT * cos).add(new Vec3(sin / LONG, 0.0, cos / SHORT).normalize().scale(out));
        }

        /** How high the sand is there in the middle of the way: level about the gate, and in long waves elsewhere. */
        private static double ground(double round) {
            double off = Math.min(round, 360.0 - round), wave = 3.0 + 3.0 * Math.sin(Math.toRadians(2.0 * round + 30.0)) + 1.4 * Math.sin(Math.toRadians(5.0 * round));
            return Mth.lerp(Mth.smoothstep(Mth.clamp((off - 16.0) / 18.0, 0.0, 1.0)), 3.0, wave);
        }

        @Override
        void lay(RacePlan plan) {
            BlockState sand = block(ModBlocks.WHITE_SAND.get()), stone = block(ModBlocks.WHITE_SANDSTONE.get()), half = block(Blocks.SMOOTH_QUARTZ_SLAB);
            for (int x = -66; x <= 66; x++) {
                for (int z = -50; z <= 50; z++) {
                    double round = Math.toDegrees(Math.atan2(x / LONG, -z / SHORT)), from = Math.sqrt(x * x / (LONG * LONG) + z * z / (SHORT * SHORT));
                    round = round < 0.0 ? round + 360.0 : round;
                    double out = (from - 1.0) * along(round, 0.0).length(), wide = WIDE + 1.3 * Math.sin(Math.toRadians(7.0 * round)), share = Math.abs(out) / wide;
                    if (share > 1.0 || broken(round + 1.3 * Math.sin(out * 0.9))) {
                        continue;
                    }
                    int high = (int) Math.round(2.0 * (ground(round) - 1.3 * share * share + 0.35 * Math.sin(x * 0.35) * Math.cos(z * 0.3))), over = high >> 1;
                    if ((high & 1) == 1) {
                        plan.set(x, over, z, half);
                    }
                    int deep = (int) Math.round(3.0 + 5.0 * (1.0 - share * share)) + (grain(x, 0, z) >> 2);
                    for (int down = 1; down <= deep; down++) {
                        plan.set(x, over - down, z, down == 1 ? sand : stone);
                    }
                }
            }
            for (int[] each : PILLARS) {
                Vec3 at = along(each[0], each[1]);
                pillar(plan, Mth.floor(at.x), Mth.floor(at.z), (int) ground(each[0]), each[2]);
            }
            // What is left of an arch on both sides of each ring that hangs high.
            for (double[] each : RINGS) {
                if (each[2] > 6.0) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 at = along(each[0], side * 6.0);
                        pillar(plan, Mth.floor(at.x), Mth.floor(at.z), (int) ground(each[0]), side < 0 ? 15 : 12);
                    }
                }
            }
            deck(plan, 0, 3, -38, block(ModBlocks.LAS_NOCHES_TILES.get()), block(ModBlocks.LAS_NOCHES_STONE.get()));
            moon(plan);
        }

        private static boolean broken(double round) {
            for (double[] chasm : CHASMS) {
                if (round > chasm[0] && round < chasm[1]) {
                    return true;
                }
            }
            return false;
        }

        /** A round pillar of quartz, broken off aslant, with a collar near its foot. */
        private static void pillar(RacePlan plan, int atX, int atZ, int foot, int high) {
            BlockState quartz = block(ModBlocks.HUECO_QUARTZ.get()), bricks = block(ModBlocks.HUECO_QUARTZ_BRICKS.get());
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    int off = x * x + z * z;
                    int top = off <= 2 ? foot + high + (grain(atX + x, 1, atZ + z) >> 3) + x : off <= 5 ? foot + 1 : foot - 4;
                    for (int y = foot - 3; y < top; y++) {
                        plan.set(atX + x, y, atZ + z, off > 2 || y == foot + high - 3 ? bricks : quartz);
                    }
                }
            }
        }

        /** The thin moon of that world, over the middle. */
        private static void moon(RacePlan plan) {
            for (int x = -11; x <= 11; x++) {
                for (int y = -11; y <= 11; y++) {
                    if (x * x + y * y <= 121 && (x - 4) * (x - 4) + (y - 2) * (y - 2) > 90) {
                        plan.set(x, 36 + y, 0, block(Blocks.PEARLESCENT_FROGLIGHT));
                    }
                }
            }
        }
    },
    /** From roof to roof of a town's towers at night, up and up and then down: small rings, and gaps that want a jump and a step. */
    TOWERS(2.2, 130, 92, 67) {
        /** Each tower: its middle, half its width, and how high its roof is. */
        private static final int[][] STAND = {{7, -44, 3, 3}, {23, -41, 3, 7}, {40, -36, 3, 11}, {52, -22, 3, 15}, {55, -5, 3, 19}, {50, 12, 4, 22}, {37, 29, 5, 6}, {19, 37, 4, 5},
                {2, 44, 3, 9}, {-15, 42, 3, 5}, {-33, 36, 4, 8}, {-46, 21, 3, 12}, {-51, 4, 3, 15}, {-48, -15, 4, 10}, {-38, -32, 4, 4}};
        private static final Block[] GLOWS = {Blocks.CYAN_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE};

        @Override
        void rings(List<Ring> rings) {
            gate(rings, -10, 0, -44);
            over(rings, 0, 2.0);
            between(rings, 0, 1, 2.6);
            over(rings, 2, 2.0);
            over(rings, 3, 2.0);
            between(rings, 3, 4, 2.6);
            over(rings, 5, 3.6);
            over(rings, 6, 2.0);
            over(rings, 7, 2.0);
            between(rings, 7, 8, 2.6);
            over(rings, 9, 2.0);
            between(rings, 9, 10, 2.6);
            over(rings, 11, 2.0);
            between(rings, 11, 12, 2.6);
            over(rings, 13, 3.6);
            between(rings, 13, 14, 2.4);
        }

        /** A ring so high over this tower's roof. */
        private void over(List<Ring> rings, int tower, double up) {
            int[] at = STAND[tower];
            ring(rings, at[0], at[3] + up, at[1], at[0], at[3], at[1]);
        }

        /** A ring half way from this tower to that one, so high over the middle of their roofs. */
        private void between(List<Ring> rings, int tower, int next, double up) {
            int[] at = STAND[tower], to = STAND[next];
            ring(rings, (at[0] + to[0]) / 2.0, (at[3] + to[3]) / 2.0 + up, (at[1] + to[1]) / 2.0, at[0], at[3], at[1]);
        }

        @Override
        void lay(RacePlan plan) {
            deck(plan, -10, 0, -44, block(Blocks.GRAY_CONCRETE), block(Blocks.BLACK_CONCRETE));
            for (int i = 0; i < STAND.length; i++) {
                tower(plan, STAND[i][0], STAND[i][1], STAND[i][2], STAND[i][3], 24, block(GLOWS[i % GLOWS.length]));
            }
            // Those nobody gets to: the town they stand in.
            tower(plan, 0, 0, 7, 38, 44, block(Blocks.CYAN_CONCRETE));
            tower(plan, 17, -12, 5, 24, 32, block(Blocks.MAGENTA_CONCRETE));
            tower(plan, -19, 12, 5, 27, 34, block(Blocks.LIGHT_BLUE_CONCRETE));
            tower(plan, 16, 15, 4, 18, 28, block(Blocks.LIME_CONCRETE));
            tower(plan, -18, -14, 4, 20, 30, block(Blocks.ORANGE_CONCRETE));
        }

        /** A dark tower with lit windows, whose roof has a rim that shines and a light at each corner. */
        private static void tower(RacePlan plan, int atX, int atZ, int half, int top, int deep, BlockState rim) {
            BlockState wall = block(Blocks.BLACK_CONCRETE), frame = block(Blocks.GRAY_CONCRETE), roof = block(Blocks.LIGHT_GRAY_CONCRETE), lit = block(Blocks.YELLOW_CONCRETE), pale = block(Blocks.LIGHT_BLUE_STAINED_GLASS),
                    lamp = block(Blocks.SEA_LANTERN);
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    int in = Math.min(half - Math.abs(x), half - Math.abs(z));
                    boolean corner = Math.abs(x) == half && Math.abs(z) == half;
                    plan.set(atX + x, top - 1, atZ + z, corner ? lamp : in == 0 ? rim : roof);
                    if (in > 0) {
                        continue;
                    }
                    int along = Math.abs(x) == half ? z : x;
                    for (int down = 2; down <= deep; down++) {
                        int y = top - down, seed = grain(atX + x, y, atZ + z);
                        put(plan, atX + x, y, atZ + z, down, deep * 2 / 3, corner || down % 3 == 2 ? frame : Math.floorMod(along, 2) == 0 ? wall : seed > 9 ? lit : seed > 6 ? pale : wall);
                    }
                }
            }
        }
    };

    /** How often a race goes round. */
    public static final int LAPS = 2;
    /** How many start side by side, how many at all, and how far apart. */
    private static final int ROW = 5;
    public static final int MOST = 3 * ROW;
    private static final double ROOM = 1.6;
    /** How far under where a soul would be set down again it has fallen. */
    private static final double FALLEN = 7.0;
    /** And how far under the lowest place from which one still gets through the next ring, where that hangs over something deep. */
    private static final double BELOW = 3.0;
    /** How far beside a ring one may pass and still touch it with a shoulder, and how high the middle of a body is. */
    private static final double SHOULDER = 0.35, MIDDLE = 0.9;
    private static final int APART = 1024, FAR = 3072, HIGH = 64;

    private static final IntFunction<RaceTrack> BY_ID = ByIdMap.continuous(RaceTrack::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, RaceTrack> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, RaceTrack::ordinal);

    /**
     * One ring.
     *
     * @param middle its middle
     * @param way    the way through it, one long
     * @param wide   how far its rim is from its middle
     * @param back   where a soul that fell after it is set down again
     */
    public record Ring(Vec3 middle, Vec3 way, double wide, Vec3 back) {
        /** How far along the way from one place to another, from 0 to 1, a body goes through it, or -1 if it does not. Both are of its feet; either side will do. */
        public double crossed(Vec3 from, Vec3 to) {
            Vec3 off = from.add(0.0, MIDDLE, 0.0).subtract(middle), gone = to.subtract(from);
            double before = off.dot(way), after = before + gone.dot(way);
            if (before == after || before < 0.0 == after < 0.0) {
                return -1.0;
            }
            double share = before / (before - after);
            return off.add(gone.scale(share)).lengthSqr() <= (wide + SHOULDER) * (wide + SHOULDER) ? share : -1.0;
        }
    }

    private final double wide;
    /** In how many seconds there is a medal to win, for each of them. */
    private final int[] limits;
    @Nullable
    private List<Ring> rings;
    @Nullable
    private RacePlan plan;

    RaceTrack(double wide, int... limits) {
        this.wide = wide;
        this.limits = limits;
    }

    /** Its rings in their turn, the gate first, each written from the middle of the track. */
    abstract void rings(List<Ring> rings);

    abstract void lay(RacePlan plan);

    // ---- What is asked of it ----

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("race.bleach." + key());
    }

    /** The longest time that is good for this medal, in thousandths of a second. */
    public int limit(RaceMedal medal) {
        return limits[medal.ordinal()] * 1000;
    }

    public BlockPos middle() {
        return new BlockPos(ordinal() * APART, HIGH, FAR);
    }

    /** Whether this place is where the tracks are, and not the stages of the same world. */
    public static boolean isFar(double z) {
        return z > FAR / 2.0;
    }

    /** Its rings in their turn, where they are in the world. */
    public synchronized List<Ring> rings() {
        if (rings == null) {
            List<Ring> own = new ArrayList<>(), there = new ArrayList<>();
            rings(own);
            Vec3 middle = Vec3.atLowerCornerOf(middle());
            for (int i = 0; i < own.size(); i++) {
                Ring ring = own.get(i);
                Vec3 to = own.get((i + 1) % own.size()).middle().subtract(own.get((i + own.size() - 1) % own.size()).middle());
                // The gate stands straight across the deck.
                there.add(new Ring(ring.middle().add(middle), i == 0 ? new Vec3(1.0, 0.0, 0.0) : to.multiply(1.0, 0.6, 1.0).normalize(), ring.wide(), ring.back().add(middle)));
            }
            rings = List.copyOf(there);
        }
        return rings;
    }

    /** How many rings a race goes through in all. */
    public int length() {
        return rings().size() * LAPS;
    }

    /** The ring that is next for one that has been through so many. */
    public Ring next(int passed) {
        return rings().get((passed + 1) % rings().size());
    }

    /** Where one that has been through so many is set down again. */
    public Vec3 back(int passed) {
        return passed == 0 ? start(0) : rings().get(passed % rings().size()).back();
    }

    /** Which way one that is set down there looks: at the next ring. */
    public float yaw(int passed) {
        Vec3 to = next(passed).middle().subtract(back(passed));
        return (float) Math.toDegrees(Math.atan2(-to.x, to.z));
    }

    /** Whether one here, that has been through so many, has fallen and will not get up again by itself. */
    public boolean fell(int passed, double y) {
        Ring next = next(passed);
        return y < Math.min(Math.min(back(passed).y, next.back().y) - FALLEN, next.middle().y - next.wide() - MIDDLE - BELOW);
    }

    /** Where the one of this number starts. */
    public Vec3 start(int which) {
        Vec3 gate = rings().getFirst().back();
        int row = which % MOST / ROW, place = which % ROW;
        // From the middle out, the first in front.
        int side = (place + 1) / 2 * ((place & 1) == 0 ? 1 : -1);
        return gate.add(-row * ROOM, 0.0, side * ROOM);
    }

    /** All its blocks. Server side. */
    public synchronized RacePlan plan() {
        if (plan == null) {
            plan = new RacePlan(middle());
            lay(plan);
        }
        return plan;
    }

    // ---- What the tracks are made with ----

    void ring(List<Ring> rings, double x, double y, double z, double backX, double backY, double backZ) {
        rings.add(new Ring(new Vec3(x + 0.5, y, z + 0.5), Vec3.ZERO, wide, new Vec3(Math.floor(backX) + 0.5, backY, Math.floor(backZ) + 0.5)));
    }

    /** The gate, at the end of the deck that {@link #deck} lays there: whoever starts stands before it. */
    static void gate(List<Ring> rings, int x, int top, int z) {
        rings.add(new Ring(new Vec3(x + 0.5, top + 2.9, z + 0.5), Vec3.ZERO, 3.0, new Vec3(x - 4.5, top, z + 0.5)));
    }

    /** A flat deck to start from, its rim of another stone, with a line of white and black to start at and a banner of those over it. */
    static void deck(RacePlan plan, int atX, int top, int atZ, BlockState floor, BlockState rim) {
        BlockState white = block(Blocks.WHITE_CONCRETE), black = block(Blocks.BLACK_CONCRETE);
        for (int x = atX - 13; x <= atX + 3; x++) {
            for (int z = atZ - 5; z <= atZ + 5; z++) {
                boolean edge = x == atX - 13 || x == atX + 3 || Math.abs(z - atZ) == 5, line = x == atX || x == atX + 1;
                plan.set(x, top - 1, z, line && !edge ? (x + z & 1) == 0 ? white : black : edge ? rim : floor);
                for (int down = 2; down <= 8; down++) {
                    put(plan, x, top - down, z, down, 3, rim);
                }
                // Nothing of what was laid before it stands on it.
                for (int y = top; y < top + 7; y++) {
                    plan.set(x, y, z, block(Blocks.AIR));
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            plan.fill(atX, top, atZ + side * 4, atX, top + 7, atZ + side * 4, rim);
            plan.set(atX, top + 8, atZ + side * 4, block(Blocks.SEA_LANTERN));
        }
        for (int z = atZ - 3; z <= atZ + 3; z++) {
            for (int y = top + 6; y <= top + 7; y++) {
                plan.set(atX, y, z, (y + z & 1) == 0 ? white : black);
            }
        }
    }

    /** A block of what stands over nothing: from so far down on ever more of them are missing, as a picture that comes apart. */
    static void put(RacePlan plan, int x, int y, int z, int down, int whole, BlockState state) {
        if (down <= whole || grain(x, y, z) >= (down - whole) * 2.4) {
            plan.set(x, y, z, state);
        }
    }

    static BlockState block(Block block) {
        return block.defaultBlockState();
    }

    /** From 0 to 15, always the same for the same place. */
    static int grain(int x, int y, int z) {
        int mixed = x * 73428767 ^ z * 91278341 ^ y * 42317861;
        return (mixed ^ mixed >>> 13) >>> 5 & 15;
    }
}
