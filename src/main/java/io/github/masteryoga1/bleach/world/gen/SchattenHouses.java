package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What stands on the plots of the Schatten Bereich: steep-roofed houses, towers, halls, barracks, and between them frozen
 * fountains, gardens of ice and monuments. Each is drawn in its lot's own terms, {@link SchattenPlan#LOT} columns a side,
 * its front to the south, within {@link #EDGE} of the lot's edge, so that it stands clear of an avenue too.
 */
public final class SchattenHouses {
    /** The columns at a lot's edge that nothing but snow lies on, and the last column in from the far edge. */
    static final int EDGE = 3, FAR = SchattenPlan.LOT - 1 - EDGE;
    public static final ResourceKey<LootTable> HOUSE_LOOT = loot("chests/schatten_house"), BARRACKS_LOOT = loot("chests/schatten_barracks");
    /** A storey's height in a house, its floor in it, and in a tower. */
    private static final int STOREY = 5, TOWER_STOREY = 6;

    static final Block STONE = ModBlocks.SILBERN_STONE.get(), TILES = ModBlocks.SILBERN_TILES.get(),
            PILLAR = ModBlocks.SILBERN_PILLAR.get(), CREST = ModBlocks.SILBERN_CREST.get(),
            STAIRS = ModBlocks.SILBERN_STONE_STAIRS.get(), SLAB = ModBlocks.SILBERN_STONE_SLAB.get();
    static final Block ROOF = Blocks.PACKED_ICE, RIDGE = Blocks.BLUE_ICE, GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE,
            WOOD = Blocks.DARK_OAK_PLANKS;

    private SchattenHouses() {
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id(name));
    }

    /** Draws what stands on this plot. */
    static void draw(Brush brush, SchattenPlan.Plot plot) {
        draw(brush.at(plot.lotX(), plot.lotZ(), SchattenPlan.LOT, plot.rotation()), plot.kind(), plot.random());
    }

    /** Draws one of these on this lot. */
    static void draw(Brush lot, SchattenPlan.Kind kind, RandomSource random) {
        random.nextInt();
        switch (kind) {
            case HOUSES -> {
                house(lot, random, EDGE, 7 + random.nextInt(3), 2 + random.nextInt(2));
                house(lot, random, EDGE + 11, 7 + random.nextInt(3), 2 + random.nextInt(2));
            }
            case TOWER -> tower(lot, random, 5 + random.nextInt(3));
            case HALL -> hall(lot, random);
            case BARRACKS -> barracks(lot, random);
            case FOUNTAIN -> fountain(lot);
            case GARDEN -> garden(lot, random);
            case MONUMENT -> monument(lot);
        }
    }

    // ---- Houses ----

    /** A house nine columns wide from x, from z to the lot's front, its gable to the street. */
    private static void house(Brush lot, RandomSource random, int x, int z, int storeys) {
        int right = x + 8, front = FAR - 1, middle = x + 4, eaves = storeys * STOREY;
        lot.fill(x, -1, z, right, -1, front, TILES);
        lot.walls(x, 0, z, right, eaves - 1, front, STONE);
        for (int corner : new int[] {x, right}) {
            lot.fill(corner, 0, z, corner, eaves - 1, z, PILLAR);
            lot.fill(corner, 0, front, corner, eaves - 1, front, PILLAR);
        }
        for (int storey = 0; storey < storeys; storey++) {
            int floor = storey * STOREY;
            if (storey > 0) {
                lot.walls(x, floor - 1, z, right, floor - 1, front, TILES);
                lot.fill(x + 1, floor - 1, z + 1, right - 1, floor - 1, front - 1, WOOD);
            }
            for (int at : new int[] {x + 2, right - 2}) {
                lot.fill(at, floor + 1, front, at, floor + 2, front, GLASS);
                lot.fill(at, floor + 1, z, at, floor + 2, z, GLASS);
            }
            if (storey > 0) {
                lot.fill(middle, floor + 1, front, middle, floor + 2, front, GLASS);
            }
            for (int at = z + 4; at < front - 2; at += 4) {
                lot.fill(x, floor + 1, at, x, floor + 2, at, GLASS);
                lot.fill(right, floor + 1, at, right, floor + 2, at, GLASS);
            }
            // Under the open roof a beam holds the lantern.
            lot.fill(x + 1, floor + STOREY - 1, (z + front) / 2, right - 1, floor + STOREY - 1, (z + front) / 2, WOOD);
            hang(lot, middle, floor + STOREY - 2, (z + front) / 2);
        }
        lot.door(middle, 0, front, Blocks.DARK_OAK_DOOR, Direction.NORTH);
        lot.set(middle, 2, front, CREST);
        lot.set(middle, -1, front + 1, STONE);
        gable(lot, x, eaves, z, 9, front);
        if (random.nextBoolean()) {
            lot.fill(x + 1, 0, z + 2, x + 1, eaves + 8, z + 2, TILES);
        }
        // The way up, in the corner at the back.
        lot.ladder(right - 1, 0, (storeys - 1) * STOREY - 1, z + 1, Direction.SOUTH);
        furnish(lot, random, x, z, front, storeys);
    }

    private static void furnish(Brush lot, RandomSource random, int x, int z, int front, int storeys) {
        int middle = x + 4, across = (z + front) / 2;
        lot.set(middle, 0, across, Blocks.DARK_OAK_FENCE);
        lot.set(middle, 1, across, Blocks.LIGHT_BLUE_CARPET);
        lot.stairs(middle - 1, 0, across, Blocks.DARK_OAK_STAIRS, Direction.WEST, Half.BOTTOM);
        lot.stairs(middle + 1, 0, across, Blocks.DARK_OAK_STAIRS, Direction.EAST, Half.BOTTOM);
        lot.fill(x + 2, 0, z + 1, x + 3, 1, z + 1, Blocks.BOOKSHELF);
        lot.set(x + 1, 0, z + 1, Blocks.BARREL);
        for (int storey = 1; storey < storeys; storey++) {
            int floor = storey * STOREY;
            lot.fill(middle - 1, floor, z + 3, middle + 1, floor, front - 2, Blocks.LIGHT_BLUE_CARPET);
            lot.bed(x + 6, floor, front - 2, Blocks.WHITE_BED, Direction.SOUTH);
            lot.bed(x + 2, floor, front - 2, Blocks.BLUE_BED, Direction.SOUTH);
        }
        long seed = random.nextLong();
        if (random.nextInt(100) < 40) {
            lot.chest(x + 3, (storeys - 1) * STOREY, z + 1, Direction.SOUTH, HOUSE_LOOT, seed);
        }
    }

    /** A steep roof two courses to a column over walls this wide from x, from z to the front, its ridge down the middle. */
    static void gable(Brush lot, int x, int y, int z, int width, int front) {
        int right = x + width - 1, half = width / 2;
        for (int in = 0; in <= half + 1; in++) {
            int low = y - 1 + 2 * in, a = x - 1 + in, b = right + 1 - in;
            Block slope = in == half + 1 ? RIDGE : ROOF;
            lot.fill(a, low, z - 1, a, low + 1, front + 1, slope);
            lot.fill(b, low, z - 1, b, low + 1, front + 1, slope);
            // Its edges are of stone, and the gables under it.
            for (int end : new int[] {z - 1, front + 1}) {
                lot.fill(a, low, end, a, low + 1, end, STONE);
                lot.fill(b, low, end, b, low + 1, end, STONE);
            }
            if (in > 0 && a + 1 <= b - 1) {
                lot.fill(a + 1, low, z, b - 1, low + 1, z, STONE);
                lot.fill(a + 1, low, front, b - 1, low + 1, front, STONE);
            }
        }
        lot.fill(x, y, z, right, y, z, STONE);
        lot.fill(x, y, front, right, y, front, STONE);
        // The roof's own cells at the eaves again, over the gable's first course.
        for (int end : new int[] {z - 1, front + 1}) {
            lot.set(x + half, y + 2 * half + 3, end, Blocks.END_ROD);
        }
        lot.fill(x + half, y + 2, front, x + half, y + 3, front, GLASS);
    }

    /** A lantern hung from what is over it. */
    static void hang(Brush lot, int x, int y, int z) {
        lot.set(x, y, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ---- The tower ----

    private static void tower(Brush lot, RandomSource random, int storeys) {
        int low = 7, high = 17, middle = 12, top = storeys * TOWER_STOREY;
        lot.fill(low - 1, -1, low - 1, high + 1, -1, high + 1, TILES);
        lot.walls(low - 1, 0, low - 1, high + 1, 0, high + 1, STONE);
        lot.walls(low, 0, low, high, top - 1, high, STONE);
        for (int a : new int[] {low, high}) {
            for (int b : new int[] {low, high}) {
                lot.fill(a, 0, b, a, top - 1, b, PILLAR);
            }
        }
        for (int storey = 0; storey < storeys; storey++) {
            int floor = storey * TOWER_STOREY;
            if (storey > 0) {
                lot.fill(low + 1, floor - 1, low + 1, high - 1, floor - 1, high - 1, WOOD);
                lot.walls(low, floor - 1, low, high, floor - 1, high, TILES);
            }
            for (int at : new int[] {low, high}) {
                for (int side = middle - 2; side <= middle + 2; side += 4) {
                    lot.fill(side, floor + 1, at, side, floor + 3, at, GLASS);
                    lot.fill(at, floor + 1, side, at, floor + 3, side, GLASS);
                }
            }
            // The gallery's floor lies a block higher than the others.
            hang(lot, middle, floor + TOWER_STOREY - (storey == storeys - 1 ? 1 : 2), middle);
        }
        lot.fill(middle, 0, high + 1, middle, 0, high + 1, Blocks.AIR);
        lot.door(middle, 0, high, Blocks.DARK_OAK_DOOR, Direction.NORTH);
        lot.set(middle, 2, high, CREST);
        // The gallery on top, held out over the walls.
        for (int along = low; along <= high; along++) {
            lot.stairs(along, top - 1, low - 1, STAIRS, Direction.SOUTH, Half.TOP);
            lot.stairs(along, top - 1, high + 1, STAIRS, Direction.NORTH, Half.TOP);
            lot.stairs(low - 1, top - 1, along, STAIRS, Direction.EAST, Half.TOP);
            lot.stairs(high + 1, top - 1, along, STAIRS, Direction.WEST, Half.TOP);
        }
        lot.fill(low - 1, top, low - 1, high + 1, top, high + 1, TILES);
        merlons(lot, low - 1, top + 1, low - 1, high + 1, high + 1);
        lot.ladder(low + 1, 0, top, low + 1, Direction.SOUTH);
        // The spire, standing on four posts, so that the gallery is a watch.
        for (int a : new int[] {middle - 3, middle + 3}) {
            for (int b : new int[] {middle - 3, middle + 3}) {
                lot.fill(a, top + 1, b, a, top + 3, b, PILLAR);
            }
        }
        spire(lot, middle, top + 4, middle, 4, 18);
        hang(lot, middle, top + 3, middle);
        lot.set(middle, top + 4, middle, STONE);
        lot.fill(low + 1, 0, high - 1, low + 3, 1, high - 1, Blocks.BOOKSHELF);
        lot.set(high - 1, 0, low + 1, Blocks.BARREL);
        long seed = random.nextLong();
        lot.set(middle + 1, (storeys - 1) * TOWER_STOREY, low + 1, Blocks.LECTERN);
        if (random.nextInt(100) < 60) {
            lot.chest(middle, (storeys - 1) * TOWER_STOREY, low + 1, Direction.SOUTH, HOUSE_LOOT, seed);
        }
    }

    /** A low wall round this box with every other block of it higher. */
    static void merlons(Brush lot, int x0, int y, int z0, int x1, int z1) {
        lot.walls(x0, y, z0, x1, y, z1, STONE);
        for (int x = x0; x <= x1; x += 2) {
            lot.set(x, y + 1, z0, STONE);
            lot.set(x, y + 1, z1, STONE);
        }
        for (int z = z0; z <= z1; z += 2) {
            lot.set(x0, y + 1, z, STONE);
            lot.set(x1, y + 1, z, STONE);
        }
    }

    /** A steep square spire of ice, this far to each side of its middle, ending in a rod of light. */
    static void spire(Brush lot, int x, int y, int z, int half, int height) {
        for (int up = 0; up < height; up++) {
            int at = Math.round(half * (height - up) / (float) height);
            Block ice = up % 5 == 0 ? RIDGE : ROOF;
            if (at == 0) {
                lot.set(x, y + up, z, ice);
            } else {
                lot.walls(x - at, y + up, z - at, x + at, y + up, z + at, ice);
            }
        }
        lot.fill(x, y + height, z, x, y + height + 1, z, RIDGE);
        lot.set(x, y + height + 2, z, Blocks.END_ROD);
    }

    // ---- The hall ----

    private static void hall(Brush lot, RandomSource random) {
        int x = 6, right = 18, z = EDGE + 1, front = FAR - 2, middle = 12, eaves = 12;
        lot.fill(x, -1, z, right, -1, front, TILES);
        lot.walls(x, 0, z, right, eaves - 1, front, STONE);
        for (int at = z; at <= front; at += 4) {
            for (int side : new int[] {x - 1, right + 1}) {
                lot.fill(side, 0, at, side, 8, at, PILLAR);
                lot.fill(side, 9, at, side, 10, at, RIDGE);
            }
            if (at + 2 < front) {
                for (int side : new int[] {x, right}) {
                    lot.fill(side, 2, at + 2, side, 8, at + 2, GLASS);
                    lot.set(side, 9, at + 2, CREST);
                }
            }
        }
        gable(lot, x, eaves, z, 13, front);
        // The way in, open, and over it the rose window.
        lot.fill(middle - 1, 0, front, middle + 1, 3, front, Blocks.AIR);
        lot.set(middle, 4, front, Blocks.AIR);
        lot.fill(middle - 1, -1, front + 1, middle + 1, -1, FAR, TILES);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (Math.abs(dx) + Math.abs(dy) <= 3) {
                    lot.set(middle + dx, 9 + dy, front, Blocks.LIGHT_BLUE_STAINED_GLASS);
                }
            }
        }
        lot.set(middle, 9, front, CREST);
        for (int side : new int[] {x, right}) {
            lot.fill(side - 1, 0, front - 1, side + 1, 18, front + 1, STONE);
            merlons(lot, side - 1, 19, front - 1, side + 1, front + 1);
            spire(lot, side, 19, front, 1, 12);
        }
        lot.fill(middle, 0, z + 4, middle, 0, front - 1, Blocks.BLUE_CARPET);
        for (int at = z + 6; at <= front - 2; at += 2) {
            for (int off = 2; off <= 4; off++) {
                lot.stairs(middle - off, 0, at, Blocks.DARK_OAK_STAIRS, Direction.SOUTH, Half.BOTTOM);
                lot.stairs(middle + off, 0, at, Blocks.DARK_OAK_STAIRS, Direction.SOUTH, Half.BOTTOM);
            }
        }
        lot.fill(middle - 3, 0, z + 1, middle + 3, 0, z + 3, TILES);
        lot.fill(middle - 1, 1, z + 1, middle + 1, 5, z + 1, STONE);
        lot.set(middle, 4, z + 1, CREST);
        lot.set(middle, 1, z + 3, Blocks.LECTERN);
        for (int side : new int[] {middle - 3, middle + 3}) {
            lot.fill(side, 1, z + 2, side, 2, z + 2, PILLAR);
            lot.set(side, 3, z + 2, Blocks.SOUL_LANTERN);
        }
        lot.chest(middle + 2, 1, z + 1, Direction.SOUTH, HOUSE_LOOT, random.nextLong());
        for (int at = z + 5; at < front - 1; at += 5) {
            lot.fill(x + 1, eaves - 1, at, right - 1, eaves - 1, at, WOOD);
            hang(lot, middle, eaves - 2, at);
        }
    }

    // ---- The barracks ----

    private static void barracks(Brush lot, RandomSource random) {
        int back = EDGE, deep = back + 7, height = 6;
        wing(lot, EDGE, back, FAR, deep, height);
        wing(lot, EDGE, deep, EDGE + 6, FAR - 1, height);
        wing(lot, FAR - 6, deep, FAR, FAR - 1, height);
        // The wings open into each other, and each onto the yard.
        for (int side : new int[] {EDGE + 1, FAR - 5}) {
            lot.fill(side + 1, 0, deep, side + 3, 3, deep, Blocks.AIR);
        }
        lot.fill(12, 0, deep, 13, 2, deep, Blocks.AIR);
        lot.fill(EDGE + 6, 0, 16, EDGE + 6, 2, 16, Blocks.AIR);
        lot.fill(FAR - 6, 0, 16, FAR - 6, 2, 16, Blocks.AIR);
        lot.fill(EDGE + 7, -1, deep + 1, FAR - 7, -1, FAR, TILES);
        for (int x = EDGE + 2; x <= FAR - 2; x += 3) {
            if (x < 11 || x > 14) {
                lot.bed(x, 0, back + 2, x % 2 == 0 ? Blocks.WHITE_BED : Blocks.LIGHT_BLUE_BED, Direction.NORTH);
            }
        }
        // Across the aisle four more, clear of the ways through that wall.
        for (int x : new int[] {8, 10, 15, 17}) {
            lot.bed(x, 0, deep - 2, x % 2 == 0 ? Blocks.LIGHT_BLUE_BED : Blocks.WHITE_BED, Direction.SOUTH);
        }
        for (int x = EDGE + 3; x < FAR; x += 6) {
            hang(lot, x, height - 2, back + 4);
        }
        for (int side : new int[] {EDGE + 3, FAR - 3}) {
            hang(lot, side, height - 2, 16);
        }
        lot.fill(12, 0, back + 1, 13, 1, back + 1, Blocks.BARREL);
        lot.set(EDGE + 1, 0, FAR - 2, Blocks.FLETCHING_TABLE);
        lot.set(EDGE + 2, 0, FAR - 2, Blocks.GRINDSTONE);
        lot.set(FAR - 1, 0, FAR - 2, Blocks.SMITHING_TABLE);
        lot.chest(FAR - 2, 0, FAR - 2, Direction.NORTH, BARRACKS_LOOT, random.nextLong());
        lot.chest(EDGE + 1, 0, 14, Direction.EAST, BARRACKS_LOOT, random.nextLong());
        // The yard: a fire, and targets for the bow.
        lot.set(12, 0, 17, Blocks.SOUL_CAMPFIRE);
        for (int x = EDGE + 8; x <= FAR - 8; x += 3) {
            lot.set(x, 0, deep + 1, Blocks.HAY_BLOCK);
            lot.set(x, 1, deep + 1, Blocks.TARGET);
        }
        for (int side : new int[] {EDGE + 1, FAR - 1}) {
            lot.fill(side - 1, height, back, side + 1, height + 5, back + 2, STONE);
            lot.fill(side - 1, height + 3, back + 1, side + 1, height + 4, back + 1, GLASS);
            spire(lot, side, height + 6, back + 1, 2, 9);
        }
    }

    /** One of the barracks' wings between these corners: walls, windows, a flat roof and its low wall. */
    private static void wing(Brush lot, int x0, int z0, int x1, int z1, int height) {
        lot.fill(x0, -1, z0, x1, -1, z1, TILES);
        lot.walls(x0, 0, z0, x1, height - 1, z1, STONE);
        for (int x = x0 + 3; x < x1 - 1; x += 3) {
            lot.fill(x, 2, z0, x, 3, z0, GLASS);
            lot.fill(x, 2, z1, x, 3, z1, GLASS);
        }
        for (int z = z0 + 3; z < z1 - 1; z += 3) {
            lot.fill(x0, 2, z, x0, 3, z, GLASS);
            lot.fill(x1, 2, z, x1, 3, z, GLASS);
        }
        lot.fill(x0, height - 1, z0, x1, height - 1, z1, TILES);
        merlons(lot, x0, height, z0, x1, z1);
        lot.fill(x0 + 1, height, z0 + 1, x1 - 1, height + 1, z1 - 1, Blocks.AIR);
    }

    // ---- The open plots ----

    private static void paths(Brush lot) {
        int last = SchattenPlan.LOT - 1;
        lot.fill(11, -1, 0, 14, -1, last, TILES);
        lot.fill(0, -1, 11, last, -1, 14, TILES);
    }

    /** A fountain frozen as it played. */
    private static void fountain(Brush lot) {
        paths(lot);
        int middle = 12;
        lot.disc(middle, -1, middle, 9.5, 10.0, TILES);
        lot.disc(middle, 0, middle, 7.5, 1.2, STONE);
        lot.disc(middle, 0, middle, 6.4, 7.0, Blocks.ICE);
        lot.fill(middle - 1, 0, middle - 1, middle + 1, 5, middle + 1, PILLAR);
        lot.disc(middle, 6, middle, 4.3, 5.0, STONE);
        lot.disc(middle, 7, middle, 4.3, 1.2, STONE);
        for (int around = 0; around < 16; around++) {
            double angle = Math.PI * 2.0 * around / 16;
            int x = middle + (int) Math.round(Math.cos(angle) * 4.6), z = middle + (int) Math.round(Math.sin(angle) * 4.6);
            lot.fill(x, 7 - 2 - around * 7 % 5, z, x, 7, z, RIDGE);
        }
        lot.fill(middle, 7, middle, middle, 11, middle, PILLAR);
        lot.disc(middle, 12, middle, 2.3, 3.0, RIDGE);
        lot.fill(middle, 13, middle, middle, 14, middle, RIDGE);
        lot.set(middle, 15, middle, Blocks.END_ROD);
        lamps(lot);
    }

    private static void lamps(Brush lot) {
        for (int a : new int[] {EDGE + 2, FAR - 2}) {
            for (int b : new int[] {EDGE + 2, FAR - 2}) {
                lamp(lot, a, b);
            }
        }
    }

    /** A lamp post. */
    static void lamp(Brush lot, int x, int z) {
        lot.set(x, 0, z, CREST);
        lot.fill(x, 1, z, x, 3, z, PILLAR);
        lot.set(x, 4, z, Blocks.SOUL_LANTERN);
    }

    /** Spikes of ice in the snow. */
    private static void garden(Brush lot, RandomSource random) {
        paths(lot);
        for (int i = 0; i < 12; i++) {
            int quarter = i % 4, a = 4 + random.nextInt(5), b = 4 + random.nextInt(5), height = 4 + random.nextInt(11);
            int x = quarter % 2 == 0 ? a : SchattenPlan.LOT - 1 - a, z = quarter < 2 ? b : SchattenPlan.LOT - 1 - b;
            double radius = 1.2 + random.nextDouble() * 1.3;
            for (int up = 0; up < height; up++) {
                lot.disc(x, up, z, Math.max(0.6, radius * (height - up) / height), 4.0, up > height * 2 / 3 ? RIDGE : ROOF);
            }
        }
        lamp(lot, 10, 10);
        lamp(lot, 15, 15);
    }

    /** The Quincy's cross of light in a ring, of ice, on a stepped base. */
    private static void monument(Brush lot) {
        paths(lot);
        int middle = 12;
        for (int step = 0; step < 3; step++) {
            lot.fill(middle - 5 + step, step, middle - 5 + step, middle + 6 - step, step, middle + 6 - step, STONE);
        }
        lot.fill(middle - 1, 3, middle - 1, middle + 2, 5, middle + 2, PILLAR);
        lot.fill(middle, 6, middle, middle + 1, 25, middle + 1, RIDGE);
        lot.fill(middle - 6, 17, middle, middle + 7, 18, middle + 1, RIDGE);
        for (int tip : new int[] {middle - 7, middle + 8}) {
            lot.set(tip, 17, middle, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING,
                    tip < middle ? Direction.WEST : Direction.EAST));
        }
        lot.set(middle, 26, middle, Blocks.END_ROD);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                double out = Math.sqrt((dx + 0.5) * (dx + 0.5) + (dy + 0.5) * (dy + 0.5));
                if (out >= 4.0 && out < 5.2) {
                    lot.fill(middle + dx + 1, 18 + dy, middle, middle + dx + 1, 18 + dy, middle + 1, STONE);
                }
            }
        }
        lamps(lot);
    }
}
