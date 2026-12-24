package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Baraggan's hall, by the great tower outside the dome: its open sky, the way up to its throne and the room about it, by
 * its table alone, and its lay in an old world, by Harribel's court's test. PalaceTableTests counts its cells.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BaragganHallTests {
    private static final HuecoMundoPlan.Palace PALACE = HuecoMundoPlan.Palace.BARAGGAN;
    /** Test B2's chunk, x 48 to 63 and z -96 to -81: half the throne and a pillar, no cell of the shell's; bone is broken. */
    private static final SextaPalaceTests.Stamped HALL = new SextaPalaceTests.Stamped(PALACE, new ChunkPos(3, -6),
            Map.of(HuecoMundoPlan.Hall.TILES, 93, HuecoMundoPlan.Hall.TRIM, 29, HuecoMundoPlan.Hall.STONE, 26,
                    HuecoMundoPlan.Hall.SLAB, 13, HuecoMundoPlan.Hall.BONE, 5, HuecoMundoPlan.Hall.LAMP, 5),
            new BlockPos(50, 97, -82));

    private BaragganHallTests() {
    }

    // ---- B1. The open hall ----

    /** The height a body stands at in this column of his ground: on the topmost cell laid there, or on the sand. */
    private static double top(int x, int z) {
        int y = HuecoMundoPlan.BARAGGAN_HALL.maxY();
        while (y > HuecoMundoPlan.FLOOR_Y && PALACE.at(x, y, z) == null) {
            y--;
        }
        return PALACE.at(x, y, z) == HuecoMundoPlan.Hall.SLAB ? y + 0.5 : y + 1.0;
    }

    /** Whether nothing is laid in this column at the dais's top, where a body on it has its feet. */
    private static boolean open(int x, int z) {
        return SextaPalaceTests.open(x, HuecoMundoPlan.LEVEL_Y + 1, z);
    }

    /**
     * Test B1. No column of his ground but the great tower's has a cell laid over an open one, so the sky stands over the
     * seat and all about it. The aisle between the pillars, 14 wide, is bare up to the dais, and a soul's eyes, 1.62 up,
     * see the chest of a body on the seat from every row of it at the hall's west edge, and from the way between the dome's
     * north door and the north gateway. The seat is 2 over the sand, and any two columns side by side that a body stands on
     * that high or lower are half a block apart or level, so it is climbed by steps from the west, and the dais from any
     * side. Every open column lies in an open square 3 across. Kills: a roof or a lintel; a throne turned about; a pillar a
     * row into the aisle; arms that meet over the seat; a footstool or a ring of slabs left out or laid whole; pillars 2
     * apart, or 2 from the great tower.
     */
    @GameTest(template = "empty")
    public static void theHallStandsOpen(GameTestHelper helper) {
        for (BlockPos column : BlockPos.betweenClosed(36, 0, -94, 63, 0, -67)) {
            int x = column.getX(), z = column.getZ();
            if (HuecoMundoPlan.shellAt(x, HuecoMundoPlan.LEVEL_Y, z) != null) {
                continue;
            }
            double top = top(x, z);
            helper.assertTrue(IntStream.range(HuecoMundoPlan.FLOOR_Y, HuecoMundoPlan.HEIGHT)
                    .noneMatch(y -> SextaPalaceTests.open(x, y, z) && !SextaPalaceTests.open(x, y + 1, z)),
                    "something hangs over " + x + ", " + z);
            for (int side = 0; side < 2; side++) {
                double next = top(x + 1 - side, z + side);
                helper.assertTrue(Math.max(top, next) > 98.0 || Math.abs(top - next) <= 0.5,
                        "a step from " + top + " to " + next + " beside " + x + ", " + z);
            }
            helper.assertTrue(!open(x, z) || IntStream.range(0, 9).anyMatch(square -> IntStream.range(0, 9).allMatch(cell ->
                            open(x - square % 3 + cell % 3, z - square / 3 + cell / 3))),
                    x + ", " + z + " is in a slot under 3 wide");
        }
        helper.assertTrue(top(50, -80) == 98.0 && top(51, -81) == 98.0, "the seat is not 2 over the sand");
        Vec3 chest = new Vec3(51.0, 99.1, -80.0);
        for (int row = -87; row <= -74; row++) {
            int z = row;
            helper.assertTrue(IntStream.range(37, 47).allMatch(x -> open(x, z)), "the aisle is not bare at z " + z);
            for (int x : new int[] {0, 37}) {
                helper.assertFalse(HarribelCourtTests.cut(new Vec3(x + 0.5, 97.62, z + 0.5), chest),
                        "a soul at " + x + ", " + z + " cannot see who sits there");
            }
        }
        helper.succeed();
    }

    // ---- B2. The lay ----

    /** Test B2. His hall is set out in a new world and laid in an old one as Harribel's court is, by its test's body. */
    @GameTest(template = "empty", batch = "baraggan_hall", timeoutTicks = 1200)
    public static void hisHallWaitsForTheShellNotTheHalls(GameTestHelper helper) {
        HarribelCourtTests.waitsForTheShellNotTheHalls(helper, HALL);
    }
}
