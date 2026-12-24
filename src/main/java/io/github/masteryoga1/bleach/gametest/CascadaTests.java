package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CascadaGoal;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Harribel's Cascada. No template holds a soul 20 blocks from her, so none sees its front so far out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CascadaTests extends NamedEspadaSupport {
    private CascadaTests() {
    }

    private static List<TiburonWater> water(Harribel her) {
        return her.level().getEntitiesOfClass(TiburonWater.class, her.getBoundingBox().inflate(24.0));
    }

    /** Stands her foe so far off and winds Cascada through its 81 ticks, doing this after each. The ticks that struck it. */
    private static List<Integer> falls(Harribel her, LivingEntity foe, double off, IntConsumer after) {
        water(her).forEach(Entity::discard);
        HarribelArtsTests.stand(foe, her.position(), 0.0, 0.0, off);
        Goal cascada = HarribelArtsTests.art(her, CascadaGoal.class);
        List<Integer> struck = new ArrayList<>();
        cascada.start();
        for (int tick = 1; tick <= 81; tick++) {
            float health = foe.getHealth();
            foe.invulnerableTime = 0; // No breath of its own spares it.
            cascada.tick();
            if (foe.getHealth() < health) {
                struck.add(tick);
            }
            after.accept(tick);
        }
        cascada.stop();
        return struck;
    }

    /**
     * Test HC1. Field, 8 ticks. She may begin 160 ticks after her release, not 159. She looses it on the 45th tick, and one 9
     * off is struck on the 57th for 12, less its armour, its fire out, and pushed level, at 1; once, though it is passed
     * again. So is one 3 up, or 50 degrees off her front; not one 3.6 up, 60 degrees off or behind her, or behind stone, a
     * Dankū or a shield. Three pools lie 9 out, none behind the stone, and no block has changed, a torch among them. Kills: a
     * wall that passes stone or strikes each tick; another arc, pace, height, harm or push; a first one too soon.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void cascadaIsStoppedByStone(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 11);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        SekkisekiTests.Restore blocks = SekkisekiTests.Restore.on(helper);
        Vec3 stood = her.position();
        her.release(0);
        her.setTarget(foe);
        her.setLastHurtByMob(foe);
        for (int since : new int[] {159, 1}) {
            her.tickCount += since;
            helper.assertTrue(HarribelArtsTests.art(her, CascadaGoal.class).canUse() == (since == 1), "she begins too soon");
        }
        blocks.fill(8, 2, 7, 8, 2, 7, Blocks.TORCH);
        List<?> laid = helper.getLevel().getBlockStates(helper.getBounds()).toList();
        // Where her foe is as it falls, east, up and south, and the tick it is struck on, or 0.
        for (double[] at : new double[][] {{0.0, 3.0, 9.0, 57.0}, {0.0, 3.6, 9.0, 0.0}, {3.83, 0.0, 3.21, 50.0},
                {4.33, 0.0, 2.5, 0.0}, {0.0, 0.0, -1.0, 0.0}, {0.0, 0.0, 9.0, 57.0}}) {
            boolean met = at[3] > 0.0;
            foe.setRemainingFireTicks(100);
            List<Integer> struck = falls(her, foe, 9.0, tick -> {
                if (tick == 44) {
                    HarribelArtsTests.stand(foe, stood, at[0], at[1], at[2]);
                } else if (tick == 57) {
                    foe.setPos(foe.position().add(0.0, 0.0, 3.0));
                }
            });
            float lost = foe.getMaxHealth() - foe.getHealth();
            Vec3 push = foe.getDeltaMovement(), way = new Vec3(at[0], 0.0, at[2]).normalize();
            helper.assertTrue(struck.equals(met ? List.of((int) at[3]) : List.of()) && lost <= 12.0F && lost > 11.0F == met
                    && foe.isOnFire() != met && push.distanceTo(met ? way : Vec3.ZERO) < 1.0E-3, "at " + at[0] + " " + at[1]
                    + " " + at[2] + " it was struck on " + struck + ", lost " + lost + ", and was pushed " + push);
        }
        List<String> pools = TiburonWater.of(her).stream().map(pool -> pool.position().subtract(stood).scale(10.0))
                .map(off -> Math.round(off.x) + " " + Math.round(off.z)).sorted().toList();
        helper.assertTrue(pools.equals(List.of("-45 78", "0 90", "45 78")), "its pools lie at " + pools + " tenths");
        helper.assertTrue(helper.getLevel().getBlockStates(helper.getBounds()).toList().equals(laid), "it changed a block");
        blocks.fill(7, 2, 6, 9, 4, 6, Blocks.STONE);
        List<Integer> hidden = falls(her, foe, 9.0, tick -> { });
        int left = TiburonWater.of(her).size();
        blocks.fill(7, 2, 6, 9, 4, 6, Blocks.AIR);
        GrimmjowKitTests.face(foe, 180.0F);
        DankuWall wall = DankuWall.raise(helper.getLevel(), foe, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F,
                helper.getLevel().getGameTime());
        List<Integer> walled = falls(her, foe, 9.0, tick -> { });
        wall.discard();
        helper.assertTrue(hidden.isEmpty() && left == 2 && walled.isEmpty(), "behind stone it was struck on " + hidden
                + ", by " + left + " pools, and behind a Dankū on " + walled);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(foe.isBlocking() && falls(her, foe, 9.0, tick -> { }).isEmpty()
                    && foe.getDeltaMovement().equals(Vec3.ZERO), "its shield is not up, or did not take the water");
            helper.succeed();
        });
    }

    /**
     * Test HC2. Field, one tick. On a floor 6 high one is struck, with nothing behind it, and stays; with a floor 3 down
     * behind it, it is pushed. Kills: a push out over a drop, or none where one may step down.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void itNeverTakesYouOverAnEdge(GameTestHelper helper) {
        SekkisekiTests.Restore blocks = SekkisekiTests.Restore.on(helper);
        blocks.fill(6, 2, 1, 10, 7, 8, Blocks.STONE);
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 8, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        her.release(0);
        her.setTarget(foe);
        for (double pushed : new double[] {0.0, 1.0}) {
            List<Integer> struck = falls(her, foe, 5.7, tick -> { });
            Vec3 push = foe.getDeltaMovement();
            helper.assertTrue(struck.equals(List.of(51)) && push.distanceTo(new Vec3(0.0, 0.0, pushed)) < 1.0E-3,
                    "it was struck on " + struck + " and pushed " + push + ", not " + pushed);
            blocks.fill(6, 2, 9, 10, 4, 14, Blocks.STONE);
        }
        helper.succeed();
    }

    /**
     * Test HC3. Field, one tick. Unbound, she holds her blade up for 44 ticks, then down, her water there on each of the 81,
     * and leaves three pools. Bound on the 44th, or 2 before the front is at her foe, she drops her pose, her water is gone,
     * and it strikes nobody and leaves no pool. Kills: a tell or a wall bound arms do not end, or a pool of it; a pose the
     * loosing drops; water that outlasts it.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void aBindEndsTheFall(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 11);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        her.release(0);
        her.setTarget(foe);
        for (int bound : new int[] {81, 44, 55}) {
            List<Integer> struck = falls(her, foe, 9.0, tick -> {
                water(her).forEach(TiburonWater::tick);
                byte act = tick > bound ? Harribel.EMPTY : tick < 45 ? Harribel.OVERHEAD : Harribel.FALLING;
                helper.assertTrue(her.act() == act && water(her).stream().anyMatch(TiburonWater::falls) == tick <= bound,
                        "bound on " + bound + ", on " + tick + " she does " + her.act() + ", with " + water(her));
                if (tick == bound) {
                    her.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
                }
            });
            her.removeEffect(ModEffects.BAKUDO_BOUND);
            int left = TiburonWater.of(her).size();
            helper.assertTrue(struck.equals(bound == 81 ? List.of(57) : List.of()) && left == (bound == 81 ? 3 : 0),
                    "bound on " + bound + " she struck on " + struck + " and left " + left + " pools");
        }
        helper.succeed();
    }
}
