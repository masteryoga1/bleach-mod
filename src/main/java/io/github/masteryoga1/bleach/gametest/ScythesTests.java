package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.ScythesGoal;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Nnoitra's four scythes, released: when each falls, on whom, and what stops the rest. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ScythesTests extends NamedEspadaSupport {
    private static final List<Integer> ALL = List.of(20, 30, 40, 50);

    private ScythesTests() {
    }

    /**
     * One of him, his art's goal, ticked once a tick of the world, a foe 3 blocks south he alone may strike, and the ticks of
     * his art it was hurt on. A still husk: pushed, it stays, but its pause after a blow runs down, as a mock player's never.
     */
    record Stand(Nnoitra his, Goal goal, GoalSelector goals, Husk foe, List<Integer> hurt) {
        static Stand of(GameTestHelper helper, int x) {
            Nnoitra his = espadaWithGoals(helper, ModEntities.NNOITRA.get(), x, 2, 7);
            Goal goal = his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                    .filter(ScythesGoal.class::isInstance).findFirst().orElseThrow();
            GoalSelector goals = new GoalSelector(helper.getLevel().getProfilerSupplier());
            goals.addGoal(1, goal);
            Husk foe = MenosTests.husk(helper, x, 10);
            his.setTarget(foe);
            his.setLastHurtByMob(foe);
            return new Stand(his, goal, goals, foe, new ArrayList<>());
        }

        /** This tick of his art. Hurt, the foe has lost one stroke's harm and been pushed a little, and is made whole. */
        void tick(GameTestHelper helper, int tick) {
            foe.setDeltaMovement(Vec3.ZERO);
            goals.tick();
            float lost = foe.getMaxHealth() - foe.getHealth();
            if (lost > 0.0F) {
                hurt.add(tick);
                double push = foe.getDeltaMovement().horizontalDistance();
                helper.assertTrue(lost > 5.0F && lost <= 6.0F && push > 0.05 && push < 0.15,
                        "on tick " + tick + " a foe lost " + lost + " and was pushed " + push);
                foe.setHealth(foe.getMaxHealth());
            }
        }
    }

    /**
     * Test S5. He may raise them at a foe 4.9 blocks off, not 5.1; nor sealed, or with a wait of 0. For 19 ticks all four are
     * up; on the 20th, 30th, 40th and 50th one more falls. A foe 3 or 5.1 blocks south is hurt by each; one that stepped to
     * his right as he began by the first and third, to his left by the others; one 5.6 off, behind him or his shoulder by
     * none. Then his wait before any art begins. An arm is half up as drawn after 2.5 ticks. Kills: his form, his reach or 0
     * unasked; a stroke lost to the pause, or two at once; an order, a side or a way that follows his foe; a quarter too
     * long, or round to his back; the game's own knockback kept; waits from his start; an arm that jumps.
     */
    @GameTest(template = "field", timeoutTicks = 70)
    public static void fourStrokesOneAfterAnother(GameTestHelper helper) {
        // He faces south, so his right is to the west.
        List<Vec3> spots = List.of(new Vec3(0.0, 0.0, 3.0), new Vec3(0.0, 0.0, 5.1), new Vec3(-3.0, 0.0, 0.5),
                new Vec3(3.0, 0.0, 0.5), new Vec3(0.0, 0.0, 5.6), new Vec3(0.0, 0.0, -2.0), new Vec3(-3.0, 0.0, -1.3));
        List<List<Integer>> due = List.of(ALL, ALL, List.of(20, 40), List.of(30, 50), List.of(), List.of(), List.of());
        List<Stand> stands = spots.stream().<Stand>map(spot -> Stand.of(helper, 8)).toList();
        GrimmjowFallTests.Ends.atEnd(helper, () -> stands.forEach(stand -> sweep(helper, stand.his, stand.foe)));
        Stand first = stands.getFirst();
        helper.assertTrue(first.his.mayArt(first.foe) && !first.goal.canUse(), "sealed, he would raise four arms, or no art");
        stands.forEach(stand -> stand.his.release(0));
        KidoTests.withConfig(BleachConfig.NNOITRA_SCYTHES_SECONDS, 0,
                () -> helper.assertFalse(first.goal.canUse(), "with a wait of 0 he would raise them"));
        for (double off : new double[] {5.1, 4.9}) {
            first.foe.setPos(first.his.position().add(0.0, 0.0, off));
            helper.assertTrue(first.goal.canUse() == off < 5.0, "at a foe " + off + " off: " + first.goal.canUse());
        }
        int[] tick = {0};
        helper.startSequence().thenExecuteFor(50, () -> {
            int up = ++tick[0] < 20 ? 4 : 5 - tick[0] / 10;
            for (int i = 0; i < stands.size(); i++) {
                Stand stand = stands.get(i);
                stand.tick(helper, tick[0]);
                helper.assertTrue(Stream.of(Nnoitra.Arm.values()).allMatch(arm -> stand.his.raises(arm)
                        == (arm.pair < 2 && arm.ordinal() >= 4 - up)), "on tick " + tick[0] + " up are not his last " + up);
                if (tick[0] == 1) {
                    stand.foe.setPos(stand.his.position().add(spots.get(i)));
                    helper.assertTrue(stand.his.raise(Nnoitra.Arm.LOWER_LEFT, 0.0F) == 0.0F
                            && stand.his.raise(Nnoitra.Arm.LOWER_LEFT, 2.5F) == 0.5F, "his arm is not drawn rising");
                }
            }
        }).thenExecute(() -> {
            helper.assertTrue(stands.stream().map(Stand::hurt).toList().equals(due), "from " + spots + " they were hurt on "
                    + stands.stream().map(Stand::hurt).toList());
            first.goals.tick();
            helper.assertTrue(!first.his.windingUp() && !first.his.mayArt(first.foe), "done, he may at once begin another");
        }).thenSucceed();
    }

    /**
     * Test S6. Of four, on the 36th tick, two strokes fallen, one's arms are bound, one is held by a Negación and one falls:
     * their other two never come and no arm is up from then on. The fourth's do. Kills: each of those ends left out.
     */
    @GameTest(template = "field", timeoutTicks = 70)
    public static void aHoldStopsTheScythes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Stand> four = IntStream.of(2, 6, 10, 14).<Stand>mapToObj(x -> Stand.of(helper, x)).toList();
        GrimmjowFallTests.Ends.atEnd(helper, () -> four.forEach(stand -> sweep(helper, stand.his, stand.foe)));
        Player striker = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, 800.0F, Vec3.ZERO, new ArrayList<>());
        four.forEach(stand -> stand.his.release(0));
        int[] tick = {0};
        helper.startSequence().thenExecuteFor(50, () -> {
            if (++tick[0] == 36) {
                four.get(0).his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
                helper.assertTrue(Negacion.lift(level, four.get(1).his) != null && fell(four.get(2).his,
                        level.damageSources().playerAttack(striker)), "no Negación held one, or another did not fall");
            }
            for (int i = 0; i < 4; i++) {
                four.get(i).tick(helper, tick[0]);
                helper.assertTrue(four.get(i).his.windingUp() == (tick[0] < (i < 3 ? 36 : 50)),
                        "on tick " + tick[0] + " number " + i + " has arms up, or none: " + four.get(i).his.windingUp());
            }
        }).thenExecute(() -> helper.assertTrue(IntStream.range(0, 4).allMatch(i -> four.get(i).hurt
                        .equals(i < 3 ? ALL.subList(0, 2) : ALL)), "bound, held, fallen and free, their foes were hurt on "
                        + four.stream().map(Stand::hurt).toList())).thenSucceed();
    }
}
