package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.HirviendoGoal;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the water Harribel's drops leave, and what she makes of it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelWaterTests extends NamedEspadaSupport {
    private HarribelWaterTests() {
    }

    /**
     * Test HW1. Field, one tick. Of three drops two miss and one strikes; each leaves a pool where her foe stood as it left,
     * and no block of water. It walks in one whole, dry, its breath and pace kept. None lies 3.1 under a drop; a ninth takes
     * the first's place; one goes at 20 seconds, the rest as she falls. Kills: one aim for three, or at its middle, or ahead;
     * an end not told; water that hurts, wets, pushes or slows, is in the air, too much, or outlasts its time or her.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void herWaterLiesWhereItFell(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        her.release(0);
        her.setTarget(foe);
        List<Vec3> stood = new ArrayList<>();
        Vec3 pace = new Vec3(0.2, 0.0, 0.0);
        foe.setDeltaMovement(pace);
        List<Integer> drops = HarribelArtsTests.volley(helper, her, foe, turn -> {
            stood.add(foe.position().add(0.0, 0.1, 0.0));
            foe.setPos(foe.position().add(turn < 2 ? 2.0 : 0.0, 0.0, 0.0));
        });
        List<TiburonWater> lying = TiburonWater.of(her);
        helper.assertTrue(drops.equals(List.of(-16, -26, 36)) && lying.size() == 3 && IntStream.range(0, 3)
                .allMatch(i -> lying.get(i).position().distanceTo(stood.get(i)) < 0.7), "drops " + drops + " left " + lying);
        helper.assertTrue(BlockPos.betweenClosedStream(helper.getBounds())
                .allMatch(at -> helper.getLevel().getFluidState(at).isEmpty()), "a drop left a block of water");
        Vec3 from = foe.position();
        double speed = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
        foe.setDeltaMovement(pace);
        IntStream.range(0, 30).peek(i -> lying.forEach(TiburonWater::tick)).forEach(i -> foe.baseTick());
        foe.move(MoverType.SELF, pace);
        helper.assertTrue(foe.position().distanceTo(from.add(pace)) < 1.0E-6 && !foe.isInWater()
                && foe.getDeltaMovement().distanceTo(pace) < 1.0E-6 && foe.getHealth() == foe.getMaxHealth()
                && foe.getAirSupply() == foe.getMaxAirSupply() && foe.getActiveEffects().isEmpty()
                && foe.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "one was not whole or free in a pool");
        Vec3 over = her.position().add(-4.0, 2.9, 4.0);
        IntStream.range(0, 5).forEach(i -> TiburonWater.lie(her, over));
        TiburonWater.lie(her, over.add(0.0, 0.2, 0.0));
        helper.assertTrue(TiburonWater.of(her).size() == 8 && !lying.get(0).isRemoved(), "not 8 pools from 8 low drops");
        TiburonWater.lie(her, over);
        helper.assertTrue(TiburonWater.of(her).size() == 8 && lying.get(0).isRemoved(), "a ninth took no first one's place");
        lying.get(1).tickCount = 399;
        lying.get(2).tickCount = 400;
        lying.forEach(TiburonWater::tick);
        helper.assertTrue(!lying.get(1).isRemoved() && lying.get(2).isRemoved(), "a pool lies more or less than 20 seconds");
        boolean fell = fell(her, her.damageSources().mobAttack(ModEntities.ARRANCAR.get().create(helper.getLevel())));
        TiburonWater.of(her).forEach(TiburonWater::tick);
        TiburonWater.lie(her, over);
        helper.assertTrue(fell && TiburonWater.of(her).isEmpty(), "her water outlasts her");
        helper.succeed();
    }

    /** Leaves her with these pools alone, their middles this far east of there. */
    private static void pools(Harribel her, Vec3 there, double... east) {
        TiburonWater.of(her).forEach(Entity::discard);
        for (double off : east) {
            TiburonWater.lie(her, there.add(off, 1.0, 0.0));
        }
    }

    /** Begins her Hirviendo and winds it up to a tick before the burst, her pools ticking with her, all boiling. */
    private static void boils(GameTestHelper helper, Harribel her, Goal hirviendo) {
        List<TiburonWater> pools = TiburonWater.of(her);
        hirviendo.start();
        IntStream.range(0, 23).peek(i -> hirviendo.tick()).forEach(i -> pools.forEach(TiburonWater::tick));
        helper.assertTrue(her.act() == Harribel.POINT_DOWN && TiburonWater.of(her).equals(pools)
                && pools.stream().allMatch(TiburonWater::boils), "23 ticks in she does " + her.act() + " by " + pools);
    }

    private static float lost(LivingEntity creature) {
        return creature.getMaxHealth() - creature.getHealth();
    }

    /**
     * Test HW2. Field, one tick. With a villager in one pool of three and her foe 2.4 from its middle she may begin; not with
     * two, nor her foe 2.6 off. Bound a tick before the burst, she harms nobody and her pools lie still. On the 24th tick one
     * who stays in two pools loses 9, less its armour, its fire out, and goes 0.5 up, not out; so does another, 1.2 up in a
     * jump, but not 1.7 up, or 1.7 off their middles, nor the villager. A pool laid just before lies on, and spares who is in
     * it. Kills: another number, nearness, tell, harm or push; a harm in the tell, or for all; a break that bursts or leaves
     * them boiling; a jump that clears them, or no height that does; one that stays; one that bursts untold.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hirviendoSparesWhoLeavesTheWater(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 10), other = MenosTests.husk(helper, 4, 12),
                bystander = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8, 2, 10));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe, other, bystander));
        Goal hirviendo = HarribelArtsTests.art(her, HirviendoGoal.class);
        Vec3 place = foe.position();
        her.release(0);
        her.setTarget(foe);
        // Whom her arts may meet but her target: what hurt her last. First her foe, that she may begin; then the other.
        her.setLastHurtByMob(foe);
        for (double[] at : new double[][] {{2.9, -0.5, 0.5, -4.0}, {2.9, -0.5, 0.5}, {3.1, -0.5, 0.5, -4.0}}) {
            pools(her, place, Arrays.copyOfRange(at, 1, at.length));
            HarribelArtsTests.stand(foe, place, at[0], 0.0, 0.0);
            helper.assertTrue(hirviendo.canUse() == (at[0] < 3.0 && at.length > 3), "whether she may begin is wrong at a foe "
                    + at[0] + " aside, by " + TiburonWater.of(her));
        }
        her.setLastHurtByMob(other);
        HarribelArtsTests.stand(foe, place, 0.0, 0.0, 0.0);
        boils(helper, her, hirviendo);
        her.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        hirviendo.tick();
        TiburonWater.of(her).forEach(TiburonWater::tick);
        her.removeEffect(ModEffects.BAKUDO_BOUND);
        helper.assertTrue(her.act() == Harribel.EMPTY && lost(foe) == 0.0F && TiburonWater.of(her).size() == 3
                && TiburonWater.of(her).stream().noneMatch(TiburonWater::boils), "bound, she did not leave her pools lying");
        // Where the other is as they burst, east, up and south, and 1 if it is struck there.
        for (double[] at : new double[][] {{0.0, 0.0, 0.0, 1.0}, {0.0, 1.2, 1.3, 1.0}, {0.0, 1.7, 0.0, 0.0},
                {0.0, 0.0, 1.6, 0.0}, {5.0, 0.0, 0.0, 0.0}}) {
            pools(her, place, -0.5, 0.5, -4.0);
            HarribelArtsTests.stand(foe, place, 0.0, 0.0, 0.0);
            HarribelArtsTests.stand(other, place, 0.0, 0.0, 0.0);
            foe.setRemainingFireTicks(100);
            boils(helper, her, hirviendo);
            helper.assertTrue(lost(foe) + lost(other) == 0.0F, "her water harms before it bursts");
            HarribelArtsTests.stand(other, place, at[0], at[1], at[2]);
            TiburonWater.lie(her, place.add(5.0, 1.0, 0.0));
            hirviendo.tick();
            for (LivingEntity one : List.of(foe, other)) {
                boolean struck = one == foe || at[3] > 0.0;
                Vec3 push = one.getDeltaMovement();
                helper.assertTrue((struck ? lost(one) > 8.5F && lost(one) <= 9.0F : lost(one) == 0.0F)
                        && push.distanceTo(new Vec3(0.0, struck ? 0.5 : 0.0, 0.0)) < 1.0E-3, one + " lost " + lost(one)
                        + " and was pushed " + push + ", the other at " + Arrays.toString(at));
            }
            List<TiburonWater> left = TiburonWater.of(her);
            helper.assertTrue(lost(bystander) == 0.0F && !foe.isOnFire() && her.act() == Harribel.EMPTY && left.size() == 1
                    && !left.getFirst().boils(), "a villager was struck, her foe burns, or she has left " + left);
        }
        helper.succeed();
    }
}
