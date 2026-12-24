package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.gen.LasNochesHallsPiece;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Aaroniero's hall in Las Noches, by its table: what it lays, and the dark, the light and the air it leaves. That its stamp
 * lays it in the world is SextaPalaceTests' P4's to check, with every palace's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AaronieroHallTests {
    private static final BoundingBox HALL = HuecoMundoPlan.AARONIERO_HALL;

    private AaronieroHallTests() {
    }

    /** The height of the first cell from this one up that the shell, the halls or a palace lays; the world's top if none. */
    private static int lid(int x, int y, int z) {
        int up = y;
        while (up < HuecoMundoPlan.HEIGHT && SextaPalaceTests.open(x, up, z)) {
            up++;
        }
        return up;
    }

    // ---- A1. The table ----

    /**
     * Test A1. Cell for cell in its box and 1 about it, the hall is a dais of tiles with a slab under each of its door's 5
     * columns and 5 of sky in the row 2 in from it, one wall banded under its tiled top with no opening but the door's 30
     * cells, a soft roof at y 107 over the 14 rows from the north, and nothing else. Straight up from the dais under it
     * stands that roof and then the dome's own sky, and from the 7 rows by the door that sky alone, too high over the walls
     * to light the hall. The post is on the dais under the roof, in line with the door and facing it; and the roof's block
     * is one a Getsuga and a Cero break at their defaults, where the wall's and the dais's are not.
     */
    @GameTest(template = "empty")
    public static void aaronieroHallIsLaidByItsTable(GameTestHelper helper) {
        HuecoMundoPlan.Hall stone = HuecoMundoPlan.Hall.STONE, tiles = HuecoMundoPlan.Hall.TILES,
                trim = HuecoMundoPlan.Hall.TRIM, sky = HuecoMundoPlan.Hall.SKY, slab = HuecoMundoPlan.Hall.SLAB,
                soft = HuecoMundoPlan.Hall.SOFT;
        List<Integer> inlays = List.of(-30, -26, -22, -18, -14);
        for (BlockPos cell : BlockPos.betweenClosed(-34, 95, -41, -10, 109, -17)) {
            int x = cell.getX(), y = cell.getY(), z = cell.getZ();
            boolean inside = x > -34 && x < -10 && y > 95 && y < 109 && z > -41 && z < -17;
            boolean wall = x == -33 || x == -11 || z == -40 || z == -18, door = z == -18 && x >= -24 && x <= -20;
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.aaronieroHallAt(x, y, z), planned = !inside ? null
                    : y == 96 ? door ? slab : z == -20 && inlays.contains(x) ? sky : tiles
                    : wall ? door && y < 103 ? null : y > 106 ? tiles : y == 104 || y == 105 ? trim : stone
                    : y == 107 && z < -25 ? soft : null;
            helper.assertTrue(kind == planned, cell.toShortString() + " holds " + kind + ", not " + planned);
        }
        for (BlockPos column : BlockPos.betweenClosed(-32, 97, -39, -12, 97, -19)) {
            int x = column.getX(), z = column.getZ(), first = lid(x, 97, z), dome = z < -25 ? lid(x, 108, z) : first;
            helper.assertTrue((z < -25 ? first == 107 : first > HALL.maxY() + 15)
                            && HuecoMundoPlan.hallsAt(x, dome, z) == sky,
                    "over " + column.toShortString() + " stands y " + first + " and at y " + dome + " no sky of the dome's");
        }

        BlockPos post = BlockPos.containing(HuecoMundoPlan.AARONIERO_POST);
        helper.assertTrue(HuecoMundoPlan.aaronieroHallAt(post.getX(), post.getY() - 1, post.getZ()) == tiles
                        && post.getZ() < -25 && post.getX() >= -24 && post.getX() <= -20
                        && HuecoMundoPlan.AARONIERO_YAW == 0.0F,
                "the post " + HuecoMundoPlan.AARONIERO_POST + " is not on the dais under the roof, facing the door");
        double carved = Math.min(BleachConfig.GETSUGA_MAX_HARDNESS.getDefault(), BleachConfig.CERO_MAX_HARDNESS.getDefault());
        for (HuecoMundoPlan.Hall kind : List.of(stone, tiles, trim, soft)) {
            helper.assertTrue(GetsugaTensho.cuttable(LasNochesHallsPiece.state(kind), helper.getLevel(),
                    helper.absolutePos(BlockPos.ZERO), carved) == (kind == soft), kind + " is laid too hard or too soft");
        }
        helper.succeed();
    }

    // ---- A2. Dark and light ----

    /**
     * Test A2. Block light spread from the halls' sky and the hall's own, as in P2, leaves none in the post's cell or the
     * one over it, and 12 or more on every open cell of the floor's row of sky; and air flooded from the court, no higher
     * than the walls and so by the door alone, reaches every open cell of the hall, 5,028 of them, the front and all under
     * the roof.
     */
    @GameTest(template = "empty")
    public static void aaronieroHallIsDarkAndOpen(GameTestHelper helper) {
        BoundingBox box = HALL.inflatedBy(12, 1, 12), low = HALL.inflatedBy(12, 0, 12);
        Map<BlockPos, Integer> light = SextaPalaceTests.spread(box, SextaPalaceTests.skyIn(box), 15);
        BlockPos post = BlockPos.containing(HuecoMundoPlan.AARONIERO_POST);
        helper.assertTrue(!light.containsKey(post) && !light.containsKey(post.above()),
                "the post is lit " + light.get(post) + ", and " + light.get(post.above()) + " at its head");
        int dimmest = IntStream.rangeClosed(-32, -12)
                .map(x -> light.getOrDefault(new BlockPos(x, 97, HuecoMundoPlan.AARONIERO_INLAY_Z), 0)).min().orElse(0);
        helper.assertTrue(dimmest >= 12, "the front is lit only " + dimmest + " by its row of sky");

        BlockPos court = new BlockPos(-12, HuecoMundoPlan.LEVEL_Y, -12);
        helper.assertTrue(HuecoMundoPlan.inCourt(court.getX(), court.getZ()), "the flood does not start on the court");
        Map<BlockPos, Integer> air = SextaPalaceTests.spread(low, List.of(court), Integer.MAX_VALUE);
        long open = BlockPos.betweenClosedStream(HALL)
                .filter(at -> SextaPalaceTests.open(at.getX(), at.getY(), at.getZ())).count();
        long reached = BlockPos.betweenClosedStream(HALL).filter(air::containsKey).count();
        helper.assertTrue(open == 5_028 && reached == open,
                reached + " of the hall's " + open + " open cells are reached from the court, not 5028");
        helper.succeed();
    }
}
