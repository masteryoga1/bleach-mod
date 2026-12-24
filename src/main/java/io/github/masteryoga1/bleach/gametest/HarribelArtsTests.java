package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.LaGotaGoal;
import io.github.masteryoga1.bleach.entity.OlaAzulGoal;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Harribel fights: the light in her blade, her one blow and her step, and released her reach and her Cero. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelArtsTests extends NamedEspadaSupport {
    private HarribelArtsTests() {
    }

    private static Goal ola(Harribel her) {
        return art(her, OlaAzulGoal.class);
    }

    private static Goal art(Harribel her, Class<? extends Goal> kind) {
        return her.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(kind::isInstance)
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
     * from nothing. With her AI on and no foe it is dark at 90 ticks, lit at 110; her release, as she draws it back, puts it
     * out for good, and her fall ends her aim. Kills: another time; a light that outlasts bound arms or her release, or comes
     * again after it; an act that outlasts her fall; time kept over a spill; a blade not swapped; no clock in her tick.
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
                    // Wherever she has strolled.
                    stand(foe, her.position(), 0.0, 0.0, 8.0);
                    her.setTarget(foe);
                    ola(her).start();
                    does(helper, her, Harribel.DRAWN, 9, "begun");
                    her.release(0);
                    IntStream.range(0, 101).forEach(i -> her.keepHollow());
                    does(helper, her, Harribel.EMPTY, 8, "released, 101 ticks on");
                    her.setAct(Harribel.AIMED);
                    // A husk sees no spirit, so no blow of its lands on her; a Número's does.
                    helper.assertTrue(fell(her, her.damageSources().mobAttack(ModEntities.ARRANCAR.get()
                            .create(helper.getLevel()))) && her.act() == Harribel.EMPTY, "felled, she does " + her.act());
                })
                .thenSucceed();
    }

    /** Stands her here, strikes a foe just south of her a plain blow, and says how far that took her, straight off it. */
    private static double strikes(GameTestHelper helper, Harribel her, LivingEntity foe, Vec3 from) {
        her.setPos(from);
        stand(foe, from, 0.0, 0.0, 1.5);
        her.setNoAi(false);
        helper.assertTrue(her.doHurtTarget(foe) == !foe.isInvulnerable(), "her blow landed: " + foe.isInvulnerable());
        her.setNoAi(true);
        Vec3 way = her.position().subtract(from);
        helper.assertTrue(Math.abs(way.x) < 1.0E-6 && way.z <= 0.0, "she stepped " + way + ", not away from whom she struck");
        return way.length();
    }

    /**
     * Test HA3. Field, 81 ticks. A blow that does not land leaves her where she stands; one that does takes her 5 blocks off
     * it. 39 ticks on another takes her nowhere, 40 on it does; but not with a wall 2 behind her, and 4 with one 4 behind.
     * Released, 40 ticks on, she stays, though she may step. Kills: no step, or one at a miss, towards her foe, of another
     * length, or before her wait; one shorter than 3; and one after a blow of the great blade.
     */
    @GameTest(template = "field", timeoutTicks = 120)
    public static void sheStrikesOnceAndIsGone(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        SekkisekiTests.Restore walls = SekkisekiTests.Restore.on(helper);
        // More health than any blow of hers takes.
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        Vec3 stood = her.position();
        helper.startSequence().thenExecuteAfter(1, () -> {
            foe.setInvulnerable(true);
            helper.assertTrue(strikes(helper, her, foe, stood) == 0.0, "a blow that did not land moved her");
            foe.setInvulnerable(false);
            double off = strikes(helper, her, foe, stood);
            helper.assertTrue(Math.abs(off - 5.0) < 0.01, "her blow took her " + off + " off");
        }).thenExecuteAfter(39, () -> helper.assertTrue(strikes(helper, her, foe, stood) == 0.0,
                "she stepped again in 39 ticks")).thenExecuteAfter(1, () -> {
                    walls.fill(6, 2, 5, 10, 5, 5, Blocks.STONE);
                    helper.assertTrue(strikes(helper, her, foe, stood) == 0.0, "she stepped with 2 blocks of room");
                    walls.fill(6, 2, 5, 10, 5, 5, Blocks.AIR);
                    walls.fill(6, 2, 3, 10, 5, 3, Blocks.STONE);
                    double off = strikes(helper, her, foe, stood);
                    helper.assertTrue(off >= 3.0 && off < 4.5, "with 4 blocks of room she stepped " + off);
                }).thenExecuteAfter(40, () -> {
                    her.release(0);
                    helper.assertTrue(strikes(helper, her, foe, stood) == 0.0, "released she stepped off whom she struck");
                    her.setNoAi(false);
                    helper.assertTrue(her.sonido(new Vec3(0.0, 0.0, -1.0), 4.0, 3.0), "released she may not step at all");
                }).thenSucceed();
    }

    /**
     * Test HA4. Field, 41 ticks. A foe 1.55 to 2.6 blocks from her middle is in her reach released and not sealed; 1.3 in
     * both, 2.75 in neither. At one 12 off she may loose her lit blade sealed, and begin no Cero; released, the other way
     * round. The Cero gathers at the blade's point, held out to it, 1.4 ahead and to her right, or short of a wall half a
     * block off; half as wide again as an Espada's, in her yellow. Kills: no Cero in either form, or one in both; Ola Azul
     * kept; the reach in both forms, or another; a Cero from her eyes, or through a wall.
     */
    @GameTest(template = "field", timeoutTicks = 80)
    public static void herBladeReachesFurtherAndHerCeroIsWide(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        SekkisekiTests.Restore walls = SekkisekiTests.Restore.on(helper);
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_FIRST_CERO_SECONDS, 0, () -> her.setUp(ArrancarRank.NONE,
                helper.getLevel().getRandom(), ArrancarNpc.NEVER));
        Vec3 stood = her.position();
        // After the Gran Rey Cero's goal, which only a row that grants it may begin.
        WrappedGoal cero = her.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1).toList()
                .get(1);
        // Past the jitter of her first Cero's wait.
        helper.startSequence().thenExecuteAfter(ArrancarNpc.CERO_JITTER_TICKS + 1, () -> {
            for (boolean released : new boolean[] {false, true}) {
                if (released) {
                    her.release(0);
                }
                GrimmjowKitTests.face(her, 0.0F);
                her.setOnGround(true);
                her.setTarget(foe);
                her.setLastHurtByMob(foe);
                List<Boolean> reached = new ArrayList<>();
                for (double off : new double[] {1.3, 1.55, 2.6, 2.75}) {
                    stand(foe, stood, 0.0, 0.0, off);
                    reached.add(her.isWithinMeleeAttackRange(foe));
                }
                stand(foe, stood, 0.0, 0.0, 12.0);
                her.setAct(Harribel.LIT);
                helper.assertTrue(reached.equals(List.of(true, released, released, false)) && ola(her).canUse() != released
                        && cero.canUse() == released, "released: " + released + ", she reaches " + reached
                        + ", may begin a Cero: " + cero.canUse() + ", and loose her light: " + ola(her).canUse());
            }
            her.setAct(Harribel.EMPTY);
            cero.start();
            her.keepHollow();
            CeroBeam beam = her.chargingBeam();
            Vec3 from = beam.position().subtract(her.getEyePosition());
            float width = ArrancarNpcLogic.ceroSpec(her.soul(), BleachConfig.ARRANCAR_NPC_PRIVARON, false).radius();
            helper.assertTrue(from.distanceTo(new Vec3(-0.35, -0.45, 1.4)) < 1.0E-3 && her.act() == Harribel.AIMED
                    && beam.spec().radius() == width * 1.5F && beam.colour() == 0xFFE36B, "her Cero gathers " + from
                    + " from her eyes, " + beam.spec().radius() + " wide, and she does " + her.act());
            walls.fill(6, 2, 3, 10, 5, 3, Blocks.STONE);
            double ahead = her.ceroMuzzle(1.0F).z - stood.z;
            helper.assertTrue(ahead > 0.2 && ahead < 0.5, "a wall half a block off, her Cero leaves " + ahead + " ahead");
            cero.stop();
            her.keepHollow();
            helper.assertTrue(her.act() == Harribel.EMPTY && her.chargingBeam() == null, "her Cero over, she holds it out");
        }).thenSucceed();
    }

    /**
     * Has her loose La Gota by hand, doing this as each drop leaves, with its place among them, then flying it out. The tick
     * each left on, less than 0 if it missed her foe, which is healed after each.
     */
    static List<Integer> volley(GameTestHelper helper, Harribel her, LivingEntity foe, IntConsumer left) {
        List<Integer> drops = new ArrayList<>();
        art(her, LaGotaGoal.class).start();
        for (int tick = 1; tick <= 50; tick++) {
            art(her, LaGotaGoal.class).tick();
            for (Dart drop : bolts(her)) {
                left.accept(drops.size());
                IntStream.range(0, 10).forEach(i -> drop.tick());
                helper.assertTrue(drop.isRemoved(), "a drop flew on past where it was thrown");
                drops.add(foe.getHealth() < foe.getMaxHealth() ? tick : -tick);
                foe.setHealth(foe.getMaxHealth());
            }
        }
        return drops;
    }

    /**
     * Test HA5. Field, one tick. She may begin at a foe 3.2 off, not 2.8, and never sealed. Three drops leave, on ticks 16,
     * 26 and 36. One that stands takes all, and is pushed; one that steps aside as each leaves, none; one nearer than another
     * takes the first and last. Bound after the first, she looses no more. Kills: a cooldown that turns the second; another
     * near reach, tell, gap or number; all at the nearest; a volley bound arms do not end.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void threeDropsFallWhereYouAre(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 14), other = MenosTests.husk(helper, 13, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe, other));
        Vec3 stood = her.position();
        for (double off : new double[] {3.2, 2.8, 3.2}) {
            her.setTarget(foe);
            her.setLastHurtByMob(foe);
            stand(foe, stood, 0.0, 0.0, off);
            helper.assertTrue(art(her, LaGotaGoal.class).canUse() == (her.isReleased() && off > 3.0),
                    "whether she may begin is wrong at a foe " + off + " off, released: " + her.isReleased());
            her.release(0);
        }
        stand(foe, stood, 0.0, 0.0, 12.0);
        helper.assertTrue(volley(helper, her, foe, turn -> { }).equals(List.of(16, 26, 36))
                && foe.getDeltaMovement().z > 0.0, "one that stood did not take three drops, or was not pushed");
        helper.assertTrue(volley(helper, her, foe, turn -> stand(foe, stood, turn + 1.0, 0.0, 12.0))
                .equals(List.of(-16, -26, -36)), "one that kept stepping aside was struck");
        her.setLastHurtByMob(other);
        helper.assertTrue(volley(helper, her, foe, turn -> { }).equals(List.of(16, -26, 36)), "two did not share the drops");
        helper.assertTrue(volley(helper, her, foe, turn -> her.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100)))
                .equals(List.of(16)) && her.act() == Harribel.EMPTY, "bound after her first drop, she loosed another");
        helper.succeed();
    }
}
