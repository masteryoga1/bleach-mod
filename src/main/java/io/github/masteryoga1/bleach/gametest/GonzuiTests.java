package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.GonzuiGoal;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.YammyFistGoal;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A test for Yammy's Gonzui: whom his breath draws, how near and at what cost, and what ends it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GonzuiTests extends NamedEspadaSupport {
    private GonzuiTests() {
    }

    /** A soul of 3,000 joined here, left with so much of it. */
    private static ServerPlayer left(GameTestHelper helper, double x, double z, float reiryoku) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, x, z);
        SoulLogic.get(soul).setMaxReiryoku(3_000.0F);
        SoulLogic.get(soul).setReiryoku(reiryoku);
        return soul;
    }

    /** Breathes on for so many ticks, each body going by the motion it is given, as a soul's own client has it go. */
    private static void breathes(Goal breath, int ticks, List<LivingEntity> bodies) {
        for (int i = 0; i < ticks; i++) {
            breath.tick();
            for (LivingEntity body : bodies) {
                body.setPos(body.position().add(body.getDeltaMovement()));
                body.setDeltaMovement(body.getDeltaMovement().scale(0.546));
            }
        }
    }

    /**
     * Test Y16. Sealed and as Ira he breathes at a foe 6 off or more and 3 up at most, but not with his wait at 0, nor in his
     * last rage. Nobody goes past a Dankū, nor for 30 ticks without. In 30 more one 12 off comes to 6.5 and loses 90 of its
     * 3,000; one 7 off is left 4 off or more, and with its last tenth; one behind stone, one beside the cone, one behind him,
     * a villager and a pig stay as they were; and nobody is hurt. As Ira, his foe gone aside, he draws the one that stone
     * hid. A blow ends it, and 41 ticks on he may throw his Bala and not breathe. Kills: a breath untold, past stone or a
     * Dankū, about him, after his foe, on any who stand there, that empties, draws to his feet or outlasts a blow, or that a
     * soul's client hears of late; a wait that a blow ends.
     */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void gonzuiDrawsAndNeverDrains(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 2, 2, 8);
        Yammy last = espadaWithGoals(helper, ModEntities.YAMMY.get(), 2, 2, 8);
        LivingEntity villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 7, 2, 8);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, 11, 2, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, last, villager, pig));
        ServerPlayer foe = left(helper, 14.5, 8.5, 3_000.0F), near = left(helper, 9.1, 10.9, 301.0F);
        List<LivingEntity> souls = List.of(left(helper, 13.8, 4.4, 3_000.0F), left(helper, 9.0, 13.6, 3_000.0F),
                left(helper, 0.8, 8.5, 3_000.0F));
        LivingEntity hidden = souls.get(0), beside = souls.get(1);
        List<LivingEntity> all = List.of(foe, near, hidden, beside, souls.get(2), villager, pig);
        List<Vec3> stood = all.stream().map(LivingEntity::position).toList();
        Vec3 from = his.position();
        Goal breath = YammyFistTests.goal(his, GonzuiGoal.class), bala = YammyFistTests.goal(last, YammyFistGoal.class);
        his.setTarget(foe);
        last.setTarget(foe);
        for (double[] at : new double[][] {{5.8, 0.0}, {6.2, 0.0}, {12.0, 3.2}, {12.0, 2.8}, {12.0, 0.0}}) {
            foe.setPos(from.add(at[0], at[1], 0.0));
            helper.assertTrue(breath.canUse() == (at[0] > 6.0 && at[1] < 3.0), "at one " + at[0] + " off, " + at[1] + " up");
        }
        KidoTests.withConfig(BleachConfig.YAMMY_GONZUI_SECONDS, 0, () -> helper.assertFalse(breath.canUse(), "at 0"));
        for (boolean rages : new boolean[] {false, true}) {
            last.release(0);
            helper.assertTrue(last.raging() == rages && bala.canUse() && YammyFistTests.goal(last, GonzuiGoal.class).canUse()
                    != rages, "in form " + last.form() + " he throws no Bala, or breathes if he rages: " + rages);
        }
        SekkisekiTests.Restore built = SekkisekiTests.Restore.on(helper);
        built.fill(10, 2, 4, 10, 4, 6, Blocks.STONE);
        all.forEach(body -> body.setDeltaMovement(Vec3.ZERO)); // Each release threw them back.
        DankuWall wall = CeroOscurasTests.wall(helper, 500.0F);
        for (int ticks : new int[] {45, 30}) {
            breath.start();
            breathes(breath, ticks, all);
            helper.assertTrue(his.act() == Yammy.BREATH && all.stream().map(LivingEntity::position).toList().equals(stood)
                    && SoulLogic.get(foe).reiryoku() == 3_000.0F, ticks + " ticks in he does " + his.act() + " or drew one");
            wall.discard();
        }
        breathes(breath, 31, all);
        double off = foe.position().distanceTo(from), close = near.position().distanceTo(from);
        float has = SoulLogic.get(foe).reiryoku(), least = SoulLogic.get(near).reiryoku();
        helper.assertTrue(!foe.hurtMarked && Math.abs(off - 6.5) < 0.2 && close >= 4.0 && close < 5.0
                && Math.abs(has - 2_910.0F) < 0.1F && Math.abs(least - 300.0F) < 0.1F, "drawn to " + off + " and " + close
                + ", having " + has + ", " + least + ", or told late: " + foe.hurtMarked);
        helper.assertTrue(all.stream().map(LivingEntity::position).skip(2).toList().equals(stood.subList(2, 7))
                && souls.stream().allMatch(soul -> CeroBeam.mayStrike(his, soul) && SoulLogic.get(soul).reiryoku()
                == 3_000.0F) && all.stream().allMatch(body -> YammyFistTests.lost(body) == 0.0F) && his.act()
                == Yammy.NOTHING, "one was drawn, or hurt, or he does " + his.act());
        built.fill(10, 2, 4, 10, 4, 6, Blocks.AIR);
        his.release(0);
        all.forEach(body -> body.setDeltaMovement(Vec3.ZERO));
        breath.start();
        foe.setPos(beside.position());
        breathes(breath, 31, all);
        helper.assertTrue(hidden.position().distanceTo(from) < 11.8 && foe.position().equals(beside.position())
                && strike(his, foe, 40.0F) && his.act() == Yammy.NOTHING, "Ira drew the wrong one, or does " + his.act());
        helper.startSequence().thenExecuteAfter(41, () -> helper.assertTrue(YammyFistTests.goal(his, YammyFistGoal.class)
                .canUse() && !breath.canUse(), "he may throw no Bala, or breathes at once")).thenSucceed();
    }
}
