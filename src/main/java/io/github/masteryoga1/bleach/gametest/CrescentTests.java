package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CrescentGoal;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.ThrownCrescent;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Nnoitra's blade thrown out on its chain: its way out and home, what turns it, and all that ends his throw. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CrescentTests extends NamedEspadaSupport {
    private static final Vec3 SOUTH = new Vec3(0.0, 0.0, 1.0);

    private CrescentTests() {
    }

    private static Goal haul(Nnoitra his) {
        return his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(CrescentGoal.class::isInstance).findFirst().orElseThrow();
    }

    /** Flies it to its end in one tick of the world, this before each of its own: those that hurt this foe, then its last. */
    private static List<Integer> flown(ThrownCrescent blade, Husk foe, Runnable before) {
        List<Integer> ticks = new ArrayList<>();
        foe.invulnerableTime = 0;
        for (int tick = 1; !blade.isRemoved() && tick < 60; tick++) {
            float health = foe.getHealth();
            before.run();
            blade.tick();
            if (blade.isRemoved() || foe.getHealth() < health) {
                ticks.add(tick);
            }
        }
        return ticks;
    }

    /**
     * Test N1. He may throw at a foe he hunts 5.1 or 13.9 blocks off, not 4.9 or 14.1. For 19 ticks both his arms are up;
     * on the 20th one blade goes south, where his foe stood as he began. A husk 8 blocks down that line loses health on the
     * blade's 11th tick and its 32nd, its pause cleared; one a block aside never does. On its 44th it is home, and gone on
     * the next. Till it is home he has no eye for a goal over it, no Bala and no step; then he has all three. Kills: a
     * reach's end; a blow each tick; no way home; a line that follows his foe; another goal, a Bala or a step while away.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theCrescentGoesOutAndComesHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Nnoitra his = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 2, 2, 1);
        Husk near = MenosTests.husk(helper, 2, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, near));
        // He hunts it, but it is not in the level, so no blow of his meets it.
        Player foe = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, near.position(), new ArrayList<>());
        his.setTarget(foe);
        his.setLastHurtByMob(near);
        Goal haul = haul(his);
        for (double off : new double[] {4.9, 5.1, 13.9, 14.1}) {
            foe.setPos(his.position().add(new Vec3(1.0, 0.0, 1.0).normalize().scale(off)));
            helper.assertTrue(haul.canUse() == (off > 5.0 && off < 14.0), "at a foe " + off + " off: " + haul.canUse());
        }
        foe.setPos(near.position());
        GoalSelector goals = new GoalSelector(level.getProfilerSupplier());
        goals.addGoal(1, haul);
        goals.tick();
        // A look he would always take, before any art, which needs his eyes as every art and blow of his does.
        goals.addGoal(0, new LookAtPlayerGoal(his, Husk.class, 16.0F, 1.0F));
        foe.setPos(his.position().add(8.0, 0.0, 0.0));
        his.setOnGround(true);
        his.setNoAi(false);
        IntStream.range(1, 19).forEach(i -> goals.tick());
        helper.assertTrue(his.raisesArms() && !his.away(), "19 ticks told his arms are not up, or his blade is away");
        goals.tick();
        List<ThrownCrescent> blades = level.getEntitiesOfClass(ThrownCrescent.class, helper.getBounds());
        helper.assertTrue(his.away() && blades.size() == 1, "on the 20th tick he threw " + blades);
        List<Integer> ticks = flown(blades.get(0), near, () -> {
            near.invulnerableTime = 0;
            goals.tick();
            helper.assertTrue(!his.away() || goals.getAvailableGoals().stream().noneMatch(goal -> goal.isRunning()
                    && goal.getGoal() != haul) && !his.fireBala(foe) && !his.sonido(SOUTH, 3.0, 1.0),
                    "his blade away, he did something else");
        });
        helper.assertTrue(ticks.equals(List.of(11, 32, 45)) && goals.getAvailableGoals().stream()
                .anyMatch(WrappedGoal::isRunning) && his.fireBala(foe), "struck and ended at " + ticks + ", he is not free");
        near.setPos(near.position().add(1.0, 0.0, 0.0));
        ticks = flown(ThrownCrescent.launch(his, SOUTH), near, () -> { });
        helper.assertTrue(ticks.equals(List.of(45)) && his.sonido(SOUTH, 3.0, 1.0), "a block aside: " + ticks);
        helper.succeed();
    }

    /**
     * Test N2. A husk 8 blocks off in the open his blade strikes going out, and not coming home, its pause left standing;
     * behind stone never, for that sends it home at once. So do a Dankū close before it and its shield turned to the blade;
     * turned from it that is no use, on its way out or home. Kills: a pause passed over; stone or a Dankū unasked, for the
     * blade's way or for whom it strikes; a breath before it; a shield that only spares, or one that works whichever way it
     * faces.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void whatStopsItSendsItHome(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 1);
        Husk foe = MenosTests.husk(helper, 8, 9);
        his.setLastHurtByMob(foe);
        List<Integer> open = flown(ThrownCrescent.launch(his, SOUTH), foe, () -> { });
        SekkisekiTests.Restore.on(helper).fill(7, 2, 6, 9, 4, 6, Blocks.STONE);
        List<Integer> shut = flown(ThrownCrescent.launch(his, SOUTH), foe, () -> { });
        helper.assertTrue(open.equals(List.of(11, 45)) && shut.equals(List.of(14)),
                "in the open it struck and ended at " + open + ", and before stone at " + shut);
        helper.setBlock(8, 3, 6, Blocks.AIR); // Its line is open again.
        GrimmjowKitTests.face(foe, 180.0F);
        Vec3 stand = foe.position();
        DankuWall wall = DankuWall.raise(helper.getLevel(), foe, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F,
                helper.getLevel().getGameTime());
        foe.setPos(stand.add(0.0, 0.0, -1.3)); // Where the blade's next step from the wall would touch it.
        List<Integer> walled = flown(ThrownCrescent.launch(his, SOUTH), foe, () -> { });
        wall.discard();
        foe.setPos(stand);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            List<Integer> turned = flown(ThrownCrescent.launch(his, SOUTH), foe, () -> { });
            GrimmjowKitTests.face(foe, 0.0F);
            List<Integer> back = flown(ThrownCrescent.launch(his, SOUTH), foe, () -> { });
            GrimmjowKitTests.face(foe, 180.0F);
            foe.setHealth(foe.getMaxHealth());
            int[] tick = {0};
            List<Integer> behind = flown(ThrownCrescent.launch(his, SOUTH), foe,
                    () -> foe.setPos(stand.add(++tick[0] < 25 ? 3.0 : 0.0, 0.0, 0.0)));
            helper.assertTrue(foe.isBlocking() && walled.equals(List.of(18)) && turned.equals(List.of(22))
                    && back.equals(List.of(11, 45)) && behind.equals(List.of(32, 45)), "before a Dankū it struck and ended"
                    + " at " + walled + ", before a shield at " + turned + ", and behind one at " + back + " and " + behind);
            helper.succeed();
        });
    }

    /**
     * Test N4. Hurt by an arrow each tick, his blade strikes a husk going out, and coming home another that stepped in behind
     * it on its 16th tick. A soul's blow on that tick sends it home at once, and it strikes neither again; one before its
     * first ends it. An eye passes it by. Kills: harm kept on the way home, or a breath before it; a way home past his hand;
     * an arrow that turns it; a Negación that picks it.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void aBlowSendsItHome(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 1);
        Husk foe = MenosTests.husk(helper, 8, 9);
        Husk late = MenosTests.husk(helper, 2, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, late));
        Vec3 aside = late.position();
        Player hand = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                his.position().add(0.0, 0.0, 1.5), new ArrayList<>());
        List<List<Integer>> flights = new ArrayList<>();
        for (int when : new int[] {0, 16, 1}) {
            ThrownCrescent blade = ThrownCrescent.launch(his, SOUTH);
            blade.setPos(foe.position().add(0.0, 1.0, -3.0)); // Before his eyes: its next tick puts it back.
            helper.assertTrue(blade.isPickable() && !blade.canBeHitByProjectile() && Negacion.aimed(hand) == foe,
                    "no hand could find it, a shot could, or an eye took " + Negacion.aimed(hand));
            his.setLastHurtByMob(foe);
            foe.setHealth(foe.getMaxHealth());
            late.setHealth(late.getMaxHealth());
            late.invulnerableTime = 0;
            int[] tick = {0};
            flights.add(flown(blade, foe, () -> {
                blade.hurt(hand.damageSources().arrow(new Arrow(EntityType.ARROW, helper.getLevel()), hand), 5.0F);
                if (++tick[0] == when) {
                    hand.attack(blade);
                }
                if (tick[0] == 16) {
                    late.setPos(foe.position().add(0.0, 0.0, -4.0));
                    his.setLastHurtByMob(late); // He fights only who struck him last here.
                }
            }));
            helper.assertTrue(late.getHealth() < late.getMaxHealth() == (when == 0), "struck by hand on its tick " + when
                    + ", its way home left whom it had not met at " + late.getHealth());
            late.setPos(aside);
        }
        helper.assertTrue(flights.equals(List.of(List.of(11, 45), List.of(11, 31), List.of(2))),
                "unstruck, struck on its 16th tick and before its first, it struck and ended at " + flights);
        helper.succeed();
    }

    /**
     * Test N3. Of five, each with his blade away, one falls, one's arms are bound, one is held by a Negación and one is
     * discarded: two ticks on, their blades are gone and those left wind up to nothing, while the fifth's flies on. Kills:
     * each of those ends left out.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void itNeverOutlivesHisThrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Nnoitra> five = IntStream.of(1, 4, 7, 10, 13)
                .<Nnoitra>mapToObj(x -> espadaWithGoals(helper, ModEntities.NNOITRA.get(), x, 2, 1)).toList();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, five.toArray(Entity[]::new)));
        Player striker = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, 800.0F, Vec3.ZERO, new ArrayList<>());
        List<ThrownCrescent> blades = new ArrayList<>();
        for (Nnoitra his : five) {
            haul(his).start();
            IntStream.range(0, 20).forEach(i -> haul(his).tick());
            blades.addAll(level.getEntitiesOfClass(ThrownCrescent.class, his.getBoundingBox()));
        }
        helper.assertTrue(blades.stream().map(ThrownCrescent::owner).toList().equals(five), "they threw " + blades);
        five.get(1).addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        haul(five.get(1)).tick();
        helper.assertTrue(fell(five.get(0), level.damageSources().playerAttack(striker))
                && Negacion.lift(level, five.get(2)) != null, "he did not fall, or no Negación held him");
        five.get(3).discard();
        helper.runAfterDelay(2, () -> {
            for (int i = 0; i < 5; i++) {
                helper.assertTrue(blades.get(i).isRemoved() == (i < 4) && (i == 3 || five.get(i).windingUp() == (i == 4)),
                        "two ticks on, the blade of number " + i + " is gone: " + blades.get(i).isRemoved());
            }
            helper.succeed();
        });
    }
}
