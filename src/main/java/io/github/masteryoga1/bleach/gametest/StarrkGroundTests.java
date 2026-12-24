package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.List;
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
 * Starrk's ground, by the great tower outside the dome: the walk to its bed and the shelter its ribs give, by its table
 * alone, and its lay in an old world, by Harribel's court's test. PalaceTableTests holds its cells.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StarrkGroundTests {
    private static final HuecoMundoPlan.Palace PALACE = HuecoMundoPlan.Palace.STARRK;
    /**
     * Test S2's chunk, x -64 to -49 and z -96 to -81: one rib whole and parts of two, and half the bed and its bolster,
     * no cell of the shell's; the whole rib is broken.
     */
    private static final SextaPalaceTests.Stamped GROUND = new SextaPalaceTests.Stamped(PALACE, new ChunkPos(-4, -6),
            Map.of(HuecoMundoPlan.Hall.BONE, 38, HuecoMundoPlan.Hall.SOFT, 21, HuecoMundoPlan.Hall.SLAB, 10,
                    HuecoMundoPlan.Hall.CUSHION, 10, HuecoMundoPlan.Hall.LAMP, 1), new BlockPos(-59, 98, -87));
    /** Where a body on the bed would see or fire from, 1.3 over it. */
    private static final Vec3 BED = HuecoMundoPlan.STARRK_POST.add(0.0, 1.3, 0.0);

    private StarrkGroundTests() {
    }

    // ---- S1. The ribs ----

    /** The height a body stands at in this column: on the topmost cell laid there, or on the sand. */
    private static double top(int x, int z) {
        int y = HuecoMundoPlan.STARRK_GROUND.maxY();
        while (y > HuecoMundoPlan.FLOOR_Y && PALACE.at(x, y, z) == null) {
            y--;
        }
        return PALACE.at(x, y, z) == HuecoMundoPlan.Hall.SLAB ? y + 0.5 : y + 1.0;
    }

    /** Whether nothing stands in this column at the bed's top, where a body on it has its feet. */
    private static boolean open(int x, int z) {
        return SextaPalaceTests.open(x, HuecoMundoPlan.LEVEL_Y + 1, z);
    }

    /** The chest of a soul standing in this column. */
    private static Vec3 chest(int x, int z) {
        return new Vec3(x + 0.5, top(x, z) + 1.1, z + 0.5);
    }

    /**
     * Test S1. Any two open columns side by side are half a block apart or level, so a body walks from the sand onto the
     * bed from any side without a jump, round the bolster; and every open column lies in an open square 3 across. Behind
     * each of the seven ribs, so in each quarter about the bed, bone stands between a soul's chest and the bed; and along
     * each edge of the ground 7 or more of its 28 columns have nothing between, so no side is shut. Kills: a rib gone; all
     * 1 high, or longer; the east one end on to the bed, or moved along its side or in; one in the great tower's corner;
     * the mound's rim gone, or the mound a course higher.
     */
    @GameTest(template = "empty")
    public static void theRibsShelterAndShutNoSide(GameTestHelper helper) {
        for (BlockPos column : BlockPos.betweenClosed(-64, 0, -94, -37, 0, -67)) {
            int x = column.getX(), z = column.getZ();
            if (!open(x, z)) {
                continue;
            }
            helper.assertTrue(IntStream.range(0, 2).allMatch(side -> !open(x + 1 - side, z + side)
                    || Math.abs(top(x, z) - top(x + 1 - side, z + side)) <= 0.5), "a step beside " + x + ", " + z);
            helper.assertTrue(IntStream.range(0, 9).anyMatch(square -> IntStream.range(0, 9).allMatch(cell ->
                    open(x - square % 3 + cell % 3, z - square / 3 + cell / 3))), x + ", " + z + " is in a slot");
        }
        for (BlockPos soul : List.of(new BlockPos(-50, 96, -93), new BlockPos(-41, 96, -90), new BlockPos(-38, 96, -81),
                new BlockPos(-41, 96, -71), new BlockPos(-52, 96, -68), new BlockPos(-63, 96, -79),
                new BlockPos(-60, 96, -90))) {
            Vec3 chest = chest(soul.getX(), soul.getZ());
            helper.assertTrue(open(soul.getX(), soul.getZ()) && IntStream.range(0, 400)
                    .mapToObj(step -> BlockPos.containing(BED.lerp(chest, step / 400.0))).anyMatch(at ->
                            PALACE.at(at.getX(), at.getY(), at.getZ()) == HuecoMundoPlan.Hall.BONE),
                    "no rib hides a soul at " + soul.toShortString() + " from the bed");
        }
        for (int edge = 0; edge < 4; edge++) {
            int side = edge;
            long clear = IntStream.range(0, 28).filter(along -> {
                int x = side == 0 ? -64 : side == 1 ? -37 : -64 + along, z = side == 2 ? -94 : side == 3 ? -67 : -94 + along;
                return open(x, z) && !HarribelCourtTests.cut(BED, chest(x, z));
            }).count();
            helper.assertTrue(clear >= 7, "from only " + clear + " columns of side " + side + " is one on the bed seen");
        }
        helper.succeed();
    }

    // ---- S2. The lay ----

    /** Test S2. His ground is set out in a new world and laid in an old one as Harribel's court is, by its test's body. */
    @GameTest(template = "empty", batch = "starrk_ground", timeoutTicks = 1200)
    public static void hisGroundWaitsForTheShellNotTheHalls(GameTestHelper helper) {
        HarribelCourtTests.waitsForTheShellNotTheHalls(helper, GROUND);
    }
}
