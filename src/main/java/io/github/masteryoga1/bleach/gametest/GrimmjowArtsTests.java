package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.PanteraDart;
import io.github.masteryoga1.bleach.registry.ModEffects;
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
    private static List<PanteraDart> darts(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(PanteraDart.class, about(helper));
    }

    /** As the test ends, takes away these bodies as his fall's tests do, and every dart and beam about it. */
    private static void sweepAtEnd(GameTestHelper helper, Entity... bodies) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            GrimmjowFallTests.sweep(helper, bodies);
            for (Class<? extends Entity> kind : List.of(PanteraDart.class, CeroBeam.class)) {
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
            helper.assertTrue(PanteraDart.launch(helper.getLevel(), grimmjow, from, aim, 3.0F) != null,
                    "the level refused a dart");
        }
        Vec3 secondFrom = second.position().add(0.0, 1.0, 0.0);
        PanteraDart orphan = PanteraDart.launch(helper.getLevel(), second, secondFrom, at.subtract(secondFrom), 3.0F);
        helper.assertTrue(orphan != null, "the level refused the second Grimmjow's dart");
        second.discard();
        float whole = foe.getHealth();
        helper.startSequence().thenExecuteAfter(2, () -> helper.assertTrue(orphan.isRemoved(),
                "a dart flies on with its owner gone")).thenExecuteAfter(8, () -> {
            // Four darts of 3, each less the 2 percent a husk's armour takes: 11.76, not one, five or more.
            float lost = whole - foe.getHealth();
            helper.assertTrue(lost > 10.0F && lost < 13.0F, "his foe lost " + lost + ", not four darts' worth");
            DamageSource last = foe.getLastDamageSource();
            helper.assertTrue(last != null && last.is(PanteraDart.DAMAGE_TYPE)
                            && last.getDirectEntity() instanceof PanteraDart && last.getEntity() == grimmjow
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
        List<PanteraDart> loosed = darts(helper);
        for (Vec3 arm : List.of(right, left)) {
            List<PanteraDart> pair = loosed.stream().filter(dart -> dart.position().distanceTo(arm) < NEAR).toList();
            helper.assertTrue(pair.size() == 2 && pair.stream().allMatch(dart -> dart.getOwner() == free
                            && dart.damage() == 3.0F && degrees(dart.getDeltaMovement(), at.subtract(arm)) < 3.0)
                            && Math.abs(degrees(pair.get(0).getDeltaMovement(), pair.get(1).getDeltaMovement()) - 2.0) < 0.3,
                    "the darts from his forearm at " + arm + " fly "
                            + pair.stream().map(dart -> dart.getDeltaMovement() + " for " + dart.damage()).toList());
        }
        double astray = Grimmjow.GARRA_MAX_RANGE * Math.tan(Math.toRadians(Grimmjow.DART_FAN / 2.0));
        helper.assertTrue(astray < 0.3 + PanteraDart.HALF_WIDTH, "at his farthest reach a dart is " + astray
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
}
