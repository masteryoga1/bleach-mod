package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.StampGoal;
import io.github.masteryoga1.bleach.entity.ThreeFistsGoal;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.YammyFistGoal;
import io.github.masteryoga1.bleach.entity.YammyStrideGoal;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Yammy's last rage, his second release: how it comes, and its three fists. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LastRageTests extends NamedEspadaSupport {
    private LastRageTests() {
    }

    /**
     * Test Y13. One great blow while he is down as Ira stops at 0.4 and brings his last rage: up where he stood, 4 by 10, at
     * 162, red under Ira's name, said once and no command again; no win yet, and no blow lands in his hold. Then he goes 2.8
     * in 10 ticks, where Ira goes 1.75. Felled he is a man, and one who struck Ira alone is credited too. Kills: no second
     * release, or a win at it; another share, box, colour, call or pace; harm forgotten; a giant that falls.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void hisLastRageIsTallerAndFaster(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 8, 2, 3);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        ServerPlayer first = joined(helper, GameType.SURVIVAL, 1.5, 8.5), most = joined(helper, GameType.SURVIVAL, 8.5, 14.5);
        most.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 3_000.0F));
        Vec3 stood = his.position();
        helper.assertTrue(strike(his, first, 60.0F), "sealed he takes no blow");
        his.release(0);
        his.setAct(Yammy.DOWN, null);
        helper.assertTrue(strike(his, most, 4.0F * FELLING) && his.raging() && his.act() == Yammy.NOTHING
                && Math.abs(his.getMaxHealth() - 162.0F) < 1.0E-3 && his.getHealth() == his.getMaxHealth()
                && shows(his, "bossbar.bleach.yammy.released", BossEvent.BossBarColor.RED), "Ira's bar empty he does "
                + his.act() + " in form " + his.form() + " at " + his.getHealth() + " of " + his.getMaxHealth());
        helper.assertTrue(his.position().equals(stood) && Math.abs(his.getBbWidth() - 4.0F) < 0.01
                && Math.abs(his.getBbHeight() - 10.0F) < 0.01 && Math.abs(his.getBoundingBoxForCulling().getXsize() - 18.0)
                < 0.01, "he is " + his.getBoundingBox() + ", culled by " + his.getBoundingBoxForCulling());
        helper.assertTrue(said(TestPlayers.chat(first), "speech.bleach.yammy.last") == 1 && !his.isBeaten()
                && GrimmjowReleaseTests.called(first, "arrancar_blade.bleach.ira") == 1 && !DangaiTests.earned(most,
                Milestones.YAMMY) && !strike(his, first, 60.0F), "it was not told once, or called, or won, or he was struck");
        his.goalSelector.removeAllGoals(goal -> !(goal instanceof YammyStrideGoal));
        his.targetSelector.removeAllGoals(goal -> true);
        his.setTarget(most);
        his.setNoAi(false);
        double[] from = new double[1];
        helper.startSequence().thenExecuteAfter(50, () -> from[0] = his.getZ()).thenExecuteAfter(10, () -> {
            double went = his.getZ() - from[0];
            helper.assertTrue(went > 2.5 && went < 3.2, "in 10 ticks he went " + went);
            helper.assertTrue(fell(his, first.damageSources().playerAttack(first)) && his.act() == Yammy.FELLED
                    && !his.angry() && his.getBbHeight() < 2.4F && DangaiTests.earned(first, Milestones.YAMMY)
                    && DangaiTests.earned(most, Milestones.YAMMY), "felled he does " + his.act() + ", or one is forgotten");
        }).thenSucceed();
    }

    /** Goes on with his run so long, and asserts that he tells a fist yet, its ring this far south, and spares this one. */
    private static void told(GameTestHelper helper, Yammy his, int ticks, double south, LivingEntity foe) {
        IntStream.range(0, ticks).forEach(i -> YammyFistTests.goal(his, ThreeFistsGoal.class).tick());
        Vec3 ring = his.ring();
        helper.assertTrue(his.act() == Yammy.FIST && ring != null && YammyFistTests.lost(foe) == 0.0F
                && ring.distanceTo(his.position().add(0.0, 0.0, south)) < 0.05, ticks + " ticks on he does " + his.act()
                + ", his ring at " + ring + ", not " + south + " off, or he took " + YammyFistTests.lost(foe));
    }

    /** One more tick of his run, whose fist does this one its 11, less its armour. */
    private static void falls(GameTestHelper helper, Yammy his, LivingEntity foe) {
        YammyFistTests.goal(his, ThreeFistsGoal.class).tick();
        float harm = YammyFistTests.lost(foe);
        helper.assertTrue(harm > 10.5F && harm <= 11.0F, "his fist did " + harm + ", not 11");
    }

    /**
     * Test Y14. Ira has no such run; in his last rage he begins it at a foe 1 off, and no other art, and at 9 only his Bala.
     * One that stands under him is struck on the 18th tick and by neither fist after it. One that runs finds each ring laid
     * where it was 14 ticks before, the third at his reach, 7, and is struck only as it steps back in. Then he is bent for 50
     * ticks, both hands a wide box in that ring, where 40 does what 80 did and tips him no more. Kills: a ring that stays, or
     * lies clear of him; another tell, or anger's; two blows to one soul, or none in his next run; a bend of anger's 25.
     */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void threeFistsAndThenHisHead(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 8, 2, 3);
        LivingEntity foe = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 14.5, 14.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 3_000.0F));
        var blade = striker.damageSources().playerAttack(striker);
        Vec3 stood = his.position();
        var run = YammyFistTests.goal(his, ThreeFistsGoal.class);
        var fist = YammyFistTests.goal(his, YammyFistGoal.class);
        var stamp = YammyFistTests.goal(his, StampGoal.class);
        his.release(0);
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        YammyFistTests.stand(foe, stood, 0.0, 1.0);
        helper.assertTrue(stamp.canUse() && !run.canUse(), "Ira does not stamp, or his fist falls three times");
        his.release(0);
        float once = YammyDownTests.taken(his, blade, 40.0F), twice = YammyDownTests.taken(his, blade, 80.0F);
        his.setLastHurtByMob(foe);
        for (double off : new double[] {9.0, 1.0}) {
            YammyFistTests.stand(foe, stood, 0.0, off);
            helper.assertTrue(run.canUse() == (off < 7.0) && fist.canUse() == (off > 7.0) && !stamp.canUse(), "at one " + off
                    + " off he may begin his run " + run.canUse() + ", his Bala " + fist.canUse() + ", or stamps");
        }
        run.start();
        told(helper, his, 17, 1.0, foe);
        falls(helper, his, foe);
        YammyFistTests.stand(foe, stood, 0.0, 1.0);
        told(helper, his, 27, 1.0, foe);
        run.start();
        told(helper, his, 17, 1.0, foe);
        YammyFistTests.stand(foe, stood, 0.0, 3.7);
        told(helper, his, 14, 3.7, foe);
        YammyFistTests.stand(foe, stood, 0.0, 9.0);
        told(helper, his, 14, 7.0, foe);
        YammyFistTests.stand(foe, stood, 0.0, 8.0);
        falls(helper, his, foe);
        IntStream.range(0, 3).forEach(i -> helper.assertTrue(YammyDownTests.taken(his, blade, 40.0F) == twice && twice > once
                && his.act() == Yammy.BENT, "bent he is not struck twice as hard, or does " + his.act()));
        helper.startSequence().thenExecuteAfter(49, () -> {
            var hands = his.getParts()[0];
            helper.assertTrue(his.act() == Yammy.BENT && hands.position().distanceTo(stood.add(0.0, 0.0, 7.0)) < 0.05
                    && Math.abs(hands.getBbWidth() - 2.25F) < 0.01, "49 on he does " + his.act() + ", his hands " + hands);
        }).thenExecuteAfter(1, () -> helper.assertTrue(his.act() == Yammy.NOTHING && his.ring() == null,
                "50 ticks on he does " + his.act())).thenSucceed();
    }
}
