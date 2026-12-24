package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.OlaAzulGoal;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Harribel fights sealed: the light in her blade, what spills it, and Ola Azul, thrown or cut. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelArtsTests extends NamedEspadaSupport {
    private HarribelArtsTests() {
    }

    private static Goal ola(Harribel her) {
        return her.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(OlaAzulGoal.class::isInstance)
                .findFirst().orElseThrow();
    }

    private static List<Dart> bolts(Harribel her) {
        return her.level().getEntitiesOfClass(Dart.class, her.getBoundingBox().inflate(3.0));
    }

    /** Stands this creature at rest, whole and past its pause, this far east and up and south of there. */
    private static void stand(LivingEntity creature, Vec3 there, double east, double up, double south) {
        creature.moveTo(there.x + east, there.y + up, there.z + south);
        creature.setDeltaMovement(Vec3.ZERO);
        creature.setHealth(creature.getMaxHealth());
        creature.invulnerableTime = 0;
    }

    /** Whether it has lost a whole Ola Azul, 12 less its armour; it has lost that or nothing. */
    private static boolean struck(GameTestHelper helper, LivingEntity creature) {
        float lost = creature.getMaxHealth() - creature.getHealth();
        helper.assertTrue(lost == 0.0F || lost > 11.0F && lost <= 12.0F, creature + " lost " + lost);
        return lost > 0.0F;
    }

    /** Asserts that she does this, with her blade in this model. */
    private static void does(GameTestHelper helper, Harribel her, byte act, int model, String when) {
        int held = ZanpakutoTests.model(her.getMainHandItem());
        helper.assertTrue(her.act() == act && held == model, when + " she does " + her.act() + ", her blade " + held);
    }

    /** Lights her, begins at her foe, does this, and winds her up in this pose, harming nobody till she looses it. */
    private static void looses(GameTestHelper helper, Harribel her, byte pose, Runnable then) {
        her.setAct(Harribel.LIT);
        ola(her).start();
        then.run();
        IntStream.range(0, 13).forEach(i -> ola(her).tick());
        does(helper, her, pose, 9, "13 ticks in");
        helper.assertTrue(her.raisesArm(true) == (pose == Harribel.RAISED) && bolts(her).isEmpty()
                && !struck(helper, her.getTarget()), "13 ticks in her arm is wrong, or she has struck");
        ola(her).tick();
    }

    /**
     * Test HA1. Field, one tick. Dark, her blade begins nothing; lit, it may at a foe 4.4, 5.2 or 12 off, not 4.8. One 12 off
     * and 3 up is struck by a bolt on the 14th tick, but not if it has stepped 2 aside; so is one 4 straight over her. One 3
     * off is cut, as is one 70 degrees off her front, not one behind her or 5 before her, and pushed level, over a drop of
     * 3.9 but not of 4. Then she is spent for 22 ticks and may not step. Kills: an aim that follows, or is level; near and
     * far turned round; a cut under one no arc of hers meets; a longer reach; her side spared, or her back struck; a
     * knockback of the blow's own; a push off an edge; another empty time.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theHollowComesAsYouStand(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 14), other = MenosTests.husk(helper, 12, 2);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe, other));
        Vec3 stood = her.position();
        her.setTarget(foe);
        // Whom her arts may meet but her target: what hurt her last. First her foe, that she may begin; then the other.
        her.setLastHurtByMob(foe);
        helper.assertFalse(ola(her).canUse(), "she may begin with her blade dark");
        her.setAct(Harribel.LIT);
        for (double off : new double[] {4.4, 4.8, 5.2, 12.0}) {
            stand(foe, stood, 0.0, 0.0, off);
            helper.assertTrue(ola(her).canUse() == (off != 4.8), "whether she may begin is wrong at a foe " + off + " off");
        }
        stand(foe, stood, 0.0, 4.8, 0.0);
        helper.assertTrue(ola(her).canUse(), "she may not begin at a foe 4.8 over her head");
        // How far aside it steps once she has begun, and how far up and off it stood.
        for (double[] at : new double[][] {{0.0, 3.0, 12.0}, {2.0, 3.0, 12.0}, {0.0, 4.0, 0.0}}) {
            stand(foe, stood, 0.0, at[1], at[2]);
            Vec3 middle = foe.getBoundingBox().getCenter();
            looses(helper, her, Harribel.DRAWN, () -> stand(foe, stood, at[0], at[1], at[2]));
            Dart bolt = bolts(her).get(0);
            helper.assertTrue(bolts(her).size() == 1 && bolt.kind() == Dart.Kind.OLA_AZUL && middle.subtract(bolt.position())
                    .cross(bolt.getDeltaMovement().normalize()).length() < 0.01, "it is not one bolt at where he stood");
            IntStream.range(0, 9).forEach(i -> bolt.tick());
            bolt.discard();
            helper.assertTrue(struck(helper, foe) == (at[0] == 0.0), "the bolt is wrong of a foe " + at[0] + " aside");
        }
        her.setLastHurtByMob(other);
        // How far off and how high her foe is, and how hard it is pushed; the other's place, and 1 if she strikes it.
        for (double[] at : new double[][] {{3.0, 0.0, 0.6, 0.0, -1.5, 0.0}, {2.0, 3.9, 0.6, 4.04, 1.47, 1.0},
                {2.0, 4.0, 0.0, 0.0, 5.0, 0.0}}) {
            stand(foe, stood, 0.0, at[1], at[0]);
            stand(other, stood, at[3], 0.0, at[4]);
            looses(helper, her, Harribel.RAISED, () -> { });
            Vec3 push = foe.getDeltaMovement();
            helper.assertTrue(struck(helper, foe) && bolts(her).isEmpty() && push.distanceTo(new Vec3(0, 0, at[2])) < 1.0E-3,
                    "her foe " + at[0] + " off and " + at[1] + " up was not cut, or was pushed " + push);
            helper.assertTrue(struck(helper, other) == at[5] > 0.0, "wrong of one " + at[3] + " aside, " + at[4] + " before");
        }
        her.setNoAi(false);
        for (int tick = 0; tick < 22; tick++) {
            does(helper, her, Harribel.SPENT, 8, "loosed " + tick + " ticks");
            helper.assertFalse(her.sonido(new Vec3(1.0, 0.0, 0.0), 4.0, 3.0), "spent, she stepped");
            ola(her).tick();
        }
        does(helper, her, Harribel.EMPTY, 8, "22 ticks on");
        helper.assertTrue(her.sonido(new Vec3(1.0, 0.0, 0.0), 4.0, 3.0), "no longer spent, she may not step");
        helper.succeed();
    }

    /** Fills her hollow by hand, dark for 99 ticks and lit on the 100th; then binds her arms, for this, which spills it. */
    private static void fillsAndSpills(GameTestHelper helper, Harribel her, Runnable bound) {
        IntStream.range(0, 99).forEach(i -> her.keepHollow());
        does(helper, her, Harribel.EMPTY, 8, "99 ticks filled");
        her.keepHollow();
        does(helper, her, Harribel.LIT, 9, "100 ticks filled");
        her.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        bound.run();
        her.removeEffect(ModEffects.BAKUDO_BOUND);
        does(helper, her, Harribel.EMPTY, 8, "bound");
    }

    /**
     * Test HA2. Field, 110 ticks. Her hollow is lit on its 100th tick; bound arms spill it, held or drawn back, and it fills
     * from nothing. With her AI on and no foe it is dark at 90 ticks, lit at 110; her fall puts it out. Kills: another time;
     * a light that outlasts bound arms or her fall; time kept over a spill; a blade not swapped; no clock in her tick.
     */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void boundArmsSpillTheHollow(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 5);
        LivingEntity foe = MenosTests.husk(helper, 8, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        fillsAndSpills(helper, her, her::keepHollow);
        her.setTarget(foe);
        fillsAndSpills(helper, her, () -> {
            ola(her).start();
            ola(her).tick();
        });
        her.setTarget(null);
        // Nothing gives her a foe while her AI runs.
        her.targetSelector.removeAllGoals(goal -> true);
        her.setNoAi(false);
        helper.startSequence()
                .thenExecuteAfter(90, () -> does(helper, her, Harribel.EMPTY, 8, "90 ticks on"))
                .thenExecuteAfter(20, () -> {
                    does(helper, her, Harribel.LIT, 9, "110 ticks on");
                    // A husk sees no spirit, so no blow of its lands on her; a Número's does.
                    helper.assertTrue(fell(her, her.damageSources().mobAttack(ModEntities.ARRANCAR.get()
                            .create(helper.getLevel()))), "she was not felled");
                    does(helper, her, Harribel.EMPTY, 8, "felled");
                })
                .thenSucceed();
    }
}
