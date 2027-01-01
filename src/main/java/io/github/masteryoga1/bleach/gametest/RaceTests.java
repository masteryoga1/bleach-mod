package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.race.RaceMedal;
import io.github.masteryoga1.bleach.race.RacePlan;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.race.RaceScores;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.RacePage;
import io.github.masteryoga1.bleach.soul.RaceStep;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the ring races ({@link Race}): that the tracks can be run, that the rings count in their turn, that all kinds of soul are alike, and that it costs nothing. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RaceTests {
    private RaceTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper, double x, SoulState state) {
        ServerPlayer soul = FriendsTests.soul(helper, x, 4.5);
        SoulData data = ShinigamiTests.soul(state, 300.0F);
        soul.setData(SoulAttachments.SOUL, data);
        data.setReiryoku(data.maxReiryoku());
        return soul;
    }

    /** Where the feet of one are that is so far along the way through this ring, before or behind its middle. */
    private static Vec3 by(RaceTrack.Ring ring, double far) {
        return ring.middle().add(ring.way().scale(far)).subtract(0.0, 0.9, 0.0);
    }

    private static void to(ServerPlayer soul, Vec3 at) {
        soul.teleportTo(at.x, at.y, at.z);
    }

    /** One that is taken through one ring each two ticks, once its race goes on; true when it has no more to do. */
    private static BooleanSupplier runner(ServerPlayer soul, int rings) {
        boolean[] before = {true};
        return () -> {
            Race race = Race.of(soul);
            if (race == null || !race.running() || race.passed(soul) >= rings || race.time(soul) >= 0) {
                return race != null && race.running();
            }
            to(soul, by(race.track().next(race.passed(soul)), before[0] ? -1.0 : 1.0));
            before[0] = !before[0];
            return false;
        };
    }

    /** Each track can be run: its rings are free and big enough, one can stand where one starts and is set down again, no block is out of the world, and no way is too far. */
    @GameTest(template = "field")
    public static void theTracksAreWhole(GameTestHelper helper) {
        for (RaceTrack track : RaceTrack.values()) {
            RacePlan plan = track.plan();
            List<RaceTrack.Ring> rings = track.rings();
            helper.assertTrue(rings.size() >= 10 && track.length() == RaceTrack.LAPS * rings.size() && plan.chunks().size() < 160, track + " has " + rings.size() + " rings in " + plan.chunks().size() + " chunks");
            for (int i = 0; i < rings.size(); i++) {
                RaceTrack.Ring ring = rings.get(i), before = rings.get((i + rings.size() - 1) % rings.size());
                String name = track + " ring " + i;
                helper.assertTrue(Math.abs(ring.way().length() - 1.0) < 1.0E-6 && RaceTrack.isFar(ring.middle().z), name + " has no way through");
                // Those before and behind its middle, and a body's width about it.
                for (double far = -1.0; far <= 1.0; far += 0.5) {
                    for (double up = -1.0; up <= 1.0; up += 0.5) {
                        BlockPos at = BlockPos.containing(ring.middle().add(ring.way().scale(far)).add(0.0, up, 0.0));
                        helper.assertTrue(plan.at(at).isAir(), name + " is stopped up by " + plan.at(at) + " at " + at);
                    }
                }
                helper.assertTrue(Math.abs(ring.crossed(by(ring, -1.0), by(ring, 1.0)) - 0.5) < 1.0E-6 && Math.abs(ring.crossed(by(ring, 1.0), by(ring, -3.0)) - 0.25) < 1.0E-6, name + " does not count");
                Vec3 beside = new Vec3(-ring.way().z, 0.0, ring.way().x).normalize().scale(ring.wide() + 0.5);
                helper.assertTrue(ring.crossed(by(ring, -1.0).add(beside), by(ring, 1.0).add(beside)) < 0.0 && ring.crossed(by(ring, -2.0), by(ring, -1.0)) < 0.0, name + " counts who is not in it");
                double gap = ring.middle().subtract(before.middle()).horizontalDistance();
                helper.assertTrue(gap > 5.0 && gap < 45.0, name + " is " + gap + " from the one before");
                stands(helper, plan, ring.back(), name);
                helper.assertTrue(track.back(i).equals(i == 0 ? track.start(0) : ring.back()) && !track.fell(i, track.back(i).y) && track.fell(i, track.back(i).y - 30.0), name + ": who has fallen");
                // Whoever goes through the next one as low as may be has not.
                RaceTrack.Ring next = track.next(i);
                helper.assertTrue(!track.fell(i, next.middle().y - next.wide() - 0.9), name + ": one has fallen in the next ring");
            }
            for (int i = 0; i < RaceTrack.MOST; i++) {
                stands(helper, plan, track.start(i), track + " start " + i);
                helper.assertTrue(rings.getFirst().middle().x - track.start(i).x > 2.0, track + " start " + i + " is not before the gate");
            }
        }
        helper.assertTrue(!RaceTrack.isFar(0.0) && RaceRecord.read(62_359).equals("1:02.35") && RaceRecord.read(5_009).equals("0:05.00"), "how a time is read: " + RaceRecord.read(62_359));
        helper.succeed();
    }

    /** There is ground under here, at most as deep as one is let down, and room for a body. */
    private static void stands(GameTestHelper helper, RacePlan plan, Vec3 at, String name) {
        BlockPos feet = BlockPos.containing(at);
        helper.assertTrue(plan.at(feet.above()).isAir() && plan.at(feet.above(2)).isAir() && !(plan.at(feet.below()).isAir() && plan.at(feet.below(2)).isAir()),
                name + ": nobody can stand at " + at + ", " + plan.at(feet.below()) + " below and " + plan.at(feet.above()) + " above");
    }

    /** What is kept: the best time on each track; and a record of an older kind, or a broken one, is none. */
    @GameTest(template = "field")
    public static void theBestTimesAreKept(GameTestHelper helper) {
        RaceRecord record = RaceRecord.NONE.done(RaceTrack.ROOFS, 70_000).done(RaceTrack.ROOFS, 65_010).done(RaceTrack.ROOFS, 80_000).done(RaceTrack.TOWERS, 90_000);
        helper.assertTrue(record.best(RaceTrack.ROOFS) == 65_010 && record.best(RaceTrack.TOWERS) == 90_000 && record.best(RaceTrack.DUNES) == -1 && record.races() == 4, "the record is " + record);
        // Each medal has its prize once, whatever comes after it.
        int gold = RaceTrack.ROOFS.limit(RaceMedal.GOLD);
        helper.assertTrue(record.medal(RaceTrack.ROOFS) == RaceMedal.GOLD && record.medal(RaceTrack.DUNES) == null && record.due(RaceTrack.ROOFS).size() == 3 && record.due(RaceTrack.DUNES).isEmpty()
                && RaceRecord.NONE.done(RaceTrack.ROOFS, gold + 1).due(RaceTrack.ROOFS).equals(List.of(RaceMedal.BRONZE, RaceMedal.SILVER)) && record.paid().due(RaceTrack.ROOFS).isEmpty()
                && RaceRecord.NONE.done(RaceTrack.ROOFS, gold + 1).paid().done(RaceTrack.ROOFS, gold).due(RaceTrack.ROOFS).equals(List.of(RaceMedal.GOLD)), "the medals of " + record);
        for (RaceTrack track : RaceTrack.values()) {
            helper.assertTrue(track.limit(RaceMedal.GOLD) < track.limit(RaceMedal.SILVER) && track.limit(RaceMedal.SILVER) < track.limit(RaceMedal.BRONZE) && RaceMedal.of(track, -1) == null
                    && RaceMedal.after(track, -1) == RaceMedal.BRONZE && RaceMedal.after(track, 1) == null && RaceMedal.after(track, track.limit(RaceMedal.SILVER)) == RaceMedal.GOLD, track + " has odd medals");
        }
        record = record.paid();
        helper.assertTrue(RaceRecord.CODEC.parse(NbtOps.INSTANCE, RaceRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record)
                && RaceRecord.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().equals(RaceRecord.NONE), "the record is not kept");
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        RaceScores scores = new RaceScores();
        helper.assertTrue(scores.enter(RaceTrack.DUNES, a, "A", 90_000) == 1 && scores.enter(RaceTrack.DUNES, b, "B", 95_000) == 2 && scores.enter(RaceTrack.DUNES, a, "A", 90_000) == 0
                && scores.enter(RaceTrack.DUNES, b, "B", 80_000) == 1 && scores.best(RaceTrack.DUNES).size() == 2 && scores.best(RaceTrack.ROOFS).isEmpty(), "the list is " + scores.best(RaceTrack.DUNES));
        for (int each = 0; each < 20; each++) {
            scores.enter(RaceTrack.DUNES, UUID.randomUUID(), "N", 70_000 - each);
        }
        CompoundTag saved = scores.save(new CompoundTag(), helper.getLevel().registryAccess()), wrong = new CompoundTag();
        wrong.putString("soul", "nobody");
        saved.getList("dunes", 10).add(wrong);
        List<RaceScores.Score> read = RaceScores.load(saved, helper.getLevel().registryAccess()).best(RaceTrack.DUNES);
        helper.assertTrue(read.equals(scores.best(RaceTrack.DUNES)) && read.size() == RaceScores.KEPT && read.getFirst().time() == 69_981 && scores.enter(RaceTrack.DUNES, a, "A", 89_000) == 0, "saved as " + read);
        helper.succeed();
    }

    /** One races alone: it is held until the start, the rings count in their turn and no other, who falls is set down at the last one, and it goes home as it came, with its time. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aRaceAlone(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.SHINIGAMI);
        one.getInventory().clearContent();
        one.getInventory().add(new ItemStack(Items.APPLE, 7));
        one.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 9000, 3));
        one.setHealth(7.0F);
        float most = SoulLogic.get(one).maxReiryoku();
        int learnt = SoulLogic.get(one).xp(Stat.HOHO) + 1000 * SoulLogic.get(one).level(Stat.HOHO), points = one.totalExperience;
        Vec3 from = one.position();
        RaceTrack track = RaceTrack.ROOFS;
        BooleanSupplier runs = runner(one, track.length());
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue(!Race.go(one) && !Race.again(one) && Race.of(one) == null, "it is in none yet");
            helper.assertTrue(RacePage.start(one, track, false) == null && Race.of(one) != null && one.level().dimension() == BleachWorlds.DIGITAL_SPACE && Race.isThere(one) && Duel.isGuest(one), "no race: " + Race.refusal(one));
            helper.assertTrue(RacePage.start(one, track, false) != null && Duel.refusal(one) != null && Race.open().stream().noneMatch(race -> race == Race.of(one)), "it may do something else as well");
            helper.assertTrue(one.getHealth() == one.getMaxHealth() && one.getInventory().countItem(Items.APPLE) == 0 && !one.hasEffect(MobEffects.MOVEMENT_SPEED) && one.getItemBySlot(EquipmentSlot.FEET).is(Items.DIAMOND_BOOTS)
                    && one.getArmorValue() == 0 && SoulLogic.get(one).state() == SoulState.HUMAN, "it does not race as a plain body: armour " + one.getArmorValue() + ", " + SoulLogic.get(one).state());
            helper.assertTrue(one.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0 && one.getAttributeValue(Attributes.JUMP_STRENGTH) == 0.0, "it is not held");
            ServerLevel there = one.serverLevel();
            helper.assertTrue(!there.getBlockState(one.blockPosition().below()).isAir(), "it stands on nothing");
            to(one, one.position().add(5.0, 0.0, 0.0));
        }).thenExecuteAfter(2, () -> helper.assertTrue(one.position().distanceTo(track.start(0)) < 1.0 && !Race.of(one).running(), "it runs before the start: " + one.position()))
        .thenWaitUntil(() -> helper.assertTrue(Race.of(one).running(), "it does not begin")).thenExecute(() -> {
            helper.assertTrue(one.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09 && one.getAttributeValue(Attributes.JUMP_STRENGTH) > 0.4, "it is still held");
            for (BlockPos each : List.of(BlockPos.containing(track.rings().get(5).back()).below(), BlockPos.containing(track.rings().get(9).back()).below())) {
                helper.assertTrue(one.level().getBlockState(each) == track.plan().at(each), "the far side is not laid: " + one.level().getBlockState(each));
            }
            // The gate it stands before is its last, and one further on is not its turn.
            to(one, by(track.rings().get(5), -1.0));
        }).thenExecuteAfter(2, () -> to(one, by(track.rings().get(5), 1.0))).thenExecuteAfter(2, () -> {
            helper.assertTrue(Race.of(one).passed(one) == 0, "a ring counts before its turn");
            to(one, by(track.next(0), -1.0));
        }).thenExecuteAfter(2, () -> to(one, by(track.next(0), 1.0))).thenExecuteAfter(2, () -> {
            helper.assertTrue(Race.of(one).passed(one) == 1, "the first ring does not count: " + Race.of(one).passed(one));
            to(one, one.position().subtract(0.0, 40.0, 0.0));
        }).thenExecuteAfter(2, () -> helper.assertTrue(one.position().distanceTo(track.back(1)) < 3.0 && one.fallDistance < 1.0F && Race.of(one).passed(one) == 1, "it lies at " + one.position()))
        .thenExecute(() -> FlashStep.perform(one, 1.0F, 0.0F))
        .thenExecuteAfter(2, () -> helper.assertTrue(one.position().distanceTo(track.back(1)) < 3.0, "a step it asked for as it fell takes it down again: " + one.position()))
        .thenWaitUntil(() -> helper.assertTrue(runs.getAsBoolean() && Race.of(one).over(), "it is at " + Race.of(one).passed(one))).thenExecute(() -> {
            int time = Race.of(one).time(one);
            helper.assertTrue(time > 1000 && time < 30_000 && Race.record(one).best(track) == time && Race.record(one).races() == 1, "its time is " + time + ", and " + Race.record(one));
            helper.assertTrue(Race.again(one) && !Race.of(one).over() && Race.of(one).passed(one) == 0 && one.position().distanceTo(track.start(0)) < 1.0 && one.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0, "it does not race once more");
            helper.assertTrue(XcutionGame.leave(one) && Race.of(one) == null && !Duel.isGuest(one), "it does not go home");
            helper.assertTrue(one.level() == helper.getLevel() && one.position().distanceTo(from) < 2.0 && one.getInventory().countItem(Items.APPLE) == 7 && one.getHealth() == 7.0F && one.hasEffect(MobEffects.MOVEMENT_SPEED)
                    && SoulLogic.get(one).state() == SoulState.SHINIGAMI && SoulLogic.get(one).maxReiryoku() >= most, "it is not as it was");
            // So fast a race is worth all three medals of its track, and each of them is paid once.
            helper.assertTrue(one.getInventory().countItem(Items.EMERALD) == 6 * BleachConfig.get(BleachConfig.RACE_PAY) && one.totalExperience > points && Race.record(one).due(track).isEmpty()
                    && SoulLogic.get(one).xp(Stat.HOHO) + 1000 * SoulLogic.get(one).level(Stat.HOHO) > learnt && DangaiTests.earned(one, Milestones.RACE) && DangaiTests.earned(one, Milestones.RACE_GOLD)
                    && !DangaiTests.earned(one, Milestones.RACE_FRIENDS) && !DangaiTests.earned(one, Milestones.RACE_GOLD_ALL), "what it won: " + one.getInventory().countItem(Items.EMERALD) + " emeralds");
            RacePage.Board page = RacePage.of(one);
            helper.assertTrue(page.lane(track).best() == time && page.lane(track).fastest().stream().anyMatch(line -> line.own() && line.time() == time) && page.lane(RaceTrack.DUNES).best() == 0 && !page.racing(), "its page says " + page);
            helper.assertTrue(one.getAttributeValue(Attributes.JUMP_STRENGTH) > 0.4 && Race.record(one).best(track) == time, "what it has of the race");
        }).thenSucceed();
    }

    /** Whatever they are, all run and step alike: as far, and as often. */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void allSoulsAreAlike(GameTestHelper helper) {
        ServerPlayer human = soul(helper, 1.5, SoulState.HUMAN), reaper = soul(helper, 3.5, SoulState.SHINIGAMI), hollow = soul(helper, 5.5, SoulState.HOLLOW), archer = soul(helper, 7.5, SoulState.HUMAN);
        archer.setData(SoulAttachments.SOUL, QuincyArtsTests.thirdTier());
        SoulLogic.get(reaper).setMaxReiryoku(2000.0F);
        List<ServerPlayer> all = List.of(human, reaper, hollow, archer);
        RaceTrack track = RaceTrack.DUNES;
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue(RacePage.start(human, track, true) == null && Race.open().contains(Race.of(human)), "no race");
            for (ServerPlayer each : all.subList(1, 4)) {
                helper.assertTrue(RacePage.join(each, human) == null && Race.of(each) == Race.of(human), "it can't join");
            }
            SoulLogic.addStatXp(reaper, SoulLogic.get(reaper), Stat.HOHO, 100_000);
            helper.assertTrue(SoulLogic.get(reaper).level(Stat.HOHO) == SoulLogic.get(human).level(Stat.HOHO), "one learns to be faster on the way");
            helper.assertTrue(Race.of(human).names().size() == 4 && Race.go(reaper), "they are " + Race.of(human).names());
        }).thenWaitUntil(() -> helper.assertTrue(Race.of(human).running(), "it does not begin")).thenExecute(() -> {
            for (ServerPlayer each : all) {
                Vec3 at = track.start(0);
                each.teleportTo(each.serverLevel(), at.x, at.y + 1.5, at.z, -90.0F, 0.0F);
                FlashStep.perform(each, 1.0F, 0.0F);
                helper.assertTrue(Math.abs(each.getX() - at.x - RaceStep.FAR) < 0.01 && Math.abs(each.getZ() - at.z) < 0.01, each.getId() + " steps " + each.position().subtract(at));
                helper.assertTrue(each.getAttributeValue(Attributes.MOVEMENT_SPEED) == human.getAttributeValue(Attributes.MOVEMENT_SPEED) && each.getAttributeValue(Attributes.JUMP_STRENGTH) == human.getAttributeValue(Attributes.JUMP_STRENGTH)
                        && each.getAttributeValue(Attributes.GRAVITY) == human.getAttributeValue(Attributes.GRAVITY) && SoulLogic.get(each).maxReiryoku() == SoulLogic.get(human).maxReiryoku(), "one is ahead by what it is");
                // Once more at once: it has to wait.
                FlashStep.perform(each, 1.0F, 0.0F);
                helper.assertTrue(Math.abs(each.getX() - at.x - RaceStep.FAR) < 0.01, "it steps again at once");
            }
        }).thenExecuteAfter(RaceStep.WAIT, () -> {
            for (ServerPlayer each : all) {
                double at = each.getX();
                FlashStep.perform(each, 1.0F, 0.0F);
                helper.assertTrue(each.getX() - at > 5.0, "it does not step again");
                helper.assertTrue(!each.isPushable(), "it is in the others' way");
            }
            all.forEach(XcutionGame::leave);
            helper.assertTrue(SoulLogic.get(hollow).state() == SoulState.HOLLOW && SoulLogic.get(reaper).maxReiryoku() == 2000.0F && SoulLogic.get(archer).quincy().decided() && all.stream().noneMatch(Duel::isGuest), "they are not as they were");
        }).thenSucceed();
    }

    /** With friends: nobody comes late, who leaves is out of it, and the first through is first. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aRaceWithFriends(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 1.5, SoulState.SHINIGAMI), two = soul(helper, 3.5, SoulState.HOLLOW), three = soul(helper, 5.5, SoulState.HUMAN), late = soul(helper, 7.5, SoulState.HUMAN);
        ServerPlayer other = soul(helper, 2.5, SoulState.HUMAN), mate = soul(helper, 4.5, SoulState.HUMAN);
        FriendsTests.team(helper, one, two, three, late);
        FriendsTests.team(helper, other, mate);
        RaceTrack track = RaceTrack.TOWERS;
        BooleanSupplier runs = runner(one, track.length()), follows = runner(two, track.length() - 1), walks = runner(three, 3);
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue(RacePage.join(two, one) != null && !Duel.isGuest(two), "it joins what is not");
            helper.assertTrue(RacePage.start(other, track, true) == null, "no race for the others");
            helper.assertTrue(RacePage.start(one, track, true) == null && RacePage.join(two, one) == null && RacePage.join(three, one) == null, "no race");
            helper.assertTrue(one.position().distanceTo(two.position()) > 1.0 && one.position().distanceTo(two.position()) < 9.0, "they stand in one another");
            helper.assertTrue(TestPlayers.chat(late).stream().anyMatch(line -> line.getString().contains("[")), "the friend is not called: " + TestPlayers.chat(late));
            RacePage.Board page = RacePage.of(late);
            helper.assertTrue(page.not().isEmpty() && page.mates().getFirst().track() == track && page.mates().getFirst().id().equals(one.getUUID()) && RacePage.of(two).racing(), "its page has no way in to its own team's race: " + page);
            helper.assertTrue(page.mates().stream().anyMatch(each -> each.id().equals(other.getUUID())) && XcutionGame.leave(other), "nor to the others'");
            // Who goes home and calls at once anew rings for nobody, but is waited for all the same.
            int before = TestPlayers.chat(mate).size();
            helper.assertTrue(before > 0 && RacePage.start(other, track, true) == null && TestPlayers.chat(mate).size() == before, "it rings again at once");
            helper.assertTrue(RacePage.of(mate).mates().stream().anyMatch(each -> each.id().equals(other.getUUID())) && XcutionGame.leave(other), "its second race is open to nobody");
            helper.assertTrue(RacePage.again(mate) == null && !Duel.isGuest(mate), "one who is home does not get the page");
        }).thenExecuteAfter(5, () -> helper.assertTrue(!Race.of(one).running() && Race.go(two), "it begins without the one that was called"))
        .thenWaitUntil(() -> helper.assertTrue(Race.of(one).running(), "it does not begin")).thenExecute(() ->
            helper.assertTrue(RacePage.join(late, one) != null && !Duel.isGuest(late) && !Race.go(one), "one comes too late, and is in it")
        ).thenWaitUntil(() -> {
            boolean first = runs.getAsBoolean();
            follows.getAsBoolean();
            walks.getAsBoolean();
            helper.assertTrue(first && Race.of(one).time(one) > 0 && Race.of(one).passed(two) == track.length() - 1 && Race.of(one).passed(three) == 3, "they are at " + Race.of(one).passed(one) + ", " + Race.of(one).passed(two));
        }).thenExecute(() -> {
            helper.assertTrue(!Race.of(one).over() && !Race.again(one) && Race.of(two).time(two) < 0, "it is over before the others are in");
            helper.assertTrue(XcutionGame.leave(three) && Race.of(one).names().size() == 2 && !Duel.isGuest(three), "one may not go");
            to(two, by(track.rings().getFirst(), -1.0));
        }).thenExecuteAfter(2, () -> to(two, by(track.rings().getFirst(), 1.0))).thenExecuteAfter(2, () -> {
            helper.assertTrue(Race.of(one).over() && Race.of(one).time(two) > Race.of(one).time(one), "the last is not through");
            helper.assertTrue(Race.again(two) && Race.again(one) && Race.of(one) == Race.of(two) && !Race.of(one).running(), "they do not race once more together");
            helper.assertTrue(XcutionGame.leave(one) && XcutionGame.leave(two) && Race.of(one) == null && SoulLogic.get(two).state() == SoulState.HOLLOW, "they do not go home");
            helper.assertTrue(DangaiTests.earned(one, Milestones.RACE_FRIENDS) && DangaiTests.earned(two, Milestones.RACE_FRIENDS) && !DangaiTests.earned(three, Milestones.RACE)
                    && two.getInventory().countItem(Items.EMERALD) == 0 && SoulLogic.get(two).hollow().souls() > 0, "what they won");
        }).thenSucceed();
    }
}
