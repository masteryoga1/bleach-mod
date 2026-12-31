package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.BatHollow;
import io.github.masteryoga1.bleach.entity.BruteHollow;
import io.github.masteryoga1.bleach.entity.HollowGatherGoal;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.HollowMask;
import io.github.masteryoga1.bleach.entity.SandLizard;
import io.github.masteryoga1.bleach.entity.ScorpionHollow;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the later kinds of common Hollow, each by what sets it apart: the Bat Hollow in the air, the Brute
 * Hollow by its slam, the Scorpion Hollow and the Sand Lizard under the sand. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowVariantTests {
    /** Together, with no others: a soul another test sets free of its restraint would frighten these out of their wits. */
    private static final String BATCH = "hollow_variants";
    private static final float AWARE = 40.0F;
    /** A joined player cannot be hurt for its first 60 ticks (ServerPlayer's spawn invulnerability). */
    private static final int SPAWN_SAFE_TICKS = 61;
    /** How high over its prey's feet a Bat Hollow is out of reach of a blade, and how long its mask is in reach after. */
    private static final double BAT_HIGH = 3.0;
    private static final int BAT_REACHED = 8;

    private HollowVariantTests() {
    }

    // ---- The Bat Hollow ----

    /**
     * A Bat Hollow set on a soul that can be hurt circles over it out of reach, dives, strikes and blinds it, flutters low
     * a while with its mask where the soul's blade finds it, and climbs back up.
     */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 300)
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

    /** Two Bat Hollows dive at one soul again and again: between the times they blind it, it sees. */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 500)
    public static void batHollowsLeaveTheirPreyItsSightBetweenDives(GameTestHelper helper) {
        ServerPlayer prey = ShriekerTests.aware(helper, new Vec3(8.5, 2.0, 8.5));
        prey.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        prey.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        prey.setHealth(1000.0F);
        List<BatHollow> bats = new ArrayList<>();
        int blind = 20 * HollowLogic.onHitSeconds(HollowKind.BAT, helper.getLevel().getDifficulty());
        // The ticks since it was first blinded, those of them it was blind on, and its blindings.
        int[] seen = new int[3];
        helper.runAtTickTime(SPAWN_SAFE_TICKS, () -> {
            for (double x : new double[] {3.5, 13.5}) {
                BatHollow bat = helper.spawn(ModEntities.BAT_HOLLOW.get(), new Vec3(x, 2.0, 8.5));
                bat.setTarget(prey);
                bats.add(bat);
            }
        });
        helper.onEachTick(() -> {
            boolean now = prey.hasEffect(MobEffects.BLINDNESS);
            if (now || seen[0] > 0) {
                seen[0]++;
                seen[1] += now ? 1 : 0;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0] >= 190, "it has not been blinded, or only just: " + seen[0]);
            // One blinding in every 200 ticks, and one more for those that have only begun.
            helper.assertTrue(seen[1] * 200 <= (seen[0] + 200) * (blind + 5), "on " + seen[1] + " ticks of " + seen[0] + " it saw nothing");
            helper.assertTrue(prey.getHealth() < 980.0F, "they hardly struck it, and left it " + prey.getHealth());
            bats.forEach(BatHollow::discard);
        });
    }

    /**
     * A Bat Hollow cut down in the air by a zanpakutō hangs there while it dissolves, and one slain by a sword falls; it is
     * saved with the world, as a common Hollow is.
     */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 100)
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

    // ---- The Brute Hollow ----

    /**
     * A Brute Hollow beside a soul that can be hurt heaves its arms up for a second, then slams: the soul on the ground is
     * struck and thrown up.
     */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 200)
    public static void aBruteHollowSlamsTheGroundAndThrowsItsPrey(GameTestHelper helper) {
        ServerPlayer prey = ShriekerTests.aware(helper, new Vec3(8.5, 2.0, 8.5));
        BruteHollow[] brute = new BruteHollow[1];
        int[] up = {0};
        helper.startSequence()
                .thenExecuteAfter(SPAWN_SAFE_TICKS, () -> {
                    brute[0] = helper.spawn(ModEntities.BRUTE_HOLLOW.get(), new Vec3(8.5, 2.0, 5.7));
                    brute[0].setTarget(prey);
                })
                .thenWaitUntil(() -> {
                    if (brute[0].armsRaised()) {
                        up[0]++;
                        helper.assertTrue(prey.getHealth() >= prey.getMaxHealth(), "struck before the arms came down");
                    }
                    helper.assertTrue(prey.getHealth() < prey.getMaxHealth(), "the Brute Hollow has not struck its prey");
                })
                .thenExecute(() -> {
                    helper.assertTrue(up[0] >= BruteHollow.WIND_UP_TICKS - 2,
                            "the Brute Hollow's arms were up for only " + up[0] + " ticks");
                    helper.assertTrue(prey.getDeltaMovement().y > 0.4, "the slam threw its prey at " + prey.getDeltaMovement());
                    helper.assertFalse(brute[0].armsRaised(), "the Brute Hollow's arms are still up");
                    brute[0].discard();
                })
                .thenSucceed();
    }

    /** In a Hollow player's jaws a Bat Hollow hangs where it was caught, whatever way it was going. */
    @GameTest(template = "field", batch = BATCH)
    public static void aSeizedBatHollowHangsStill(GameTestHelper helper) {
        BatHollow bat = helper.spawn(ModEntities.BAT_HOLLOW.get(), 8, 5, 8);
        Vec3 at = bat.position();
        bat.setDeltaMovement(0.3, 0.4, 0.2);
        bat.setSwooping(true);
        bat.seize(helper.getLevel().getGameTime() + 40L);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(bat.position().distanceTo(at) < 0.1 && !bat.isSwooping(), "seized, it went on from " + at + " to "
                    + bat.position());
            helper.succeed();
        });
    }

    /**
     * Who a slam finds: a soul on the ground about it, not one in the air over the blow, one further off or behind a wall,
     * another Hollow or a beast it does not hunt; and a blow to its mask while its arms are up breaks the slam off.
     */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 200)
    public static void aSlamIsJumpedBackedAwayFromOrBroken(GameTestHelper helper) {
        ServerPlayer near = ShriekerTests.aware(helper, new Vec3(8.5, 2.0, 10.5));
        ServerPlayer leaping = ShriekerTests.aware(helper, new Vec3(10.5, 2.0, 8.5));
        ServerPlayer away = ShriekerTests.aware(helper, new Vec3(1.5, 2.0, 1.5));
        ServerPlayer walled = ShriekerTests.aware(helper, new Vec3(5.6, 2.0, 11.4));
        for (int y = 2; y < 6; y++) {
            helper.setBlock(6, y, 10, Blocks.STONE);
        }
        BruteHollow brute = helper.spawnWithNoFreeWill(ModEntities.BRUTE_HOLLOW.get(), 8, 2, 8);
        SpiderHollow spider = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 6, 2, 8);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 8, 2, 6);
        helper.runAfterDelay(SPAWN_SAFE_TICKS, () -> {
            leaping.moveTo(helper.absoluteVec(new Vec3(10.5, 3.2, 8.5)));
            int struck = brute.slam();
            helper.assertTrue(struck == 1 && near.getHealth() < near.getMaxHealth(), "the slam struck " + struck);
            helper.assertTrue(leaping.getHealth() >= leaping.getMaxHealth() && away.getHealth() >= away.getMaxHealth()
                            && walled.getHealth() >= walled.getMaxHealth()
                            && spider.getHealth() >= spider.getMaxHealth() && cow.getHealth() >= cow.getMaxHealth(),
                    "the slam struck one it should not");

            ShriekerTests.faceSouth(brute);
            brute.windUp();
            Player front = HollowTests.soulPlayer(helper, SoulState.HUMAN, 100.0F);
            front.moveTo(brute.position().add(0.0, 0.0, 2.8));
            front.lookAt(EntityAnchorArgument.Anchor.EYES, HollowMask.maskCenter(brute));
            helper.assertTrue(ShriekerTests.bladeFindsMask(brute, front), "a Brute Hollow's mask is out of reach");
            brute.hurt(helper.getLevel().damageSources().playerAttack(front), 4.0F);
            helper.assertTrue(brute.isMaskCracked() && !brute.armsRaised(), "a blow to the mask did not break the slam off");
            brute.discard();
            spider.discard();
            cow.discard();
            helper.succeed();
        });
    }

    // ---- The Scorpion Hollow ----

    /** Lays white sand in the floor between these corners till the test ends, on stone so that it cannot fall. */
    private static void sand(GameTestHelper helper, int x0, int z0, int x1, int z1) {
        SekkisekiTests.Restore restore = SekkisekiTests.Restore.on(helper);
        restore.fill(x0, 0, z0, x1, 0, z1, Blocks.STONE);
        restore.fill(x0, 1, z0, x1, 1, z1, ModBlocks.WHITE_SAND.get());
    }

    /**
     * On white sand with nobody about, a Scorpion Hollow buries itself: a low thing to strike, its mask out of reach. A
     * soul that walks up to it is stung, poisoned and thrown up as it bursts out, whole again; on bare stone it never digs.
     */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 400)
    public static void aScorpionHollowLiesInWaitUnderTheSand(GameTestHelper helper) {
        // Sand from wall to wall, as on the dunes, for it strolls a while before it digs; but one block of stone.
        sand(helper, 0, 0, 15, 15);
        helper.setBlock(12, 1, 4, Blocks.STONE);
        ServerPlayer prey = ShriekerTests.aware(helper, new Vec3(14.5, 2.0, 14.5));
        prey.setGameMode(GameType.CREATIVE);
        ScorpionHollow scorpion = helper.spawn(ModEntities.SCORPION_HOLLOW.get(), new Vec3(5.0, 2.0, 5.0));
        ScorpionHollow onStone = helper.spawnWithNoFreeWill(ModEntities.SCORPION_HOLLOW.get(), 12, 2, 4);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(scorpion.isBuried(), "the Scorpion Hollow has not buried itself"))
                // Till its prey can be hurt.
                .thenIdle(SPAWN_SAFE_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(scorpion.getBbHeight() < 0.5F, "buried, it stands " + scorpion.getBbHeight());
                    Vec3 mask = HollowMask.maskCenter(scorpion);
                    helper.assertFalse(HollowMask.struck(scorpion, mask.add(0.0, 0.0, 1.0), mask, HollowMask.MELEE_INFLATE),
                            "a mask under the sand was struck");
                    helper.assertTrue(scorpion.onSand() && !onStone.onSand(), "stone is dug as sand, or sand is not");
                    prey.setGameMode(GameType.SURVIVAL);
                    // Two blocks from wherever it lies, towards the middle of the field.
                    Vec3 lies = scorpion.position(), middle = helper.absoluteVec(new Vec3(8.0, 2.0, 8.5));
                    prey.moveTo(lies.add(middle.subtract(lies).multiply(1.0, 0.0, 1.0).normalize().scale(2.0)));
                })
                .thenWaitUntil(() -> helper.assertTrue(prey.hasEffect(MobEffects.POISON), "the prey was not stung"))
                .thenExecute(() -> {
                    helper.assertFalse(scorpion.isBuried(), "the Scorpion Hollow stung from under the sand");
                    helper.assertTrue(scorpion.getBbHeight() > 0.9F, "out, it stands " + scorpion.getBbHeight());
                    helper.assertTrue(prey.getDeltaMovement().y > 0.3, "the sting threw its prey at " + prey.getDeltaMovement());
                    scorpion.discard();
                    onStone.discard();
                })
                .thenSucceed();
    }

    /** One that kneels to a leader comes out of the sand, and digs itself in no more: it has somebody to follow. */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 400)
    public static void aScorpionHollowOfAPackLiesInWaitForNobody(GameTestHelper helper) {
        sand(helper, 0, 0, 15, 15);
        ScorpionHollow scorpion = helper.spawn(ModEntities.SCORPION_HOLLOW.get(), new Vec3(8.0, 2.0, 8.0));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(scorpion.isBuried(), "the Scorpion Hollow has not buried itself"))
                .thenExecute(() -> scorpion.setPackOf(new UUID(5L, 6L)))
                .thenExecuteAfter(4, () -> helper.assertFalse(scorpion.isBuried(), "it stays under the sand"))
                .thenExecuteAfter(100, () -> helper.assertTrue(scorpion.packOf() != null && !scorpion.isBuried(), "it has dug itself in again"))
                .thenExecute(scorpion::discard).thenSucceed();
    }

    /** A blow brings a buried Scorpion Hollow out, and so does its sand being dug away; it comes through no tear by chance. */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 100)
    public static void aBlowBringsAScorpionHollowOut(GameTestHelper helper) {
        helper.assertTrue(HollowKind.SCORPION.arrivalWeight == 0, "a Scorpion Hollow comes by chance");
        sand(helper, 3, 3, 12, 6);
        ScorpionHollow struck = helper.spawnWithNoFreeWill(ModEntities.SCORPION_HOLLOW.get(), 5, 2, 5);
        ScorpionHollow dug = helper.spawnWithNoFreeWill(ModEntities.SCORPION_HOLLOW.get(), 10, 2, 5);
        Player foe = HollowTests.soulPlayer(helper, SoulState.HUMAN, AWARE);
        helper.runAfterDelay(5, () -> {
            struck.bury();
            dug.bury();
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(struck.isBuried() && dug.isBuried(), "on sand they did not stay buried");
                struck.hurt(helper.getLevel().damageSources().playerAttack(foe), 2.0F);
                helper.assertTrue(!struck.isBuried() && struck.getHealth() < struck.getMaxHealth(), "a blow did not bring it out");
                helper.getLevel().setBlockAndUpdate(dug.blockPosition().below(), Blocks.STONE.defaultBlockState());
                helper.runAfterDelay(3, () -> {
                    helper.assertFalse(dug.isBuried(), "one lies buried in stone");
                    struck.discard();
                    dug.discard();
                    helper.succeed();
                });
            });
        });
    }

    // ---- The Sand Lizard Hollow ----

    /**
     * A Sand Lizard dives into the sand as a soul comes near and bolts as that soul all but treads on it, hunting nobody;
     * where there is no sand it runs. A Hollow may swallow a hale one, and quickly, where a hale Spider is no meal yet.
     */
    @GameTest(template = "field", batch = BATCH, timeoutTicks = 300)
    public static void aSandLizardHidesBoltsAndIsSwallowedWhole(GameTestHelper helper) {
        sand(helper, 1, 1, 14, 14);
        SandLizard lizard = helper.spawn(ModEntities.SAND_LIZARD.get(), new Vec3(8.0, 2.0, 8.0));
        ServerPlayer soul = ShriekerTests.aware(helper, new Vec3(8.0, 2.0, 3.0));
        SpiderHollow spider = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 13, 2, 13);
        helper.assertTrue(DevourLogic.weakEnough(lizard) && !DevourLogic.weakEnough(spider)
                        && DevourLogic.holdTicks(lizard) < DevourLogic.holdTicks(spider),
                "a hale lizard cannot be swallowed whole, or a hale Spider can");
        Vec3[] hid = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(lizard.isBuried(), "the lizard has not hidden"))
                .thenExecute(() -> {
                    helper.assertTrue(lizard.getBbHeight() < 0.3F, "hidden, it stands " + lizard.getBbHeight());
                    lizard.setTarget(soul);
                    helper.assertFalse(lizard.canAttack(soul), "a lizard would fight a soul");
                    hid[0] = lizard.position();
                    soul.moveTo(lizard.position().add(1.0, 0.0, 0.0));
                })
                .thenWaitUntil(() -> helper.assertTrue(!lizard.isBuried() && lizard.position().distanceTo(hid[0]) > 3.0,
                        "the lizard has not bolted"))
                .thenExecute(() -> {
                    lizard.discard();
                    spider.discard();
                })
                .thenSucceed();
    }
}
