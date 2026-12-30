package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullHollowRecord;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for a Visored's Hollow whole ({@link FullHollow}): the blow that brings it out by itself, what it then does and
 * how it goes, the second fight in Jinzen, calling it once it is won, what it gives and costs, and its saved record. As in
 * {@link VisoredTests}, the players are mocks that never tick, so {@link VisoredEvents#tick} is called with the time it
 * needs, and whatever a test begins is ended within its first tick.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullHollowTests {
    private static final long NEVER = ShinigamiProgress.NEVER;
    private static final int LOOK = HollowPlayerLogic.LOOK_FULL_HOLLOW;

    private FullHollowTests() {
    }

    // ---- Helpers ----

    /** A Visored of 1000 reiryoku, its mask off, whose masks have been worn as long as the whole Hollow asks. */
    private static Player ripe(GameTestHelper helper) {
        Player player = VisoredHoldTests.visored(helper, 1000.0F, FullHollow.ticksNeeded());
        helper.assertTrue(FullHollow.ripe(SoulLogic.get(player)), "masks worn long enough are not enough");
        return player;
    }

    /** One that has won it. */
    private static Player winner(GameTestHelper helper) {
        Player player = ripe(helper);
        FullHollow.win(player, SoulLogic.get(player));
        SoulLogic.get(player).setReiryoku(SoulLogic.get(player).maxReiryoku());
        return player;
    }

    private static DamageSource blow(GameTestHelper helper) {
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 1, 1);
        return helper.getLevel().damageSources().mobAttack(zombie);
    }

    private static void hit(Player player, DamageSource blow, float damage) {
        player.invulnerableTime = 0;
        player.hurt(blow, damage);
    }

    private static boolean looksWhole(GameTestHelper helper, Player player) {
        return (HollowPlayerLogic.hollowLook(SoulLogic.get(player), HollowPlayerTests.now(helper)) & LOOK) != 0;
    }

    private static void end(GameTestHelper helper, Player... players) {
        for (Player player : players) {
            VisoredEvents.endAll(player, SoulLogic.get(player), HollowPlayerTests.now(helper));
        }
    }

    /** Nothing of it is left on this body: no form, no mask, no takeover, and none of its strength. */
    private static void assertGone(GameTestHelper helper, Player player, String what) {
        SoulData data = SoulLogic.get(player);
        helper.assertFalse(FullHollow.in(data) || VisoredLogic.isMasked(data) || VisoredLogic.takenOver(data)
                || looksWhole(helper, player), what + " left something of it");
        HollowPlayerTests.assertClose(helper, player.getMaxHealth(), 20.0, "the maximum health after " + what);
        HollowPlayerTests.assertClose(helper, player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0,
                "the knockback resistance after " + what);
        helper.assertTrue(HollowPlayerTests.modifier(player, Attributes.MOVEMENT_SPEED, VisoredLogic.MASK_SPEED_ID) == null
                && HollowPlayerTests.modifier(player, Attributes.ATTACK_DAMAGE, VisoredLogic.MASK_DAMAGE_ID) == null
                && HollowPlayerTests.modifier(player, Attributes.STEP_HEIGHT, FullHollow.STEP_ID) == null,
                what + " left some of its body");
    }

    // ---- It comes by itself ----

    @GameTest(template = "empty")
    public static void theLastBlowBringsItOut(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player player = ripe(helper);
        SoulData data = SoulLogic.get(player);
        DamageSource blow = blow(helper);
        // A blow that leaves it most of its health does its harm and brings nothing.
        hit(player, blow, 5.0F);
        helper.assertTrue(player.getHealth() < 20.0F && !FullHollow.in(data), "a light blow left " + player.getHealth());
        hit(player, blow, 10_000.0F);
        helper.assertTrue(player.isAlive() && FullHollow.wild(data) && VisoredLogic.isMasked(data)
                && VisoredLogic.takenOver(data), "the last blow brought nothing, and left " + player.getHealth());
        HollowPlayerTests.assertClose(helper, player.getMaxHealth(), 40.0, "the maximum health it gives");
        HollowPlayerTests.assertClose(helper, player.getHealth(), 40.0, "the health it came with");
        HollowPlayerTests.assertClose(helper, VisoredLogic.reiatsuFactor(data), 2.5, "what it weighs");
        HollowPlayerTests.assertClose(helper, VisoredLogic.maskDrainPerTick(data), 0.0, "what it drains by itself");
        helper.assertTrue(looksWhole(helper, player), "its look does not say so");
        FullHollowRecord record = FullHollow.record(data);
        helper.assertTrue(record.stirred() && !record.won() && !FullHollow.duelReady(data, now)
                && FullHollow.duelReady(data, now + 6_000L), "after it came its record is " + record);
        // No blow kills it, and none shatters its mask.
        hit(player, blow, 10_000.0F);
        helper.assertTrue(player.isAlive() && FullHollow.wild(data), "a second blow ended it");
        // Its time up, it goes, with the mask and the hold.
        VisoredEvents.tick(player, data, now + 299L);
        helper.assertTrue(FullHollow.wild(data), "it went a tick early");
        VisoredEvents.tick(player, data, now + 300L);
        assertGone(helper, player, "its time up");
        // Only once: the next last blow is the last.
        hit(player, blow, 10_000.0F);
        helper.assertFalse(player.isAlive(), "it was spared twice");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingComesBeforeItsTime(GameTestHelper helper) {
        DamageSource blow = blow(helper);
        Player early = VisoredHoldTests.visored(helper, 1000.0F, FullHollow.ticksNeeded() - 1L);
        hit(early, blow, 10_000.0F);
        helper.assertTrue(!early.isAlive() && !FullHollow.record(SoulLogic.get(early)).stirred(), "it came too early");
        // What comes from no one, or ends all, brings nothing.
        Player burnt = ripe(helper), killed = ripe(helper);
        hit(burnt, burnt.damageSources().lava(), 10_000.0F);
        killed.kill();
        helper.assertFalse(burnt.isAlive() || killed.isAlive(), "lava or /kill brought it out");
        // Turned off, it never comes.
        Player off = ripe(helper);
        BleachConfig.FULL_HOLLOW_ENABLED.set(false);
        try {
            hit(off, blow, 10_000.0F);
        } finally {
            BleachConfig.FULL_HOLLOW_ENABLED.set(true);
        }
        helper.assertFalse(off.isAlive(), "turned off, it came");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyWayItGoes(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player torn = ripe(helper), pinned = ripe(helper), removed = ripe(helper), left = ripe(helper);
        for (Player player : new Player[] {torn, pinned, removed, left}) {
            helper.assertTrue(FullHollow.wake(player, SoulLogic.get(player), now), "it did not come out");
            helper.assertFalse(FullHollow.wake(player, SoulLogic.get(player), now), "it came out twice");
        }
        VisoredEvents.onMaskKey(torn, SoulLogic.get(torn), now + 40L);
        assertGone(helper, torn, "the Hollow Mask key");
        VisoredEvents.endTakeover(pinned, SoulLogic.get(pinned), VisoredEvents.TakeoverEnd.PINNED, now + 40L);
        assertGone(helper, pinned, "a Bakudō");
        VisoredEvents.endMask(removed, SoulLogic.get(removed), VisoredEvents.MaskEnd.REMOVED, now + 40L);
        assertGone(helper, removed, "the mask gone");
        VisoredEvents.endAll(left, SoulLogic.get(left), now + 40L);
        assertGone(helper, left, "logging out");
        helper.succeed();
    }

    /** Where nothing may seize the body, the blow falls as it is, and the mask and its wait are left alone. */
    @GameTest(template = "empty")
    public static void whereItMayNotComeTheMaskIsLeftAlone(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player player = ripe(helper);
        SoulData data = SoulLogic.get(player);
        // The Hollow holds the body already, and the mask it came behind has crumbled.
        VisoredEvents.putOnMask(player, data, now, true);
        helper.assertTrue(VisoredEvents.startTakeover(player, data, true, now), "the Hollow did not seize the body");
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.CRUMBLED, now);
        ShinigamiProgress.Visored before = VisoredLogic.record(data);
        helper.assertFalse(FullHollow.wake(player, data, now + 1L), "it seized a body already held");
        helper.assertTrue(VisoredLogic.record(data).equals(before), "the refusal left " + VisoredLogic.record(data));
        VisoredEvents.endTakeover(player, data, VisoredEvents.TakeoverEnd.REMOVED, now);
        // By itself it sweeps at nobody; under its host's hand a blade sweeps as ever.
        helper.assertTrue(sweeps(player), "no sweep before it came");
        helper.assertTrue(FullHollow.wake(player, data, now), "it did not come out");
        helper.assertFalse(sweeps(player), "by itself it swept");
        end(helper, player);
        helper.succeed();
    }

    private static boolean sweeps(Player player) {
        return NeoForge.EVENT_BUS.post(new SweepAttackEvent(player, player, true)).isSweeping();
    }

    /** One cut off with no end of its own still has its wait, and the mask it came over is waited for in full. */
    @GameTest(template = "empty")
    public static void noWaitIsDodged(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player player = winner(helper);
        SoulData data = SoulLogic.get(player);
        VisoredEvents.putOnMask(player, data, now, true);
        // The mask has been on for 60 seconds as it comes out over it.
        long called = now + 1_200L;
        VisoredLogic.setRecord(data, VisoredLogic.record(data).withMaskEndsAt(now + 3_600L));
        helper.assertTrue(FullHollow.press(player, data, called) == FullHollow.Result.CALLED, "it did not answer");
        helper.assertTrue(FullHollow.record(data).readyAt() == called + 400L + 6_000L,
                "called, its wait runs to " + (FullHollow.record(data).readyAt() - called));
        VisoredEvents.onMaskKey(player, data, called + 20L);
        helper.assertTrue(FullHollow.record(data).readyAt() == called + 20L + 6_000L, "ended, its wait runs to "
                + (FullHollow.record(data).readyAt() - called));
        long wait = VisoredLogic.record(data).maskReadyAt() - called - 20L;
        helper.assertTrue(wait == 1_220L, "the mask's wait after 61 s worn is " + wait);
        end(helper, player);
        helper.succeed();
    }

    /** By itself it strikes who fights its host, and no one else. */
    @GameTest(template = "empty")
    public static void itStrikesWhoFightsItsHost(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player player = ripe(helper);
        SoulData data = SoulLogic.get(player);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        Zombie foe = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 1, 2);
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 2, 1, 1);
        foe.setTarget(player);
        helper.assertTrue(FullHollow.wake(player, data, now), "it did not come out");
        for (int i = 1; i < FullHollow.STRIKE_TICKS; i++) {
            VisoredEvents.tick(player, data, now + i);
        }
        HollowPlayerTests.assertClose(helper, foe.getHealth(), foe.getMaxHealth(), "a foe before its first blow");
        VisoredEvents.tick(player, data, now + FullHollow.STRIKE_TICKS);
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "it left its host's foe alone");
        HollowPlayerTests.assertClose(helper, villager.getHealth(), villager.getMaxHealth(), "a villager beside it");
        end(helper, player);
        helper.succeed();
    }

    // ---- The second fight ----

    @GameTest(template = "field")
    public static void beatenWholeItAnswers(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player host = ripe(helper);
        SoulData data = SoulLogic.get(host);
        VisoredEvents.DuelStart start = VisoredEvents.beginDuel(host, data, now, true);
        helper.assertTrue(start == VisoredEvents.DuelStart.SUBDUED, "before it stirred, a fight for it gave " + start);
        FullHollow.wake(host, data, now);
        VisoredEvents.endMask(host, data, VisoredEvents.MaskEnd.TAKEN_OFF, now);
        long then = now + 6_000L;
        helper.assertFalse(VisoredLogic.duelReady(data, then - 1L), "it could be fought a tick early");
        helper.assertTrue(VisoredLogic.duelReady(data, then), "it could not be fought once it had stirred");
        if (HollowPlayerTests.peaceful(helper)) {
            helper.succeed();
            return;
        }
        VisoredEvents.putOnMask(host, data, then, true);
        try {
            start = VisoredEvents.beginDuel(host, data, then, false);
            InnerHollow hollow = VisoredEvents.duelOf(host.getUUID());
            helper.assertTrue(start == VisoredEvents.DuelStart.STARTED && hollow != null && hollow.isWhole(),
                    "it did not come out whole: " + start);
            float reiryoku = data.maxReiryoku();
            HollowPlayerTests.assertClose(helper, hollow.getHealth(), VisoredLogic.hollowHealth(reiryoku) * 1.75, "its health");
            HollowPlayerTests.assertClose(helper, hollow.getAttributeValue(Attributes.ATTACK_DAMAGE),
                    VisoredLogic.hollowBlow(reiryoku) * 1.25, "its blow");
            helper.assertFalse(VisoredLogic.isMasked(data), "its host kept the mask");
            VisoredEvents.MaskStart mask = VisoredEvents.putOnMask(host, data, then, true);
            helper.assertTrue(mask == VisoredEvents.MaskStart.FIGHTING, "a mask called in the fight gave " + mask);
            helper.assertFalse(VisoredLogic.duelReady(data, then + 1L), "mid-fight it reads as ready");
            // Lost: counted on its own record, put off, and its host is weak but still a Visored.
            VisoredEvents.endDuel(host, data, VisoredEvents.DuelEnd.LOSS, then);
            FullHollowRecord lost = FullHollow.record(data);
            helper.assertTrue(lost.losses() == 1 && !lost.won() && VisoredLogic.record(data).losses() == 0
                    && lost.duelReadyAt() == then + VisoredLogic.retryTicks() && VisoredLogic.isVisored(data),
                    "a loss left " + VisoredLogic.record(data));
            long again = lost.duelReadyAt();
            VisoredEvents.beginDuel(host, data, again, false);
            VisoredEvents.endDuel(host, data, VisoredEvents.DuelEnd.WIN, again);
            HollowPlayerTests.assertClose(helper, data.maxReiryoku(), reiryoku * 1.1, "the strength the win gave");
            helper.assertTrue(FullHollow.won(data) && !VisoredLogic.duelReady(data, again + 100_000L),
                    "the win left " + FullHollow.record(data));
        } finally {
            end(helper, host);
        }
        helper.succeed();
    }

    /** Whole, it steps behind its host and fires a Cero at one that keeps away; both only at its host. */
    @GameTest(template = "field")
    public static void wholeItStepsBehindAndFires(GameTestHelper helper) {
        if (HollowPlayerTests.peaceful(helper)) {
            helper.succeed();
            return;
        }
        long now = HollowPlayerTests.now(helper);
        Player host = ripe(helper);
        SoulData data = SoulLogic.get(host);
        FullHollow.wake(host, data, now);
        VisoredEvents.endMask(host, data, VisoredEvents.MaskEnd.TAKEN_OFF, now);
        try {
            VisoredEvents.beginDuel(host, data, now, true);
            InnerHollow hollow = VisoredEvents.duelOf(host.getUUID());
            helper.assertTrue(hollow != null && hollow.isWhole(), "it did not come out whole");
            boolean behind = false;
            boolean fired = false;
            Vec3 back = Vec3.directionFromRotation(0.0F, host.getYRot() + 180.0F);
            for (int i = 0; i < 400 && !(behind && fired); i++) {
                Vec3 before = hollow.position();
                // Its blows would win it the fight first.
                host.setHealth(host.getMaxHealth());
                hollow.tick();
                helper.assertFalse(hollow.isRemoved(), "it went after " + i + " ticks");
                Vec3 from = hollow.position().subtract(host.position());
                // It walks right up to a mock host, which pushes nothing away.
                behind |= hollow.position().distanceTo(before) > 0.9 && from.dot(back) > 0.9 && from.length() < 2.5;
                if (behind) {
                    // Kept at arm's length after that, so it has to fire.
                    Vec3 away = host.position().add(back.scale(-6.0));
                    hollow.setPos(away);
                }
                fired |= !helper.getLevel().getEntitiesOfClass(CeroBeam.class, hollow.getBoundingBox().inflate(3.0)).isEmpty();
            }
            helper.assertTrue(behind, "it never stepped behind its host");
            helper.assertTrue(fired, "it never fired a Cero");
            Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
            helper.assertTrue(CeroBeam.mayStrike(hollow, host) && !CeroBeam.mayStrike(hollow, zombie),
                    "its Cero does not know its host from another");
        } finally {
            helper.getLevel().getEntitiesOfClass(CeroBeam.class, host.getBoundingBox().inflate(16.0)).forEach(CeroBeam::discard);
            end(helper, host);
        }
        helper.succeed();
    }

    // ---- Calling it ----

    @GameTest(template = "empty")
    public static void wonItIsCalledAtAPrice(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player sleeper = ripe(helper);
        helper.assertTrue(FullHollow.press(sleeper, SoulLogic.get(sleeper), now) == FullHollow.Result.ASLEEP,
                "one that has not won it called it");
        Player player = winner(helper);
        SoulData data = SoulLogic.get(player);
        data.setReiryoku(400.0F);
        FullHollow.Result weak = FullHollow.press(player, data, now);
        helper.assertTrue(weak == FullHollow.Result.TOO_WEAK && !VisoredLogic.isMasked(data), "too weak, it gave " + weak);
        data.setReiryoku(1100.0F);
        float plainDrain;
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        FullHollow.Result result = FullHollow.press(player, data, now);
        helper.assertTrue(result == FullHollow.Result.CALLED && FullHollow.in(data) && !FullHollow.wild(data)
                && VisoredLogic.isMasked(data) && !VisoredLogic.takenOver(data), "calling it gave " + result);
        HollowPlayerTests.assertClose(helper, data.reiryoku(), 880.0, "the reiryoku after its price");
        HollowPlayerTests.assertClose(helper, player.getMaxHealth(), 40.0, "the maximum health it gives");
        HollowPlayerTests.assertClose(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 1.4, "its pace");
        HollowPlayerTests.assertClose(helper, HollowPlayerTests.modifier(player, Attributes.ATTACK_DAMAGE,
                VisoredLogic.MASK_DAMAGE_ID).amount(), 1.0, "what it adds to each blow");
        HollowPlayerTests.assertClose(helper, player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.5, "its stand");
        helper.assertTrue(looksWhole(helper, player), "its look does not say so");
        float drain = VisoredLogic.maskDrainPerTick(data);
        // Black Getsuga or not, it never takes the body of one that has won it.
        helper.assertFalse(VisoredLogic.losesControl(data, 1.0F, 40.0F, now), "it would lose control");
        // It heals by itself, a second at a time.
        player.setHealth(10.0F);
        VisoredEvents.tick(player, data, now + 20L);
        HollowPlayerTests.assertClose(helper, player.getHealth(), 11.2, "the health after a second of it");
        // Its first time lasts 20 seconds, and it goes with the mask, winded; then it rests for five minutes.
        VisoredEvents.tick(player, data, now + 399L);
        helper.assertTrue(FullHollow.in(data), "it went a tick early");
        VisoredEvents.tick(player, data, now + 400L);
        assertGone(helper, player, "its time up");
        helper.assertTrue(FullHollow.record(data).wornTicks() == 400L, "it was worn " + FullHollow.record(data));
        VisoredEvents.putOnMask(player, data, now + 400L, true);
        plainDrain = VisoredLogic.maskDrainPerTick(data);
        HollowPlayerTests.assertClose(helper, drain, plainDrain * 3.0, "what it drains");
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.REMOVED, now + 400L);
        data.setReiryoku(1100.0F);
        helper.assertTrue(FullHollow.press(player, data, now + 6_399L) == FullHollow.Result.COOLDOWN,
                "it came again before its rest was over");
        helper.assertTrue(FullHollow.press(player, data, now + 6_400L) == FullHollow.Result.CALLED,
                "it did not come after its rest");
        end(helper, player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itComesOverAMaskThatIsOn(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player player = winner(helper);
        SoulData data = SoulLogic.get(player);
        VisoredEvents.putOnMask(player, data, now, true);
        VisoredEvents.noteMaskBlow(player, data, 3.5F, now);
        long worn = VisoredLogic.record(data).maskTrainedTicks();
        helper.assertTrue(FullHollow.press(player, data, now + 60L) == FullHollow.Result.CALLED, "it did not come over the mask");
        ShinigamiProgress.Visored record = VisoredLogic.record(data);
        helper.assertTrue(record.maskTrainedTicks() == worn + 60L && record.maskEndsAt() == now + 60L + 400L
                && !VisoredLogic.maskCracked(data), "over a cracked mask worn 3 seconds its record is " + record);
        helper.assertTrue(FullHollow.press(player, data, now + 61L) == FullHollow.Result.ALREADY, "it came twice");
        // The key again takes it off, mask and all.
        VisoredEvents.onMaskKey(player, data, now + 100L);
        assertGone(helper, player, "the key");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void enoughBlowsBreakAHorn(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player player = winner(helper);
        SoulData data = SoulLogic.get(player);
        FullHollow.enter(player, data, now);
        VisoredEvents.noteMaskBlow(player, data, 39.0F, now);
        helper.assertTrue(FullHollow.in(data) && VisoredLogic.maskCracked(data), "39 of 40 health broke it, or did not crack it");
        VisoredEvents.noteMaskBlow(player, data, 1.5F, now);
        assertGone(helper, player, "a horn broken");
        helper.assertTrue(FullHollow.record(data).readyAt() == now + 6_000L, "after that it rests until "
                + FullHollow.record(data).readyAt());
        helper.succeed();
    }

    // ---- The numbers and the record ----

    @GameTest(template = "empty")
    public static void itLastsLongerTheMoreItIsWorn(GameTestHelper helper) {
        helper.assertTrue(FullHollow.durationTicks(0L) == 400L && FullHollow.durationTicks(1_200L) == 500L
                && FullHollow.durationTicks(14L * 1_200L) == 1_800L && FullHollow.durationTicks(1_000_000L) == 1_800L,
                "it lasts " + FullHollow.durationTicks(0L) + ", " + FullHollow.durationTicks(1_200L) + ", "
                        + FullHollow.durationTicks(14L * 1_200L) + " ticks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theRecordIsKept(GameTestHelper helper) {
        FullHollowRecord full = new FullHollowRecord(true, true, 2, 5_000L, 700L, 9_000L);
        ShinigamiProgress.Visored record = ShinigamiProgress.Visored.NONE.withSubduedAt(4L).withFull(full);
        CompoundTag tag = (CompoundTag) ShinigamiProgress.Visored.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow();
        helper.assertTrue(record.equals(ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow()),
                "the record came back changed from " + tag);
        // A save from before it, or with something else there, has none of it.
        tag.remove("full");
        helper.assertTrue(ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().full()
                .equals(FullHollowRecord.NONE), "an old save has some of it");
        tag.putString("full", "horns");
        helper.assertTrue(ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().full()
                .equals(FullHollowRecord.NONE), "a broken save has some of it");
        // One kept from a world whose clock ran ahead waits no longer than it would here.
        ShinigamiProgress.Visored ahead = record.withFull(full.withDuelReadyAt(1_000_000L).withReadyAt(1_000_000L));
        FullHollowRecord here = VisoredLogic.normalise(ahead, 100L).full();
        helper.assertTrue(here.readyAt() == 6_100L && here.duelReadyAt() <= 100L + Math.max(6_000L, VisoredLogic.retryTicks()),
                "its waits here are " + here);
        helper.assertTrue(NEVER == FullHollowRecord.NONE.readyAt(), "it waits before it was ever called");
        helper.succeed();
    }
}
