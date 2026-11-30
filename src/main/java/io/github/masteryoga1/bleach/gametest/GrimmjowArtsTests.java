package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.Negacion;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the arts of Grimmjow's release. Each Grimmjow is still, and without free will but where a test asks his
 * goals, which then run only as it calls them; each husk is still, and his to strike only as his foe. Every body, dart
 * and beam a test leaves goes as it ends, passed or failed.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowArtsTests {
    private static final double NEAR = 1.0E-3;

    private GrimmjowArtsTests() {
    }

    // ---- Helpers ----

    /** About the test, high over it too. */
    private static AABB about(GameTestHelper helper) {
        return helper.getBounds().inflate(2.0, 24.0, 2.0);
    }

    /** The darts flying about the test. */
    private static List<Dart> darts(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Dart.class, about(helper));
    }

    /** As the test ends, takes away these bodies as his fall's tests do, and every dart and beam about it. */
    private static void sweepAtEnd(GameTestHelper helper, Entity... bodies) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            GrimmjowFallTests.sweep(helper, bodies);
            for (Class<? extends Entity> kind : List.of(Dart.class, CeroBeam.class, NegacionLight.class)) {
                helper.getLevel().getEntitiesOfClass(kind, about(helper)).forEach(Entity::discard);
            }
        });
    }

    /** This Grimmjow's goal of this kind. */
    private static Goal goal(Grimmjow grimmjow, Class<? extends Goal> kind) {
        return grimmjow.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(kind::isInstance)
                .findFirst().orElseThrow();
    }

    /** Makes this creature his foe, as one who struck him just now, so that he may fight it. */
    private static void foe(Grimmjow grimmjow, LivingEntity foe) {
        grimmjow.setTarget(foe);
        grimmjow.setLastHurtByMob(foe);
    }

    /** Whether this creature is whole, unhurt by any art of his. */
    private static boolean whole(LivingEntity body) {
        return body.getHealth() == body.getMaxHealth();
    }

    /** His claws seen about the test: fired beams of Pantera's blue. */
    private static List<CeroBeam> claws(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CeroBeam.class, about(helper),
                beam -> beam.isFired() && beam.colour() == Grimmjow.ROW.look().bladeColour());
    }

    /** The angle between these two lines, in degrees. */
    private static double degrees(Vec3 a, Vec3 b) {
        return Math.toDegrees(Math.acos(Mth.clamp(a.normalize().dot(b.normalize()), -1.0, 1.0)));
    }

    // ---- A1. His Garra de la Pantera's darts ----

    /**
     * Test A1. Four of his darts loosed at a husk 9 blocks south, his foe, fly past a husk on their line that is not,
     * and all strike his foe, once each, through the hurt cooldown each leaves: the dart the blow's direct cause, he
     * its cause and the foe's last hurter. A fifth, loosed over his foe's head, stops at the stone behind it, which
     * stands. A sixth, loosed at his foe by a second Grimmjow who is gone at once, goes with him. 10 ticks on none
     * flies, where a dart lives 15. Kills: the strike filter dropped (the bystander struck), the dart as the cause or
     * he as the direct one, the cooldown kept (one dart's worth), a dart striking twice, one passing or breaking the
     * stone, one flying on once its owner is gone (it flies at tick 2, and its strike passes the band).
     * The striking dart's kind is asserted to guard the rename, and kills nothing until 9e3a's second kind.
     */
    @GameTest(template = "field", timeoutTicks = 30)
    public static void hisDartsPassAllButHisFoeAndStrikeIt(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 8, 2, 2);
        // Clear of the other darts' lines: his own passes nearly 3 blocks west of the bystander.
        Grimmjow second = GrimmjowFallTests.grimmjow(helper, 3, 2, 4);
        Husk bystander = MenosTests.husk(helper, 8, 7);
        Husk foe = MenosTests.husk(helper, 8, 11);
        sweepAtEnd(helper, grimmjow, second, bystander, foe);
        SekkisekiTests.Restore.on(helper).fill(6, 1, 13, 10, 5, 13, Blocks.STONE);
        grimmjow.setTarget(foe);
        second.setTarget(foe);
        Vec3 from = grimmjow.position().add(0.0, 1.0, 0.0), at = foe.getBoundingBox().getCenter();
        for (int i = 0; i < 5; i++) {
            Vec3 aim = (i < 4 ? at : at.add(0.0, 2.0, 2.0)).subtract(from);
            helper.assertTrue(Dart.launch(helper.getLevel(), Dart.Kind.GARRA, grimmjow, from, aim, 3.0F) != null,
                    "the level refused a dart");
        }
        Vec3 secondFrom = second.position().add(0.0, 1.0, 0.0);
        Dart orphan = Dart.launch(helper.getLevel(), Dart.Kind.GARRA, second, secondFrom, at.subtract(secondFrom), 3.0F);
        helper.assertTrue(orphan != null, "the level refused the second Grimmjow's dart");
        second.discard();
        float whole = foe.getHealth();
        helper.startSequence().thenExecuteAfter(2, () -> helper.assertTrue(orphan.isRemoved(),
                "a dart flies on with its owner gone")).thenExecuteAfter(8, () -> {
            // Four darts of 3, each less the 2 percent a husk's armour takes: 11.76, not one, five or more.
            float lost = whole - foe.getHealth();
            helper.assertTrue(lost > 10.0F && lost < 13.0F, "his foe lost " + lost + ", not four darts' worth");
            DamageSource last = foe.getLastDamageSource();
            helper.assertTrue(last != null && last.is(Dart.Kind.GARRA.damage())
                            && last.getDirectEntity() instanceof Dart dart && dart.kind() == Dart.Kind.GARRA
                            && last.getEntity() == grimmjow
                            && foe.getLastHurtByMob() == grimmjow,
                    "his foe was last struck by " + last + ", not his dart");
            helper.assertTrue(bystander.getHealth() == bystander.getMaxHealth(),
                    "the husk that is not his foe was struck");
            // The fifth dart meets this block's face, a little under 5 up, by tick 7.
            helper.assertTrue(helper.getBlockState(new BlockPos(8, 4, 13)).is(Blocks.STONE),
                    "the stone the fifth dart met was broken");
            helper.assertTrue(darts(helper).isEmpty(), "a dart still flies, past its foe or the stone");
        }).thenSucceed();
    }

    // ---- A2. His Garra de la Pantera ----

    /**
     * Test A2. His Garra de la Pantera's goal begins only released, out of his release's hold, his arms free and no
     * Cero gathering, at a foe 3 to 20 blocks off: not sealed, held, bound or gathering, nor at a foe 2 or 21 blocks
     * off in sight. Begun at a foe 10 blocks south as he faces west, he turns to it and looses two darts from the blade
     * on each forearm, right and left, each within 3 degrees of the line from there to his foe and the two 2 apart, his
     * and of the config's damage; all four land, and his blades are gone until half its wait of 1 second is over. It
     * begins no more within the 2 seconds between his arts, its own wait over, and after a second volley with a wait of
     * 3, none once those 2 are over. Kills: the released, hold, bound or Cero clause, the least or greatest reach, no
     * turn, the aim reversed or from his eyes, his sides swapped, the fan dropped, widened or too wide to land at 20
     * blocks, another count, owner or damage, the wait or the gap never set or never over, his blades back at once,
     * at the full wait or never.
     * Its darts' kind is asserted to guard the rename, and kills nothing until 9e3a's second kind.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void heLoosesHisForearmBladesOnlyReleasedAndFree(GameTestHelper helper) {
        Grimmjow free = GrimmjowFallTests.grimmjowWithGoals(helper, 1, 2, 1);
        Grimmjow sealed = GrimmjowFallTests.grimmjowWithGoals(helper, 5, 2, 1);
        Grimmjow held = GrimmjowFallTests.grimmjowWithGoals(helper, 9, 2, 1);
        Husk foe = MenosTests.husk(helper, 1, 11);
        Husk near = MenosTests.husk(helper, 3, 1);
        // High in the far corner, over 21 blocks off, in sight.
        Husk far = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.HUSK, 15, 10, 15));
        sweepAtEnd(helper, free, sealed, held, foe, near, far);
        free.release(0);
        held.release(NamedEspada.RELEASE_TICKS);
        for (Grimmjow other : List.of(sealed, held)) {
            foe(other, foe);
            helper.assertFalse(goal(other, Grimmjow.GarraGoal.class).canUse(),
                    (other == sealed ? "sealed" : "held by his release") + ", he would loose his Garra de la Pantera");
        }
        Goal garra = goal(free, Grimmjow.GarraGoal.class);
        foe(free, foe);
        helper.assertTrue(garra.canUse(), "released and free, he would loose nothing at a foe 10 blocks off");
        for (Husk out : List.of(near, far)) {
            foe(free, out);
            helper.assertTrue(free.hasLineOfSight(out) && !garra.canUse(),
                    "he would loose his Garra de la Pantera at a foe " + free.distanceTo(out) + " blocks off, or saw none");
        }
        foe(free, foe);
        free.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertFalse(garra.canUse(), "his arms bound, he would loose his Garra de la Pantera");
        free.removeEffect(ModEffects.BAKUDO_BOUND);
        Goal cero = GrimmjowKitTests.firstGoals(free).get(1);
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS, false, cero::start);
        helper.assertTrue(free.chargingBeam() != null && !garra.canUse(),
                "his Cero gathered nothing, or as it gathers he would loose his Garra de la Pantera");
        cero.stop();
        helper.assertTrue(garra.canUse(), "his Cero stopped, he would loose nothing");

        GrimmjowKitTests.face(free, 90.0F);
        KidoTests.withConfig(BleachConfig.GRIMMJOW_GARRA_SECONDS, 1,
                () -> KidoTests.withConfig(BleachConfig.GRIMMJOW_GARRA_DAMAGE, 3.0, garra::start));
        // Facing south, his right is west.
        double size = free.getScale();
        Vec3 right = free.position().add(-0.63 * size, 0.97 * size, 0.0);
        Vec3 left = free.position().add(0.63 * size, 0.97 * size, 0.0), at = foe.getBoundingBox().getCenter();
        helper.assertTrue(free.getViewVector(1.0F).distanceTo(new Vec3(0.0, 0.0, 1.0)) < 0.01
                        && free.forearm(HumanoidArm.RIGHT, 1.0F).distanceTo(right) < NEAR,
                "he looks " + free.getViewVector(1.0F) + ", his right forearm at " + free.forearm(HumanoidArm.RIGHT, 1.0F));
        List<Dart> loosed = darts(helper);
        for (Vec3 arm : List.of(right, left)) {
            List<Dart> pair = loosed.stream().filter(dart -> dart.position().distanceTo(arm) < NEAR).toList();
            helper.assertTrue(pair.size() == 2 && pair.stream().allMatch(dart -> dart.getOwner() == free
                            && dart.kind() == Dart.Kind.GARRA
                            && dart.damage() == 3.0F && degrees(dart.getDeltaMovement(), at.subtract(arm)) < 3.0)
                            && Math.abs(degrees(pair.get(0).getDeltaMovement(), pair.get(1).getDeltaMovement()) - 2.0) < 0.3,
                    "the darts from his forearm at " + arm + " fly "
                            + pair.stream().map(dart -> dart.getDeltaMovement() + " for " + dart.damage()).toList());
        }
        double astray = Grimmjow.GARRA_MAX_RANGE * Math.tan(Math.toRadians(Grimmjow.DART_FAN / 2.0));
        helper.assertTrue(astray < 0.3 + Dart.HALF_WIDTH, "at his farthest reach a dart is " + astray
                + " off the line to a foe's centre, and passes beside one as wide as a player");
        helper.assertTrue(loosed.size() == 4 && free.bladesGone() && !garra.canUse(),
                "he loosed " + loosed.size() + " darts, his blades gone " + free.bladesGone() + ", and would loose again");
        float whole = foe.getHealth();
        helper.startSequence().thenExecuteAfter(8, () -> helper.assertTrue(free.bladesGone(),
                "his blades were back at once")).thenExecuteAfter(4, () -> {
            // Four darts of 3, each less the 2 percent a husk's armour takes: 11.76, not three or five.
            float lost = whole - foe.getHealth();
            helper.assertTrue(lost > 10.0F && lost < 13.0F && !free.bladesGone(),
                    "his foe lost " + lost + ", not four darts' worth, or half his wait on his blades were not back");
        }).thenExecuteAfter(9, () -> {
            foe(free, foe);
            helper.assertFalse(garra.canUse(), "his wait over, within the 2 seconds between his arts, he would loose");
        }).thenExecuteAfter(21, () -> {
            foe(free, foe);
            helper.assertTrue(garra.canUse(), "his wait and the 2 seconds over, he would loose nothing");
            // A second volley at his foe made whole, its wait longer than the 2 seconds.
            foe.setHealth(foe.getMaxHealth());
            KidoTests.withConfig(BleachConfig.GRIMMJOW_GARRA_SECONDS, 3, garra::start);
        }).thenExecuteAfter(42, () -> {
            foe(free, foe);
            helper.assertFalse(garra.canUse(), "past the 2 seconds between his arts, his wait of 3 not over, he would loose");
        }).thenSucceed();
    }

    // ---- A3 and A4. His Desgarrón ----

    /**
     * Test A3. His hands raised, raked south at his foe 4 blocks ahead with a damage of 6, his Desgarrón strikes it
     * alone, once, of the claws' type from a stand-in at his chest, he the cause, and his hands lower; ten claws of his
     * blue and width are drawn, five from each raised fingertip. Each husk made his to strike in turn and raked south,
     * it strikes the one 62 degrees aside, and none beside him, behind him, behind a wall, 8 blocks off, or held by a
     * Negación in the arc; raked north, still facing south, it strikes the one behind him. Kills: an arc of half a turn
     * or more, the way ignored for his facing, no reach or wall, his hand or he as the direct cause, the claws from his
     * eyes or forearms, another count, colour or width, his hands kept up, a held body struck.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisClawsRakeTheArcBeforeHimAndNothingBehind(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 8, 2, 6);
        Husk ahead = MenosTests.husk(helper, 8, 10);
        Husk aside = MenosTests.husk(helper, 12, 8);
        Husk beside = MenosTests.husk(helper, 13, 6);
        Husk behind = MenosTests.husk(helper, 8, 2);
        Husk walled = MenosTests.husk(helper, 4, 9);
        Husk far = MenosTests.husk(helper, 8, 14);
        Husk held = MenosTests.husk(helper, 10, 9);
        sweepAtEnd(helper, grimmjow, ahead, aside, beside, behind, walled, far, held);
        // A wall between his chest and the husk 53 degrees to his right, in the arc and in reach.
        SekkisekiTests.Restore.on(helper).fill(6, 2, 7, 6, 3, 9, Blocks.STONE);
        helper.assertTrue(Negacion.lift(helper.getLevel(), held) != null, "no Negación held the husk in his arc");
        grimmjow.release(0);
        GrimmjowKitTests.face(grimmjow, 0.0F);
        // Facing south, his right is west.
        double size = grimmjow.getScale();
        Vec3 feet = grimmjow.position(), south = new Vec3(0.0, 0.0, 1.0), chest = feet.add(0.0, 1.1 * size, 0.0);
        Vec3 right = feet.add(-0.375 * size, 2.15 * size, 0.0), left = feet.add(0.375 * size, 2.15 * size, 0.0);
        grimmjow.raiseClaws(true);
        helper.assertTrue(grimmjow.raisesArms(), "his hands were raised, but he does not say so");
        grimmjow.setTarget(ahead);
        List<LivingEntity> first = new ArrayList<>();
        KidoTests.withConfig(BleachConfig.GRIMMJOW_DESGARRON_DAMAGE, 6.0, () -> first.addAll(grimmjow.desgarron(south)));
        helper.assertTrue(first.equals(List.of(ahead)) && !grimmjow.raisesArms(),
                "it struck " + first + ", not the husk ahead alone, or his hands stayed raised");
        DamageSource source = ahead.getLastDamageSource();
        helper.assertTrue(source != null && source.is(Grimmjow.DESGARRON_DAMAGE)
                        && source.getDirectEntity() instanceof Marker && source.getEntity() == grimmjow
                        && source.getSourcePosition() != null && source.getSourcePosition().distanceTo(chest) < NEAR,
                "the husk ahead was struck by " + source + ", not his claws from his chest");
        float lost = ahead.getMaxHealth() - ahead.getHealth();
        helper.assertTrue(lost > 5.0F && lost <= 6.0F, "the husk ahead lost " + lost + ", not one blow of 6 less armour");
        List<CeroBeam> drawn = claws(helper);
        long fromRight = drawn.stream().filter(claw -> claw.position().distanceTo(right) < NEAR).count();
        long fromLeft = drawn.stream().filter(claw -> claw.position().distanceTo(left) < NEAR).count();
        helper.assertTrue(drawn.size() == 10 && fromRight == 5 && fromLeft == 5
                        && drawn.stream().allMatch(claw -> Math.abs(claw.radius() - 0.08F) < 1.0E-4F),
                drawn.size() + " claws were drawn, " + fromRight + " from his right fingertips and " + fromLeft
                        + " from his left, or not a claw's width");
        // Made his foe, the held husk is one his claws would strike but for the Negación.
        grimmjow.setTarget(held);
        helper.assertTrue(CeroBeam.inCone(helper.getLevel(), grimmjow, chest, south, 6.0 * size, 150.0F).contains(held),
                "the husk a Negación holds, his foe, is not in his arc");
        // From here `ahead` is no longer his foe, so the rakes below pass it, though it stands in the arc.
        List<Husk> probes = List.of(aside, beside, behind, walled, far, held);
        for (Husk probe : probes) {
            // The one behind him is his to strike as what last hurt him, with no foe; each other as his foe.
            grimmjow.setTarget(probe == behind ? null : probe);
            grimmjow.setLastHurtByMob(probe == behind ? behind : null);
            List<LivingEntity> struck = grimmjow.desgarron(south);
            helper.assertTrue(struck.equals(probe == aside ? List.of(aside) : List.of()),
                    "raked south, it struck " + struck + " with the husk at " + probe.position() + " his to strike");
        }
        helper.assertTrue(probes.stream().allMatch(probe -> probe == aside ? !whole(probe) : whole(probe)),
                "a husk but the one aside was struck, or that one was not");
        grimmjow.setTarget(behind);
        List<LivingEntity> turned = grimmjow.desgarron(south.reverse());
        helper.assertTrue(turned.equals(List.of(behind)), "raked north, it struck " + turned + ", not the husk behind him");
        helper.succeed();
    }

    /**
     * Test A4. His Desgarrón's goal begins none sealed or at a foe 9 blocks off, and one at a foe 3 before him. Through
     * its wind-up but the last tick it strikes nothing and draws no claw, his hands raised, his Bala refused and his
     * darts kept back 2 seconds. His foe slips past his flank, within a walk in his default wind-up: the
     * last tick rakes the way he faced, striking what last hurt him, where a 1.5-block side step would have taken the
     * foe, and sparing it; his hands lower, it ends, a tick more rakes nothing, and stopped, his Bala fires. Another of
     * him bound in his wind-up rakes nothing; begun again and held by a Negación, a tick lowers his hands, no stop
     * called, and it ends. His hands raised he steps by no Sonído, lowered he does. Kills: the sealed or within clause,
     * a rake early, late or twice, the way followed, the arc widened, a default wind-up under the escape, no Bala
     * refusal or one kept, no gap, the bound clause in the goal's tick, no lowering in his own tick, no Sonído refusal.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisRakeCanBeOutrun(GameTestHelper helper) {
        Grimmjow raking = GrimmjowFallTests.grimmjowWithGoals(helper, 4, 2, 3);
        Grimmjow other = GrimmjowFallTests.grimmjowWithGoals(helper, 12, 2, 3);
        Husk foe = MenosTests.husk(helper, 4, 6);
        // Where a step of 1.5 blocks east from the foe's place would take it.
        Husk hurter = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.HUSK, 6.0F, 2.0F, 6.5F));
        Husk distant = MenosTests.husk(helper, 4, 12);
        Husk otherFoe = MenosTests.husk(helper, 12, 6);
        sweepAtEnd(helper, raking, other, foe, hurter, distant, otherFoe);
        Goal rake = goal(raking, Grimmjow.DesgarronGoal.class), garra = goal(raking, Grimmjow.GarraGoal.class);
        Goal broken = goal(other, Grimmjow.DesgarronGoal.class);
        foe(raking, foe);
        helper.assertFalse(rake.canUse(), "sealed, he would begin a Desgarrón");
        raking.release(0);
        foe(raking, distant);
        helper.assertFalse(rake.canUse(), "he would begin a Desgarrón at a foe 9 blocks off");
        foe(raking, foe);
        helper.assertTrue(rake.canUse(), "released, at a foe 3 blocks before him, he would begin no Desgarrón");

        // The other of him, bound once his wind-up began, rakes nothing at its end.
        other.release(0);
        foe(other, otherFoe);
        int windUp = BleachConfig.get(BleachConfig.GRIMMJOW_DESGARRON_WIND_UP_TICKS);
        broken.start();
        broken.tick();
        other.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        for (int i = 1; i < windUp; i++) {
            broken.tick();
        }
        helper.assertTrue(!other.raisesArms() && whole(otherFoe) && claws(helper).isEmpty() && !broken.canContinueToUse(),
                "his arms bound in his wind-up, he raked, or his hands stayed raised");
        other.removeEffect(ModEffects.BAKUDO_BOUND);

        rake.start();
        raking.setLastHurtByMob(hurter);
        for (int i = 1; i < windUp; i++) {
            rake.tick();
        }
        helper.assertTrue(rake.canContinueToUse() && raking.raisesArms() && whole(foe) && whole(hurter)
                && claws(helper).isEmpty(), "before its wind-up's last tick it raked, or his hands were not raised");
        helper.assertFalse(raking.fireBala(hurter), "his hands raised, he fired a Bala");
        foe(raking, distant);
        helper.assertFalse(garra.canUse(), "within 2 seconds of his Desgarrón's start he would loose his darts");
        raking.setTarget(foe);
        raking.setLastHurtByMob(hurter);
        // His foe slips past his flank, 0.75 east of his feet and a little ahead, in no more than a walk's time.
        Vec3 out = helper.absoluteVec(new Vec3(5.25, 2.0, 3.55));
        double step = out.distanceTo(foe.position());
        helper.assertTrue(step <= (BleachConfig.GRIMMJOW_DESGARRON_WIND_UP_TICKS.getDefault() - 5) * 0.2158,
                "past his flank is " + step + " blocks, more than his default wind-up gives a walk");
        foe.moveTo(out.x, out.y, out.z);
        double size = raking.getScale();
        List<LivingEntity> arc = CeroBeam.inCone(helper.getLevel(), raking, raking.position().add(0.0, 1.1 * size, 0.0),
                new Vec3(0.0, 0.0, 1.0), Grimmjow.DESGARRON_REACH * size, Grimmjow.DESGARRON_ARC);
        helper.assertTrue(arc.contains(hurter) && !arc.contains(foe), "his arc holds " + arc + ", past his flank too");
        rake.tick();
        helper.assertTrue(!whole(hurter) && whole(foe) && !raking.raisesArms() && !rake.canContinueToUse(),
                "its last tick raked not the way he faced as it began, or not then, or his hands stayed raised");
        rake.tick();
        helper.assertTrue(claws(helper).size() == 10, claws(helper).size() + " claws were drawn, not one rake's ten");
        rake.stop();
        helper.assertTrue(raking.fireBala(hurter), "his hands lowered, his Bala is still refused");

        // The other of him, begun again and held by a Negación, runs no goal: his own tick lowers his hands.
        broken.start();
        helper.assertTrue(other.raisesArms() && Negacion.lift(helper.getLevel(), other) != null,
                "the other of him raised no hands, or no Negación held him");
        Vec3 south = new Vec3(0.0, 0.0, 1.0);
        helper.startSequence().thenExecuteAfter(1, () -> {
            helper.assertTrue(!other.raisesArms() && !broken.canContinueToUse(),
                    "held by a Negación a tick, his hands stayed raised, or his Desgarrón held on");
            raking.raiseClaws(true);
            helper.assertFalse(GrimmjowReleaseTests.steps(raking, south), "his hands raised, he stepped by Sonído");
            rake.stop();
            helper.assertTrue(GrimmjowReleaseTests.steps(raking, south), "his hands lowered, he stepped nowhere by Sonído");
        }).thenSucceed();
    }
}
