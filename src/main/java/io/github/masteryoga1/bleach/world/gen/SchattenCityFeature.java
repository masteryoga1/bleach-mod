package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Lays the Schatten Bereich in its chunk as {@link SchattenPlan} has it: the streets and the snow between them, the lamps,
 * what stands on the chunk's plot, and the wall with its towers and the four gatehouses.
 */
public final class SchattenCityFeature extends Feature<NoneFeatureConfiguration> {
    /** The gatehouses are drawn in the terms of a square about the centre, so that the four are one, turned. */
    private static final int MIDDLE = 400;
    private static final int WALL_HEIGHT = SchattenPlan.WALL_TOP_Y - SchattenPlan.GROUND_Y;

    public SchattenCityFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return lay(context.level(), new ChunkPos(context.origin()));
    }

    /** Lays what of the city lies in this chunk; whether any does. */
    public static boolean lay(WorldGenLevel level, ChunkPos chunk) {
        double near = Math.hypot(nearest(chunk.getMinBlockX()), nearest(chunk.getMinBlockZ()));
        if (near >= SchattenPlan.WALL_OUTER_RADIUS + SchattenPlan.WALL_TOWER_RADIUS) {
            return false;
        }
        Brush brush = Brush.of(level, chunk, SchattenPlan.GROUND_Y);
        ground(brush, chunk);
        SchattenPlan.Plot plot = SchattenPlan.plot(Math.floorDiv(chunk.getMinBlockX(), SchattenPlan.PLOT),
                Math.floorDiv(chunk.getMinBlockZ(), SchattenPlan.PLOT));
        if (plot != null) {
            SchattenHouses.draw(brush, plot);
        }
        Silbern.draw(brush, chunk);
        if (near + 24.0 >= SchattenPlan.RADIUS - 16) {
            wall(brush, chunk);
            for (Rotation rotation : Rotation.values()) {
                gatehouse(brush.at(-MIDDLE, -MIDDLE, 2 * MIDDLE, rotation));
            }
        }
        drifts(brush, level, chunk);
        return true;
    }

    /** How far the nearest of 16 columns from this one lies from the centre line. */
    private static int nearest(int min) {
        return min >= 0 ? min : -(min + 15);
    }

    private static void ground(Brush brush, ChunkPos chunk) {
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                switch (SchattenPlan.ground(x, z)) {
                    case NONE -> {
                        continue;
                    }
                    case SNOW -> brush.set(x, -1, z, Blocks.SNOW_BLOCK);
                    case KERB -> brush.set(x, -1, z, ModBlocks.SILBERN_STONE.get());
                    case STREET, AVENUE -> brush.set(x, -1, z, ModBlocks.SILBERN_TILES.get());
                }
                if (SchattenPlan.lamp(x, z)) {
                    SchattenHouses.lamp(brush, x, z);
                }
            }
        }
    }

    /** The snow lies in drifts wherever no one has built on it, the same in every world, as all of the city is. */
    private static void drifts(Brush brush, WorldGenLevel level, ChunkPos chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int drift = (int) (Math.sin(x * 0.31) + Math.sin(z * 0.27) + Math.sin((x + z) * 0.13) + 1.0);
                if (drift > 0 && level.getBlockState(pos.set(x, SchattenPlan.GROUND_Y - 1, z)).is(Blocks.SNOW_BLOCK)
                        && level.isEmptyBlock(pos.set(x, SchattenPlan.GROUND_Y, z))) {
                    brush.set(x, 0, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, drift));
                }
            }
        }
    }

    // ---- The wall ----

    private static void wall(Brush brush, ChunkPos chunk) {
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                double radius = SeireiteiPlan.radius(x, z);
                if (radius < SchattenPlan.RADIUS || radius >= SchattenPlan.WALL_OUTER_RADIUS) {
                    continue;
                }
                brush.fill(x, 0, z, x, WALL_HEIGHT - 1, z, ModBlocks.SILBERN_STONE.get());
                brush.fill(x, 0, z, x, 1, z, ModBlocks.SILBERN_TILES.get());
                brush.fill(x, WALL_HEIGHT - 4, z, x, WALL_HEIGHT - 4, z, ModBlocks.SILBERN_TILES.get());
                brush.set(x, WALL_HEIGHT - 1, z, ModBlocks.SILBERN_TILES.get());
                // The walk is open to the sky, whatever leans over it, and has a low wall to both sides.
                brush.fill(x, WALL_HEIGHT, z, x, WALL_HEIGHT + 5, z, Blocks.AIR);
                if (radius < SchattenPlan.RADIUS + 1 || radius >= SchattenPlan.WALL_OUTER_RADIUS - 1) {
                    boolean high = Math.floorMod((int) Math.floor(Math.atan2(z + 0.5, x + 0.5) * radius / 2.0), 2) == 0;
                    brush.fill(x, WALL_HEIGHT, z, x, WALL_HEIGHT + (high ? 1 : 0), z, ModBlocks.SILBERN_STONE.get());
                }
            }
        }
        for (int i = 0; i < SchattenPlan.WALL_TOWERS; i++) {
            double angle = Math.PI * 2.0 * (i + 0.5) / SchattenPlan.WALL_TOWERS, out = SchattenPlan.RADIUS + SchattenPlan.WALL_THICKNESS / 2.0;
            roundTower(brush, (int) Math.round(Math.cos(angle) * out), (int) Math.round(Math.sin(angle) * out),
                    SchattenPlan.WALL_TOWER_RADIUS, WALL_HEIGHT + 14, 22);
        }
    }

    /** A round tower with a cone of ice, closed all round, a ring of windows under its top. */
    static void roundTower(Brush brush, int x, int z, int radius, int height, int cone) {
        if (!brush.touches(x - radius - 1, z - radius - 1, x + radius + 1, z + radius + 1)) {
            return;
        }
        for (int y = 0; y < height; y++) {
            boolean band = y < 2 || y == height - 8 || y == height - 1;
            brush.disc(x, y, z, radius + 0.3, 1.8, band ? SchattenHouses.TILES : SchattenHouses.STONE);
        }
        for (int y = height - 6; y < height - 3; y++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                brush.set(x + side.getStepX() * radius, y, z + side.getStepZ() * radius, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        brush.disc(x, height, z, radius + 1.3, radius + 2.0, SchattenHouses.TILES);
        brush.cone(x, height + 1, z, radius + 1.3, cone, SchattenHouses.ROOF);
        brush.fill(x, height + cone, z, x, height + cone + 2, z, SchattenHouses.RIDGE);
        brush.set(x, height + cone + 3, z, Blocks.END_ROD);
    }

    // ---- The gates ----

    /** The south gatehouse: a block of stone through the wall, a pointed arch in it, and in the arch the Gate of the Sun. */
    private static void gatehouse(Brush brush) {
        int half = 14, front = MIDDLE + SchattenPlan.GATE_RADIUS - 10, back = MIDDLE + SchattenPlan.WALL_OUTER_RADIUS + 1, height = 34;
        int sheet = MIDDLE + SchattenPlan.GATE_RADIUS;
        if (!brush.touches(MIDDLE - half - 7, front - 6, MIDDLE + half + 6, back)) {
            return;
        }
        brush.fill(MIDDLE - half, 0, front, MIDDLE + half - 1, height - 1, back, SchattenHouses.STONE);
        for (int band : new int[] {18, 28}) {
            brush.fill(MIDDLE - half, band, front, MIDDLE + half - 1, band, front, SchattenHouses.TILES);
        }
        for (int up = 0; up < SchattenPlan.GATE_HEIGHT; up++) {
            int wide = SchattenPlan.gateHalfWidth(up);
            brush.fill(MIDDLE - wide, up, front, MIDDLE + wide - 1, up, sheet - 1, Blocks.AIR);
            brush.fill(MIDDLE - wide, up, sheet, MIDDLE + wide - 1, up, sheet, ModBlocks.SUN_GATE.get());
            // The arch is edged with a pillar's stone.
            brush.set(MIDDLE - wide - 1, up, front, SchattenHouses.PILLAR);
            brush.set(MIDDLE + wide, up, front, SchattenHouses.PILLAR);
        }
        brush.fill(MIDDLE - SchattenPlan.GATE_HALF_WIDTH, -1, front, MIDDLE + SchattenPlan.GATE_HALF_WIDTH - 1, -1, sheet, SchattenHouses.TILES);
        // The sun over the arch, and its rays.
        for (int dx = -4; dx <= 3; dx++) {
            for (int dy = -4; dy <= 3; dy++) {
                double out = Math.hypot(dx + 0.5, dy + 0.5);
                if (out < 4.2) {
                    brush.set(MIDDLE + dx, 23 + dy, front, out < 2.3 ? Blocks.OCHRE_FROGLIGHT : out < 3.2 ? SchattenHouses.TILES : SchattenHouses.CREST);
                }
            }
        }
        SchattenHouses.merlons(brush, MIDDLE - half, height, front, MIDDLE + half - 1, back);
        for (int side : new int[] {MIDDLE - half - 1, MIDDLE + half}) {
            roundTower(brush, side, front + 2, 5, height + 10, 18);
        }
    }
}
