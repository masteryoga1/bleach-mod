package io.github.masteryoga1.bleach.world.gen;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.Half;

/** The open grounds of Karakura Town, its park and its shrine with the graves beside it, each in its lot's own terms. */
final class KarakuraGrounds {
    private KarakuraGrounds() {
    }

    private static void bench(Brush b, int x, int z, Direction back) {
        boolean along = back.getAxis() == Direction.Axis.Z;
        b.fill(x, 0, z, x + (along ? 1 : 0), 0, z + (along ? 0 : 1), Karakura.facing(Blocks.SPRUCE_STAIRS, back));
    }

    /** A pond in the shape of an egg, two deep, its rim of stone. */
    private static void pond(Brush b, int x, int z, double wide, double deep) {
        for (int dx = -(int) wide - 1; dx <= wide + 1; dx++) {
            for (int dz = -(int) deep - 1; dz <= deep + 1; dz++) {
                double out = Math.sqrt(dx * dx / (wide * wide) + dz * dz / (deep * deep));
                if (out < 1.0) {
                    b.fill(x + dx, -3, z + dz, x + dx, -3, z + dz, Blocks.CLAY);
                    b.fill(x + dx, -2, z + dz, x + dx, -1, z + dz, Blocks.WATER);
                } else if (out < 1.3) {
                    b.fill(x + dx, -3, z + dz, x + dx, -1, z + dz, (dx + dz) % 3 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE);
                }
            }
        }
    }

    static void park(Brush b, RandomSource random) {
        b.fill(0, -1, 0, 35, -1, 33, Blocks.GRASS_BLOCK);
        // A low hedge about it, open to the street in the middle and to the river road at the side.
        for (int x = 0; x <= 35; x++) {
            if (x < 16 || x > 19) {
                b.set(x, 0, 33, hedge());
            }
            b.set(x, 0, 0, hedge());
        }
        for (int z = 0; z <= 33; z++) {
            if (z < 15 || z > 17) {
                b.set(0, 0, z, hedge());
            }
            b.set(35, 0, z, hedge());
        }
        b.fill(16, -1, 14, 19, -1, 33, Blocks.DIRT_PATH);
        b.fill(0, -1, 15, 30, -1, 17, Blocks.DIRT_PATH);
        for (int x : new int[] {15, 20}) {
            b.fill(x, 0, 33, x, 1, 33, Blocks.POLISHED_ANDESITE);
        }
        b.sign(20, 1, 34, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, DyeColor.BLACK, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.park"));

        pond(b, 8, 7, 5.5, 4.0);
        for (int[] lily : new int[][] {{6, 6}, {10, 8}, {8, 9}}) {
            b.set(lily[0], 0, lily[1], Blocks.LILY_PAD);
        }
        bench(b, 5, 13, Direction.SOUTH);
        bench(b, 11, 13, Direction.SOUTH);

        // The slide.
        b.fill(24, 0, 5, 25, 1, 5, Blocks.LIGHT_BLUE_CONCRETE);
        b.fill(24, 2, 5, 25, 2, 6, Blocks.YELLOW_CONCRETE);
        b.ladder(24, 0, 2, 4, Direction.NORTH);
        b.ladder(25, 0, 2, 4, Direction.NORTH);
        for (int x : new int[] {24, 25}) {
            b.stairs(x, 1, 7, Blocks.QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM);
            b.stairs(x, 0, 8, Blocks.QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM);
            b.fill(x, 0, 6, x, 1, 6, Blocks.LIGHT_BLUE_CONCRETE);
        }
        // The swings.
        for (int x : new int[] {28, 32}) {
            b.fill(x, 0, 11, x, 3, 11, Blocks.RED_NETHER_BRICK_WALL);
        }
        b.fill(28, 4, 11, 32, 4, 11, Blocks.STRIPPED_CRIMSON_STEM.defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int x : new int[] {29, 31}) {
            b.fill(x, 1, 11, x, 3, 11, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
            b.set(x, 0, 11, Karakura.top(Blocks.SPRUCE_SLAB));
        }
        // The sand to dig in, and bars to climb.
        b.fill(22, -1, 21, 27, -1, 26, Blocks.STRIPPED_OAK_WOOD);
        b.fill(23, -1, 22, 26, -1, 25, Blocks.SAND);
        b.set(24, 0, 23, Blocks.SANDSTONE_WALL);
        for (int x = 29; x <= 32; x += 3) {
            for (int z = 21; z <= 24; z += 3) {
                b.fill(x, 0, z, x, 2, z, Blocks.IRON_BARS);
            }
        }
        b.walls(29, 3, 21, 32, 3, 24, Blocks.IRON_BARS);
        bench(b, 21, 18, Direction.NORTH);
        bench(b, 27, 18, Direction.NORTH);

        for (int[] tree : new int[][] {{3, 21}, {9, 24}, {4, 29}, {12, 29}, {32, 4}, {18, 5}, {31, 29}, {24, 30}, {13, 20}}) {
            if (tree[0] % 2 == 0) {
                Karakura.tree(b, tree[0], 0, tree[1], 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
            } else {
                Karakura.cherry(b, tree[0], 0, tree[1]);
            }
        }
        for (int[] lamp : new int[][] {{15, 18}, {20, 13}, {15, 28}, {28, 14}, {3, 18}, {20, 24}, {33, 18}}) {
            Karakura.lamp(b, lamp[0], lamp[1]);
        }
        for (int i = 0; i < 60; i++) {
            int x = 1 + random.nextInt(33), z = 18 + random.nextInt(14);
            Block plant = switch (random.nextInt(5)) {
                case 0 -> Blocks.POPPY;
                case 1 -> Blocks.AZURE_BLUET;
                default -> Blocks.SHORT_GRASS;
            };
            if (x < 14 && (x * 5 + z) % 4 != 0 && !trunk(x, z)) {
                b.set(x, 0, z, plant);
            }
        }
    }

    private static boolean trunk(int x, int z) {
        return x == 3 && (z == 21 || z == 18) || x == 9 && z == 24 || x == 4 && z == 29 || x == 12 && z == 29 || x == 13 && z == 20;
    }

    private static net.minecraft.world.level.block.state.BlockState hedge() {
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
    }

    // ---- The shrine ----

    /** A gate of two pillars and two beams over the path, its middle here. */
    private static void torii(Brush b, int x, int z) {
        for (int pillar : new int[] {x - 3, x + 3}) {
            b.fill(pillar, 0, z, pillar, 0, z, Blocks.POLISHED_BLACKSTONE);
            b.fill(pillar, 1, z, pillar, 5, z, Blocks.RED_CONCRETE);
        }
        b.fill(x - 4, 4, z, x + 4, 4, z, Blocks.RED_CONCRETE);
        b.fill(x - 4, 6, z, x + 4, 6, z, Blocks.RED_CONCRETE);
        b.fill(x - 5, 7, z, x + 5, 7, z, Blocks.POLISHED_BLACKSTONE_SLAB);
        b.set(x, 5, z, Blocks.POLISHED_BLACKSTONE);
    }

    static void shrine(Brush b, RandomSource random) {
        b.fill(0, -1, 0, 35, -1, 28, Blocks.GRASS_BLOCK);
        b.fill(18, -1, 11, 24, -1, 28, Blocks.GRAVEL);
        b.fill(20, -1, 11, 22, -1, 28, Blocks.STONE_BRICKS);
        for (int x = 0; x <= 35; x++) {
            if (x < 18 || x > 24) {
                b.set(x, 0, 28, Blocks.COBBLESTONE_WALL);
            }
        }
        b.walls(0, 0, 0, 35, 0, 27, Blocks.COBBLESTONE_WALL);
        b.fill(18, 0, 27, 24, 0, 27, Blocks.AIR);
        b.fill(1, 0, 27, 17, 0, 27, Blocks.AIR);
        b.fill(25, 0, 27, 34, 0, 27, Blocks.AIR);
        torii(b, 21, 26);
        torii(b, 21, 17);

        // The hall on its stone foot, its doors of paper, under a wide roof.
        b.fill(14, 0, 2, 28, 0, 11, Blocks.STONE_BRICKS);
        for (int x = 19; x <= 23; x++) {
            b.stairs(x, 0, 12, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
        }
        b.fill(15, 0, 3, 27, 0, 10, Blocks.SPRUCE_PLANKS);
        b.walls(16, 1, 4, 26, 3, 9, Blocks.WHITE_TERRACOTTA);
        for (int x : new int[] {16, 19, 23, 26}) {
            b.fill(x, 1, 9, x, 3, 9, Blocks.STRIPPED_DARK_OAK_LOG);
            b.fill(x, 1, 4, x, 3, 4, Blocks.STRIPPED_DARK_OAK_LOG);
        }
        for (int x : new int[] {15, 27}) {
            for (int z : new int[] {3, 10}) {
                b.fill(x, 1, z, x, 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        b.fill(17, 1, 5, 25, 3, 8, Blocks.AIR);
        b.fill(20, 1, 9, 22, 3, 9, Blocks.AIR);
        b.fill(20, 4, 9, 22, 4, 9, Blocks.DARK_OAK_PLANKS);
        for (int in = 0; in <= 5; in++) {
            var state = in % 2 == 0 ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState() : Karakura.top(Blocks.DEEPSLATE_TILE_SLAB);
            b.fill(13 + in, 4 + in / 2, 1 + in, 29 - in, 4 + in / 2, 12 - in, state);
        }
        b.fill(16, 4, 4, 26, 4, 9, Blocks.DARK_OAK_PLANKS);
        b.set(18, 4, 6, KarakuraHouses.LIGHT);
        b.set(24, 4, 6, KarakuraHouses.LIGHT);
        b.fill(20, 1, 5, 22, 1, 5, Karakura.top(Blocks.DARK_OAK_SLAB));
        b.set(21, 2, 5, Blocks.GOLD_BLOCK);
        b.set(20, 2, 5, Blocks.CANDLE);
        b.set(22, 2, 5, Blocks.CANDLE);
        KarakuraHouses.barrel(b, 21, 1, 10, Direction.UP);
        b.set(21, 3, 10, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
        b.set(21, 4, 10, Blocks.DARK_OAK_PLANKS);
        // Two stone beasts and lanterns of stone keep the path.
        for (int x : new int[] {17, 25}) {
            b.set(x, 0, 14, Blocks.CHISELED_STONE_BRICKS);
            b.set(x, 1, 14, Blocks.POLISHED_ANDESITE);
            b.stairs(x, 2, 14, Blocks.ANDESITE_STAIRS, Direction.SOUTH, Half.BOTTOM);
            for (int z : new int[] {20, 24}) {
                b.set(x, 0, z, Blocks.STONE_BRICK_WALL);
                b.set(x, 1, z, Blocks.OCHRE_FROGLIGHT);
                b.set(x, 2, z, Blocks.STONE_BRICK_SLAB);
            }
        }

        // The graves in their rows; one has fresh flowers and a name.
        b.fill(6, -1, 4, 7, -1, 27, Blocks.GRAVEL);
        for (int z = 5; z <= 23; z += 3) {
            for (int x : new int[] {3, 4, 9, 11}) {
                if (x == 4) {
                    continue;
                }
                b.set(x, 0, z, Blocks.SMOOTH_STONE);
                b.set(x, 1, z, (x + z) % 4 == 0 ? Blocks.POLISHED_DIORITE : Blocks.POLISHED_ANDESITE);
                b.set(x, 2, z, Blocks.STONE_BRICK_SLAB);
                if (random.nextInt(3) == 0) {
                    b.set(x, 0, z + 1, random.nextBoolean() ? Blocks.POTTED_OXEYE_DAISY : Blocks.POTTED_ALLIUM);
                }
            }
        }
        b.set(3, 1, 23, Blocks.POLISHED_BLACKSTONE);
        b.sign(3, 1, 24, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, DyeColor.WHITE, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.masaki"), Component.translatable("sign.bleach.karakura.kurosaki"));
        b.set(2, 0, 24, Blocks.POTTED_RED_TULIP);
        b.set(4, 0, 24, Blocks.POTTED_WHITE_TULIP);

        for (int[] tree : new int[][] {{31, 6}, {32, 14}, {30, 21}, {13, 14}, {13, 22}}) {
            Karakura.tree(b, tree[0], 0, tree[1], 5, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
        }
        Karakura.lamp(b, 7, 14);
        Karakura.lamp(b, 28, 25);
        Karakura.lamp(b, 14, 25);
    }
}
