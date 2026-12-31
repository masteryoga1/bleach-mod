package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.VisoredArt;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import io.github.masteryoga1.bleach.entity.VisoredMember.Person;
import io.github.masteryoga1.bleach.entity.WornMask;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.MaskLesson;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredGame;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import javax.annotation.Nullable;

/** A Visored's fights with the eight under their warehouse: from the asking to the way home, their masks, and what each does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class VisoredGameTests {
    private VisoredGameTests() {
    }

    private static VisoredMember member(GameTestHelper helper, Person person, Vec3 at) {
        VisoredMember member = helper.spawn(ModEntities.VISORED.get(), at);
        member.setPerson(person);
        return member;
    }

    /** One of the eight on a field, and the fight with this soul begun; it does nothing of its own accord. */
    private static VisoredMember against(GameTestHelper helper, Person person, Player soul) {
        VisoredMember member = member(helper, person, new Vec3(4.5, 2.0, 7.5));
        member.takeUp(soul);
        member.fight();
        member.setTarget(soul);
        member.setNoAi(true);
        return member;
    }

    /** A blow of this much from the soul; what it takes. */
    private static float strike(GameTestHelper helper, VisoredMember member, Player soul, float harm) {
        float before = member.getHealth();
        member.invulnerableTime = 0;
        member.hurt(helper.getLevel().damageSources().playerAttack(soul), harm);
        return before - member.getHealth();
    }

    /** A Visored asks, is taken down to the stage, wins, has something of it once, and stands where it stood before. Shinji waits for the seven. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aFightFromAskingToTheWayHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5)), late = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(6.5, 2.0, 4.5));
        for (ServerPlayer each : List.of(soul, late)) {
            SoulData data = VisoredHideoutTests.soul(ShinigamiProgress.Visored.NONE.withRootedAt(0L).withSubduedAt(0L));
            data.setMaxReiryoku(100.0F);
            each.setData(SoulAttachments.SOUL, data);
        }
        SoulData before = soul.getData(SoulAttachments.SOUL);
        helper.assertTrue("seven".equals(VisoredGame.lacks(before, Person.SHINJI)) && VisoredGame.lacks(before, Person.HIYORI) == null, "whom it may ask");
        Arrays.stream(Person.values()).filter(person -> !person.leads() && person != Person.HIYORI).forEach(person -> VisoredGame.setBeaten(before, person, true));
        Vec3[] stood = {null};
        MissionTests.setOut(soul, Mission.SPAR);
        GameTestSequence steps = helper.startSequence().thenExecuteAfter(5, () -> stood[0] = soul.position());
        for (Bout.End end : List.of(Bout.End.LOST, Bout.End.WON, Bout.End.WON)) {
            steps = steps.thenExecute(() -> {
                long now = level.getGameTime();
                helper.assertTrue(VisoredGame.spar(soul, Person.HIYORI, now) == Bout.Start.STARTED && soul.level() == level
                        && soul.position().closerThan(GameStage.VISORED.mark(true), 1.0), "asked, it stands at " + soul.position());
                helper.assertTrue(VisoredGame.spar(late, Person.LOVE, now) == Bout.Start.TAKEN && late.level() != level, "two fight on the one stage");
            }).thenWaitUntil(() -> {
                List<VisoredMember> foes = level.getEntitiesOfClass(VisoredMember.class, GameStage.VISORED.room());
                helper.assertTrue(foes.size() == 1 && foes.getFirst().foe() == soul && foes.getFirst().person() == Person.HIYORI && Bout.sparesTheGround(soul)
                        && Bout.of(soul).running(), "against it stand " + foes);
            }).thenExecute(() -> {
                SoulData data = soul.getData(SoulAttachments.SOUL);
                float was = data.maxReiryoku();
                boolean first = end == Bout.End.WON && !VisoredGame.hasBeaten(data, Person.HIYORI);
                MissionTests.assertCounts(helper, soul, end == Bout.End.WON, () -> Bout.end(soul, end));
                double grown = data.maxReiryoku() / was;
                helper.assertTrue(Math.abs(grown - (first ? 1.0 + BleachConfig.get(BleachConfig.VISORED_SPAR_VICTORY_SHARE) : 1.0)) < 1.0E-3, end + " had it grow by " + grown);
                boolean won = end == Bout.End.WON;
                helper.assertTrue(VisoredGame.hasBeaten(data, Person.HIYORI) == won && DangaiTests.earned(soul, "visored_spar") == won
                        && DangaiTests.earned(soul, "visored_seven") == won && (VisoredGame.lacks(data, Person.SHINJI) == null) == won, "the honours after " + end);
            }).thenWaitUntil(() -> helper.assertTrue(soul.level() == helper.getLevel() && soul.position().closerThan(stood[0], 1.5),
                    "it is not home, but at " + soul.position() + " in " + soul.level().dimension().location())).thenExecuteAfter(3, () -> {
            });
        }
        steps.thenExecute(() -> {
            SoulData data = soul.getData(SoulAttachments.SOUL);
            VisoredMember shinji = member(helper, Person.SHINJI, new Vec3(8.5, 2.0, 4.5));
            helper.assertTrue(shinji.viewFor(soul, data, 0L) == DialogueView.VISORED_SPAR && NpcAction.offeredIn(DialogueView.VISORED_SPAR).equals(List.of(NpcAction.SPAR)),
                    "Shinji offers it no fight");
            SoulData other = ShinigamiTests.soul(SoulState.HUMAN, 50.0F);
            helper.assertTrue(shinji.viewFor(soul, other, 0L) == DialogueView.VISORED, "he offers one to anybody");
            ShinigamiProgress.Visored record = data.shinigami().visored();
            helper.assertTrue(record.beaten() == 0xFE && ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE,
                    ShinigamiProgress.Visored.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record), "the record is not kept: " + record.beaten());
            shinji.discard();
        }).thenSucceed();
    }

    /** Every art of theirs, told for its time and no shorter, strikes who stands on its ground, and nobody off it. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void everyArtOfTheirsStrikesWhereItWasDrawn(GameTestHelper helper) {
        for (Person person : Person.values()) {
            helper.assertTrue(VisoredArt.of(person).size() == 3 && VisoredArt.of(person).contains(VisoredArt.CERO), person + " has " + VisoredArt.of(person));
        }
        RoyalBoutTests.strikeWhereDrawn(helper, List.of(VisoredArt.values()), (art, at) -> member(helper, art.person() == null ? Person.ROSE : art.person(), at),
                VisoredMember::begin);
    }

    /**
     * Struck enough, one puts its mask on, and is stronger and faster and has a Cero. Enough harm breaks the mask: it stands
     * dazed, blows do more to it, and after a rest the mask is on again. Nothing of it is left once the fight is over.
     */
    @GameTest(template = "field", timeoutTicks = 700)
    public static void blowsBreakTheMask(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        VisoredMember rose = against(helper, Person.ROSE, soul);
        double blow = rose.getAttributeValue(Attributes.ATTACK_DAMAGE), pace = rose.getAttributeValue(Attributes.MOVEMENT_SPEED);
        float most = rose.getMaxHealth(), holds = rose.mask().holds();
        helper.startSequence().thenExecuteAfter(3, () -> {
            helper.assertTrue(!rose.masked() && !VisoredArt.CERO.suits(rose, 5.0, 1.0F), "it is on from the first");
            rose.setHealth(most * WornMask.ON_AT);
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(rose.masked() && VisoredArt.CERO.suits(rose, 5.0, 1.0F) && rose.getAttributeValue(Attributes.ATTACK_DAMAGE) > blow * 1.2
                    && rose.getAttributeValue(Attributes.MOVEMENT_SPEED) > pace * 1.1, "it is not on, or does nothing");
            helper.assertTrue(rose.barName().getString().contains("●●●●●"), "his bar says " + rose.barName().getString());
            helper.assertTrue(Math.abs(strike(helper, rose, soul, holds * 0.7F) - holds * 0.7F) < 0.1F && rose.masked(), "the first blow breaks it");
            helper.assertTrue(rose.barName().getString().contains("●●○○○"), "cracked, his bar says " + rose.barName().getString());
            strike(helper, rose, soul, holds * 0.5F);
            helper.assertTrue(!rose.masked() && rose.mask().dazed() && Math.abs(rose.getAttributeValue(Attributes.ATTACK_DAMAGE) - blow) < 0.01, "it holds more than it can");
            helper.assertTrue(Math.abs(strike(helper, rose, soul, 4.0F) - 6.0F) < 0.1F, "dazed, he takes no more than before");
        }).thenExecuteAfter(WornMask.DAZED + 2, () -> helper.assertTrue(!rose.mask().dazed() && !rose.masked(), "he stands there dazed for good"))
                .thenExecuteAfter(WornMask.REST - 10, () -> helper.assertFalse(rose.masked(), "it is back too soon"))
                .thenExecuteAfter(15, () -> {
                    helper.assertTrue(rose.masked(), "it is not back");
                    rose.standDown();
                    helper.assertTrue(!rose.masked() && rose.mask() == null && rose.getMainHandItem().isEmpty()
                            && rose.getAttributeValue(Attributes.MOVEMENT_SPEED) <= pace + 1.0E-6, "he keeps something of the fight");
                    rose.discard();
                }).thenSucceed();
    }

    /** Each of the eight has a mask of its own shape, and a trick to it: the same blows and the same time do not do the same to all. */
    @GameTest(template = "field", timeoutTicks = 700)
    public static void eachHasATrickToItsMask(GameTestHelper helper) {
        helper.assertTrue(Arrays.stream(Person.values()).map(Person::mask).collect(Collectors.toSet()).size() == Person.values().length, "two wear the same mask");
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        VisoredMember hachigen = against(helper, Person.HACHIGEN, soul), kensei = against(helper, Person.KENSEI, soul), love = against(helper, Person.LOVE, soul),
                lisa = against(helper, Person.LISA, soul), mashiro = against(helper, Person.MASHIRO, soul), hiyori = against(helper, Person.HIYORI, soul);
        List<VisoredMember> all = List.of(hachigen, kensei, love, lisa, mashiro, hiyori);
        double blow = love.getAttributeValue(Attributes.ATTACK_DAMAGE), pace = lisa.getAttributeValue(Attributes.MOVEMENT_SPEED);
        all.forEach(each -> each.mask().on(helper.getLevel()));
        helper.assertTrue(strike(helper, hachigen, soul, 5.0F) == 0.0F && strike(helper, hachigen, soul, 5.0F) > 4.0F, "Hachigen has no barrier, or a lasting one");
        helper.assertTrue(kensei.mask().holds() / kensei.getMaxHealth() > 1.4F * WornMask.HOLDS && love.getAttributeValue(Attributes.ATTACK_DAMAGE) > blow * 1.35
                && lisa.getAttributeValue(Attributes.MOVEMENT_SPEED) > pace * 1.35, "their masks are as anyone's");
        helper.startSequence().thenExecuteAfter(WornMask.LASTS + 3, () -> {
            helper.assertTrue(mashiro.masked() && !lisa.masked() && !love.masked() && !hiyori.masked(), "whose masks are still on: " + all.stream().filter(VisoredMember::masked)
                    .map(VisoredMember::person).toList());
            hiyori.setHealth(hiyori.getMaxHealth() * 0.5F);
            lisa.setHealth(lisa.getMaxHealth() * 0.5F);
        }).thenExecuteAfter(WornMask.REST / 2 + 5, () -> {
            helper.assertTrue(hiyori.masked() && !lisa.masked(), "Hiyori's is back no sooner than Lisa's");
            QuincyArtsTests.discardAll(all);
        }).thenSucceed();
    }

    /** What each of the eight teaches does for a Visored's own mask what it says, and nothing before that one is beaten. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aWinTeachesTheTrickToThatMask(GameTestHelper helper) {
        ShinigamiProgress.Visored none = ShinigamiProgress.Visored.NONE.withRootedAt(0L).withSubduedAt(0L).withMaskTrainedTicks(1_000_000L);
        helper.assertTrue(gauge(helper, none, null).equals(gauge(helper, none, null)), "the same soul has two gauges");
        List<Double> plain = gauge(helper, none, null);
        double[] by = {1.25, 0.75, 1.15, 0.75, 1.0, 1.5, 1.5};
        MaskLesson[] of = {MaskLesson.SHINJI, MaskLesson.HIYORI, MaskLesson.LOVE, MaskLesson.ROSE, MaskLesson.LISA, MaskLesson.KENSEI, MaskLesson.MASHIRO};
        for (Person person : Person.values()) {
            List<Double> taught = gauge(helper, none, person);
            for (int i = 0; i < of.length; i++) {
                boolean its = MaskLesson.of(person) == of[i];
                double should = its ? of[i] == MaskLesson.LISA ? plain.get(i) + 0.1 : plain.get(i) * by[i] : plain.get(i);
                helper.assertTrue(Math.abs(taught.get(i) - should) < 0.01 * Math.max(1.0, should) * 0.5, person + " taught of " + of[i] + ": " + plain.get(i) + " became " + taught.get(i));
            }
        }
        helper.succeed();
    }

    /** What the seven tricks that are numbers work on, in their order, for a soul that has beaten this one alone. */
    private static List<Double> gauge(GameTestHelper helper, ShinigamiProgress.Visored record, @Nullable Person beaten) {
        return MaskLesson.gauge(VisoredHideoutTests.soul(beaten == null ? record : record.withBeaten(1 << beaten.ordinal())));
    }

    /** Hachigen's barrier takes one blow of a creature's for each mask put on; without his trick, or his mask, none is taken. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void hachigensBarrierTakesTheFirstBlow(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        Player taught = VisoredHoldTests.masked(helper, 500.0F, 0L), plain = VisoredHoldTests.masked(helper, 500.0F, 0L);
        SoulData data = taught.getData(SoulAttachments.SOUL);
        VisoredGame.setBeaten(data, Person.HACHIGEN, true);
        VisoredMember foe = member(helper, Person.LOVE, new Vec3(8.5, 2.0, 4.5));
        helper.assertTrue(blow(foe, plain) > 0.0F && blow(foe, taught) > 0.0F, "a mask from before the win has a barrier");
        for (int i = 0; i < 2; i++) {
            VisoredEvents.endMask(taught, data, VisoredEvents.MaskEnd.REMOVED, now);
            if (i == 0) {
                VisoredEvents.putOnMask(taught, data, now, true);
            }
        }
        helper.assertTrue(blow(foe, taught) > 0.0F, "it has one with no mask on");
        VisoredEvents.putOnMask(taught, data, now, true);
        taught.invulnerableTime = 0;
        taught.hurt(helper.getLevel().damageSources().starve(), 1.0F);
        taught.invulnerableTime = 20;
        taught.hurt(foe.damageSources().mobAttack(foe), 0.5F);
        helper.assertTrue(blow(foe, taught) == 0.0F, "the first blow lands");
        helper.assertTrue(blow(foe, taught) > 0.0F, "the second does not");
        foe.discard();
        helper.succeed();
    }

    /** What a blow of two from this one takes of a player. */
    private static float blow(VisoredMember from, Player on) {
        float before = on.getHealth();
        on.invulnerableTime = 0;
        on.hurt(from.damageSources().mobAttack(from), 2.0F);
        return before - on.getHealth();
    }
}
