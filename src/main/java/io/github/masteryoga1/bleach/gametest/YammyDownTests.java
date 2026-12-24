package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.YammyFistGoal;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what Yammy's stuck fist costs him: three blows put him on his back, and he gets up angry, for a time. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class YammyDownTests extends NamedEspadaSupport {
    /** A blow his Hierro and his armour let some of through. */
    private static final float WOUND = 40.0F;

    private YammyDownTests() {
    }

    /** The health this blow takes from him, made whole for it and past the last one's pause. */
    static float taken(NamedEspada his, DamageSource blow, float amount) {
        his.setHealth(his.getMaxHealth());
        strike(his, blow, amount);
        return his.getMaxHealth() - his.getHealth();
    }

    /** Drives his fist into the floor, no clock on it, and strikes him this often, each blow as the last, which lands. */
    private static void struck(GameTestHelper helper, Yammy his, DamageSource blow, int times) {
        his.setAct(Yammy.DRIVEN, his.position().add(0.0, 0.0, 2.0));
        IntStream.range(0, times).forEach(i -> taken(his, blow, WOUND));
        helper.assertTrue(his.getHealth() < his.getMaxHealth(), "a blow of 40 took nothing");
    }

    /** Whether his fist's goal would begin at this foe, 3 off, whom he may strike for having struck him last. */
    private static boolean mayBegin(Yammy his, LivingEntity foe) {
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        foe.setHealth(foe.getMaxHealth());
        return YammyFistTests.goal(his, YammyFistGoal.class).canUse();
    }

    /** Tells his fist and lets it fall, asserting that it does on this tick and not the one before. */
    private static void falls(GameTestHelper helper, Yammy his, int ticks) {
        Goal fist = YammyFistTests.goal(his, YammyFistGoal.class);
        fist.start();
        IntStream.range(1, ticks).forEach(i -> fist.tick());
        byte before = his.act();
        fist.tick();
        helper.assertTrue(before == Yammy.FIST && his.act() == Yammy.DRIVEN, "his fist did not fall on tick " + ticks);
    }

    /** Asserts that he does this, here and in the box that goes with it, and by his bar and his pace is angry or not. */
    private static void is(GameTestHelper helper, Yammy his, byte act, Vec3 at, boolean angry, String when) {
        boolean down = act == Yammy.DOWN;
        BossEvent bar = his.bossBar().event();
        double pace = his.getAttributeValue(Attributes.MOVEMENT_SPEED) / his.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(his.act() == act && his.isImmobile() == down && his.position().distanceTo(at) < 1.0E-3
                && Math.abs(his.getBbWidth() - (down ? 1.6 : 0.767)) < 1.0E-3 && Math.abs(his.getBbHeight() - (down ? 0.9
                : 2.3)) < 1.0E-3, when + " he does " + his.act() + " in " + his.getBoundingBox() + ", not at " + at);
        helper.assertTrue(his.angry() == angry && GateTests.says(bar.getName(), "bossbar.bleach.yammy", -1)
                && bar.getColor() == (angry ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW)
                && Math.abs(pace - (angry ? 1.1 : 1.0)) < 1.0E-6, when + " his bar is " + bar.getColor() + ", pace " + pace);
    }

    /**
     * Test Y5. Three blows while he is free, or at 0 in the settings, leave him up; so do two, forgotten once he is whole
     * with no foe. Then one counts, not one in its breath, of nothing, or between his openings; one counts in the next; and
     * another soul's arrow is the third. He lies low and wide where he stood, his Cero gone, his fist unready, and 40 does
     * what 80 did. Kills: a count of any blow, lost each time or never, or one soul's own; harm doubled always or never.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void threeBlowsPutHimDown(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 8, 2, 5);
        LivingEntity foe = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        ServerPlayer one = joined(helper, GameType.SURVIVAL, 4.5, 2.5), other = joined(helper, GameType.SURVIVAL, 12.5, 2.5);
        DamageSource blade = one.damageSources().playerAttack(one), arrow = one.damageSources()
                .arrow(new Arrow(EntityType.ARROW, helper.getLevel()), other);
        his.setTarget(foe);
        float plain = taken(his, blade, WOUND), twice = taken(his, blade, 2.0F * WOUND);
        helper.assertTrue(plain > 0.0F && twice > plain && taken(his, blade, WOUND) == plain && his.act() == Yammy.NOTHING,
                "free, 40 took " + plain + " and 80 " + twice + ", or three blows put him down");
        KidoTests.withConfig(BleachConfig.YAMMY_TOPPLE_BLOWS, 0, () -> struck(helper, his, blade, 3));
        struck(helper, his, blade, 2);
        helper.assertTrue(his.act() == Yammy.DRIVEN, "two blows put him down, or three at 0 blows in the settings");
        helper.startSequence().thenExecuteAfter(1, () -> {
            his.setTarget(null);
            his.setHealth(his.getMaxHealth());
        }).thenExecuteAfter(2, () -> {
            Vec3 stood = his.position();
            his.setTarget(foe);
            struck(helper, his, blade, 1);
            float left = his.getHealth();
            helper.assertTrue(left == his.getMaxHealth() - plain && his.hurt(arrow, 2.0F * WOUND) && his.getHealth() < left
                    && taken(his, blade, 0.0F) == 0.0F, "off his balance 40 took " + (his.getMaxHealth() - left)
                    + ", an arrow in the same breath nothing, or a blow of nothing some");
            his.setAct(Yammy.NOTHING, null);
            taken(his, blade, WOUND);
            struck(helper, his, blade, 1);
            helper.assertTrue(his.act() == Yammy.DRIVEN && mayBegin(his, foe), "two put him down, or he may not strike");
            his.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1).toList().get(1).start();
            helper.assertTrue(his.chargingBeam() != null && taken(his, arrow, WOUND) > 0.0F && his.chargingBeam() == null
                    && his.ring() == null && !mayBegin(his, foe), "his Cero never gathers, or gathers yet; or he may strike");
            is(helper, his, Yammy.DOWN, stood, false, "after a third blow, another soul's arrow,");
            float down = taken(his, blade, WOUND);
            helper.assertTrue(down == twice, "on his back 40 took " + down + ", not the " + twice + " 80 took");
        }).thenSucceed();
    }

    /**
     * Test Y6. On his back 79 ticks, on the 80th he is up where he stood, angry, and says so once: his bar red under the
     * same name, his pace a tenth more. Three blows leave him up; his fist falls in 15 ticks, sticks for 25 and may begin
     * again after 60. On the 160th he is as he was, and may be put down again, to no greater anger. One felled on his back
     * is beaten at once. Kills: a fall or an anger with no end; one that adds up, or may be tipped; a rise after defeat.
     */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void heGetsUpAngryAndCalms(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 4, 2, 5),
                felled = espada(helper, ModEntities.YAMMY.get(), 12, 2, 5);
        LivingEntity foe = MenosTests.husk(helper, 4, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, felled, foe));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 8.5, 2.5);
        DamageSource blade = striker.damageSources().playerAttack(striker);
        Vec3 stood = his.position(), there = felled.position();
        his.setTarget(foe);
        helper.startSequence().thenExecuteAfter(2, () -> {
            struck(helper, his, blade, 3);
            struck(helper, felled, blade, 3);
            helper.assertTrue(felled.act() == Yammy.DOWN && fell(felled, blade) && felled.isBeaten(), "he was not felled");
            helper.assertTrue(felled.act() == Yammy.FELLED && !felled.angry() && felled.position().distanceTo(there) < 1.0E-3
                    && Math.abs(felled.getBbWidth() - 0.767) < 1.0E-3 && Math.abs(felled.getBbHeight() - 2.3) < 1.0E-3,
                    "felled on his back he does " + felled.act() + " in " + felled.getBoundingBox());
        }).thenExecuteAfter(79, () -> is(helper, his, Yammy.DOWN, stood, false, "79 ticks on")).thenExecuteAfter(1, () -> {
            is(helper, his, Yammy.NOTHING, stood, true, "80 ticks on");
            helper.assertTrue(said(TestPlayers.chat(striker), his.line("angry")) == 1 && !felled.angry(), "not said once");
            struck(helper, his, blade, 3);
            helper.assertTrue(his.act() == Yammy.DRIVEN && mayBegin(his, foe), "angry he was put down, or cannot begin");
            falls(helper, his, 15);
        }).thenExecuteAfter(24, () -> is(helper, his, Yammy.DRIVEN, stood, true, "24 ticks stuck"))
                .thenExecuteAfter(1, () -> is(helper, his, Yammy.NOTHING, stood, true, "25 ticks after his fist fell"))
                .thenExecuteAfter(34, () -> helper.assertFalse(mayBegin(his, foe), "angry, he begins again in 59 ticks"))
                .thenExecuteAfter(1, () -> helper.assertTrue(mayBegin(his, foe), "angry, he does not in 60 ticks"))
                .thenExecuteAfter(99, () -> is(helper, his, Yammy.NOTHING, stood, true, "159 ticks angry"))
                .thenExecuteAfter(1, () -> {
                    is(helper, his, Yammy.NOTHING, stood, false, "160 ticks after he got up");
                    falls(helper, his, 20);
                    KidoTests.withConfig(BleachConfig.YAMMY_DOWN_TICKS, 10, () -> struck(helper, his, blade, 3));
                    is(helper, his, Yammy.DOWN, stood, false, "put down again");
                }).thenExecuteAfter(10, () -> is(helper, his, Yammy.NOTHING, stood, true, "up again")).thenSucceed();
    }
}
