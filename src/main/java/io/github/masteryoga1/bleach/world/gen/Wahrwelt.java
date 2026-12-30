package io.github.masteryoga1.bleach.world.gen;

import static io.github.masteryoga1.bleach.world.WahrweltPlan.*;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.WahrweltPlan;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Lays Wahrwelt in one chunk: the star of rock, a district on four of its points and the gate on the fifth, and in the
 * middle the castle, whose lower drum is the Hall of Scales, whose upper one holds the treasury and the throne hall over
 * it, and up whose outside the way winds from the one to the other.
 */
final class Wahrwelt {
    private static final Block STONE = SchattenHouses.STONE, TILES = SchattenHouses.TILES, PILLAR = SchattenHouses.PILLAR,
            CREST = SchattenHouses.CREST, ICE = SchattenHouses.ROOF, RIDGE = SchattenHouses.RIDGE, GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS,
            LINE = Blocks.LIGHT_BLUE_CONCRETE, ROCK = Blocks.DEEPSLATE;
    /** The star behind the throne: how far north its wall stands, its middle's height over the floor, and its size. */
    private static final int SCREEN_AT = 19, SCREEN = 9, STAR_UP = 14;
    /** The squares of the island that a spike of ice may stand in. */
    private static final int SPIKES = 11;

    private final Brush brush;
    private final ChunkPos chunk;

    Wahrwelt(Brush brush, ChunkPos chunk) {
        this.brush = brush;
        this.chunk = chunk;
    }

    void draw() {
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                ground(x, z);
            }
        }
        spikes();
        avenue();
        gate();
        for (District district : DISTRICTS) {
            SchattenHouses.draw(brush.at(district.x(), district.z(), SchattenPlan.LOT, district.rotation()), district.kind(), district.random());
        }
        for (int point = 1; point < 5; point++) {
            double angle = Math.toRadians(72.0 * point);
            SchattenCityFeature.roundTower(brush, (int) Math.round(Math.sin(angle) * (BASTION_OUT + 2)), (int) Math.round(Math.cos(angle) * (BASTION_OUT + 2)), 5, 26, 20);
        }
        if (brush.touches(-KEEP - 9, -KEEP - 9, KEEP + 8, KEEP + 8)) {
            castle();
        }
    }

    // ---- The island ----

    private void ground(int x, int z) {
        Ground ground = WahrweltPlan.ground(x, z);
        if (ground == Ground.NONE) {
            return;
        }
        int hangs = hangs(x, z);
        brush.fill(x, -hangs, z, x, -4, z, ROCK);
        brush.fill(x, -3, z, x, -2, z, ICE);
        // Ice hangs from the rock here and there.
        int chance = Math.floorMod((int) (Mth.getSeed(x, 7, z) >> 20), 40);
        if (chance < 3) {
            brush.fill(x, -hangs - 3 - chance * 2, z, x, -hangs - 1, z, chance == 0 ? RIDGE : ICE);
        }
        switch (ground) {
            case WALL -> {
                brush.fill(x, -3, z, x, 0, z, STONE);
                if (Math.floorMod(x + z, 3) == 0) {
                    brush.set(x, 1, z, STONE);
                }
            }
            case RIM -> brush.set(x, -1, z, STONE);
            case LINE -> brush.set(x, -1, z, LINE);
            case PAVED -> brush.set(x, -1, z, TILES);
            default -> brush.set(x, -1, z, Blocks.SNOW_BLOCK);
        }
    }

    /** Spikes of ice that broke up through the snow, wherever nothing else stands. */
    private void spikes() {
        for (int i = Math.floorDiv(chunk.getMinBlockX() - 3, SPIKES); i <= Math.floorDiv(chunk.getMaxBlockX() + 3, SPIKES); i++) {
            for (int j = Math.floorDiv(chunk.getMinBlockZ() - 3, SPIKES); j <= Math.floorDiv(chunk.getMaxBlockZ() + 3, SPIKES); j++) {
                RandomSource random = RandomSource.create(Mth.getSeed(i, 53, j));
                random.nextInt();
                int x = i * SPIKES + 2 + random.nextInt(SPIKES - 4), z = j * SPIKES + 2 + random.nextInt(SPIKES - 4);
                int height = 4 + random.nextInt(9);
                double wide = 1.2 + random.nextDouble() * 1.4;
                if (random.nextInt(3) == 0 || !snow(x, z)) {
                    continue;
                }
                for (int up = 0; up < height; up++) {
                    brush.disc(x, up, z, Math.max(0.6, wide * (height - up) / height), 4.0, up > height * 2 / 3 ? RIDGE : ICE);
                }
            }
        }
    }

    /** Whether nothing but snow lies about this column, and no district. */
    private static boolean snow(int x, int z) {
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -3; dz <= 3; dz += 3) {
                int column = x + dx, row = z + dz;
                Ground ground = WahrweltPlan.ground(column, row);
                if (ground != Ground.SNOW && ground != Ground.LINE || DISTRICTS.stream().anyMatch(district -> district.holds(column, row))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Lamps down both sides of the way from the gate, and between them pillars with the Quincy's crest. */
    private void avenue() {
        for (int z = KEEP + 2 * WAY + 8, i = 0; z < GATE - 14; z += 7, i++) {
            for (int side : new int[] {-AVENUE - 1, AVENUE}) {
                if (i % 2 == 0) {
                    SchattenHouses.lamp(brush, side, z);
                } else {
                    brush.fill(side, 0, z, side, 8, z, PILLAR);
                    brush.set(side, 9, z, CREST);
                    brush.set(side, 10, z, Blocks.END_ROD);
                }
            }
        }
    }

    /** The Gate of the Sun on the south point, in an arch that stands by itself. */
    private void gate() {
        int half = GATE_HALF_WIDTH + 3, front = GATE - 1;
        if (!brush.touches(-half - 4, front - 4, half + 3, GATE + 6)) {
            return;
        }
        brush.fill(-half, 0, front, half - 1, GATE_HEIGHT + 3, GATE + 1, STONE);
        for (int up = 0; up < GATE_HEIGHT; up++) {
            int wide = Mth.ceil(Silbern.arch(GATE_HALF_WIDTH, GATE_HEIGHT, up));
            if (wide > 0) {
                brush.fill(-wide, up, front, wide - 1, up, GATE + 1, Blocks.AIR);
                brush.fill(-wide, up, GATE, wide - 1, up, GATE, ModBlocks.SUN_GATE.get());
            }
            brush.set(-wide - 1, up, front, PILLAR);
            brush.set(wide, up, front, PILLAR);
        }
        brush.fill(-1, GATE_HEIGHT + 1, front, 0, GATE_HEIGHT + 2, front, CREST);
        SchattenHouses.merlons(brush, -half, GATE_HEIGHT + 4, front, half - 1, GATE + 1);
        for (int side : new int[] {-half - 1, half}) {
            brush.fill(side - 1, 0, front - 1, side + 1, GATE_HEIGHT + 6, GATE + 2, PILLAR);
            SchattenHouses.spire(brush, side, GATE_HEIGHT + 7, GATE, 1, 9);
        }
    }

    // ---- The castle ----

    private void castle() {
        for (int bearing : new int[] {135, 225, 315}) {
            double angle = Math.toRadians(bearing);
            SchattenCityFeature.roundTower(brush, (int) Math.round(Math.sin(angle) * (KEEP + 3)), -(int) Math.round(Math.cos(angle) * (KEEP + 3)), 4, 42, 18);
        }
        for (int x = Math.max(chunk.getMinBlockX(), -KEEP - 7); x <= Math.min(chunk.getMaxBlockX(), KEEP + 6); x++) {
            for (int z = Math.max(chunk.getMinBlockZ(), -KEEP - 7); z <= Math.min(chunk.getMaxBlockZ(), KEEP + 6); z++) {
                double radius = radius(x, z), bearing = bearing(x, z);
                if (radius < KEEP) {
                    lower(x, z, radius, bearing);
                }
                if (radius < UPPER + 1.5) {
                    upper(x, z, radius, bearing);
                }
                way(x, z, radius, bearing);
            }
        }
        hall();
        treasury();
        throne();
        for (int bearing = 36; bearing < 360; bearing += 72) {
            double angle = Math.toRadians(bearing);
            int x = (int) Math.round(Math.sin(angle) * (UPPER - 3)), z = -(int) Math.round(Math.cos(angle) * (UPPER - 3));
            for (int up = 0; up < 9; up++) {
                brush.disc(x, UPPER_TOP + up, z, 3.2, 4.0, up == 8 ? TILES : STONE);
            }
            brush.cone(x, UPPER_TOP + 9, z, 4.0, 15, ICE);
            brush.set(x, UPPER_TOP + 24, z, Blocks.END_ROD);
        }
    }

    /** How far this column lies along the wall from the nearest of twelve places evenly set in it, the first of them due north. */
    private static double aside(double radius, double bearing) {
        return Math.abs(Mth.positiveModulo(bearing + 15.0, 30.0) - 15.0) * Mth.DEG_TO_RAD * radius;
    }

    /** A column of the lower drum: the hall's floor and ceiling, or its wall with a way through to the south and one to the north. */
    private void lower(int x, int z, double radius, double bearing) {
        double axis = Math.abs(x + 0.5);
        boolean inside = radius < KEEP_INNER;
        brush.set(x, -1, z, radius >= 12.0 && radius < 13.0 || radius >= 28.0 && radius < 29.0 || radius < 28.0 && Silbern.star(x + 0.5, z + 0.5, 12.0) ? LINE : TILES);
        brush.fill(x, TERRACE - 2, z, x, TERRACE - 1, z, TILES);
        if (!inside) {
            for (int y = 0; y < TERRACE - 2; y++) {
                if (axis >= (z > 0 ? Silbern.arch(4, 11, y) : Silbern.arch(2, 6, y))) {
                    brush.set(x, y, z, y == 0 || y == 22 ? TILES : STONE);
                }
            }
            // The low wall about the roof, open where the way comes up.
            if (radius >= KEEP - 1 && (bearing < 98.0 || bearing > FIRST_LANDING)) {
                brush.fill(x, TERRACE, z, x, TERRACE + (Math.floorMod(x + z, 2) == 0 ? 1 : 0), z, STONE);
            }
            window(x, z, radius - KEEP_INNER, aside(radius, bearing), axis, 8, 19);
        } else if (radius >= 23.0 && radius < 25.6 && Math.abs(aside(radius, bearing + 15.0)) < 1.4) {
            brush.fill(x, 0, z, x, TERRACE - 3, z, PILLAR);
        } else if (radius >= 22.0 && radius < 26.6 && Math.abs(aside(radius, bearing + 15.0)) < 2.4) {
            brush.set(x, 0, z, STONE);
            brush.fill(x, TERRACE - 5, z, x, TERRACE - 3, z, STONE);
        }
    }

    /** Three courses of light in a wall three thick: glass, the lamp behind it, and glass; none over a door. */
    private void window(int x, int z, double in, double aside, double axis, int low, int high) {
        if (axis < 6.0 || aside >= 1.6) {
            return;
        }
        for (int y = low; y <= high; y++) {
            if (y < high || aside < 0.8) {
                brush.set(x, y, z, in >= 1.0 && in < 2.0 ? Blocks.SEA_LANTERN : GLASS);
            }
        }
    }

    /** A column of the upper drum: the treasury, the throne hall over it, their wall, and the ledge at its top under the spire. */
    private void upper(int x, int z, double radius, double bearing) {
        double axis = Math.abs(x + 0.5);
        if (radius < UPPER_INNER) {
            boolean carpet = axis < 2.0 && z > -DAIS;
            brush.fill(x, THRONE - 3, z, x, THRONE - 1, z, radius >= 20.0 && radius < 21.0 ? LINE : TILES);
            if (carpet) {
                brush.set(x, THRONE, z, Blocks.BLUE_CARPET);
            }
        } else if (radius < UPPER) {
            for (int y = TERRACE; y < UPPER_TOP - 2; y++) {
                boolean open = z > 0 && y >= THRONE ? axis < Silbern.arch(3, 9, y - THRONE) : z < 0 && axis < Silbern.arch(2, 5, y - TERRACE);
                if (!open) {
                    brush.set(x, y, z, y == THRONE - 1 || y == TERRACE || y == UPPER_TOP - 6 ? TILES : STONE);
                }
            }
            window(x, z, radius - UPPER_INNER, aside(radius, bearing), axis, TERRACE + 8, TERRACE + 15);
            window(x, z, radius - UPPER_INNER, aside(radius, bearing), axis, THRONE + 5, THRONE + 18);
        }
        brush.fill(x, UPPER_TOP - 2, z, x, UPPER_TOP - 1, z, radius >= UPPER ? STONE : TILES);
        for (int up = 0; up < SPIRE; up++) {
            double at = UPPER * (SPIRE - up) / (double) SPIRE;
            if (radius < at && radius >= at - 2.4) {
                brush.set(x, UPPER_TOP + up, z, up % 9 == 0 ? RIDGE : ICE);
            }
        }
        if (radius < 1.0) {
            brush.fill(x, UPPER_TOP + SPIRE - 3, z, x, UPPER_TOP + SPIRE + 5, z, RIDGE);
            brush.set(x, UPPER_TOP + SPIRE + 6, z, Blocks.END_ROD);
        }
    }

    // ---- The way up ----

    private void way(int x, int z, double radius, double bearing) {
        if (radius >= KEEP && radius < KEEP + WAY + 2) {
            boolean on = radius < KEEP + WAY;
            way(x, z, 0, on ? first(bearing) : -1, on ? -1 : first(bearing));
            if (on && first(bearing) < 0 && bearing > 90.0) {
                way(x, z, 0, -1, first(bearing - 2.0));
            }
        }
        if (radius >= UPPER && radius < UPPER + WAY + 1) {
            boolean on = radius < UPPER + WAY;
            // Before the throne hall it is a balcony, and one walks under it.
            int from = bearing >= SECOND_TO ? THRONE - 3 : TERRACE;
            way(x, z, from, on ? second(bearing) : -1, on ? -1 : second(bearing));
            if (on && second(bearing) < 0 && bearing > 90.0) {
                way(x, z, from, -1, second(bearing - 2.5));
            }
        }
    }

    /** One column of a way up, so many half blocks high, or of the wall beside a piece of it that is so high. */
    private void way(int x, int z, int from, int halves, int beside) {
        if (halves >= 0) {
            if (halves / 2 > from) {
                brush.fill(x, from, z, x, halves / 2 - 1, z, STONE);
                if (halves % 2 == 0) {
                    brush.set(x, halves / 2 - 1, z, TILES);
                }
            }
            if (halves % 2 == 1) {
                brush.set(x, halves / 2, z, SchattenHouses.SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        } else if (beside >= 0) {
            int top = (beside + 1) / 2;
            brush.fill(x, from, z, x, top, z, STONE);
            if (Math.floorMod(x + z, 4) == 0) {
                brush.set(x, top + 1, z, STONE);
            }
        }
    }

    // ---- Its rooms ----

    /** The Hall of Scales: at its north end a pair of scales, high as a house, and lamps hung about it. */
    private void hall() {
        for (int part = 0; part < 12; part++) {
            double angle = Math.toRadians(30.0 * part);
            chandelier(Mth.floor(Math.sin(angle) * 17.0), Mth.floor(Math.cos(angle) * 17.0), TERRACE - 3, 9);
        }
        int z = -KEEP_INNER + 4;
        // They stand before the north door, one walks round them.
        brush.fill(-4, 0, z - 1, 3, 0, z + 1, STONE);
        brush.fill(-1, 1, z, 0, 13, z, PILLAR);
        brush.fill(-1, 14, z, 0, 14, z, CREST);
        brush.fill(-8, 13, z, 7, 13, z, RIDGE);
        for (int side : new int[] {-8, 7}) {
            // The one a little lower than the other.
            int pan = side < 0 ? 5 : 7;
            brush.fill(side, pan + 1, z, side, 12, z, Blocks.CHAIN);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) < 4) {
                        brush.set(side + dx, pan, z + dz, SchattenHouses.SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    }
                }
            }
            brush.set(side, pan, z, LINE);
        }
    }

    /** A lantern on a chain so long, from the block over this one. */
    private void chandelier(int x, int z, int top, int chain) {
        brush.fill(x, top - chain, z, x, top, z, Blocks.CHAIN);
        SchattenHouses.hang(brush, x, top - chain - 1, z);
    }

    /** Under the throne hall: shelves about the wall, and what the emperor took from the palace that stood here. */
    private void treasury() {
        for (int part = 0; part < 8; part++) {
            double angle = Math.toRadians(45.0 * part + 22.5);
            int x = Mth.floor(Math.sin(angle) * 12.0), z = Mth.floor(Math.cos(angle) * 12.0);
            brush.fill(x, TERRACE, z, x, THRONE - 4, z, PILLAR);
            chandelier(Mth.floor(Math.sin(angle) * 7.0), Mth.floor(Math.cos(angle) * 7.0), THRONE - 4, 11);
        }
        for (int part = 0; part < 144; part++) {
            double angle = Math.PI * 2.0 * part / 144.0;
            int x = Mth.floor(Math.cos(angle) * 20.8), z = Mth.floor(Math.sin(angle) * 20.8);
            if (Math.abs(x + 0.5) > 4.0) {
                brush.fill(x, TERRACE, z, x, TERRACE + 3, z, Blocks.BOOKSHELF);
            }
        }
        for (int side : new int[] {-17, 16}) {
            for (int z : new int[] {-5, 4}) {
                brush.fill(side - 1, TERRACE, z - 1, side + 1, TERRACE, z + 1, SchattenHouses.SLAB.defaultBlockState());
                brush.set(side, TERRACE, z, CREST);
                brush.chest(side, TERRACE + 1, z, side < 0 ? Direction.EAST : Direction.WEST, Silbern.TREASURY_LOOT, Mth.getSeed(side, 36, z));
            }
        }
        brush.fill(-3, TERRACE, 17, 2, TERRACE, 18, TILES);
        brush.fill(-1, TERRACE + 1, 18, 0, TERRACE + 1, 18, Blocks.LECTERN);
    }

    /** The throne hall: the dais, the throne on it, and behind that the star, of light behind blue glass. */
    private void throne() {
        for (int step = 0; step < DAIS_STEPS; step++) {
            int front = -DAIS - 1 - step * DAIS_STEP, half = 10 - step * 2;
            brush.fill(-half, THRONE, -SCREEN_AT, half - 1, THRONE + step, front, step == DAIS_STEPS - 1 ? TILES : STONE);
            for (int x = -half; x < half; x++) {
                brush.stairs(x, THRONE + step, front, SchattenHouses.STAIRS, Direction.NORTH, Half.BOTTOM);
            }
        }
        int floor = THRONE + DAIS_STEPS, seat = -SCREEN_AT + 2;
        for (int x = -1; x <= 0; x++) {
            brush.stairs(x, floor, seat, SchattenHouses.STAIRS, Direction.NORTH, Half.BOTTOM);
        }
        for (int side : new int[] {-2, 1}) {
            brush.set(side, floor, seat, STONE);
        }
        brush.fill(-2, floor, seat - 1, 1, floor + 4, seat - 1, STONE);
        brush.fill(-1, floor, seat - 1, 0, floor + 6, seat - 1, PILLAR);
        brush.fill(-1, floor + 5, seat - 1, 0, floor + 5, seat - 1, CREST);
        for (int side : new int[] {-5, 4}) {
            brush.fill(side, floor, seat, side, floor + 2, seat, PILLAR);
            brush.set(side, floor + 3, seat, Blocks.SOUL_CAMPFIRE);
        }
        // The wall behind it cuts off a piece of the round; nobody looks behind it.
        brush.fill(-SCREEN - 2, THRONE, -SCREEN_AT - 1, SCREEN + 1, UPPER_TOP - 3, -SCREEN_AT, STONE);
        for (int x = -SCREEN - 1; x <= SCREEN; x++) {
            for (int y = -SCREEN - 1; y <= SCREEN; y++) {
                double dx = x + 0.5, dy = y + 0.5, out = Math.hypot(dx, dy);
                if (Silbern.star(dx, -dy, 8.6) || out >= 8.8 && out < 9.9) {
                    brush.set(x, THRONE + STAR_UP + y, -SCREEN_AT, GLASS);
                    brush.set(x, THRONE + STAR_UP + y, -SCREEN_AT - 1, Blocks.SEA_LANTERN);
                }
            }
        }
        for (int part = 0; part < 8; part++) {
            double angle = Math.toRadians(45.0 * part + 22.5);
            chandelier(Mth.floor(Math.sin(angle) * 14.0), Mth.floor(Math.cos(angle) * 14.0), UPPER_TOP - 3, 8);
        }
    }
}
