package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The houses, flats and shops of Karakura Town, each drawn in its lot's own terms with its front to the south: y 0 is the
 * lowest block over the street and a storey is {@link #STOREY} high with the floor over it.
 */
final class KarakuraHouses {
    static final int STOREY = 4;
    private static final ResourceKey<LootTable> HOUSE_LOOT = loot("chests/karakura_house"), SHOP_LOOT = loot("chests/karakura_shop"), FRIDGE_LOOT = loot("chests/karakura_fridge");
    static final Block GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, CLEAR = Blocks.GLASS_PANE, LIGHT = Blocks.PEARLESCENT_FROGLIGHT;

    /** What a house is built of: below, above, between, its roof, its floors, its door, its garden's wall. */
    private record Look(Block below, Block above, Block trim, Block roof, Block floor, Block door, Block wall) {
    }

    private static final Look[] LOOKS = {
            new Look(Blocks.WHITE_TERRACOTTA, Blocks.WHITE_CONCRETE, Blocks.DARK_OAK_PLANKS, Blocks.DEEPSLATE_TILE_SLAB,
                    Blocks.OAK_PLANKS, Blocks.DARK_OAK_DOOR, Blocks.STONE_BRICKS),
            new Look(Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.SPRUCE_PLANKS, Blocks.BRICK_SLAB,
                    Blocks.BIRCH_PLANKS, Blocks.SPRUCE_DOOR, Blocks.BRICKS),
            new Look(Blocks.CALCITE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.DARK_PRISMARINE_SLAB,
                    Blocks.OAK_PLANKS, Blocks.BIRCH_DOOR, Blocks.POLISHED_ANDESITE),
            new Look(Blocks.MUD_BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.DEEPSLATE_BRICK_SLAB,
                    Blocks.SPRUCE_PLANKS, Blocks.OAK_DOOR, Blocks.STONE_BRICKS),
            new Look(Blocks.TERRACOTTA, Blocks.SMOOTH_QUARTZ, Blocks.DARK_OAK_PLANKS, Blocks.NETHER_BRICK_SLAB,
                    Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_DOOR, Blocks.POLISHED_GRANITE)};
    private static final Block[] CARS = {Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE,
            Blocks.LIGHT_GRAY_CONCRETE};

    private KarakuraHouses() {
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id(name));
    }

    // ---- What they share ----

    /** The walls of so many storeys between these corners, a floor under each, a ceiling over the last, and a light in each. */
    static void shell(Brush b, int x0, int z0, int x1, int z1, int storeys, int storey, Block below, Block above, Block trim, Block floor) {
        for (int at = 0; at < storeys; at++) {
            int foot = at * storey;
            b.fill(x0, foot - 1, z0, x1, foot - 1, z1, at == 0 ? Blocks.STONE_BRICKS : trim);
            b.fill(x0 + 1, foot - 1, z0 + 1, x1 - 1, foot - 1, z1 - 1, floor);
            b.fill(x0 + 1, foot, z0 + 1, x1 - 1, foot + storey - 2, z1 - 1, Blocks.AIR);
            b.walls(x0, foot, z0, x1, foot + storey - 2, z1, at == 0 ? below : above);
        }
        b.fill(x0, storeys * storey - 1, z0, x1, storeys * storey - 1, z1, trim);
    }

    /** A low roof of slabs, half a block to each column in from its edge on all sides, over these columns, its eaves at y. */
    private static void hipped(Brush b, int x0, int z0, int x1, int z1, int y, Block slab) {
        for (int in = 0; x0 + in <= x1 - in && z0 + in <= z1 - in; in++) {
            var state = in % 2 == 0 ? slab.defaultBlockState() : Karakura.top(slab);
            int at = y + in / 2;
            b.fill(x0 + in, at, z0 + in, x1 - in, at, z0 + in, state);
            b.fill(x0 + in, at, z1 - in, x1 - in, at, z1 - in, state);
            b.fill(x0 + in, at, z0 + in, x0 + in, at, z1 - in, state);
            b.fill(x1 - in, at, z0 + in, x1 - in, at, z1 - in, state);
        }
    }

    /** Stairs of a storey's height, this wide, up from here this way along x, through a hole in the floor over them. */
    static void flight(Brush b, int x, int y, int z, int way, int storey, int width, Block stairs) {
        Direction up = way > 0 ? Direction.EAST : Direction.WEST;
        for (int step = 0; step < storey; step++) {
            int at = x + way * step;
            // Under a low ceiling the first step needs the hole too, or whoever climbs it knocks their head.
            if (step > 0 || storey < 5) {
                b.fill(at, y + storey - 1, z, at, y + storey - 1, z + width - 1, Blocks.AIR);
            }
            for (int across = z; across < z + width; across++) {
                b.stairs(at, y + step, across, stairs, up, Half.BOTTOM);
                if (step > 0) {
                    b.stairs(at, y + step - 1, across, stairs, up.getOpposite(), Half.TOP);
                }
            }
        }
    }

    static void barrel(Brush b, int x, int y, int z, Direction facing) {
        b.set(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing));
    }

    /** Shelves filled at random this high along these columns, by what is sold there. */
    private static void shelves(Brush b, RandomSource random, int x0, int y0, int z0, int x1, int y1, int z1, Block... wares) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    b.set(x, y, z, wares[random.nextInt(wares.length)]);
                }
            }
        }
    }

    private static void table(Brush b, int x, int y, int z, Block post, Block top) {
        b.set(x, y, z, post);
        b.set(x, y + 1, z, top);
    }

    // ---- A house ----

    static void house(Brush b, RandomSource random) {
        Look look = LOOKS[random.nextInt(LOOKS.length)];
        int left = 2, right = 10, back = 1, front = 8, door = 6;
        // The garden, behind a wall with a gate, a path to the door, a tree or a car.
        b.fill(0, -1, 0, 11, -1, 13, Blocks.GRASS_BLOCK);
        b.walls(0, 0, 0, 11, 0, 13, look.wall);
        b.set(door, 0, 13, Blocks.AIR);
        b.fill(door, -1, 9, door, -1, 13, Blocks.SMOOTH_STONE);
        b.set(door - 1, 1, 13, Blocks.LANTERN);
        if (random.nextBoolean()) {
            b.fill(8, 0, 13, 9, 0, 13, Blocks.AIR);
            b.fill(8, -1, 9, 9, -1, 13, Blocks.SMOOTH_STONE);
            Karakura.car(b, 8, 9, CARS[random.nextInt(CARS.length)]);
        } else {
            b.set(8, 0, 11, Blocks.AZALEA);
            b.set(9, 0, 10, Blocks.FLOWERING_AZALEA);
        }
        Karakura.tree(b, 2, 0, 11, 2 + random.nextInt(2), Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        for (int i = 0; i < 4; i++) {
            b.set(3 + random.nextInt(3), 0, 10 + random.nextInt(3), random.nextBoolean() ? Blocks.PINK_TULIP : Blocks.OXEYE_DAISY);
        }

        shell(b, left, back, right, front, 2, STOREY, look.below, look.above, look.trim, look.floor);
        hipped(b, left - 1, back - 1, right + 1, front + 1, 2 * STOREY, look.roof);
        b.fill(left, 2 * STOREY, back, right, 2 * STOREY, front, look.trim);
        hipped(b, left - 1, back - 1, right + 1, front + 1, 2 * STOREY, look.roof);
        for (int y : new int[] {1, STOREY + 1}) {
            b.fill(3, y, front, 4, y + 1, front, CLEAR);
            b.fill(8, y, front, 9, y + 1, front, CLEAR);
            b.fill(left, y, 4, left, y + 1, 5, CLEAR);
            b.fill(right, y, 4, right, y + 1, 5, CLEAR);
        }
        b.fill(5, STOREY + 1, front, 7, STOREY + 2, front, CLEAR);
        // A balcony over the door, to hang the washing on.
        b.fill(4, STOREY - 1, front + 1, 8, STOREY - 1, front + 1, look.trim);
        b.fill(4, STOREY, front + 1, 8, STOREY, front + 1, Blocks.IRON_BARS);
        b.door(door, 0, front, look.door, Direction.NORTH);

        // Below: a room to live in on the left, a kitchen on the right, stairs along the back wall.
        for (int y : new int[] {STOREY - 1, 2 * STOREY - 1}) {
            b.set(6, y, 5, LIGHT);
        }
        flight(b, 8, 0, 2, -1, STOREY, 1, Blocks.OAK_STAIRS);
        Block rug = random.nextBoolean() ? Blocks.GREEN_CARPET : Blocks.ORANGE_CARPET;
        b.fill(4, 0, 4, 5, 0, 6, rug);
        for (int z = 4; z <= 6; z++) {
            b.stairs(3, 0, z, Blocks.BIRCH_STAIRS, Direction.WEST, Half.BOTTOM);
        }
        table(b, 5, 0, 5, Blocks.OAK_FENCE, Blocks.OAK_PRESSURE_PLATE);
        b.set(9, 0, 4, Brush.facing(ModBlocks.STOVE.get(), Direction.WEST));
        b.set(9, 0, 5, Blocks.CRAFTING_TABLE);
        // Not out of the house's own chance, which would change all that follows.
        b.fridge(9, 0, 6, Direction.WEST, FRIDGE_LOOT, 0L);
        b.set(9, 0, 7, Blocks.CAULDRON);
        b.set(3, 0, 3, Blocks.BOOKSHELF);
        // Above: two beds, a desk and what the family keeps.
        int up = STOREY;
        b.bed(9, up, 6, random.nextBoolean() ? Blocks.BLUE_BED : Blocks.GREEN_BED, Direction.SOUTH);
        b.bed(3, up, 6, random.nextBoolean() ? Blocks.PINK_BED : Blocks.YELLOW_BED, Direction.SOUTH);
        b.fill(5, up, 4, 7, up, 6, Blocks.WHITE_CARPET);
        b.set(3, up, 3, Blocks.BOOKSHELF);
        barrel(b, 3, up, 4, Direction.EAST);
        long seed = random.nextLong();
        if (random.nextInt(100) < 60) {
            b.chest(9, up, 4, Direction.WEST, HOUSE_LOOT, seed);
        }
    }

    // ---- Where the Kurosaki live ----

    /** The Kurosaki Clinic: the surgery on the left, the family's rooms on the right and above. */
    static void clinic(Brush b) {
        int left = 1, right = 17, back = 1, front = 9;
        b.fill(0, -1, 0, 18, -1, 13, Blocks.GRASS_BLOCK);
        b.fill(3, -1, 10, 8, -1, 13, Blocks.SMOOTH_STONE);
        b.fill(14, -1, 10, 14, -1, 13, Blocks.SMOOTH_STONE);
        b.fill(9, 0, 13, 18, 0, 13, Blocks.POLISHED_ANDESITE);
        b.set(14, 0, 13, Blocks.AIR);
        b.set(0, 0, 13, Blocks.POLISHED_ANDESITE);
        b.set(9, 1, 13, Blocks.LANTERN);
        Karakura.tree(b, 11, 0, 11, 2, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        b.set(16, 0, 11, Blocks.FLOWERING_AZALEA);
        b.set(17, 0, 12, Blocks.AZALEA);

        shell(b, left, back, right, front, 2, STOREY, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE,
                Blocks.BIRCH_PLANKS);
        b.fill(left, -1, back + 1, 10, -1, front - 1, Blocks.SMOOTH_QUARTZ);
        b.fill(left, 2 * STOREY, back, right, 2 * STOREY, front, Blocks.LIGHT_GRAY_CONCRETE);
        hipped(b, left - 1, back - 1, right + 1, front + 1, 2 * STOREY, Blocks.DEEPSLATE_TILE_SLAB);
        for (int y : new int[] {1, STOREY + 1}) {
            b.fill(12, y, front, 12, y + 1, front, CLEAR);
            b.fill(16, y, front, 16, y + 1, front, CLEAR);
            b.fill(left, y, 3, left, y + 1, 4, CLEAR);
            b.fill(right, y, 5, right, y + 1, 6, CLEAR);
            b.fill(8, y, front, 9, y + 1, front, CLEAR);
            b.fill(2, y, front, 3, y + 1, front, CLEAR);
        }
        b.fill(5, STOREY + 1, front, 6, STOREY + 2, front, CLEAR);
        b.door(5, 0, front, Blocks.BIRCH_DOOR, Direction.NORTH);
        b.set(6, 0, front, Blocks.WHITE_CONCRETE);
        b.set(6, 1, front, CLEAR);
        b.door(14, 0, front, Blocks.DARK_OAK_DOOR, Direction.NORTH);
        b.fill(3, STOREY - 1, front + 1, 8, STOREY - 1, front + 1, Blocks.LIGHT_GRAY_CONCRETE);
        b.sign(5, 3 - 1, front + 1, Blocks.BIRCH_WALL_SIGN, Direction.SOUTH, DyeColor.BLACK, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.clinic"), Component.translatable("sign.bleach.karakura.clinic.open"));
        b.sign(15, 1, front + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, DyeColor.WHITE, false, Component.empty(),
                Component.translatable("sign.bleach.karakura.kurosaki"));
        // A green cross, to be seen from the road.
        b.fill(10, STOREY + 1, front + 1, 10, STOREY + 3, front + 1, Blocks.LIME_CONCRETE);
        b.set(9, STOREY + 2, front + 1, Blocks.LIME_CONCRETE);
        b.set(11, STOREY + 2, front + 1, Blocks.LIME_CONCRETE);

        for (int y : new int[] {STOREY - 1, 2 * STOREY - 1}) {
            for (int x : new int[] {4, 8, 14}) {
                b.set(x, y, 7, LIGHT);
                b.set(x, y, 3, LIGHT);
            }
        }
        // The surgery: seats to wait on, a desk, and behind a wall two beds, a sink and the medicines.
        b.fill(11, 0, back + 1, 11, 2, front - 1, Blocks.WHITE_CONCRETE);
        b.fill(2, 0, 5, 10, 2, 5, Blocks.WHITE_CONCRETE);
        b.door(4, 0, 5, Blocks.BIRCH_DOOR, Direction.NORTH);
        b.door(11, 0, 7, Blocks.BIRCH_DOOR, Direction.WEST);
        for (int z = 6; z <= 8; z++) {
            b.stairs(2, 0, z, Blocks.WARPED_STAIRS, Direction.WEST, Half.BOTTOM);
        }
        b.fill(8, 0, 6, 8, 0, 7, Karakura.top(Blocks.BIRCH_SLAB));
        b.set(8, 1, 7, Blocks.POTTED_WHITE_TULIP);
        b.bed(7, 0, 3, Blocks.WHITE_BED, Direction.NORTH);
        b.bed(9, 0, 3, Blocks.WHITE_BED, Direction.NORTH);
        b.fill(8, 0, 2, 8, 1, 3, Blocks.WHITE_STAINED_GLASS_PANE);
        b.set(2, 0, 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        b.set(3, 0, 2, Karakura.top(Blocks.BIRCH_SLAB));
        b.set(3, 1, 2, Blocks.BREWING_STAND);
        barrel(b, 5, 0, 2, Direction.SOUTH);
        b.set(5, 1, 2, Blocks.CHISELED_BOOKSHELF);
        // The family's room: a table for four, the kitchen Yuzu rules, and the stairs along the back wall.
        table(b, 14, 0, 6, Blocks.OAK_FENCE, Blocks.OAK_PRESSURE_PLATE);
        b.stairs(13, 0, 6, Blocks.OAK_STAIRS, Direction.WEST, Half.BOTTOM);
        b.stairs(15, 0, 6, Blocks.OAK_STAIRS, Direction.EAST, Half.BOTTOM);
        b.stairs(14, 0, 5, Blocks.OAK_STAIRS, Direction.NORTH, Half.BOTTOM);
        b.set(16, 0, 4, Brush.facing(ModBlocks.STOVE.get(), Direction.WEST));
        b.set(16, 0, 5, Blocks.CRAFTING_TABLE);
        b.fridge(12, 0, 4, Direction.EAST, FRIDGE_LOOT, 0L);
        b.set(12, 0, 5, Blocks.CAULDRON);
        flight(b, 16, 0, 2, -1, STOREY, 1, Blocks.OAK_STAIRS);
        // Above, a passage along the back, and off it Ichigo's room with its closet, the twins' and their father's.
        int up = STOREY;
        b.fill(2, up, 4, 16, up + 2, 4, Blocks.WHITE_CONCRETE);
        b.fill(6, up, 5, 6, up + 2, 8, Blocks.WHITE_CONCRETE);
        b.fill(11, up, 5, 11, up + 2, 8, Blocks.WHITE_CONCRETE);
        for (int door : new int[] {5, 8, 13}) {
            b.door(door, up, 4, Blocks.OAK_DOOR, Direction.NORTH);
        }
        b.bed(3, up, 7, Blocks.BLUE_BED, Direction.SOUTH);
        b.set(5, up, 8, Karakura.top(Blocks.OAK_SLAB));
        b.stairs(5, up, 7, Blocks.OAK_STAIRS, Direction.NORTH, Half.BOTTOM);
        // The closet, with room for somebody small to sleep on its shelf.
        b.fill(2, up, 5, 2, up, 6, Blocks.SPRUCE_PLANKS);
        b.fill(2, up + 1, 5, 2, up + 1, 6, Blocks.WHITE_CARPET);
        b.set(3, up, 5, Blocks.BOOKSHELF);
        b.bed(7, up, 7, Blocks.YELLOW_BED, Direction.SOUTH);
        b.bed(10, up, 7, Blocks.PINK_BED, Direction.SOUTH);
        b.fill(8, up, 6, 9, up, 7, Blocks.WHITE_CARPET);
        b.bed(16, up, 7, Blocks.RED_BED, Direction.SOUTH);
        b.set(12, up, 8, Blocks.BOOKSHELF);
        b.chest(12, up, 6, Direction.EAST, HOUSE_LOOT, 15L);
        b.set(2, up, 2, Blocks.POTTED_FERN);
    }

    // ---- Flats ----

    /** Three storeys of small flats off open passages, their stairs at one end. */
    static void apartments(Brush b, RandomSource random) {
        int left = 1, right = 19, back = 1, front = 9;
        b.fill(0, -1, 0, 23, -1, 13, Blocks.GRASS_BLOCK);
        b.fill(1, -1, 10, 22, -1, 13, Blocks.SMOOTH_STONE);
        shell(b, left, back, right, front, 3, STOREY, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.BROWN_TERRACOTTA, Blocks.OAK_PLANKS);
        b.fill(20, -1, 1, 22, -1, 11, Blocks.SMOOTH_STONE);
        for (int storey = 1; storey <= 3; storey++) {
            int y = storey * STOREY - 1;
            b.fill(1, y, 10, 22, y, 11, Blocks.SMOOTH_STONE);
            b.fill(20, y, 1, 22, y, 9, Blocks.SMOOTH_STONE);
            if (storey < 3) {
                b.fill(1, y + 1, 11, 22, y + 1, 11, Blocks.IRON_BARS);
                b.fill(22, y + 1, 1, 22, y + 1, 11, Blocks.IRON_BARS);
                b.fill(20, y + 1, 1, 22, y + 1, 1, Blocks.IRON_BARS);
            }
            for (int x : new int[] {4, 10, 16, 21}) {
                b.set(x, y, 10, LIGHT);
            }
        }
        b.fill(left, 3 * STOREY, back, right, 3 * STOREY, back, Blocks.BROWN_TERRACOTTA);
        for (int x : new int[] {1, 22}) {
            b.fill(x, 0, 11, x, 3 * STOREY - 2, 11, Blocks.BROWN_TERRACOTTA);
        }
        for (int storey = 0; storey < 2; storey++) {
            // Up along the open end: the passage runs on beside the steps.
            int y = storey * STOREY;
            for (int step = 0; step < STOREY; step++) {
                int z = 8 - step;
                b.stairs(20, y + step, z, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
                // The upper flight has none, or it would hang too low over the one below.
                if (step > 0 && storey == 0) {
                    b.stairs(20, y + step - 1, z, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, Half.TOP);
                }
                if (step < STOREY - 1) {
                    b.set(20, y + STOREY - 1, z, Blocks.AIR);
                }
            }
        }
        for (int storey = 0; storey < 3; storey++) {
            int y = storey * STOREY;
            b.fill(7, y, back + 1, 7, y + 2, front - 1, Blocks.SMOOTH_SANDSTONE);
            b.fill(13, y, back + 1, 13, y + 2, front - 1, Blocks.SMOOTH_SANDSTONE);
            for (int flat = 0; flat < 3; flat++) {
                int x = 2 + 6 * flat;
                b.door(x + 1, y, front, Blocks.SPRUCE_DOOR, Direction.NORTH);
                b.fill(x + 3, y + 1, front, x + 4, y + 1, front, CLEAR);
                b.fill(x + 1, y + 1, back, x + 3, y + 2, back, CLEAR);
                b.set(x + 2, y + STOREY - 1, 5, LIGHT);
                Block bed = switch (random.nextInt(4)) {
                    case 0 -> Blocks.ORANGE_BED;
                    case 1 -> Blocks.LIME_BED;
                    case 2 -> Blocks.LIGHT_BLUE_BED;
                    default -> Blocks.PINK_BED;
                };
                b.bed(x, y, 3, bed, Direction.NORTH);
                b.set(x + 4, y, 7, Brush.facing(ModBlocks.STOVE.get(), Direction.WEST));
                b.set(x + 4, y, 6, Blocks.CAULDRON);
                table(b, x + 2, y, 4, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_PRESSURE_PLATE);
                barrel(b, x + 4, y, 2, Direction.WEST);
                long seed = random.nextLong();
                if (random.nextInt(100) < 30) {
                    b.chest(x + 4, y, 3, Direction.WEST, HOUSE_LOOT, seed);
                }
            }
        }
    }

    // ---- Shops ----

    /** A shop that never shuts, all glass, at the corner of the avenue. */
    static void mart(Brush b, RandomSource random) {
        int left = 1, right = 15, back = 1, front = 10;
        b.fill(0, -1, 0, 16, -1, 13, Blocks.SMOOTH_STONE);
        shell(b, left, back, right, front, 1, 5, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_QUARTZ);
        b.fill(left + 1, 0, front, right - 1, 2, front, GLASS);
        b.fill(right, 0, 5, right, 2, front - 1, GLASS);
        for (int side = 0; side < 2; side++) {
            for (int stripe = 0; stripe < 3; stripe++) {
                Block colour = stripe == 0 ? Blocks.GREEN_CONCRETE : stripe == 1 ? Blocks.WHITE_CONCRETE : Blocks.ORANGE_CONCRETE;
                if (side == 0) {
                    b.fill(left - 1, 3 + stripe, front + 1, right + 1, 3 + stripe, front + 1, colour);
                } else {
                    b.fill(right + 1, 3 + stripe, back, right + 1, 3 + stripe, front + 1, colour);
                }
            }
        }
        b.fill(7, 0, front, 8, 1, front, Blocks.AIR);
        b.sign(6, 4, front + 2, Blocks.BIRCH_WALL_SIGN, Direction.SOUTH, DyeColor.GREEN, true, Component.empty(),
                Component.translatable("sign.bleach.karakura.mart"), Component.translatable("sign.bleach.karakura.mart.hours"));
        for (int x = 3; x <= 13; x += 5) {
            b.set(x, 4, 3, LIGHT);
            b.set(x, 4, 7, LIGHT);
        }
        b.fill(2, 0, 7, 4, 0, 7, Karakura.top(Blocks.BIRCH_SLAB));
        b.fill(4, 0, 8, 4, 0, 8, Karakura.top(Blocks.BIRCH_SLAB));
        b.set(3, 1, 7, Blocks.LIGHT_GRAY_CONCRETE);
        for (int row : new int[] {6, 9, 12}) {
            shelves(b, random, row, 0, 4, row, 1, 7, Blocks.BARREL, Blocks.MELON, Blocks.HAY_BLOCK, Blocks.PUMPKIN, Blocks.CHISELED_BOOKSHELF,
                    Blocks.DRIED_KELP_BLOCK, Blocks.HONEYCOMB_BLOCK);
        }
        b.fill(2, 0, 2, 13, 0, 2, Blocks.WHITE_CONCRETE);
        shelves(b, random, 2, 1, 2, 13, 1, 2, Blocks.BLUE_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS,
                Blocks.RED_STAINED_GLASS, Blocks.PEARLESCENT_FROGLIGHT);
        b.chest(2, 0, 4, Direction.EAST, SHOP_LOOT, random.nextLong());
        b.fill(3, 5, 3, 5, 5, 5, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(10, 5, 3, 11, 5, 4, Blocks.IRON_BLOCK);
    }

    /** One of a row of shops, a striped awning over its front and a room over it. */
    static void shop(Brush b, KarakuraPlan.Kind kind, RandomSource random) {
        int right = 8, back = 1, front = 10;
        Block walls = switch (kind) {
            case BAKERY -> Blocks.PINK_TERRACOTTA;
            case ODD_JOBS -> Blocks.LIGHT_GRAY_CONCRETE;
            case RAMEN -> Blocks.SPRUCE_PLANKS;
            default -> Blocks.BRICKS;
        };
        Block awning = switch (kind) {
            case BAKERY -> Blocks.PINK_WOOL;
            case ODD_JOBS -> Blocks.LIGHT_BLUE_WOOL;
            case RAMEN -> Blocks.RED_WOOL;
            default -> Blocks.GREEN_WOOL;
        };
        b.fill(0, -1, 0, right, -1, 13, Blocks.SMOOTH_STONE);
        shell(b, 0, back, right, front, 2, STOREY, walls, walls, Blocks.SMOOTH_STONE, Blocks.SPRUCE_PLANKS);
        b.walls(0, 2 * STOREY, back, right, 2 * STOREY, front, walls);
        b.fill(1, 0, front, right - 1, 2, front, CLEAR);
        b.fill(4, 0, front, 4, 1, front, Blocks.AIR);
        b.door(4, 0, front, Blocks.SPRUCE_DOOR, Direction.NORTH);
        for (int x = 0; x <= right; x++) {
            b.set(x, STOREY - 1, front + 1, x % 2 == 0 ? awning : Blocks.WHITE_WOOL);
        }
        b.fill(2, STOREY + 1, front, 6, STOREY + 2, front, CLEAR);
        b.fill(2, STOREY + 1, back, 6, STOREY + 1, back, CLEAR);
        b.sign(4, STOREY, front + 1, Blocks.OAK_WALL_SIGN, Direction.SOUTH, DyeColor.BLACK, true, Component.empty(),
                Component.translatable("sign.bleach.karakura." + kind.name().toLowerCase(java.util.Locale.ROOT)),
                Component.translatable("sign.bleach.karakura." + kind.name().toLowerCase(java.util.Locale.ROOT) + ".sells"));
        b.set(4, STOREY - 1, 7, LIGHT);
        b.set(4, STOREY - 1, 3, LIGHT);
        b.set(4, 2 * STOREY - 1, 6, LIGHT);
        flight(b, 6, 0, 2, -1, STOREY, 1, Blocks.SPRUCE_STAIRS);
        switch (kind) {
            case BAKERY -> {
                b.fill(1, 0, 6, 5, 0, 6, Karakura.top(Blocks.BIRCH_SLAB));
                b.set(1, 1, 6, Blocks.CAKE);
                b.set(3, 1, 6, Blocks.CAKE);
                b.set(5, 1, 6, Blocks.CANDLE_CAKE);
                b.fill(1, 0, 4, 1, 1, 4, Blocks.SMOKER);
                b.set(2, 0, 4, Blocks.SMOKER);
                b.set(7, 0, 9, Blocks.HAY_BLOCK);
                b.set(7, 0, 8, Blocks.HAY_BLOCK);
            }
            case ODD_JOBS -> {
                b.fill(2, 0, 5, 4, 0, 5, Karakura.top(Blocks.DARK_OAK_SLAB));
                b.stairs(3, 0, 4, Blocks.DARK_OAK_STAIRS, Direction.NORTH, Half.BOTTOM);
                b.stairs(3, 0, 6, Blocks.DARK_OAK_STAIRS, Direction.SOUTH, Half.BOTTOM);
                b.set(2, 1, 5, Blocks.POTTED_CACTUS);
                b.set(7, 0, 5, Blocks.CARTOGRAPHY_TABLE);
                b.set(7, 0, 6, Blocks.SMITHING_TABLE);
                b.set(7, 0, 7, Blocks.LOOM);
                b.set(1, 0, 9, Blocks.ANVIL);
            }
            case RAMEN -> {
                b.fill(1, 0, 6, 6, 0, 6, Karakura.top(Blocks.SPRUCE_SLAB));
                for (int x = 1; x <= 5; x += 2) {
                    b.stairs(x, 0, 7, Blocks.SPRUCE_STAIRS, Direction.SOUTH, Half.BOTTOM);
                    b.set(x, 1, 6, Blocks.FLOWER_POT);
                }
                b.set(1, 0, 4, Brush.facing(ModBlocks.STOVE.get(), Direction.SOUTH));
                b.set(2, 0, 4, Blocks.WATER_CAULDRON);
                b.set(3, 0, 4, Brush.facing(ModBlocks.STOVE.get(), Direction.SOUTH));
                for (int x : new int[] {2, 6}) {
                    b.set(x, STOREY - 2, front + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
            default -> {
                b.fill(1, 0, 4, 1, 2, 8, Blocks.BOOKSHELF);
                b.fill(7, 0, 4, 7, 2, 8, Blocks.BOOKSHELF);
                b.fill(3, 0, 5, 3, 1, 7, Blocks.BOOKSHELF);
                b.set(5, 0, 5, Blocks.LECTERN);
            }
        }
        // Whoever keeps it lives over it.
        b.bed(1, STOREY, 7, Blocks.WHITE_BED, Direction.SOUTH);
        b.fill(3, STOREY, 5, 5, STOREY, 7, Blocks.LIGHT_GRAY_CARPET);
        b.set(7, STOREY, 8, Blocks.CRAFTING_TABLE);
        b.set(7, STOREY, 7, Blocks.FURNACE);
        b.chest(7, STOREY, 5, Direction.WEST, SHOP_LOOT, random.nextLong());
    }
}
