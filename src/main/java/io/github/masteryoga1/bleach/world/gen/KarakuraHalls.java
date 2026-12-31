package io.github.masteryoga1.bleach.world.gen;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The great buildings of Karakura Town: its high school with the roof everybody eats lunch on, its hospital, the one left to
 * fall down, and the dojo. Each is drawn in its lot's own terms with its front to the south.
 */
final class KarakuraHalls {
    private static final int SCHOOL_STOREY = 5, WARD_STOREY = 4;

    private KarakuraHalls() {
    }

    // ---- The high school ----

    static void school(Brush b, RandomSource random) {
        int left = 1, right = 34, back = 1, front = 14, h = SCHOOL_STOREY, roof = 3 * h;
        b.fill(0, -1, 0, 35, -1, 33, Blocks.GRASS_BLOCK);
        b.fill(2, -1, 17, 33, -1, 31, Blocks.COARSE_DIRT);
        b.fill(4, -1, 19, 31, -1, 29, Blocks.GRASS_BLOCK);
        b.fill(20, -1, 15, 24, -1, 33, Blocks.SMOOTH_STONE);

        KarakuraHouses.shell(b, left, back, right, front, 3, h, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE,
                Blocks.BIRCH_PLANKS);
        int[] walls = {9, 18, 26};
        for (int storey = 0; storey < 3; storey++) {
            int y = storey * h;
            // Windows the whole length of front and back, between pillars.
            for (int x = left + 1; x < right; x++) {
                if ((x - left) % 4 != 0) {
                    b.fill(x, y + 1, front, x, y + 2, front, KarakuraHouses.CLEAR);
                    b.fill(x, y + 2, back, x, y + 2, back, KarakuraHouses.CLEAR);
                }
            }
            b.fill(left + 1, y, 5, right - 1, y + 3, 5, Blocks.WHITE_TERRACOTTA);
            for (int x : walls) {
                b.fill(x, y, 6, x, y + 3, front - 1, Blocks.WHITE_TERRACOTTA);
            }
            b.fill(2, y, 5, 8, y + 3, 5, Blocks.AIR);
            for (int x = 5; x < right; x += 7) {
                b.set(x, y + h - 1, 3, KarakuraHouses.LIGHT);
                b.set(x + 1, y + h - 1, 10, KarakuraHouses.LIGHT);
            }
            for (int room = storey == 0 ? 2 : 0; room < 3; room++) {
                int from = walls[room] + 1, to = (room == 2 ? right : walls[room + 1]) - 1;
                classroom(b, random, from, y, to);
            }
        }
        // The way in, with everybody's shoes; and the room next to it, where the school nurse has two beds.
        b.fill(20, 0, front, 24, 2, front, Blocks.AIR);
        b.fill(20, 3, front, 24, 3, front, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(19, 3, front + 1, 25, 3, front + 2, Blocks.SMOOTH_STONE);
        for (int x : new int[] {19, 25}) {
            b.fill(x, 0, front + 2, x, 2, front + 2, Blocks.QUARTZ_PILLAR);
        }
        b.fill(20, 0, 5, 24, 2, 5, Blocks.AIR);
        for (int x : new int[] {19, 25}) {
            for (int z = 7; z <= 12; z++) {
                KarakuraHouses.barrel(b, x, 0, z, x == 19 ? Direction.EAST : Direction.WEST);
                KarakuraHouses.barrel(b, x, 1, z, x == 19 ? Direction.EAST : Direction.WEST);
            }
        }
        b.door(12, 0, 5, Blocks.BIRCH_DOOR, Direction.SOUTH);
        b.bed(11, 0, 11, Blocks.WHITE_BED, Direction.SOUTH);
        b.bed(14, 0, 11, Blocks.WHITE_BED, Direction.SOUTH);
        b.fill(16, 0, 7, 17, 0, 7, Karakura.top(Blocks.BIRCH_SLAB));
        b.set(17, 1, 7, Blocks.BREWING_STAND);
        b.set(10, 0, 7, Blocks.CAULDRON);

        // Stairs up one end, to the roof: each flight over the first floor stands beside the one before.
        KarakuraHouses.flight(b, 3, 0, 7, 1, h, 2, Blocks.SMOOTH_QUARTZ_STAIRS);
        KarakuraHouses.flight(b, 3, h, 11, 1, h, 2, Blocks.SMOOTH_QUARTZ_STAIRS);
        KarakuraHouses.flight(b, 3, 2 * h, 7, 1, h, 2, Blocks.SMOOTH_QUARTZ_STAIRS);
        b.walls(2, roof, 6, 9, roof + 2, 9, Blocks.WHITE_CONCRETE);
        b.fill(2, roof + 3, 6, 9, roof + 3, 9, Blocks.LIGHT_GRAY_CONCRETE);
        b.set(5, roof + 3, 7, KarakuraHouses.LIGHT);
        b.door(9, roof, 8, Blocks.BIRCH_DOOR, Direction.WEST);

        // The roof: a fence all round, benches, a tank of water, and lamps.
        b.walls(left, roof, back, right, roof, front, Blocks.LIGHT_GRAY_CONCRETE);
        b.walls(left, roof + 1, back, right, roof + 2, front, Blocks.IRON_BARS);
        for (int x : new int[] {13, 17, 28}) {
            b.fill(x, roof, 12, x + 1, roof, 12, Karakura.facing(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        b.fill(29, roof, 3, 32, roof, 6, Blocks.IRON_BLOCK);
        b.fill(29, roof + 1, 3, 32, roof + 3, 6, Blocks.LIGHT_BLUE_CONCRETE);
        Karakura.lamp(b.up(roof), 12, 3);
        Karakura.lamp(b.up(roof), 25, 3);

        // The clock over the door.
        b.fill(19, roof, front, 25, roof + 5, front, Blocks.WHITE_CONCRETE);
        b.fill(18, roof + 6, front, 26, roof + 6, front, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(20, roof + 1, front + 1, 24, roof + 5, front + 1, Blocks.SMOOTH_QUARTZ);
        b.fill(22, roof + 3, front + 1, 22, roof + 5, front + 1, Blocks.BLACK_CONCRETE);
        b.fill(22, roof + 3, front + 1, 23, roof + 3, front + 1, Blocks.BLACK_CONCRETE);

        // The gate, its name beside it, and cherry trees inside the wall.
        for (int x = 0; x <= 35; x++) {
            if (x < 19 || x > 25) {
                b.set(x, 0, 33, Blocks.BRICKS);
                b.set(x, 1, 33, Blocks.IRON_BARS);
            }
        }
        b.walls(0, 0, 15, 0, 1, 32, Blocks.BRICKS);
        b.walls(35, 0, 15, 35, 1, 32, Blocks.BRICKS);
        for (int x : new int[] {19, 25}) {
            b.fill(x, 0, 33, x, 2, 33, Blocks.BRICKS);
            b.set(x, 3, 33, Karakura.LAMP);
        }
        b.sign(19, 1, 34, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, DyeColor.WHITE, true, Component.empty(),
                Component.translatable("sign.bleach.karakura.school"), Component.translatable("sign.bleach.karakura.school.high"));
        for (int x : new int[] {3, 9, 15, 29}) {
            Karakura.cherry(b, x, 0, 31);
        }
        Karakura.lamp(b, 19, 24);
        Karakura.lamp(b, 25, 24);
        Karakura.lamp(b, 6, 16);
        Karakura.lamp(b, 31, 16);
        // Goals on the yard's grass.
        for (int x : new int[] {5, 30}) {
            for (int z : new int[] {22, 26}) {
                b.fill(x, 0, z, x, 2, z, Blocks.BIRCH_FENCE);
            }
            b.fill(x, 2, 22, x, 2, 26, Blocks.BIRCH_FENCE);
        }
    }

    /** Rows of desks that look at a green board on the west wall. */
    private static void classroom(Brush b, RandomSource random, int from, int y, int to) {
        b.door(from + 1, y, 5, Blocks.BIRCH_DOOR, Direction.SOUTH);
        b.fill(from - 1, y + 1, 8, from - 1, y + 2, 12, Blocks.GREEN_TERRACOTTA);
        b.set(from + 1, y, 10, Blocks.LECTERN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.EAST));
        for (int x = from + 3; x < to; x += 2) {
            for (int z = 7; z <= 13; z += 2) {
                b.set(x, y, z, Karakura.top(Blocks.BIRCH_SLAB));
                b.stairs(x + 1, y, z, Blocks.OAK_STAIRS, Direction.EAST, Half.BOTTOM);
                if (random.nextInt(9) == 0) {
                    b.set(x, y + 1, z, random.nextBoolean() ? Blocks.FLOWER_POT : Blocks.GREEN_CARPET);
                }
            }
        }
    }

    // ---- The hospitals ----

    /** What a hospital is built of. */
    private record Ward(Block wall, Block trim, Block floor, Block glass, Block bed, Block door, int storeys) {
    }

    /** Wards along both sides of a passage on every storey, a hall with a desk below, stairs at one end. */
    private static void wards(Brush b, Ward w, boolean lit) {
        int left = 2, right = 33, back = 2, front = 14, h = WARD_STOREY, top = w.storeys * h;
        KarakuraHouses.shell(b, left, back, right, front, w.storeys, h, w.wall, w.wall, w.trim, w.floor);
        for (int storey = 0; storey < w.storeys; storey++) {
            int y = storey * h;
            for (int x = left + 1; x < right; x++) {
                if ((x - left) % 5 != 0) {
                    b.fill(x, y + 1, front, x, y + 1, front, w.glass);
                    b.fill(x, y + 1, back, x, y + 1, back, w.glass);
                }
            }
            b.fill(left + 1, y, 6, right - 1, y + 2, 6, w.wall);
            b.fill(left + 1, y, 9, right - 1, y + 2, 9, w.wall);
            // The stairs' end is open to the passage.
            b.fill(left + 1, y, 6, 9, y + 2, 6, Blocks.AIR);
            for (int x = 10; x < right; x += 6) {
                b.fill(x, y, back + 1, x, y + 2, 5, w.wall);
                b.fill(x, y, 10, x, y + 2, front - 1, w.wall);
                b.door(x + 2, y, 6, w.door, Direction.SOUTH);
                b.door(x + 2, y, 9, w.door, Direction.NORTH);
                if (x + 5 < right) {
                    b.bed(x + 4, y, 4, w.bed, Direction.NORTH);
                    b.bed(x + 4, y, 12, w.bed, Direction.SOUTH);
                    b.set(x + 5, y, 3, Karakura.top(Blocks.BIRCH_SLAB));
                    b.set(x + 5, y, 13, Karakura.top(Blocks.BIRCH_SLAB));
                }
                if (lit) {
                    b.set(x + 2, y + h - 1, 4, KarakuraHouses.LIGHT);
                    b.set(x + 2, y + h - 1, 12, KarakuraHouses.LIGHT);
                }
            }
            // The store beside the stairs' end.
            b.door(6, y, 9, w.door, Direction.NORTH);
            b.fill(3, y, 13, 9, y, 13, Blocks.BARREL);
            b.fill(3, y + 1, 13, 4, y + 1, 13, Blocks.BARREL);
            if (lit) {
                b.set(6, y + h - 1, 11, KarakuraHouses.LIGHT);
            }
            for (int x = 5; lit && x < right; x += 6) {
                b.set(x, y + h - 1, 8, KarakuraHouses.LIGHT);
            }
            if (storey < w.storeys - 1) {
                // Each flight stands on the other side of the end from the one under it.
                KarakuraHouses.flight(b, 4, y, storey % 2 == 0 ? 3 : 5, 1, h, 2 - storey % 2, Blocks.SMOOTH_QUARTZ_STAIRS);
            }
        }
        // The hall: a door of glass, a desk, seats.
        b.fill(left + 1, 0, 9, 21, 2, front - 1, Blocks.AIR);
        b.fill(14, 0, front, 19, 2, front, Blocks.AIR);
        b.fill(11, 0, front + 1, 22, 0, front + 1, Blocks.AIR);
        b.fill(11, 3, front + 1, 22, 3, front + 4, w.trim);
        for (int x : new int[] {11, 22}) {
            b.fill(x, 0, front + 4, x, 2, front + 4, w.trim);
        }
        b.fill(4, 0, 11, 9, 0, 11, Karakura.top(Blocks.BIRCH_SLAB));
        b.set(5, 1, 11, Blocks.POTTED_WHITE_TULIP);
        for (int x = 10; x <= 12; x++) {
            b.stairs(x, 0, 13, Blocks.WARPED_STAIRS, Direction.SOUTH, Half.BOTTOM);
        }
        b.walls(left, top, back, right, top, front, w.trim);
    }

    static void hospital(Brush b, RandomSource random) {
        b.fill(0, -1, 0, 35, -1, 28, Blocks.GRASS_BLOCK);
        b.fill(2, -1, 15, 33, -1, 28, Karakura.ASPHALT);
        wards(b, new Ward(Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.SMOOTH_QUARTZ, KarakuraHouses.GLASS, Blocks.WHITE_BED,
                Blocks.BIRCH_DOOR, 4), true);
        int top = 4 * WARD_STOREY;
        // Its cross in green on a board on the roof, and its name over the door.
        b.fill(14, top + 1, 13, 20, top + 7, 13, Blocks.WHITE_CONCRETE);
        b.fill(17, top + 2, 14, 17, top + 6, 14, Blocks.LIME_CONCRETE);
        b.fill(15, top + 4, 14, 19, top + 4, 14, Blocks.LIME_CONCRETE);
        b.sign(16, 3, 19, Blocks.BIRCH_WALL_SIGN, Direction.SOUTH, DyeColor.BLACK, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.hospital"), Component.translatable("sign.bleach.karakura.hospital.general"));
        // The car park.
        for (int x = 4; x <= 32; x += 4) {
            if (x < 12 || x > 21) {
                b.fill(x, -1, 21, x, -1, 25, Karakura.LINE);
            }
        }
        Karakura.car(b, 5, 21, Blocks.WHITE_CONCRETE);
        Karakura.car(b, 25, 21, Blocks.LIGHT_BLUE_CONCRETE);
        Karakura.car(b, 29, 21, random.nextBoolean() ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE);
        for (int x : new int[] {2, 12, 22, 33}) {
            Karakura.lamp(b, x, 27);
        }
        // The director's room, at the top at the end of the passage, with a wide desk.
        b.fill(28, 3 * WARD_STOREY, 11, 31, 3 * WARD_STOREY, 11, Karakura.top(Blocks.DARK_OAK_SLAB));
        b.stairs(30, 3 * WARD_STOREY, 12, Blocks.DARK_OAK_STAIRS, Direction.SOUTH, Half.BOTTOM);
    }

    /** The hospital that shut long ago: said to be full of ghosts, and not without reason. */
    static void oldHospital(Brush b, RandomSource random) {
        b.fill(0, -1, 0, 35, -1, 28, Blocks.COARSE_DIRT);
        b.fill(14, -1, 15, 19, -1, 28, Blocks.CRACKED_STONE_BRICKS);
        wards(b, new Ward(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.ANDESITE, Blocks.IRON_BARS, Blocks.GRAY_BED,
                Blocks.SPRUCE_DOOR, 3), false);
        int top = 3 * WARD_STOREY;
        // Time has been at it: moss, cracks, webs, holes in its roof and walls, and grass in its yard.
        Block[] worn = {Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS};
        for (int i = 0; i < 620; i++) {
            boolean end = random.nextInt(4) == 0, far = random.nextBoolean();
            int x = end ? (far ? 2 : 33) : 2 + random.nextInt(32), z = end ? 2 + random.nextInt(13) : far ? 2 : 14;
            int y = random.nextInt(top);
            if (y % WARD_STOREY != 1 && !(z == 14 && x >= 13 && x <= 20 && y < 4)) {
                b.set(x, y, z, random.nextInt(30) == 0 ? Blocks.AIR : worn[random.nextInt(worn.length)]);
            }
        }
        for (int i = 0; i < 90; i++) {
            int x = 3 + random.nextInt(30), z = 3 + random.nextInt(11), storey = random.nextInt(3);
            if (z != 7 && z != 8 && (x < 4 || x > 8)) {
                b.set(x, storey * WARD_STOREY + 2, z, Blocks.COBWEB);
            }
        }
        for (int[] hole : new int[][] {{13, 4}, {27, 11}, {21, 5}}) {
            b.fill(hole[0], top - 1, hole[1], hole[0] + 2, top - 1, hole[1] + 1, Blocks.AIR);
        }
        for (int x = 5; x < 33; x += 9) {
            b.set(x, 2, 7, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        for (int i = 0; i < 70; i++) {
            int x = 1 + random.nextInt(34), z = 16 + random.nextInt(11);
            if (x < 11 || x > 22) {
                b.set(x, -1, z, Blocks.GRASS_BLOCK);
                b.set(x, 0, z, random.nextInt(3) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS);
            }
        }
        // Two dead trees.
        for (int[] tree : new int[][] {{6, 21, 5}, {28, 23, 6}}) {
            b.fill(tree[0], 0, tree[1], tree[0], tree[2], tree[1], Blocks.STRIPPED_OAK_LOG);
            b.fill(tree[0] - 1, tree[2] - 1, tree[1], tree[0] - 1, tree[2], tree[1], Blocks.OAK_FENCE);
            b.fill(tree[0] + 1, tree[2] - 2, tree[1], tree[0] + 1, tree[2] - 1, tree[1], Blocks.OAK_FENCE);
        }
        for (int x = 0; x <= 35; x++) {
            if (x < 14 || x > 19) {
                b.fill(x, 0, 28, x, 1, 28, Blocks.IRON_BARS);
            }
        }
        for (int x : new int[] {13, 20}) {
            b.fill(x, 0, 28, x, 2, 28, Blocks.MOSSY_STONE_BRICKS);
        }
        b.sign(13, 1, 29, Blocks.OAK_WALL_SIGN, Direction.SOUTH, DyeColor.BLACK, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.old_hospital"), Component.translatable("sign.bleach.karakura.old_hospital.keep_out"));
    }

    // ---- The dojo ----

    /** A hall of wood with mats, where karate is taught. */
    static void dojo(Brush b) {
        b.fill(0, -1, 0, 11, -1, 13, Blocks.GRASS_BLOCK);
        b.fill(5, -1, 10, 6, -1, 13, Blocks.SMOOTH_STONE);
        KarakuraHouses.shell(b, 1, 1, 10, 9, 1, 5, Blocks.WHITE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.DARK_OAK_PLANKS,
                Blocks.SPRUCE_PLANKS);
        for (int x : new int[] {1, 4, 7, 10}) {
            for (int z : new int[] {1, 9}) {
                b.fill(x, 0, z, x, 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        for (int in = 0; in <= 5; in++) {
            var state = in % 2 == 0 ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState() : Karakura.top(Blocks.DEEPSLATE_TILE_SLAB);
            b.fill(in, 5 + in / 2, in, 11 - in, 5 + in / 2, 10 - in, state);
        }
        b.fill(2, 1, 9, 3, 2, 9, KarakuraHouses.CLEAR);
        b.fill(8, 1, 9, 9, 2, 9, KarakuraHouses.CLEAR);
        b.fill(5, 0, 9, 6, 1, 9, Blocks.AIR);
        b.fill(5, 2, 9, 6, 3, 9, Blocks.DARK_OAK_PLANKS);
        b.fill(3, 0, 3, 8, 0, 7, Blocks.GREEN_CARPET);
        b.fill(4, 0, 4, 7, 0, 6, Blocks.RED_CARPET);
        b.set(9, 0, 2, Blocks.HAY_BLOCK);
        b.set(9, 1, 2, Blocks.TARGET);
        b.set(2, 0, 2, Blocks.HAY_BLOCK);
        b.set(2, 1, 2, Blocks.TARGET);
        b.set(5, 4, 5, KarakuraHouses.LIGHT);
        b.sign(4, 2, 10, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, DyeColor.WHITE, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.dojo"), Component.translatable("sign.bleach.karakura.dojo.karate"));
        Karakura.lamp(b, 9, 12);
        Karakura.cherry(b, 2, 0, 12);
    }
}
