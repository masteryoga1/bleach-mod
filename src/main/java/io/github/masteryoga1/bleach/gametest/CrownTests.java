package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Ulquiorra's crown, the terrace on Las Noches' dome, by its table: what it lays, the door it cuts and the stairs up to it.
 * That its stamp lays it in the world is SextaPalaceTests' P4's to check, with every palace's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CrownTests {
    private CrownTests() {
    }

    // ---- U1. The way up and the way back ----

    /**
     * Test U1. The crown lays 10,100 cells, counted by kind, none of them the shell's or the halls', and its door cuts 60:
     * 40 of the fifth tower's wall and 20 of the throne room's lining, which the halls still lay. Over every column of its
     * ring, 10 to 30 from the axis, all is solid from the dome up to its floor at y 143, or to its step where a stair is
     * let in, 4 wide at the east and the west, and all over that is open but the rail, one course high and whole but for
     * the stairs' two gaps. A body 2 high walks from the throne room's floor through the door to every cell of the floor
     * and the steps, the post facing the door among them, and off the foot of each stair onto the dome's round. Kills: a
     * door a course short or left in the halls, a stair with a step gone or turned about, a gap in the rail, a thin floor.
     */
    @GameTest(template = "empty")
    public static void theCrownHasAWayUpAndAWayBack(GameTestHelper helper) {
        HuecoMundoPlan.Palace crown = HuecoMundoPlan.Palace.CROWN;
        BoundingBox box = crown.box();
        Map<HuecoMundoPlan.Hall, Integer> kinds = new EnumMap<>(HuecoMundoPlan.Hall.class);
        int wall = 0, lining = 0;
        for (BlockPos cell : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            int x = cell.getX(), y = cell.getY(), z = cell.getZ();
            HuecoMundoPlan.Hall kind = crown.at(x, y, z), hall = HuecoMundoPlan.hallsAt(x, y, z);
            boolean shell = HuecoMundoPlan.shellAt(x, y, z) != null, cut = kind == HuecoMundoPlan.Hall.CUT;
            if (kind != null) {
                kinds.merge(kind, 1, Integer::sum);
                wall += cut && shell ? 1 : 0;
                lining += cut && !shell && hall == HuecoMundoPlan.Hall.SKY ? 1 : 0;
                helper.assertTrue(cut || !shell && hall == null, "the crown lays " + kind + " over another's cell at "
                        + cell.toShortString());
            }
        }
        helper.assertTrue(kinds.equals(Map.of(HuecoMundoPlan.Hall.STONE, 4_212, HuecoMundoPlan.Hall.TRIM, 3_208,
                        HuecoMundoPlan.Hall.TILES, 2_632, HuecoMundoPlan.Hall.STAIR_WEST, 24,
                        HuecoMundoPlan.Hall.STAIR_EAST, 24, HuecoMundoPlan.Hall.CUT, 60)) && wall == 40 && lining == 20,
                "the crown is laid of " + kinds + ", its door through " + wall + " cells of the tower's wall and " + lining
                        + " of the lining");

        BlockPos room = new BlockPos(0, 144, 0), post = BlockPos.containing(HuecoMundoPlan.ULQUIORRA_POST);
        Set<BlockPos> walked = LaboratoryTests.walk(box, room);
        for (int x = -30; x < 30; x++) {
            for (int z = -30; z < 30; z++) {
                double r = HuecoMundoPlan.radius(x, z);
                if (r < 10 || r >= 30) {
                    continue;
                }
                // By hand: the steps from y 137, 28 columns out, to 142, 23 out; at 29 the dome's own top, at 136.
                int out = x < 0 ? -1 - x : x;
                boolean stair = z >= -2 && z <= 1 && out >= 23, rail = r >= 29 && !stair;
                int top = stair ? 165 - out : 143;
                for (int y = 147; !HuecoMundoPlan.enclosed(x, y, z); y--) {
                    boolean open = SextaPalaceTests.open(x, y, z);
                    helper.assertTrue(open == (y > top && !(rail && y == 144)),
                            "(" + x + ", " + y + ", " + z + ") stands " + (open ? "open" : "shut"));
                }
                helper.assertTrue(!stair || out == 29 || crown.at(x, top, z)
                                == (x < 0 ? HuecoMundoPlan.Hall.STAIR_EAST : HuecoMundoPlan.Hall.STAIR_WEST),
                        "the step at (" + x + ", " + top + ", " + z + ") is " + crown.at(x, top, z));
                helper.assertTrue(rail || walked.contains(new BlockPos(x, top + 1, z)),
                        "no walk from the throne room comes to (" + x + ", " + (top + 1) + ", " + z + ")");
            }
        }
        helper.assertTrue(LaboratoryTests.stands(new BlockPos(30, 136, 0))
                        && LaboratoryTests.stands(new BlockPos(-31, 136, 0)),
                "a stair's foot is more than a step over the dome's round");
        helper.assertTrue(post.equals(new BlockPos(0, 144, -21)) && walked.contains(post)
                && HuecoMundoPlan.ULQUIORRA_YAW == 0.0F, "the post " + HuecoMundoPlan.ULQUIORRA_POST
                + " is not on the crown's floor before its door, facing it");
        helper.succeed();
    }
}
