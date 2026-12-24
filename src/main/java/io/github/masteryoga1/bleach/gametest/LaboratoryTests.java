package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.gen.LasNochesHallsPiece;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Szayelaporro's laboratory under the halls' floor, by its table: what it lays, the crust it shuts out, its light and its
 * stair. That its stamp lays it in the world, open through the halls' floor, is SextaPalaceTests' P4's to check.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LaboratoryTests {
    private LaboratoryTests() {
    }

    private static boolean open(BlockPos at) {
        return SextaPalaceTests.open(at.getX(), at.getY(), at.getZ());
    }

    /** Whether a body 2 high can stand in this cell: it and the one over it open, and what is under it not. */
    static boolean stands(BlockPos at) {
        return open(at) && open(at.above()) && !open(at.below());
    }

    /** Every cell in this box a body 2 high walks to from this one, up or down 1 at a time, itself among them. */
    static Set<BlockPos> walk(BoundingBox within, BlockPos from) {
        Set<BlockPos> walked = new HashSet<>(List.of(from));
        Queue<BlockPos> queue = new ArrayDeque<>(walked);
        while (!queue.isEmpty()) {
            BlockPos at = queue.remove();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = -1; up <= 1; up++) {
                    BlockPos next = at.relative(side).above(up);
                    // A step up or down needs a third open cell in the lower of the two columns.
                    if (within.isInside(next) && stands(next) && (up == 0 || open((up > 0 ? at : next).above(2)))
                            && walked.add(next)) {
                        queue.add(next);
                    }
                }
            }
        }
        return walked;
    }

    // ---- L1. The table ----

    /**
     * Test L1. Cell for cell in its boxes and 1 about them, the laboratory is a room floored and roofed with tiles, its
     * walls banded, with one opening, 5 wide and 5 high in the middle of its east wall, all air inside but four tanks of
     * glass 3 square, a whole course of each lamps at y 83, 87 and 91; and at its north-east 14 steps of stair 3 wide, each
     * 1 lower going south, 4 of air cut over each up to the halls' floor, a level landing by the opening, and all about
     * them solid, with two lamps in the east wall. In the halls' floor it lays the hole over the first 5 steps and a dark
     * rim about it, no more. The post is in line with the opening, facing it.
     */
    @GameTest(template = "empty")
    public static void theLaboratoryIsLaidByItsTable(GameTestHelper helper) {
        HuecoMundoPlan.Hall cut = HuecoMundoPlan.Hall.CUT, tiles = HuecoMundoPlan.Hall.TILES,
                trim = HuecoMundoPlan.Hall.TRIM, glass = HuecoMundoPlan.Hall.GLASS, lamp = HuecoMundoPlan.Hall.LAMP;
        for (BlockPos cell : BlockPos.betweenClosed(-33, 80, 19, -5, 96, 49)) {
            int x = cell.getX(), y = cell.getY(), z = cell.getZ(), dx = Math.abs(x + 21), dz = Math.abs(z - 37);
            HuecoMundoPlan.Hall planned = null,
                    wall = y > 91 || y == 81 ? tiles : y == 89 || y == 90 ? trim : HuecoMundoPlan.Hall.STONE;
            if (dx <= 11 && dz <= 11 && y >= 81 && y <= 94) {
                boolean tank = dx >= 5 && dx <= 7 && dz >= 5 && dz <= 7;
                planned = y == 81 || y == 94 ? tiles : dx == 11 || dz == 11 ? x == -10 && dz <= 2 && y <= 86 ? cut : wall
                        : !tank ? cut : y == 83 || y == 87 || y == 91 ? lamp : glass;
            } else if (x >= -10 && x <= -6 && z >= 20 && z <= 40 && y >= 81 && y <= 95) {
                int tread = Math.max(116 - z, 82);
                boolean over = x >= -9 && x <= -7 && z >= 21 && z <= 39 && y >= tread && y <= tread + 4;
                planned = over ? y == tread && z <= 34 ? HuecoMundoPlan.Hall.STAIR_NORTH : cut
                        : y == 95 ? z <= 26 ? trim : null
                        : x == -6 && (z == 28 && y == 90 || z == 36 && y == 84) ? lamp : wall;
            }
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.laboratoryAt(x, y, z);
            helper.assertTrue(kind == planned, cell.toShortString() + " holds " + kind + ", not " + planned);
        }
        helper.assertTrue(BlockPos.containing(HuecoMundoPlan.SZAYELAPORRO_POST).equals(new BlockPos(-21, 82, 37))
                        && HuecoMundoPlan.SZAYELAPORRO_YAW == -90.0F, "the post is not in line with the opening, facing it");
        helper.assertTrue(LasNochesHallsPiece.state(glass).is(Blocks.GLASS)
                && LasNochesHallsPiece.state(lamp).is(Blocks.SEA_LANTERN), "a tank's glass or lamp is another block");
        helper.succeed();
    }

    // ---- L2. Shut in, lit and reached ----

    /**
     * Test L2. No cell the laboratory cuts lies beside the crust, whose sand would fall in: on all six sides of each is one
     * it lays or the air over the halls' floor. Over each of its 42 blocks of stair stand 4 open cells. A body 2 high that
     * walks from the court, up or down 1 at a time, reaches every cell of its floor, the post among them: 405 in the room,
     * 5 in the opening, 15 on the landing and 39 on the steps; and block light spread as in P2 is 4 or more in each.
     */
    @GameTest(template = "empty")
    public static void theLaboratoryIsLitAndReachedByItsStair(GameTestHelper helper) {
        BoundingBox about = HuecoMundoPlan.Palace.LABORATORY.box().inflatedBy(12, 2, 12);
        int steps = 0;
        for (BlockPos at : BlockPos.betweenClosedStream(about).map(BlockPos::immutable).toList()) {
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.laboratoryAt(at.getX(), at.getY(), at.getZ());
            helper.assertTrue(kind != HuecoMundoPlan.Hall.CUT || Direction.stream().map(at::relative).allMatch(next ->
                            next.getY() > HuecoMundoPlan.FLOOR_Y
                                    || HuecoMundoPlan.laboratoryAt(next.getX(), next.getY(), next.getZ()) != null),
                    "the crust stands bare beside " + at.toShortString());
            boolean step = kind == HuecoMundoPlan.Hall.STAIR_NORTH;
            steps += step ? 1 : 0;
            helper.assertTrue(!step || IntStream.rangeClosed(1, 4).allMatch(up -> open(at.above(up))),
                    "no room to walk over the step at " + at.toShortString());
        }

        BlockPos court = new BlockPos(-8, HuecoMundoPlan.LEVEL_Y, 15);
        helper.assertTrue(HuecoMundoPlan.inCourt(court.getX(), court.getZ()) && stands(court), "the walk starts off it");
        Set<BlockPos> walked = walk(about, court);
        Map<BlockPos, Integer> light = SextaPalaceTests.spread(about, SextaPalaceTests.skyIn(about), 15);
        List<BlockPos> floor = walked.stream().filter(at -> at.getY() < HuecoMundoPlan.LEVEL_Y).toList();
        List<BlockPos> dim = floor.stream().filter(at -> light.getOrDefault(at, 0) < 4).toList();
        boolean post = floor.contains(BlockPos.containing(HuecoMundoPlan.SZAYELAPORRO_POST));
        helper.assertTrue(steps == 42 && post && floor.size() == 464 && dim.isEmpty(), steps + " blocks of stair lead to "
                + floor.size() + " cells of floor, the post among them: " + post + ", and too dim: " + dim);
        helper.succeed();
    }
}
