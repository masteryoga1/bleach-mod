package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import io.github.masteryoga1.bleach.world.gen.Silbern;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Silbern as the world lays it: every room of it can be walked to from the gate, and nothing in it hangs in the air. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SilbernTests {
    private static final int CHUNKS = SilbernPlan.LAKE_OUTER / 16 + 1, GROUND = SchattenPlan.GROUND_Y;

    private SilbernTests() {
    }

    /** A column and the height of what one stands on there, in half blocks. */
    record Stand(int x, int z, int halves) {
        private double y() {
            return halves / 2.0;
        }
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void silbernCanBeWalked(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        helper.assertTrue(shadow != null, "the test server has no Schatten Bereich");
        // All in one tick: a chunk asked for is let go again with the next.
        for (int x = -CHUNKS; x < CHUNKS; x++) {
            for (int z = -CHUNKS; z < CHUNKS; z++) {
                shadow.getChunk(x, z);
            }
        }
        Map<String, BlockPos> goals = new LinkedHashMap<>();
        for (SilbernPlan.Chamber chamber : SilbernPlan.CHAMBERS) {
            goals.put("the chamber at " + chamber.middle().toShortString(), chamber.middle());
        }
        goals.put("the throne", new BlockPos(0, GROUND + SilbernPlan.DAIS_STEPS, -SilbernPlan.DAIS - SilbernPlan.DAIS_STEP * SilbernPlan.DAIS_STEPS));
        goals.put("the emperor's cup", SilbernPlan.CUP.west().below());
        helper.assertTrue(shadow.getBlockState(SilbernPlan.CUP).is(ModBlocks.EMPERORS_CUP.get()), "no cup stands by the throne");
        goals.put("the keep's roof", new BlockPos(0, GROUND + SilbernPlan.KEEP_ROOF, 32));
        goals.put("the council", new BlockPos(9, GROUND + SilbernPlan.KEEP_ROOF, 0));
        goals.put("the treasury", new BlockPos(16, GROUND + SilbernPlan.TREASURY, 0));
        goals.put("the lookout", new BlockPos(9, GROUND + SilbernPlan.LOOKOUT, 0));
        Set<Stand> reached = walk(shadow, new Stand(0, SilbernPlan.LAKE_OUTER - 2, GROUND * 2),
                (x, z) -> Math.hypot(x, z) < SilbernPlan.LAKE_OUTER);
        goals.forEach((name, at) -> helper.assertTrue(reached.contains(new Stand(at.getX(), at.getZ(), at.getY() * 2)),
                name + " cannot be walked to; " + reached.size() + " places can"));
        assertNothingHangs(helper, shadow);
        helper.succeed();
    }

    /** Everywhere in these columns that can be walked to from here with no jump higher than a block and no fall deeper than three. */
    static Set<Stand> walk(ServerLevel level, Stand from, BiPredicate<Integer, Integer> within) {
        Set<Stand> seen = new HashSet<>(Set.of(from));
        ArrayDeque<Stand> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            Stand at = next.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int x = at.x() + side.getStepX(), z = at.z() + side.getStepZ();
                if (!within.test(x, z)) {
                    continue;
                }
                for (int step = 2; step >= -6; step--) {
                    Stand to = new Stand(x, z, at.halves() + step);
                    if (!level.noCollision(body(to.x(), to.z(), to.y() - 0.1, to.y() + 0.05))) {
                        double top = Math.max(at.y(), to.y());
                        if (level.noCollision(body(to.x(), to.z(), to.y() + 0.1, top + 1.8))
                                && level.noCollision(body(at.x(), at.z(), at.y() + 0.1, top + 1.8)) && seen.add(to)) {
                            next.add(to);
                        }
                        break;
                    }
                }
            }
        }
        return seen;
    }

    private static AABB body(int x, int z, double from, double to) {
        return new AABB(x + 0.2, from, z + 0.2, x + 0.8, to, z + 0.8);
    }

    private static void assertNothingHangs(GameTestHelper helper, ServerLevel shadow) {
        int chests = 0, lanterns = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-SilbernPlan.LAKE_OUTER, GROUND, -SilbernPlan.LAKE_OUTER, SilbernPlan.LAKE_OUTER,
                GROUND + SilbernPlan.SECOND_TOP, SilbernPlan.LAKE_OUTER)) {
            BlockState state = shadow.getBlockState(pos);
            if (state.getBlock() instanceof LanternBlock) {
                lanterns++;
                helper.assertTrue(state.canSurvive(shadow, pos), "a lantern at " + pos.toShortString() + " hangs from nothing");
            } else if (state.is(Blocks.CHEST)) {
                chests++;
                helper.assertTrue(shadow.getBlockEntity(pos) instanceof ChestBlockEntity chest && Silbern.TREASURY_LOOT.equals(chest.getLootTable())
                        && shadow.getBlockState(pos.above()).isAir(), "the chest at " + pos.toShortString() + " holds no treasure or does not open");
            } else if (state.is(Blocks.BLUE_CARPET) || state.is(Blocks.LIGHT_BLUE_CARPET)) {
                helper.assertTrue(state.canSurvive(shadow, pos), "a carpet at " + pos.toShortString() + " lies on nothing");
            }
        }
        helper.assertTrue(chests == 4 && lanterns >= 60, "Silbern has " + chests + " chests and " + lanterns + " lanterns");
    }
}
