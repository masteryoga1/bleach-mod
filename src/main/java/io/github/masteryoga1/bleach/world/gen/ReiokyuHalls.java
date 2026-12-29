package io.github.masteryoga1.bleach.world.gen;

import static io.github.masteryoga1.bleach.world.ReiokyuPlan.*;
import static io.github.masteryoga1.bleach.world.gen.Reiokyu.*;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The palaces of the Royal Guard, each drawn on its island in its own terms: x and z from the island's middle, y from its
 * ground, its front to the north, where a soul comes from its dais across the round plaza in the middle.
 */
final class ReiokyuHalls {
    /** What lies in the Royal Guard's chests. */
    static final ResourceKey<LootTable> STORES = ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("chests/reiokyu_stores"));
    private static final Block BLACK = ModBlocks.BLACK_PLASTER.get(), SHOJI = ModBlocks.SHOJI.get(), WOOD = Blocks.SPRUCE_PLANKS;

    private ReiokyuHalls() {
    }

    // ---- What they share ----

    /**
     * A hall over this box, its walls so high: a floor, red posts every so often along its walls, white plaster on a black
     * foot between them with paper windows, a door as wide as this either way in the middle of its front, and a roof of two
     * storeys.
     */
    private static void hall(Brush brush, int x0, int z0, int x1, int z1, int tall, int door, Block floor) {
        brush.fill(x0 - 1, -1, z0 - 1, x1 + 1, -1, z1 + 1, STONE);
        brush.fill(x0 + 1, -1, z0 + 1, x1 - 1, -1, z1 - 1, floor);
        brush.fill(x0 - 1, 0, z0 - 1, x1 + 1, tall - 1, z1 + 1, AIR);
        brush.walls(x0, 0, z0, x1, tall - 1, z1, PLASTER);
        brush.walls(x0, 0, z0, x1, 1, z1, BLACK);
        brush.walls(x0, tall - 2, z0, x1, tall - 1, z1, WOOD);
        for (int x = x0 + 3; x < x1 - 2; x++) {
            if ((x - x0) % 6 > 1 && (x - x0) % 6 < 5) {
                brush.fill(x, 3, z0, x, tall - 5, z0, SHOJI);
                brush.fill(x, 3, z1, x, tall - 5, z1, SHOJI);
            }
        }
        for (int z = z0 + 3; z < z1 - 2; z++) {
            if ((z - z0) % 6 > 1 && (z - z0) % 6 < 5) {
                brush.fill(x0, 3, z, x0, tall - 5, z, SHOJI);
                brush.fill(x1, 3, z, x1, tall - 5, z, SHOJI);
            }
        }
        for (int x = x0; x <= x1; x += 6) {
            brush.fill(x, 0, z0, x, tall - 1, z0, PILLAR);
            brush.fill(x, 0, z1, x, tall - 1, z1, PILLAR);
        }
        for (int z = z0; z <= z1; z += 6) {
            brush.fill(x0, 0, z, x0, tall - 1, z, PILLAR);
            brush.fill(x1, 0, z, x1, tall - 1, z, PILLAR);
        }
        for (int x : new int[] {x0, x1}) {
            brush.fill(x, 0, z1, x, tall - 1, z1, PILLAR);
        }
        for (int z : new int[] {z0, z1}) {
            brush.fill(x1, 0, z, x1, tall - 1, z, PILLAR);
        }
        brush.fill(-door, 0, z0, door, tall - 4, z0, AIR);
        for (int side : new int[] {-door - 1, door + 1}) {
            brush.fill(side, 0, z0, side, tall - 1, z0, PILLAR);
        }
        brush.fill(-1, tall - 3, z0 - 1, 1, tall - 2, z0 - 1, CREST);
        roof(brush, x0, tall, z0, x1, z1, 5);
        int over = tall + 5;
        brush.walls(x0 + 5, over, z0 + 5, x1 - 5, over + 2, z1 - 5, PLASTER);
        roof(brush, x0 + 5, over + 3, z0 + 5, x1 - 5, z1 - 5);
    }

    /** Two rows of lanterns under the ceiling, so far to each side of the middle. */
    private static void lanterns(Brush brush, int off, int z0, int z1, int every, int ceiling) {
        for (int z = z0; z <= z1; z += every) {
            for (int x : new int[] {-off, off}) {
                brush.fill(x, ceiling - 3, z, x, ceiling - 1, z, Blocks.CHAIN);
                hang(brush, x, ceiling - 4, z);
            }
        }
    }

    // ---- The Kirinden ----

    /** Tenjirō Kirinji's: a white spring and a red one before a bathhouse, among pines. */
    static void kirinden(Brush brush) {
        spring(brush, WHITE_SPRING, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE);
        spring(brush, BLOOD_SPRING, Blocks.RED_CONCRETE, Blocks.RED_TERRACOTTA);
        hall(brush, -15, 20, 15, 38, 8, 3, WOOD);
        lanterns(brush, 5, 23, 35, 6, 8);
        // Rows of small baths under the windows, a bench down the middle, and what one washes with.
        for (int side : new int[] {-1, 1}) {
            for (int z = 24; z <= 34; z += 5) {
                brush.fill(side * 10, -1, z - 1, side * 13, -1, z + 1, Blocks.SMOOTH_QUARTZ);
                brush.fill(side * 11, -1, z, side * 12, -1, z, Blocks.WATER);
                brush.set(side * 14, 0, z + 2, Blocks.BARREL);
            }
        }
        for (int z = 26; z <= 32; z++) {
            brush.set(0, 0, z, slab(Blocks.SPRUCE_SLAB, SlabType.BOTTOM));
        }
        for (int x = -3; x <= 3; x += 3) {
            brush.set(x, 0, 37, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        }
        brush.chest(13, 0, 21, Direction.WEST, STORES, 101L);
        // The sign of the bath over the door: three plumes of steam in white on blue cloth.
        for (int x = -3; x <= 3; x++) {
            brush.fill(x, 4, 20, x, 4, 20, x % 2 == 0 ? Blocks.BLUE_WOOL : Blocks.WHITE_WOOL);
        }
        for (int[] tree : new int[][] {{-34, -8}, {-28, 20}, {-36, 12}, {33, 22}, {34, -4}, {-18, -26}, {-22, 32}, {24, 32}}) {
            pine(brush, tree[0], 0, tree[1], 9 + Math.floorMod(tree[0], 4));
        }
    }

    /** A pool in the ground with this bed, and rocks of this kind strewn about its edge. */
    private static void spring(Brush brush, Spring spring, Block bed, Block rock) {
        int reach = (int) spring.radius() + 4;
        if (!brush.touches(spring.x() - reach, spring.z() - reach, spring.x() + reach, spring.z() + reach)) {
            return;
        }
        for (int x = spring.x() - reach; x <= spring.x() + reach; x++) {
            for (int z = spring.z() - reach; z <= spring.z() + reach; z++) {
                boolean edge = spring.holds(x - 1, z) || spring.holds(x + 1, z) || spring.holds(x, z - 1) || spring.holds(x, z + 1);
                if (spring.holds(x, z)) {
                    brush.set(x, 0, z, AIR);
                    brush.fill(x, -SPRING_DEPTH, z, x, -1, z, Blocks.WATER);
                    brush.set(x, -SPRING_DEPTH - 1, z, bed);
                } else if (edge) {
                    brush.fill(x, -SPRING_DEPTH - 1, z, x, -1, z, rock);
                    int lump = Math.floorMod(x * 11 + z * 17, 7);
                    brush.fill(x, 0, z, x, 0, z, lump < 3 ? rock : AIR);
                    if (lump == 1) {
                        brush.set(x, 1, z, rock);
                    }
                }
            }
        }
    }

    // ---- The Gatonden ----

    /** Kirio Hikifune's: a great open dining hall with a long table and a kitchen, between fields. */
    static void gatonden(Brush brush) {
        hall(brush, -21, 10, 21, 36, 11, 17, WOOD);
        for (int z = 16; z <= 28; z += 6) {
            for (int x : new int[] {-10, 10}) {
                brush.fill(x, 0, z, x, 10, z, PILLAR);
            }
        }
        for (int x : new int[] {-12, 12}) {
            brush.fill(x, 0, 10, x, 10, 10, PILLAR);
        }
        lanterns(brush, 5, 13, 31, 6, 11);
        lanterns(brush, 16, 13, 31, 6, 11);
        table(brush, 0, 14, 27);
        for (int side : new int[] {-1, 1}) {
            pot(brush, side * 16, 25);
            // The kitchen's counter, and its stoves and stores behind it.
            for (int x = 4; x <= 18; x++) {
                brush.set(side * x, 0, 31, x % 5 == 4 ? Blocks.CRAFTING_TABLE.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
                brush.set(side * x, 0, 35, switch (x % 4) {
                    case 0 -> Blocks.SMOKER.defaultBlockState().setValue(AbstractFurnaceBlock.LIT, true);
                    case 1 -> Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.LIT, true);
                    case 2 -> Blocks.BARREL.defaultBlockState();
                    default -> Blocks.HAY_BLOCK.defaultBlockState();
                });
            }
        }
        brush.chest(-19, 0, 35, Direction.NORTH, STORES, 201L);
        brush.chest(19, 0, 35, Direction.NORTH, STORES, 202L);
        field(brush, -34, -22);
        field(brush, 17, -22);
        for (int[] tree : new int[][] {{-32, 4}, {32, 4}, {-30, 24}, {31, 22}, {-12, -34}}) {
            cherry(brush, tree[0], 0, tree[1], 6 + Math.floorMod(tree[0], 3));
        }
    }

    private static BlockState slab(Block slab, SlabType type) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    /** A long low table down the hall, laid for a feast, with a bench along each side. */
    private static void table(Brush brush, int x, int z0, int z1) {
        for (int z = z0; z <= z1; z++) {
            for (int side = -1; side <= 1; side++) {
                brush.set(x + side, 0, z, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
            }
            for (int side : new int[] {-1, 1}) {
                brush.stairs(x + side * 3, 0, z, Blocks.SPRUCE_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM);
                switch (Math.floorMod(z + side * 2, 6)) {
                    case 0 -> brush.set(x + side, 1, z, Blocks.CAKE);
                    case 1 -> brush.set(x + side, 1, z, Blocks.DECORATED_POT);
                    case 3 -> brush.set(x + side, 1, z, Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
                    case 4 -> brush.set(x + side, 1, z, Blocks.MELON);
                    default -> { }
                }
            }
            if (z % 4 == 2) {
                brush.set(x, 1, z, Blocks.CARVED_PUMPKIN);
            }
        }
    }

    /** A pot of rice as wide as a room, over its fire. */
    private static void pot(Brush brush, int x, int z) {
        brush.disc(x, 0, z, 2.5, 1.5, Blocks.POLISHED_BLACKSTONE_BRICKS);
        brush.set(x, 0, z, Blocks.MAGMA_BLOCK);
        brush.disc(x, 1, z, 3.3, 3.3, Blocks.POLISHED_BLACKSTONE);
        brush.disc(x, 2, z, 3.3, 3.3, Blocks.SNOW_BLOCK);
        brush.disc(x, 2, z, 3.3, 1.2, Blocks.POLISHED_BLACKSTONE);
        brush.set(x, 3, z, Blocks.SNOW_BLOCK);
    }

    /** A field of this corner, 18 by 17: rows of what is ripe or soon will be, each ditch of water within reach of all of it, and a fence. */
    private static void field(Brush brush, int x0, int z0) {
        for (int x = x0; x < x0 + 18; x++) {
            for (int z = z0; z < z0 + 17; z++) {
                int dx = x - x0, dz = z - z0;
                boolean edge = dx == 0 || dz == 0 || dx == 17 || dz == 16;
                brush.set(x, 0, z, AIR);
                if (edge) {
                    brush.set(x, -1, z, Blocks.COARSE_DIRT);
                    // The way in is on the side the dais is on.
                    if (!(dz == 0 && (dx == 8 || dx == 9))) {
                        brush.set(x, 0, z, Blocks.SPRUCE_FENCE);
                    }
                } else if (dx == 4 || dx == 13) {
                    brush.fill(x, -2, z, x, -2, z, Blocks.CLAY);
                    brush.set(x, -1, z, Blocks.WATER);
                } else {
                    brush.set(x, -1, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
                    Block crop = dx < 4 ? Blocks.WHEAT : dx < 9 ? Blocks.CARROTS : dx < 13 ? Blocks.WHEAT : Blocks.POTATOES;
                    brush.set(x, 0, z, crop.defaultBlockState().setValue(CropBlock.AGE, 5 + Math.floorMod(x * 7 + z * 5, 3)));
                }
            }
        }
    }

    // ---- The Hōōden ----

    /** Where the pit's middle lies, how far it reaches, how high it is, and where the stair down to it begins. */
    private static final int PIT_X = 25, PIT_Z = 4, PIT_RADIUS = 9, PIT_HEIGHT = 7, STAIR_X = 26, STAIR_Z = -2;

    /** Ōetsu Nimaiya's: a hall for his feasts with a floor of lights, a hut by it, and under the hut, down a stair, his forge. */
    static void hooden(Brush brush) {
        hall(brush, -15, 14, 15, 36, 9, 3, Blocks.BLACK_CONCRETE);
        for (int x = -7; x <= 7; x++) {
            for (int z = 18; z <= 30; z++) {
                brush.set(x, -2, z, Blocks.SEA_LANTERN);
                int part = Math.floorMod(Math.floorDiv(x + 7, 2) * 2 + Math.floorDiv(z, 2) * 3, 4);
                brush.set(x, -1, z, part == 0 ? Blocks.MAGENTA_STAINED_GLASS : part == 1 ? Blocks.PURPLE_STAINED_GLASS
                        : part == 2 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS);
            }
        }
        // A ball of light over the floor, a stage at its end, and seats of red along the walls.
        brush.fill(0, 7, 24, 0, 8, 24, Blocks.CHAIN);
        brush.set(0, 6, 24, Blocks.PEARLESCENT_FROGLIGHT);
        brush.fill(-9, 0, 33, 9, 0, 35, slab(Blocks.CRIMSON_SLAB, SlabType.BOTTOM));
        for (int side : new int[] {-1, 1}) {
            brush.set(side * 2, 0, 35, Blocks.JUKEBOX);
            brush.fill(side * 4, 0, 35, side * 5, 1, 35, Blocks.NOTE_BLOCK);
            brush.fill(side * 6, 0, 35, side * 6, 3, 35, Blocks.GOLD_BLOCK);
            for (int z = 17; z <= 31; z++) {
                brush.stairs(side * 13, 0, z, Blocks.CRIMSON_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM);
                if (z % 5 == 4) {
                    brush.set(side * 11, 0, z, slab(Blocks.CRIMSON_SLAB, SlabType.TOP));
                    brush.set(side * 11, 1, z, Blocks.MAGENTA_CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true));
                }
            }
            // A sign of lights to each side of the door.
            brush.fill(side * 7, 2, 13, side * 11, 5, 13, Blocks.MAGENTA_CONCRETE);
            brush.fill(side * 8, 3, 13, side * 10, 4, 13, Blocks.SHROOMLIGHT);
        }
        brush.chest(-13, 0, 34, Direction.EAST, STORES, 301L);
        pit(brush);
        hut(brush);
        for (int[] tree : new int[][] {{-34, 10}, {-30, 26}, {-26, -26}, {33, 24}, {12, -32}}) {
            cherry(brush, tree[0], 0, tree[1], 6 + Math.floorMod(tree[0], 3));
        }
    }

    /** The round dark hall under the ground, where the nameless blades stand in its floor, and its forge. */
    private static void pit(Brush brush) {
        int reach = PIT_RADIUS + 2, floor = -PIT_DEPTH;
        if (!brush.touches(PIT_X - reach, PIT_Z - reach, PIT_X + reach, PIT_Z + reach)) {
            return;
        }
        for (int x = PIT_X - reach; x <= PIT_X + reach; x++) {
            for (int z = PIT_Z - reach; z <= PIT_Z + reach; z++) {
                double out = Math.hypot(x - PIT_X, z - PIT_Z);
                if (out >= PIT_RADIUS + 1.5) {
                    continue;
                }
                brush.fill(x, floor - 1, z, x, floor + PIT_HEIGHT, z, out < PIT_RADIUS && x % 4 == 0 && z % 4 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_BRICKS);
                if (out < PIT_RADIUS) {
                    brush.fill(x, floor, z, x, floor + PIT_HEIGHT - 1, z, AIR);
                    brush.set(x, floor - 1, z, Blocks.POLISHED_DEEPSLATE);
                    // The blades, but on the way from the stair to the forge.
                    if (Math.floorMod(x * 3 + z * 5, 7) == 0 && out < PIT_RADIUS - 1.0 && x > PIT_X - 4 && !(x > STAIR_X - 2 && x < STAIR_X + 3)) {
                        brush.set(x, floor, z, Blocks.IRON_BARS);
                    } else if (Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 0 && out < PIT_RADIUS - 1.0) {
                        brush.set(x, floor + PIT_HEIGHT - 1, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                    }
                }
            }
        }
        // The forge along the west wall, behind where its master stands.
        int west = PIT_X - PIT_RADIUS + 2;
        brush.set(west, floor, PIT_Z - 2, Blocks.LAVA_CAULDRON);
        brush.set(west, floor, PIT_Z - 1, facing(Blocks.BLAST_FURNACE, Direction.EAST).setValue(AbstractFurnaceBlock.LIT, true));
        brush.set(west, floor, PIT_Z, facing(Blocks.BLAST_FURNACE, Direction.EAST).setValue(AbstractFurnaceBlock.LIT, true));
        brush.set(west, floor, PIT_Z + 1, Blocks.SMITHING_TABLE);
        brush.set(west, floor, PIT_Z + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        brush.set(west + 1, floor, PIT_Z - 4, Blocks.ANVIL);
        brush.chest(west + 2, floor, PIT_Z + 5, Direction.NORTH, STORES, 302L);
        // The stair down, a step to a block, with room for a head over it.
        for (int down = 0; down < PIT_DEPTH; down++) {
            int z = STAIR_Z + down;
            for (int x = STAIR_X; x <= STAIR_X + 1; x++) {
                brush.fill(x, -down, z, x, 3 - down, z, AIR);
                brush.stairs(x, -1 - down, z, Blocks.DEEPSLATE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
                brush.set(x, -2 - down, z, Blocks.DEEPSLATE_BRICKS);
            }
        }
    }

    /** The hut over the stair: old boards with holes in them, and a crooked roof. */
    private static void hut(Brush brush) {
        int x0 = 21, x1 = 30, z0 = -5, z1 = 5;
        brush.fill(x0, 0, z0, x1, 3, z1, AIR);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean wall = x == x0 || x == x1 || z == z0 || z == z1, stair = x >= STAIR_X && x <= STAIR_X + 1 && z >= STAIR_Z;
                if (!stair || z > STAIR_Z + 4) {
                    brush.set(x, -1, z, wall ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
                }
                int worn = Math.floorMod(x * 13 + z * 29, 11);
                if (wall) {
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    brush.fill(x, 0, z, x, 3, z, corner ? Blocks.SPRUCE_LOG : worn < 3 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
                    if (!corner && worn == 5) {
                        brush.set(x, 2, z, Blocks.COBWEB);
                    }
                }
                brush.set(x, 4, z, slab(worn < 5 ? Blocks.DARK_OAK_SLAB : Blocks.SPRUCE_SLAB, worn == 7 ? SlabType.DOUBLE : SlabType.BOTTOM));
            }
        }
        brush.fill(x0, 0, -1, x0, 2, 1, AIR);
        brush.fill(x0 - 1, 3, -2, x0 - 1, 3, 2, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
        brush.set(x0 + 1, 3, 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        brush.set(x1 - 1, 0, z0 + 1, Blocks.BARREL);
        brush.set(x1 - 1, 1, z0 + 1, Blocks.SKELETON_SKULL);
        // A rail about the hole in its floor.
        brush.fill(STAIR_X - 1, 0, STAIR_Z, STAIR_X - 1, 0, STAIR_Z + 4, Blocks.SPRUCE_FENCE);
        brush.fill(STAIR_X + 2, 0, STAIR_Z, STAIR_X + 2, 0, STAIR_Z + 4, Blocks.SPRUCE_FENCE);
        brush.fill(STAIR_X, 0, STAIR_Z + 5, STAIR_X + 1, 0, STAIR_Z + 5, Blocks.SPRUCE_FENCE);
    }

    // ---- Senjumaru's palace ----

    /** The cloths of her hall, in the order they hang in. */
    private static final Block[] CLOTHS = {Blocks.WHITE_WOOL, Blocks.PURPLE_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.MAGENTA_WOOL, Blocks.YELLOW_WOOL,
            Blocks.LIGHT_BLUE_WOOL, Blocks.PINK_WOOL};

    /** Senjumaru Shutara's: a hall hung with cloth, her cushion at its end under six golden arms, and cloths drying before it. */
    static void senjumaru(Brush brush) {
        hall(brush, -18, 12, 18, 36, 13, 3, ModBlocks.TATAMI.get());
        lanterns(brush, 3, 15, 33, 6, 13);
        for (int i = 0; i < 4; i++) {
            for (int side : new int[] {-1, 1}) {
                for (int off = 7; off <= 13; off += 6) {
                    int z = 16 + i * 5, low = 3 + Math.floorMod(i * 5 + off + side, 3);
                    brush.fill(side * off, low, z, side * off, 12, z + 2, CLOTHS[Math.floorMod(i * 3 + off + side * 2, CLOTHS.length)]);
                }
                brush.set(side * 16, 0, 16 + i * 5, Blocks.LOOM);
                brush.set(side * 16, 0, 18 + i * 5, Blocks.BONE_BLOCK);
                brush.set(side * 16, 1, 18 + i * 5, CLOTHS[(i * 2 + side + 1) % CLOTHS.length]);
            }
        }
        // Her cushion, and behind it on a dark wall her six arms, each with its needle.
        brush.fill(-3, 0, 30, 3, 0, 33, Blocks.PURPLE_CARPET);
        brush.fill(-1, 0, 32, 1, 0, 33, Blocks.MAGENTA_WOOL);
        brush.fill(-11, 0, 35, 11, 12, 35, BLACK);
        for (int side : new int[] {-1, 1}) {
            int[][] arms = {{5, 8, 9, 11}, {6, 5, 10, 6}, {5, 2, 9, 1}};
            for (int[] arm : arms) {
                line(brush, side, 4, side * arm[0], arm[1], 34, Blocks.GOLD_BLOCK);
                line(brush, side * arm[0], arm[1], side * arm[2], arm[3], 34, Blocks.GOLD_BLOCK);
                brush.set(side * arm[2], arm[3] + 1, 34, Blocks.END_ROD);
            }
        }
        brush.chest(15, 0, 34, Direction.WEST, STORES, 401L);
        int[][] frames = {{6, -27}, {14, -20}, {22, -13}, {-34, -12}, {-34, -2}, {24, 0}};
        for (int i = 0; i < frames.length; i++) {
            dryingFrame(brush, frames[i][0], frames[i][1], CLOTHS[i], CLOTHS[(i + 3) % CLOTHS.length]);
        }
        for (int[] tree : new int[][] {{-30, 14}, {-26, 28}, {28, 22}, {30, 12}}) {
            cherry(brush, tree[0], 0, tree[1], 6 + Math.floorMod(tree[0], 3));
        }
    }

    /** A line of blocks from one place on a wall to another. */
    private static void line(Brush brush, int x0, int y0, int x1, int y1, int z, Block block) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(x0 + (x1 - x0) * i / (float) steps), y = Math.round(y0 + (y1 - y0) * i / (float) steps);
            brush.set(x, y, z, block);
        }
    }

    /** Two posts and a beam, ten blocks wide, with two cloths over it. */
    private static void dryingFrame(Brush brush, int x, int z, Block first, Block second) {
        for (int end : new int[] {x, x + 10}) {
            brush.fill(end, 0, z, end, 6, z, Blocks.SPRUCE_LOG);
        }
        brush.fill(x + 1, 6, z, x + 9, 6, z, Blocks.SPRUCE_FENCE);
        for (int i = 1; i <= 9; i++) {
            if (i != 5) {
                brush.fill(x + i, 2 + (i % 3 == 0 ? 1 : 0), z, x + i, 5, z, i < 5 ? first : second);
            }
        }
    }

    // ---- Ichibē's dojo ----

    /** On the mountain's top, from the height of its ground: an open dojo of plain wood, and in it a scroll with one stroke on it. */
    static void dojo(Brush brush) {
        brush.fill(-10, -1, -6, 10, -1, 8, STONE);
        brush.fill(-8, -1, -4, 8, -1, 6, ModBlocks.TATAMI.get());
        for (int x = -9; x <= 9; x += 6) {
            for (int z = -5; z <= 7; z += 6) {
                if (Math.abs(x) == 9 || z != 1) {
                    brush.fill(x, 0, z, x, 5, z, Blocks.STRIPPED_SPRUCE_LOG);
                }
            }
        }
        for (int z : new int[] {-5, 7}) {
            brush.fill(-9, 5, z, 9, 5, z, Blocks.SPRUCE_PLANKS);
        }
        for (int x : new int[] {-9, 9}) {
            brush.fill(x, 5, -5, x, 5, 7, Blocks.SPRUCE_PLANKS);
        }
        roof(brush, -9, 6, -5, 9, 7);
        // The scroll: the stroke that is the one in his blade's name.
        brush.fill(-4, 0, -5, 4, 4, -5, Blocks.WHITE_CONCRETE);
        brush.fill(-3, 2, -5, 3, 2, -5, Blocks.BLACK_CONCRETE);
        brush.set(3, 3, -5, Blocks.BLACK_CONCRETE);
        // His ink, and a brush as long as a man is tall lying by it.
        for (int side : new int[] {-1, 1}) {
            brush.set(side * 6, 0, -4, side < 0 ? Blocks.BLACK_CONCRETE : Blocks.POLISHED_BLACKSTONE);
            brush.set(side * 6, 1, -4, side < 0 ? Blocks.BLACK_CARPET : Blocks.CANDLE);
            for (int z = -2; z <= 4; z += 6) {
                hang(brush, side * 5, 5, z);
            }
        }
        brush.fill(-8, 0, -1, -8, 0, 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        brush.set(-8, 0, 3, Blocks.BLACK_WOOL);
        brush.chest(8, 0, 5, Direction.WEST, STORES, 501L);
        // Red beads in a ring about it, as on his neck.
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            brush.set((int) Math.round(Math.cos(angle) * 16.0), -1, (int) Math.round(Math.sin(angle) * 16.0), Blocks.RED_CONCRETE);
        }
    }

    private static BlockState facing(Block block, Direction to) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, to);
    }
}
