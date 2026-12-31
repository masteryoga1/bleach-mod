package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.world.KarakuraPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Draws Karakura Town by {@link KarakuraPlan} over ground already levelled for it: the river between its banks with the bridge
 * over it, the roads with their poles, wires and lamps, the railway and its station, and what stands on each lot.
 */
public final class Karakura {
    static final Block ASPHALT = Blocks.GRAY_CONCRETE, PAVING = Blocks.POLISHED_ANDESITE, LINE = Blocks.WHITE_CONCRETE,
            LAMP = Blocks.OCHRE_FROGLIGHT, POST = Blocks.POLISHED_BLACKSTONE_WALL;
    private static final int LAST = KarakuraPlan.SIZE - 1;

    private Karakura() {
    }

    /** Draws what of the town whose corner is here lies in this chunk, the same for every chunk of it. */
    public static void draw(WorldGenLevel level, ChunkPos chunk, BlockPos corner) {
        Brush town = Brush.of(level, chunk, corner.getX(), corner.getY(), corner.getZ());
        river(town);
        roads(town);
        railway(town);
        wires(town);
        for (int at = 0; at < KarakuraPlan.LOTS.size(); at++) {
            KarakuraPlan.Lot lot = KarakuraPlan.LOTS.get(at);
            // Eaves and signs reach a column or two over a lot's edge.
            if (town.touches(lot.x() - 2, lot.z() - 2, lot.x() + lot.width() + 1, lot.z() + lot.depth() + 1)) {
                RandomSource random = RandomSource.create(corner.asLong() * 31L + at);
                random.nextInt();
                lot(town.lot(lot.x(), lot.z(), lot.width(), lot.depth(), lot.turned()), lot.kind(), random);
            }
        }
        town.join();
    }

    private static void lot(Brush lot, KarakuraPlan.Kind kind, RandomSource random) {
        switch (kind) {
            case PARK -> KarakuraGrounds.park(lot, random);
            case SHRINE -> KarakuraGrounds.shrine(lot, random);
            case SCHOOL -> KarakuraHalls.school(lot, random);
            case HOSPITAL -> KarakuraHalls.hospital(lot, random);
            case OLD_HOSPITAL -> KarakuraHalls.oldHospital(lot, random);
            case DOJO -> KarakuraHalls.dojo(lot);
            case HOUSE -> KarakuraHouses.house(lot, random);
            case CLINIC -> KarakuraHouses.clinic(lot);
            case APARTMENTS -> KarakuraHouses.apartments(lot, random);
            case MART -> KarakuraHouses.mart(lot, random);
            case BAKERY, ODD_JOBS, RAMEN, BOOKS -> KarakuraHouses.shop(lot, kind, random);
        }
    }

    // ---- The river ----

    private static void river(Brush town) {
        if (!town.touches(0, 0, KarakuraPlan.RIVER_ROAD, LAST)) {
            return;
        }
        int from = KarakuraPlan.BED_FROM, to = KarakuraPlan.BED_TO, water = KarakuraPlan.WATER;
        // The bed and its walls of stone, and the water; at each end a wall with a grating, where it goes under the ground.
        town.fill(from - 1, water - 3, 0, to + 1, water - 2, LAST, Blocks.STONE);
        for (int side : new int[] {from - 1, to + 1}) {
            town.fill(side, water - 1, 0, side, water + 1, LAST, Blocks.STONE_BRICKS);
        }
        for (int z = 2; z < LAST; z += 5) {
            town.set(from + z % 7, water - 2, z, z % 2 == 0 ? Blocks.GRAVEL : Blocks.SAND);
            town.set(from + (z * 3) % 7, water - 2, z + 1, Blocks.CLAY);
        }
        town.fill(from, water - 1, 1, to, water, LAST - 1, Blocks.WATER);
        for (int end : new int[] {0, LAST}) {
            town.fill(from - 1, water - 1, end, to + 1, 1, end, Blocks.STONE_BRICKS);
            town.fill(from - 1, 2, end, to + 1, 2, end, Blocks.STONE_BRICK_WALL);
            int before = end == 0 ? 1 : LAST - 1;
            town.fill(from + 1, water + 1, before, to - 1, water + 1, before, Blocks.IRON_BARS);
        }
        // Steps down the bank to the pitch on the flat, and a path along its top.
        town.fill(33, 1, 0, 34, 1, LAST, Blocks.DIRT_PATH);
        for (int z : new int[] {32, 33, 100, 101}) {
            for (int x = 28; x <= 35; x++) {
                int height = KarakuraPlan.ground(x, z);
                if (x < 33) {
                    town.stairs(x, height, z, Blocks.STONE_BRICK_STAIRS, Direction.EAST, Half.BOTTOM);
                } else if (x == 35) {
                    town.stairs(x, 1, z, Blocks.STONE_BRICK_STAIRS, Direction.WEST, Half.BOTTOM);
                    town.stairs(x + 1, 0, z, Blocks.STONE_BRICK_STAIRS, Direction.WEST, Half.BOTTOM);
                }
            }
        }
        pitch(town, 17, 24);
        // Benches on the bank look over the water; reeds and flowers stand where the ground is left to itself.
        for (int z : new int[] {12, 50, 90, 124}) {
            town.stairs(32, 1, z, Blocks.SPRUCE_STAIRS, Direction.EAST, Half.BOTTOM);
            town.stairs(32, 1, z + 1, Blocks.SPRUCE_STAIRS, Direction.EAST, Half.BOTTOM);
        }
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 260; i++) {
            int x = random.nextInt(KarakuraPlan.RIVER_ROAD - 4), z = 1 + random.nextInt(LAST - 1);
            Block plant = switch (random.nextInt(9)) {
                case 0 -> Blocks.DANDELION;
                case 1 -> Blocks.CORNFLOWER;
                case 2 -> Blocks.RED_TULIP;
                case 3 -> Blocks.FERN;
                default -> Blocks.SHORT_GRASS;
            };
            boolean grows = (x < 8 || x > 16) && !(z >= KarakuraPlan.MAIN_FROM - 1 && z <= KarakuraPlan.MAIN_TO + 1)
                    && !(x > 27 && (z >= 32 && z <= 33 || z >= 100 && z <= 101)) && !(x >= 17 && x <= 27 && z >= 23 && z <= 45);
            if (grows) {
                town.set(x, KarakuraPlan.ground(x, z) + 1, z, plant);
            }
        }
        for (int[] tree : new int[][] {{2, 8}, {1, 26}, {2, 44}, {1, 60}, {2, 90}, {1, 108}, {2, 128}, {24, 88}, {22, 116}, {25, 134}}) {
            cherry(town, tree[0], KarakuraPlan.ground(tree[0], tree[1]) + 1, tree[1]);
        }
        bridge(town);
    }

    /** Where the town's children play football: two goals on the flat by the water. */
    private static void pitch(Brush town, int x, int z) {
        int y = KarakuraPlan.ground(x, z), wide = 11, deep = 21;
        for (int dx = 0; dx < wide; dx++) {
            for (int dz = 0; dz < deep; dz++) {
                if (dx == 0 || dx == wide - 1 || dz == 0 || dz == deep - 1 || dz == deep / 2) {
                    town.set(x + dx, y, z + dz, LINE);
                }
            }
        }
        for (int goal : new int[] {z, z + deep - 1}) {
            for (int post : new int[] {x + 3, x + 7}) {
                town.fill(post, y + 1, goal, post, y + 2, goal, Blocks.BIRCH_FENCE);
            }
            town.fill(x + 3, y + 3, goal, x + 7, y + 3, goal, Blocks.BIRCH_FENCE);
        }
    }

    private static void bridge(Brush town) {
        int from = KarakuraPlan.MAIN_FROM, to = KarakuraPlan.MAIN_TO;
        for (int rail : new int[] {from, to}) {
            // The banks end at the bridge in walls of stone, over which its railing runs on.
            for (int x = 0; x < KarakuraPlan.RIVER_ROAD; x++) {
                int beside = KarakuraPlan.ground(x, from - 1);
                if (beside >= 0) {
                    town.fill(x, -1, rail == from ? rail - 1 : rail + 1, x, beside, rail == from ? rail - 1 : rail + 1, Blocks.STONE_BRICKS);
                }
            }
            town.fill(4, 0, rail, 32, 0, rail, Blocks.STONE_BRICK_WALL);
            for (int x = 4; x <= 32; x += 7) {
                town.fill(x, 0, rail, x, 2, rail, Blocks.STONE_BRICKS);
                town.set(x, 3, rail, LAMP);
            }
            town.fill(8, -2, rail, 30, -2, rail, Blocks.STONE_BRICKS);
        }
        town.fill(8, -1, from, 30, -1, to, Blocks.STONE_BRICKS);
        for (int pier : new int[] {8, 16, 24}) {
            int foot = pier == 24 ? KarakuraPlan.ground(24, 0) : KarakuraPlan.WATER;
            town.fill(pier, foot, from + 2, pier, -2, from + 2, Blocks.STONE_BRICKS);
            town.fill(pier, foot, to - 2, pier, -2, to - 2, Blocks.STONE_BRICKS);
        }
    }

    // ---- The roads ----

    /** A road of these columns: its paving, and between its edges, so wide, its asphalt. */
    private static void road(Brush town, int x0, int z0, int x1, int z1, boolean paving, int edge) {
        boolean along = z1 - z0 > x1 - x0;
        if (paving) {
            town.fill(x0, -1, z0, x1, -1, z1, PAVING);
        } else if (along) {
            town.fill(x0 + edge, -1, z0, x1 - edge, -1, z1, ASPHALT);
        } else {
            town.fill(x0, -1, z0 + edge, x1, -1, z1 - edge, ASPHALT);
        }
    }

    private static void roads(Brush town) {
        int river = KarakuraPlan.RIVER_ROAD, avenue = KarakuraPlan.AVENUE, station = KarakuraPlan.STATION_ROAD;
        int north = KarakuraPlan.NORTH_STREET, main = KarakuraPlan.MAIN_FROM, south = KarakuraPlan.SOUTH_STREET;
        for (boolean paving : new boolean[] {true, false}) {
            road(town, river, 0, river + 6, LAST, paving, 1);
            road(town, avenue, 0, avenue + 10, LAST, paving, 2);
            road(town, station, 0, station + 6, LAST, paving, 1);
            road(town, river, north, station + 6, north + 6, paving, 1);
            road(town, 0, main, LAST, main + 8, paving, 1);
            road(town, river, south, station + 6, south + 6, paving, 1);
        }
        int[] down = {river + 3, avenue + 5, station + 3}, across = {north + 3, main + 4, south + 3};
        int[] halfDown = {2, 3, 2}, halfAcross = {2, 3, 2};
        for (int i = 0; i < 3; i++) {
            for (int z = 0; z <= LAST; z++) {
                if (z % 6 < 3 && clear(z, across)) {
                    town.set(down[i], -1, z, LINE);
                }
            }
            for (int x = i == 1 ? 0 : river; x <= (i == 1 ? LAST : station + 6); x++) {
                if (x % 6 < 3 && clear(x, down)) {
                    town.set(x, -1, across[i], LINE);
                }
            }
            for (int j = 0; j < 3; j++) {
                crossing(town, down[i], halfDown[i], across[j], halfAcross[j]);
            }
        }
        // Along the avenue, cherry trees and lamps by turns, and lights where it meets the bridge's street.
        for (int z = 6; z < LAST - 4; z += 12) {
            if (clear(z, across) && clear(z + 6, across)) {
                for (int x : new int[] {avenue, avenue + 10}) {
                    town.set(x, -1, z, Blocks.GRASS_BLOCK);
                    cherry(town, x, 0, z);
                    lamp(town, x, z + 6);
                }
            }
        }
        for (int[] at : new int[][] {{avenue + 1, main - 1, 1}, {avenue + 9, main + 9, -1}}) {
            town.fill(at[0], 0, at[1], at[0], 4, at[1], Blocks.LIGHT_GRAY_CONCRETE);
            town.fill(at[0], 5, at[1], at[0] + at[2], 5, at[1], Blocks.BLACK_CONCRETE);
            town.set(at[0] + 2 * at[2], 5, at[1], Blocks.LIME_CONCRETE);
            town.set(at[0] + 3 * at[2], 5, at[1], Blocks.YELLOW_CONCRETE);
            town.set(at[0] + 4 * at[2], 5, at[1], Blocks.RED_CONCRETE);
        }
        // Drink machines, which shine at night.
        for (int[] at : new int[][] {{61, 69}, {89, 80}, {126, 33}, {42, 116}}) {
            town.set(at[0], 0, at[1], at[0] % 2 == 0 ? Blocks.BLUE_CONCRETE : Blocks.RED_CONCRETE);
            town.set(at[0], 1, at[1], Blocks.PEARLESCENT_FROGLIGHT);
        }
        // Where a little girl died: a pole by the river road with flowers before it, in a bottle somebody keeps standing up.
        town.set(GIRL.getX(), 0, GIRL.getZ(), Blocks.POTTED_WHITE_TULIP);
    }

    /** The pot of flowers beside the pole at the corner of the river road and the south street. */
    public static final BlockPos GIRL = new BlockPos(41, 0, KarakuraPlan.SOUTH_STREET - 2);

    /** Whether this row lies off each of these roads' middles by enough to be marked. */
    private static boolean clear(int at, int[] middles) {
        for (int middle : middles) {
            if (Math.abs(at - middle) < 7) {
                return false;
            }
        }
        return true;
    }

    /** The white bars walked over on all four sides of where two roads cross. */
    private static void crossing(Brush town, int x, int halfX, int z, int halfZ) {
        for (int bar = -halfX; bar <= halfX; bar += 2) {
            for (int side : new int[] {-1, 1}) {
                town.fill(x + bar, -1, z + side * (halfZ + 2), x + bar, -1, z + side * (halfZ + 3), LINE);
            }
        }
        for (int bar = -halfZ; bar <= halfZ; bar += 2) {
            for (int side : new int[] {-1, 1}) {
                if (x + side * (halfX + 3) < KarakuraPlan.RAILWAY && (x > 40 || side > 0 || z > 71 && z < 77)) {
                    int a = x + side * (halfX + 2), b = x + side * (halfX + 3);
                    town.fill(a, -1, z + bar, b, -1, z + bar, LINE);
                }
            }
        }
    }

    static void lamp(Brush town, int x, int z) {
        town.fill(x, 0, z, x, 3, z, POST);
        town.set(x, 4, z, LAMP);
        town.set(x, 5, z, Blocks.POLISHED_BLACKSTONE_SLAB);
    }

    /** A cherry tree no taller than a house, whose leaves stay. */
    static void cherry(Brush town, int x, int y, int z) {
        tree(town, x, y, z, 4, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES);
    }

    /** A tree with so tall a trunk and a round head of leaves that stay. */
    static void tree(Brush town, int x, int y, int z, int trunk, Block log, Block leaves) {
        if (!town.touches(x - 2, z - 2, x + 2, z + 2)) {
            return;
        }
        BlockState leaf = leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dy = -1; dy <= 2; dy++) {
            int reach = dy == 2 ? 1 : 2;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2 || dy == 2 && dx != 0 && dz != 0;
                    if (!corner || dy == 0 && (x + z + dx) % 3 == 0) {
                        town.set(x + dx, y + trunk + dy, z + dz, leaf);
                    }
                }
            }
        }
        town.fill(x, y, z, x, y + trunk, z, log);
    }

    /** Poles along the lesser streets and the station's road, with a lamp on each and wires from one to the next. */
    private static void wires(Brush town) {
        for (int z : new int[] {KarakuraPlan.NORTH_STREET, KarakuraPlan.SOUTH_STREET + 6}) {
            // Set so that none stands in a gate.
            for (int[] run : z == KarakuraPlan.NORTH_STREET ? new int[][] {{44, 76}, {92, 124}} : new int[][] {{47, 63}, {98, 114}}) {
                line(town, run[0], z, run[1], z, 16, z == KarakuraPlan.NORTH_STREET ? 1 : -1);
            }
        }
        for (int[] run : new int[][] {{2, 34}, {42, 66}, {82, 106}, {116, 140}}) {
            line(town, KarakuraPlan.RIVER_ROAD + 6, run[0], KarakuraPlan.RIVER_ROAD + 6, run[1], 12, -1);
        }
    }

    private static void line(Brush town, int x0, int z0, int x1, int z1, int apart, int road) {
        boolean east = x1 > x0;
        Direction.Axis way = east ? Direction.Axis.X : Direction.Axis.Z;
        BlockState wire = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, way);
        for (int side : new int[] {-1, 1}) {
            int dx = east ? 0 : side, dz = east ? side : 0;
            town.fill(x0 + dx, 9, z0 + dz, x1 + dx, 9, z1 + dz, wire);
        }
        for (int at = 0; at <= (east ? x1 - x0 : z1 - z0); at += apart) {
            int x = east ? x0 + at : x0, z = east ? z0 : z0 + at;
            town.fill(x, 0, z, x, 9, z, Blocks.ANDESITE_WALL);
            for (int side : new int[] {-1, 1}) {
                town.set(x + (east ? 0 : side), 8, z + (east ? side : 0), Blocks.DARK_OAK_FENCE);
            }
            town.set(x, 8, z, Blocks.DARK_OAK_FENCE);
            int lampX = x + (east ? 0 : road), lampZ = z + (east ? road : 0);
            town.set(lampX, 5, lampZ, Blocks.IRON_BARS);
            town.set(lampX, 4, lampZ, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    // ---- The railway ----

    private static void railway(Brush town) {
        int x = KarakuraPlan.RAILWAY, main = KarakuraPlan.MAIN_FROM;
        if (!town.touches(x, 0, LAST, LAST)) {
            return;
        }
        town.fill(x, -1, 0, LAST, -1, LAST, Blocks.GRAVEL);
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        town.fill(x, 0, 0, x, 1, LAST, Blocks.IRON_BARS);
        town.fill(LAST, 0, 0, LAST, 1, LAST, Blocks.IRON_BARS);
        town.fill(x, 0, main, x, 1, main + 8, Blocks.AIR);
        town.fill(LAST, 0, main, LAST, 1, main + 8, Blocks.AIR);
        town.fill(x, -1, main, LAST, -1, main + 8, ASPHALT);
        town.fill(x, -1, main, LAST, -1, main, PAVING);
        town.fill(x, -1, main + 8, LAST, -1, main + 8, PAVING);
        for (int track : new int[] {x + 5, x + 8}) {
            for (int z = 0; z <= LAST; z += 2) {
                if (z < main || z > main + 8) {
                    town.fill(track - 1, -1, z, track + 1, -1, z, Blocks.SPRUCE_PLANKS);
                }
            }
            town.fill(track, 0, 0, track, 0, LAST, rail);
        }
        // The crossing's arms, up, with their red lamps.
        for (int[] at : new int[][] {{x, main - 1}, {x, main + 9}, {LAST, main - 1}, {LAST, main + 9}}) {
            for (int up = 0; up < 6; up++) {
                town.set(at[0], up, at[1], up % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
            town.set(at[0], 6, at[1], Blocks.REDSTONE_BLOCK);
        }
        // Masts with the wire the trains run under.
        for (int z = 4; z < LAST; z += 16) {
            if (z < main - 1 || z > main + 9) {
                town.fill(x + 10, 0, z, x + 10, 7, z, Blocks.ANDESITE_WALL);
                town.fill(x + 4, 8, z, x + 10, 8, z, Blocks.IRON_BARS);
            }
        }
        for (int track : new int[] {x + 5, x + 8}) {
            town.fill(track, 7, 0, track, 7, LAST, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z));
        }
        station(town, x, 83);
        train(town, x + 4, 85);
    }

    /** A platform beside the road, under a roof, with a gate in its fence and its name over that. */
    private static void station(Brush town, int x, int z) {
        int end = z + 22;
        town.fill(x, 0, z, x + 2, 0, end, Blocks.SMOOTH_STONE);
        town.fill(x + 2, 0, z, x + 2, 0, end, Blocks.YELLOW_CONCRETE);
        town.fill(x, 1, z, x, 2, end, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
        for (int post = z + 1; post < end; post += 5) {
            town.fill(x, 1, post, x, 3, post, Blocks.QUARTZ_PILLAR);
        }
        town.fill(x - 1, 4, z, x + 2, 4, end, Blocks.SMOOTH_QUARTZ_SLAB);
        for (int light = z + 3; light < end; light += 8) {
            town.set(x + 1, 4, light, Blocks.PEARLESCENT_FROGLIGHT);
        }
        int gate = z + 9;
        town.fill(x, 1, gate, x, 3, gate + 3, Blocks.AIR);
        town.fill(x, 0, gate, x, 0, gate + 3, Blocks.SMOOTH_STONE);
        town.fill(x - 1, 0, gate, x - 1, 0, gate + 3,
                facing(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
        town.set(x, 3, gate - 1, Blocks.SMOOTH_QUARTZ);
        town.sign(x - 1, 3, gate - 1, Blocks.SPRUCE_WALL_SIGN, Direction.WEST, DyeColor.WHITE, true, Component.empty(),
                Component.translatable("sign.bleach.karakura.station"));
        for (int bench : new int[] {z + 2, z + 17}) {
            town.fill(x + 1, 1, bench, x + 1, 1, bench + 1,
                    facing(Blocks.SPRUCE_STAIRS, Direction.WEST));
        }
    }

    /** A train of one carriage that waits, its doors open to the platform, a seat at each window. */
    private static void train(Brush town, int x, int z) {
        int far = x + 3, end = z + 18;
        town.fill(x, 0, z, far, 0, end, Blocks.LIGHT_GRAY_CONCRETE);
        town.walls(x, 1, z, far, 3, end, Blocks.WHITE_CONCRETE);
        town.walls(x, 1, z, far, 1, end, Blocks.LIME_CONCRETE);
        town.fill(x + 1, 1, z + 1, far - 1, 3, end - 1, Blocks.AIR);
        town.fill(x, 4, z, far, 4, end, Blocks.SMOOTH_STONE_SLAB);
        town.fill(x + 1, 2, z, far - 1, 2, z, Blocks.GRAY_STAINED_GLASS);
        town.fill(x + 1, 2, end, far - 1, 2, end, Blocks.GRAY_STAINED_GLASS);
        for (int at = z + 2; at < end - 1; at++) {
            boolean door = at % 6 == z % 6 + 2 || at % 6 == (z % 6 + 3) % 6;
            if (door) {
                town.fill(x, 1, at, x, 2, at, Blocks.AIR);
            } else {
                town.set(x, 2, at, Blocks.LIGHT_BLUE_STAINED_GLASS);
                town.set(far, 2, at, Blocks.LIGHT_BLUE_STAINED_GLASS);
                town.set(far - 1, 1, at, Blocks.GREEN_CARPET);
            }
        }
        for (int light = z + 4; light < end; light += 6) {
            town.set(x + 1, 4, light, Blocks.PEARLESCENT_FROGLIGHT);
        }
    }

    // ---- What the buildings share ----

    static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    static BlockState facing(Block stairs, Direction way) {
        return stairs.defaultBlockState().setValue(StairBlock.FACING, way);
    }

    static BlockState lying(Block log, Direction.Axis axis) {
        return log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** A car no longer than it need be, its nose this way of the lot. */
    static void car(Brush lot, int x, int z, Block colour) {
        lot.fill(x, 0, z, x + 1, 0, z + 3, colour);
        lot.fill(x, 1, z + 1, x + 1, 1, z + 2, Blocks.BLACK_STAINED_GLASS);
        lot.fill(x, 2, z + 1, x + 1, 2, z + 2, Blocks.BLACK_CARPET);
    }
}
