package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.HandOfTheClockGoal;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Baraggan fights sealed: his axe, once round as a clock's hand, his walk, and his one Sonído. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BaragganArtsTests extends NamedEspadaSupport {
    private BaragganArtsTests() {
    }

    /**
     * Tells his axe at this foe, south of him, and lets it go round, the foe then this far off and, as it is loosed, so many
     * degrees on from where it begins, and so many more a tick. Asserts what he does and faces on every tick, and that the
     * foe was struck on this one alone, or on none for 0.
     */
    private static void round(GameTestHelper helper, Baraggan his, LivingEntity foe, double off, double on, double runs,
                              int struck, String when) {
        Goal hand = YammyFistTests.goal(his, HandOfTheClockGoal.class);
        foe.moveTo(his.position().add(0.0, 0.0, 3.0));
        foe.setHealth(foe.getMaxHealth());
        foe.setDeltaMovement(Vec3.ZERO);
        hand.start();
        for (int tick = 1; tick < 92; tick++) {
            float at = (float) (180.0 + on + runs * (tick - 16));
            foe.moveTo(his.position().add(Vec3.directionFromRotation(0.0F, at).scale(off)));
            foe.invulnerableTime = 0;
            float had = foe.getHealth(), yaw = 180.0F + 5.0F * Mth.clamp(tick - 16, 0, 72);
            hand.tick();
            byte act = tick < 16 ? Baraggan.BACK : tick < 89 ? Baraggan.TURNS : Baraggan.STANDS;
            helper.assertTrue(foe.getHealth() < had == (tick == struck) && his.act() == act
                    && Math.abs(Mth.wrapDegrees(his.getYRot() - yaw)) < 0.1F, "tick " + tick + ", one who " + when + " has "
                    + foe.getHealth() + ", he does " + his.act() + " and faces " + his.getYRot());
        }
    }

    /**
     * Test B5. He may begin at a foe 3.9 off, not 4.1, but with another he fights near him. For 15 ticks he shows it his
     * back; from the 16th his axe goes once round clockwise in 72, and strikes once, for 12 less its armour, one that stands
     * anywhere, runs against it or barely before it, and pushes it level away, but not into a wall; and spares one out of
     * its reach or behind a pillar, and one he does not fight. Kills: a foe beside him let be; another tell, or his face; a
     * hand that turns the other way, stops short, follows, leaps a runner or strikes twice; another reach or harm; stone or
     * a bystander ignored; no push, or one up or into a wall.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theHandPassesOnce(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 11), bystander = MenosTests.husk(helper, 6, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, bystander));
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        for (double off : new double[] {3.9, 4.1}) {
            foe.moveTo(his.position().add(0.0, 0.0, off));
            boolean may = YammyFistTests.goal(his, HandOfTheClockGoal.class).canUse();
            helper.assertTrue(may == off < 4.0, "at a foe " + off + " off he may begin: " + may);
        }
        // He hunts a soul 6 off of his own will: a husk he fights only while it is the last to have struck him.
        his.setTarget(soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F,
                his.position().add(0.0, 0.0, 6.0), new ArrayList<>()));
        his.setLastHurtByMob(bystander);
        helper.assertTrue(YammyFistTests.goal(his, HandOfTheClockGoal.class).canUse(), "another he fights, 2 off, is let be");
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        round(helper, his, foe, 3.0, 180.0, 0.0, 51, "stands before him");
        Vec3 push = foe.getDeltaMovement();
        float harm = foe.getMaxHealth() - foe.getHealth();
        helper.assertTrue(harm > 11.0F && harm <= 12.0F && foe.getLastDamageSource().is(Baraggan.AXE_DAMAGE) && push.y == 0.0
                && push.z > 0.6 && push.z < 0.71, "it took " + harm + " by " + foe.getLastDamageSource() + ", then " + push);
        round(helper, his, foe, 4.2, 90.0, 0.0, 33, "stands to the east, at its edge");
        round(helper, his, foe, 3.0, 0.0, 0.0, 16, "stands where it begins");
        round(helper, his, foe, 3.0, 350.0, 0.0, 85, "stands where it ends");
        // It is 5.7 degrees to a side, and the line 7.5 short of it on one tick and 7.5 past it on the next.
        round(helper, his, foe, 3.0, 187.5, -10.0, 28, "runs against it");
        round(helper, his, foe, 3.0, 30.5, 4.0, 39, "runs before it");
        round(helper, his, foe, 4.5, 180.0, 0.0, 0, "is out of its reach");
        SekkisekiTests.Restore.on(helper).fill(8, 2, 10, 8, 3, 10, Blocks.STONE);
        round(helper, his, foe, 3.0, 180.0, 0.0, 0, "stands behind a pillar");
        round(helper, his, foe, 1.0, 180.0, 0.0, 49, "stands before it");
        helper.assertTrue(foe.getDeltaMovement().equals(Vec3.ZERO) && bystander.getHealth() == bystander.getMaxHealth(),
                "it was pushed into the pillar by " + foe.getDeltaMovement() + ", or another was struck");
        helper.succeed();
    }

    /**
     * Test B6. Struck from 2 blocks off, every dodge sure to come, Nnoitra steps aside and he does not. He walks 4 blocks in
     * 40 ticks to a foe 13 off and stands once it is within 6; 8 seconds after he first had it he is 2.5 off it at once, his
     * back turned, and has not harmed it. In a batch of its own, as he hunts. Kills: his dodge or the kind's step left on;
     * another pace; no halt; no arrival, or one early, too near or untold.
     */
    @GameTest(template = "field", batch = "baraggan_walks", timeoutTicks = 220)
    public static void heArrivesAndNeverFlees(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 1);
        NamedEspada other = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, other, foe));
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_CHANCE, 1.0, () -> {
            for (NamedEspada each : List.of(other, his)) {
                each.setNoAi(false);
                Vec3 stood = each.position();
                helper.assertTrue(strike(each, soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F,
                        stood.add(0.0, 0.0, 2.0), new ArrayList<>()), 60.0F) && each.position().distanceTo(stood) > 1.0
                        == (each == other), each + " was not struck, or went from " + stood + " to " + each.position());
            }
        });
        TravelTests.discard(other);
        his.setDeltaMovement(Vec3.ZERO);
        helper.onEachTick(() -> {
            his.setLastHurtByMob(foe);
            his.setTarget(foe);
        });
        Vec3[] was = new Vec3[1];
        helper.startSequence().thenExecuteAfter(20, () -> was[0] = his.position()).thenExecuteAfter(40, () -> {
            double walked = his.position().distanceTo(was[0]);
            helper.assertTrue(walked > 3.6 && walked < 4.4, "in 40 ticks he walked " + walked);
        }).thenExecuteAfter(90, () -> helper.assertTrue(his.distanceTo(foe) > 5.2F && his.distanceTo(foe) <= 6.0F,
                "150 ticks in he is " + his.distanceTo(foe) + " off")).thenExecuteAfter(20, () -> helper.assertTrue(
                his.distanceTo(foe) > 2.4F && his.distanceTo(foe) < 3.1F && his.act() == Baraggan.BACK
                        && foe.getHealth() == foe.getMaxHealth(), "170 ticks in he is " + his.distanceTo(foe) + " off, does "
                        + his.act() + ", or has harmed it")).thenSucceed();
    }
}
