package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.BatHollow;
import io.github.masteryoga1.bleach.entity.HollowGatherGoal;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the later kinds of common Hollow, each by what sets it apart: the Bat Hollow in the air. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowVariantTests {
    private static final float AWARE = 40.0F;
    /** A joined player cannot be hurt for its first 60 ticks (ServerPlayer's spawn invulnerability). */
    private static final int SPAWN_SAFE_TICKS = 61;
    /** How high over its prey's feet a Bat Hollow is out of reach of a blade, and how long its mask is in reach after. */
    private static final double BAT_HIGH = 3.0;
    private static final int BAT_REACHED = 8;

    private HollowVariantTests() {
    }

    /**
     * A Bat Hollow set on a soul that can be hurt circles over it out of reach, dives, strikes and blinds it, flutters low
     * a while with its mask where the soul's blade finds it, and climbs back up.
     */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void aBatHollowDivesAndBlindsItsPrey(GameTestHelper helper) {
        ServerPlayer prey = ShriekerTests.aware(helper, new Vec3(8.5, 2.0, 8.5));
        prey.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        BatHollow[] bat = new BatHollow[1];
        double[] highest = {Double.NEGATIVE_INFINITY};
        double[] struckAt = new double[1];
        int[] reached = new int[1];
        helper.startSequence()
                .thenExecuteAfter(SPAWN_SAFE_TICKS, () -> {
                    bat[0] = helper.spawn(ModEntities.BAT_HOLLOW.get(), new Vec3(3.5, 2.0, 8.5));
                    helper.assertTrue(bat[0].isNoGravity(), "a Bat Hollow falls");
                    helper.assertTrue(bat[0].goalSelector.getAvailableGoals().stream()
                                    .noneMatch(goal -> goal.getGoal() instanceof MeleeAttackGoal)
                                    && bat[0].goalSelector.getAvailableGoals().stream()
                                    .anyMatch(goal -> goal.getGoal() instanceof HollowGatherGoal),
                            "a Bat Hollow bites on foot, or never heads back to a bait");
                    bat[0].setTarget(prey);
                })
                .thenWaitUntil(() -> {
                    boolean struck = prey.getLastHurtByMob() == bat[0] && prey.getHealth() < prey.getMaxHealth();
                    if (!struck) {
                        highest[0] = Math.max(highest[0], bat[0].getY() - prey.getY());
                    }
                    helper.assertTrue(struck, "the Bat Hollow has not struck its prey");
                })
                .thenExecute(() -> {
                    helper.assertTrue(highest[0] > BAT_HIGH, "before its dive the Bat Hollow rose only " + highest[0]);
                    helper.assertTrue(prey.hasEffect(MobEffects.BLINDNESS), "the Bat Hollow's blow did not blind its prey");
                    struckAt[0] = bat[0].getY();
                })
                .thenWaitUntil(() -> {
                    if (ShriekerTests.bladeFindsMask(bat[0], prey)) {
                        reached[0]++;
                    }
                    helper.assertTrue(bat[0].getY() > prey.getY() + BAT_HIGH, "the Bat Hollow has not climbed again");
                })
                .thenExecute(() -> {
                    helper.assertTrue(reached[0] >= BAT_REACHED, "between its blow and its climb the Bat Hollow's mask was "
                            + "in its prey's reach on " + reached[0] + " ticks");
                    bat[0].discard();
                })
                .thenSucceed();
    }

    /**
     * A Bat Hollow cut down in the air by a zanpakutō hangs there while it dissolves, and one slain by a sword falls; it is
     * saved with the world, as a common Hollow is.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aBatHollowDissolvesWhereItHangs(GameTestHelper helper) {
        helper.assertTrue(ModEntities.BAT_HOLLOW.get().canSerialize(), "a Bat Hollow is not saved with the world");
        Player purifier = HollowTests.shinigami(helper, AWARE);
        HollowTests.arm(purifier, ModItems.ASAUCHI.get());
        Player brawler = HollowTests.soulPlayer(helper, SoulState.HUMAN, AWARE);
        BatHollow purified = helper.spawn(ModEntities.BAT_HOLLOW.get(), new Vec3(4.5, 6.0, 8.5));
        BatHollow slain = helper.spawn(ModEntities.BAT_HOLLOW.get(), new Vec3(11.5, 6.0, 8.5));
        purified.setSinner(false);
        double hung = purified.getY();
        purified.hurt(helper.getLevel().damageSources().playerAttack(purifier), 1000.0F);
        slain.hurt(helper.getLevel().damageSources().playerAttack(brawler), 1000.0F);
        helper.assertTrue(purified.isPurifying() && !slain.isPurifying() && !slain.isAlive(),
                "the Asauchi did not purify its Bat Hollow, or the fist did");
        double[] drift = {0.0};
        double[] fell = {0.0};
        helper.succeedWhen(() -> {
            if (!purified.isRemoved()) {
                drift[0] = Math.max(drift[0], Math.abs(purified.getY() - hung));
            }
            if (!slain.isRemoved()) {
                fell[0] = Math.max(fell[0], hung - slain.getY());
            }
            helper.assertTrue(purified.isRemoved() && slain.isRemoved(), "a Bat Hollow is still there");
            helper.assertTrue(drift[0] < 1.0E-3 && fell[0] > 2.0,
                    "the purified one moved " + drift[0] + " and the slain one fell " + fell[0]);
        });
    }
}
