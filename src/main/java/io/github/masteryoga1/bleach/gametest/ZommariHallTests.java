package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNochesResidents;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Zommari's hall in Las Noches, the hall of eight pillars, by its table: what it lays, the light and the ways it leaves,
 * and that no resident is to be set down in it. That its stamp lays it in the world is SextaPalaceTests' P4's to check,
 * with every palace's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ZommariHallTests {
    private static final BoundingBox HALL = HuecoMundoPlan.ZOMMARI_HALL;
    /** Each pillar's least column, x and z: worked by hand from the hall's middle, the corner of columns at (40, 16). */
    private static final List<List<Integer>> PILLARS = List.of(List.of(32, 12), List.of(32, 18), List.of(46, 12),
            List.of(46, 18), List.of(36, 8), List.of(42, 8), List.of(36, 22), List.of(42, 22));

    private ZommariHallTests() {
    }

    /** Whether this column stands in one of the eight pillars. */
    private static boolean inPillar(int x, int z) {
        return PILLARS.stream().anyMatch(least -> x >= least.get(0) && x <= least.get(0) + 1 && z >= least.get(1)
                && z <= least.get(1) + 1);
    }

    /** Whether this column lies under the ring: its square, x 32 to 47 and z 8 to 23, less the square 2 inside it. */
    private static boolean underRing(int x, int z) {
        return x >= 32 && x <= 47 && z >= 8 && z <= 23 && (x < 34 || x > 45 || z < 10 || z > 21);
    }

    // ---- Z1. The table ----

    /**
     * Test Z1. Cell for cell in its box and 1 about it, the hall is eight pillars, each 2 square from y 96 to 103, dark at
     * foot and head, its third course lamps and the rest stone, and on them one square ring of beams 2 wide, stone at y 104
     * and dark at 105: 480 cells, and nothing else, so nothing in the floor. The two ways through its middle stand open 4
     * wide from the floor to the beams; every floor cell under the ring that no pillar fills has 8 open cells over it, room
     * for a soul to be fought there; and the post is on the bare floor at the middle, facing the corridor.
     */
    @GameTest(template = "empty")
    public static void theHallStandsOnEightPillars(GameTestHelper helper) {
        HuecoMundoPlan.Hall stone = HuecoMundoPlan.Hall.STONE, trim = HuecoMundoPlan.Hall.TRIM,
                lamp = HuecoMundoPlan.Hall.LAMP;
        Map<HuecoMundoPlan.Hall, Integer> kinds = new EnumMap<>(HuecoMundoPlan.Hall.class);
        for (BlockPos cell : BlockPos.betweenClosed(29, 95, 5, 50, 128, 26)) {
            int x = cell.getX(), y = cell.getY(), z = cell.getZ();
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.zommariHallAt(x, y, z), planned = y == 104 && underRing(x, z) ? stone
                    : y == 105 && underRing(x, z) ? trim
                    : y < 96 || y > 103 || !inPillar(x, z) ? null
                    : y == 98 ? lamp : y == 96 || y == 103 ? trim : stone;
            helper.assertTrue(kind == planned, cell.toShortString() + " holds " + kind + ", not " + planned);
            if (kind != null) {
                kinds.merge(kind, 1, Integer::sum);
            }
        }
        helper.assertTrue(kinds.equals(Map.of(stone, 272, trim, 176, lamp, 32)), "the hall is laid of " + kinds);

        for (int across = 0; across < 4; across++) {
            for (int along = 0; along < 20; along++) {
                for (int y = 96; y < 104; y++) {
                    helper.assertTrue(SextaPalaceTests.open(38 + across, y, 6 + along)
                            && SextaPalaceTests.open(30 + along, y, 14 + across), "a way through the hall's middle is shut "
                            + along + " along it, " + across + " across and at y " + y);
                }
            }
        }
        for (BlockPos floor : BlockPos.betweenClosed(HALL.minX(), 96, HALL.minZ(), HALL.maxX(), 96, HALL.maxZ())) {
            int x = floor.getX(), z = floor.getZ();
            if (underRing(x, z) && !inPillar(x, z)) {
                int up = 96;
                while (SextaPalaceTests.open(x, up, z)) {
                    up++;
                }
                helper.assertTrue(up - 96 >= 8, "under the ring " + floor.toShortString() + " has " + (up - 96) + " open");
            }
        }

        BlockPos post = BlockPos.containing(HuecoMundoPlan.ZOMMARI_POST);
        helper.assertTrue(post.equals(new BlockPos(40, 96, 16)) && HuecoMundoPlan.ZOMMARI_YAW == 180.0F
                        && SextaPalaceTests.open(40, 96, 16) && !SextaPalaceTests.open(40, 95, 16),
                "the post " + HuecoMundoPlan.ZOMMARI_POST + " is not on the floor at the hall's middle, facing the corridor");
        helper.succeed();
    }

    // ---- Z2. Light, ways and residents ----

    /**
     * Test Z2. Block light spread from the halls' sky and the hall's lamps, as in P2, leaves 9 or more on every open cell
     * of its floor, where the sky alone would leave some 8; and a walk from the corridor through its arches, a soul's head
     * at y 97, comes to all 368 of them, the post among them. By the plan's rule a resident may be set down on the floor
     * beside his ground and on no cell of it, in one chunk, and on the floor over the laboratory, but in no other palace
     * under the dome, nor off the floor's height, as far out as the rule is asked, or outside the dome.
     */
    @GameTest(template = "empty")
    public static void theHallIsLitAndOpen(GameTestHelper helper) {
        BoundingBox box = HALL.inflatedBy(12, 1, 12), walk = new BoundingBox(30, 97, 0, 49, 97, 25);
        Map<BlockPos, Integer> light = SextaPalaceTests.spread(box, SextaPalaceTests.skyIn(box), 15);
        BlockPos corridor = new BlockPos(40, 97, 0);
        helper.assertTrue(HuecoMundoPlan.inCorridor(40, 0), "the walk does not start in the corridor");
        Map<BlockPos, Integer> heads = SextaPalaceTests.spread(walk, List.of(corridor), Integer.MAX_VALUE);
        int open = 0;
        for (BlockPos cell : BlockPos.betweenClosed(HALL.minX(), 96, HALL.minZ(), HALL.maxX(), 96, HALL.maxZ())) {
            if (SextaPalaceTests.open(cell.getX(), 96, cell.getZ())) {
                open++;
                int lit = light.getOrDefault(cell, 0);
                helper.assertTrue(lit >= 9 && heads.containsKey(cell.above()), "the floor at " + cell.toShortString()
                        + " is lit " + lit + (heads.containsKey(cell.above()) ? "" : " and cut off from the corridor"));
            }
        }
        helper.assertTrue(open == 368 && heads.containsKey(new BlockPos(40, 97, 16)),
                open + " cells of the floor stand open, not 368, or the post is cut off");

        int near = LasNochesResidents.SPOT_RADIUS;
        helper.assertTrue(HuecoMundoPlan.residentSpot(33, 96, 5, near) && !HuecoMundoPlan.residentSpot(33, 96, 6, near)
                        && BlockPos.betweenClosedStream(HALL.minX(), 96, HALL.minZ(), HALL.maxX(), 96, HALL.maxZ())
                        .noneMatch(cell -> HuecoMundoPlan.residentSpot(cell.getX(), 96, cell.getZ(), 64)),
                "a resident may be set down on Zommari's ground, or not beside it");
        helper.assertTrue(HuecoMundoPlan.residentSpot(-14, 96, 40, near) && HuecoMundoPlan.residentSpot(47, 96, 0, near)
                        && HuecoMundoPlan.residentSpot(29, 96, 16, near) && HuecoMundoPlan.residentSpot(50, 96, 16, 64)
                        && !HuecoMundoPlan.residentSpot(48, 96, 0, near) && !HuecoMundoPlan.residentSpot(33, 97, 5, near)
                        && !HuecoMundoPlan.residentSpot(33, 95, 5, near) && !HuecoMundoPlan.residentSpot(63, 96, 0, 100)
                        && !HuecoMundoPlan.residentSpot(-22, 96, -35, near)
                        && !HuecoMundoPlan.residentSpot(-30, 96, 20, near),
                "the rule of where a resident may be set down leaves out a clause, or asks one more");
        helper.succeed();
    }
}
