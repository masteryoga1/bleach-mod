package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.YammyFistGoal;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Yammy fights sealed: his fist, told by a ring that follows nobody, and nothing else by hand. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class YammyFistTests extends NamedEspadaSupport {
    private YammyFistTests() {
    }

    static Goal goal(NamedEspada his, Class<? extends Goal> kind) {
        return his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(kind::isInstance)
                .findFirst().orElseThrow();
    }

    /** Stands this creature, whole and past its pause, this far east and south of there. */
    static void stand(LivingEntity creature, Vec3 there, double east, double south) {
        creature.moveTo(there.x + east, there.y, there.z + south);
        creature.setHealth(creature.getMaxHealth());
        creature.invulnerableTime = 0;
    }

    static float lost(LivingEntity creature) {
        return creature.getMaxHealth() - creature.getHealth();
    }

    /** Asserts that he does this, his ring here or, for null, nowhere, and that his fist's goal goes on only so long. */
    private static void does(GameTestHelper helper, Yammy his, byte act, Vec3 ring, String when) {
        Vec3 is = his.ring();
        helper.assertTrue(his.act() == act && (ring == null ? is == null : is != null && is.distanceTo(ring) < 0.05)
                && goal(his, YammyFistGoal.class).canContinueToUse() == (act == Yammy.FIST || act == Yammy.DRIVEN),
                when + " he does " + his.act() + " with his ring at " + is + ", not " + ring);
    }

    /**
     * Test Y3. He may begin at a foe 3.4 off, not 3.6. For 19 ticks he harms nobody, one arm up, and his dust is a ring 1.8
     * about where his foe stood, though it steps 2 off and he is shoved half a block. On the 20th he strikes who is 1.7 off
     * its middle, for 10 less its armour, and throws it; not the foe, nor a villager in the ring; and once. Behind stone he
     * spares it, and every block stands. Kills: a ring that follows, or goes with him; one that spares, or strikes twice, or
     * everyone; another reach, wind-up or harm; a wall ignored or broken; no throw.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisFistFallsWhereYouStood(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 8, 2, 5);
        LivingEntity foe = MenosTests.husk(helper, 8, 8), near = MenosTests.husk(helper, 8, 12),
                bystander = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8, 2, 8));
        ServerPlayer seer = joined(helper, GameType.CREATIVE, 1.5, 1.5);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, near, bystander));
        Vec3 stood = his.position(), place = stood.add(0.0, 0.0, 3.0);
        his.setTarget(foe);
        // Whom his arts may strike: what hurt him last. First his foe, then another beside it.
        his.setLastHurtByMob(foe);
        Goal fist = goal(his, YammyFistGoal.class);
        for (double off : new double[] {3.6, 3.4, 3.0}) {
            stand(foe, stood, 0.0, off);
            helper.assertTrue(fist.canUse() == (off < 3.5), "at a foe " + off + " off he may begin: " + fist.canUse());
        }
        his.setLastHurtByMob(near);
        TestPlayers.watchEffects(seer);
        fist.start();
        fist.tick();
        stand(foe, place, -2.0, 0.0);
        stand(near, place, 1.7, 0.0);
        his.setPos(stood.add(0.5, 0.0, 0.0));
        IntStream.range(1, 19).forEach(i -> fist.tick());
        does(helper, his, Yammy.FIST, place, "19 ticks in");
        var motes = GranReyCeroTests.dust(TestPlayers.takeEffects(seer));
        helper.assertTrue(lost(foe) + lost(near) == 0.0F && his.raisesArm(true) && !his.raisesArm(false)
                && motes.size() == 100 && motes.stream().allMatch(at -> Math.abs(at.subtract(place).horizontalDistance()
                - 1.8) < 0.05), "19 ticks in he struck, or his arm is down, or his ring about " + place + " is " + motes);
        fist.tick();
        var source = near.getLastDamageSource();
        Vec3 thrown = near.getDeltaMovement();
        float harm = lost(near);
        helper.assertTrue(source != null && source.is(Yammy.FIST_DAMAGE) && harm > 9.0F && harm <= 10.0F && thrown.x > 0.2
                && thrown.z > 0.6 && thrown.y > 0.45, "who stayed lost " + harm + " to " + source + ", thrown " + thrown);
        near.invulnerableTime = 0;
        fist.tick();
        does(helper, his, Yammy.DRIVEN, place, "a tick later");
        helper.assertTrue(lost(foe) + lost(bystander) == 0.0F && lost(near) == harm, "he struck twice, or one he spares");
        SekkisekiTests.Restore.on(helper).fill(9, 2, 7, 9, 5, 9, Blocks.STONE);
        stand(foe, place, 0.0, 0.0);
        stand(near, place, 1.75, 0.0);
        fist.start();
        IntStream.range(0, 20).forEach(i -> fist.tick());
        helper.assertTrue(lost(near) == 0.0F && lost(foe) > 9.0F && !helper.getBlockState(new BlockPos(8, 1, 8)).isAir()
                && BlockPos.betweenClosedStream(9, 2, 7, 9, 5, 9).allMatch(at -> helper.getBlockState(at).is(Blocks.STONE)),
                "behind stone who stayed lost " + lost(near) + ", his foe " + lost(foe) + ", or a block broke");
        helper.succeed();
    }

    /** Tells his fist and lets it fall where his foe stands, whole again, so that it sticks. */
    private static void falls(GameTestHelper helper, Yammy his, LivingEntity foe) {
        stand(foe, his.position(), 0.0, 2.0);
        goal(his, YammyFistGoal.class).start();
        IntStream.range(0, 20).forEach(i -> goal(his, YammyFistGoal.class).tick());
        does(helper, his, Yammy.DRIVEN, foe.position(), "his fist down");
    }

    /**
     * Test Y4. By the kind's goal for the blade Nnoitra harms a foe at arm's length and may step by Sonído. Yammy, his AI
     * and his fist's wait on, walks to a foe 4 off, halts within 2.5 and in 60 ticks does it no harm; he never steps; his
     * Bala leaves his fist. Down, that sticks for 50 ticks, not 49; his bound arms, his foe let go or his fall ends it.
     * Kills: the plain blow left on, or off for the rest; no halt; his Sonído; a Bala from his mouth; an end left out.
     */
    @GameTest(template = "field", timeoutTicks = 140)
    public static void heStrikesOnlyByWhatHeTells(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 4, 2, 3);
        NamedEspada other = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 11, 2, 3);
        LivingEntity foe = MenosTests.husk(helper, 4, 7), struck = MenosTests.husk(helper, 11, 7);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, other, foe, struck));
        other.setTarget(struck);
        stand(struck, other.position(), 0.0, 1.2);
        goal(other, MeleeAttackGoal.class).tick();
        other.setNoAi(false);
        helper.assertTrue(lost(struck) > 0.0F && other.sonido(new Vec3(0, 0, 1), 3.0, 1.0), "Nnoitra has no blow or Sonído");
        other.setNoAi(true);
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        Goal fist = goal(his, YammyFistGoal.class);
        fist.start();
        fist.stop();
        // On his feet from the first, so his walk begins at once: in the air he finds no path, looks for one again only a
        // second on, and may stroll off meanwhile, far enough from his foe to throw it a Bala.
        his.setOnGround(true);
        his.setNoAi(false);
        helper.assertFalse(his.sonido(new Vec3(0, 0, 1), 3.0, 1.0), "he stepped by Sonído");
        helper.startSequence().thenExecuteAfter(60, () -> {
            his.setNoAi(true);
            double off = his.distanceTo(foe);
            helper.assertTrue(lost(foe) == 0.0F && off > 1.5 && off <= 2.5,
                    "60 ticks on he is " + off + " off, and his foe lost " + lost(foe));
            helper.assertTrue(his.fireBala(foe) && helper.getLevel().getEntitiesOfClass(CeroBeam.class, his.getBoundingBox()
                    .inflate(2.0)).get(0).position().distanceTo(his.hand(HumanoidArm.RIGHT, 1.0F)) < 0.01,
                    "his Bala is not from his fist");
            falls(helper, his, foe);
        }).thenExecuteAfter(49, () -> does(helper, his, Yammy.DRIVEN, foe.position(), "49 ticks on"))
                .thenExecuteAfter(1, () -> {
                    does(helper, his, Yammy.NOTHING, null, "50 ticks on");
                    falls(helper, his, foe);
                    his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
                    fist.tick();
                    his.removeEffect(ModEffects.BAKUDO_BOUND);
                    does(helper, his, Yammy.NOTHING, null, "bound");
                    fist.start();
                    his.setTarget(null);
                    fist.tick();
                    does(helper, his, Yammy.NOTHING, null, "his foe let go");
                    his.setTarget(foe);
                    falls(helper, his, foe);
                    ServerPlayer striker = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
                    helper.assertTrue(fell(his, striker.damageSources().playerAttack(striker)), "he was not felled");
                }).thenExecuteAfter(2, () -> does(helper, his, Yammy.FELLED, null, "felled")).thenSucceed();
    }
}
