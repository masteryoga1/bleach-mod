package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.entity.CaptainArt;
import io.github.masteryoga1.bleach.entity.CaptainStyle;
import io.github.masteryoga1.bleach.entity.Konjiki;
import io.github.masteryoga1.bleach.entity.Myoo;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.WeightEffect;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The fights with those who lead the divisions, in their training hall: from the asking to the way home, and what each of them does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CaptainGameTests {
    private CaptainGameTests() {
    }

    private static Captain captain(GameTestHelper helper, Person person, Vec3 at) {
        Captain captain = helper.spawn(ModEntities.CAPTAIN.get(), at);
        captain.setPerson(person);
        return captain;
    }

    /** One of them on a field, and the fight with this soul begun; it does nothing of its own accord but what it is told to. */
    private static Captain against(GameTestHelper helper, Person person, Player soul) {
        Captain captain = captain(helper, person, new Vec3(8.5, 2.0, 7.5));
        captain.takeUp(soul);
        captain.fight();
        captain.setTarget(soul);
        return captain;
    }

    /**
     * Any soul asks, is taken to the hall, wins, has something of it once, and stands where it stood before; what it has won is
     * kept. The Captain-Commander waits for the twelve.
     */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aFightInTheHallFromAskingToTheWayHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 4.5)), late = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(6.5, 2.0, 4.5));
        for (ServerPlayer each : List.of(soul, late)) {
            each.setData(SoulAttachments.SOUL, ShinigamiTests.soul(each == soul ? SoulState.SHINIGAMI : SoulState.HOLLOW, 100.0F));
        }
        SoulData before = soul.getData(SoulAttachments.SOUL);
        helper.assertTrue("twelve".equals(CaptainGame.lacks(before, Person.YAMAMOTO)) && CaptainGame.lacks(before, Person.HINAMORI) == null, "whom it may ask");
        Arrays.stream(Person.values()).filter(person -> !person.commands() && person != Person.HINAMORI).forEach(person -> CaptainGame.setBeaten(before, person, true));
        Vec3[] stood = {null};
        GameTestSequence steps = helper.startSequence().thenExecuteAfter(5, () -> stood[0] = soul.position());
        for (Bout.End end : List.of(Bout.End.LOST, Bout.End.WON, Bout.End.WON)) {
            steps = steps.thenExecute(() -> {
                long now = level.getGameTime();
                helper.assertTrue(CaptainGame.spar(soul, Person.HINAMORI, now) == Bout.Start.STARTED && soul.level() == level
                        && soul.position().closerThan(GameStage.GOTEI.mark(true), 1.0), "asked, it stands at " + soul.position());
                helper.assertTrue(CaptainGame.spar(late, Person.KIRA, now) == Bout.Start.TAKEN && late.level() != level, "two fight in the one hall");
            }).thenWaitUntil(() -> {
                List<Captain> foes = level.getEntitiesOfClass(Captain.class, GameStage.GOTEI.room());
                helper.assertTrue(foes.size() == 1 && foes.getFirst().foe() == soul && foes.getFirst().person() == Person.HINAMORI && Bout.sparesTheGround(soul)
                        && Bout.of(soul).running(), "against it stand " + foes);
            }).thenExecute(() -> {
                SoulData data = soul.getData(SoulAttachments.SOUL);
                float was = data.maxReiryoku();
                boolean won = end == Bout.End.WON, first = won && !CaptainGame.hasBeaten(data, Person.HINAMORI);
                Bout.end(soul, end);
                double grown = data.maxReiryoku() / was;
                helper.assertTrue(Math.abs(grown - (first ? 1.0 + BleachConfig.get(BleachConfig.CAPTAIN_SPAR_VICTORY_SHARE) : 1.0)) < 1.0E-3, end + " had it grow by " + grown);
                helper.assertTrue(CaptainGame.hasBeaten(data, Person.HINAMORI) == won && DangaiTests.earned(soul, "captain_spar") == won && DangaiTests.earned(soul, "captains_six") == won
                        && DangaiTests.earned(soul, "captains_twelve") == won && !DangaiTests.earned(soul, "captain_commander")
                        && (CaptainGame.lacks(data, Person.YAMAMOTO) == null) == won, "the honours after " + end);
            }).thenWaitUntil(() -> helper.assertTrue(soul.level() == helper.getLevel() && soul.position().closerThan(stood[0], 1.5),
                    "it is not home, but at " + soul.position() + " in " + soul.level().dimension().location())).thenExecuteAfter(3, () -> {
            });
        }
        steps.thenExecute(() -> {
            ShinigamiProgress record = soul.getData(SoulAttachments.SOUL).shinigami();
            helper.assertTrue(record.captains() == 0x1FFE && record.withKonsoDay(3L).captains() == 0x1FFE && ShinigamiProgress.CODEC.parse(NbtOps.INSTANCE,
                    ShinigamiProgress.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record), "the record is not kept: " + record.captains());
        }).thenSucceed();
    }

    /** Whom six of them speak for is told what is so for it: that the test is open, that it wants a seat first, or nothing. */
    @GameTest(template = "empty")
    public static void theirWordIsToldAsItIs(GameTestHelper helper) {
        SoulData member = ShinigamiTests.soul(SoulState.SHINIGAMI, 100.0F), hollow = ShinigamiTests.soul(SoulState.HOLLOW, 100.0F);
        Arrays.stream(Person.values()).filter(person -> !person.commands()).limit(CaptainGame.SIX).forEach(person -> {
            CaptainGame.setBeaten(member, person, true);
            CaptainGame.setBeaten(hollow, person, true);
        });
        helper.assertTrue("word.later".equals(CaptainGame.word(member)), "one of no division is told " + CaptainGame.word(member));
        Gotei.setRecord(member, Gotei.record(member).at(Division.NINTH, 0));
        helper.assertTrue("word.later".equals(CaptainGame.word(member)), "one with no seat is told " + CaptainGame.word(member));
        Gotei.setRecord(member, Gotei.record(member).at(Division.NINTH, 12));
        helper.assertTrue("word".equals(CaptainGame.word(member)), "a Twelfth Seat is told " + CaptainGame.word(member));
        helper.assertTrue(CaptainGame.word(hollow) == null, "a Hollow is told " + CaptainGame.word(hollow));
        helper.succeed();
    }

    /** Every art of theirs, told for its time and no shorter, strikes who stands on its ground, and nobody off it. */
    @GameTest(template = "field", timeoutTicks = 1600)
    public static void everyArtInTheHallStrikesWhereItWasDrawn(GameTestHelper helper) {
        for (Person person : Person.values()) {
            helper.assertTrue(CaptainArt.of(person).size() >= 2, person + " has " + CaptainArt.of(person));
        }
        RoyalBoutTests.strikeWhereDrawn(helper, List.of(CaptainArt.values()), (art, at) -> captain(helper, art.person(), at), Captain::begin);
    }

    /** In the fight each has its own sword in its hand, and in both if it has two; before it and after it none. */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void eachDrawsItsOwnSword(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        long looks = Arrays.stream(Person.values()).map(person -> {
            Captain captain = captain(helper, person, new Vec3(8.5, 2.0, 7.5));
            helper.assertTrue(captain.getMainHandItem().isEmpty(), person + " has drawn before the fight");
            captain.takeUp(soul);
            int look = captain.getMainHandItem().get(DataComponents.CUSTOM_MODEL_DATA).value();
            boolean two = person == Person.KYORAKU || person == Person.HISAGI || person == Person.UKITAKE;
            helper.assertTrue(captain.getOffhandItem().isEmpty() != two, person + " has in the other hand " + captain.getOffhandItem());
            captain.standDown();
            helper.assertTrue(captain.getMainHandItem().isEmpty() && captain.getOffhandItem().isEmpty() && captain.style() == null, person + " keeps something of the fight");
            captain.discard();
            return look;
        }).distinct().count();
        helper.assertTrue(looks == Person.values().length, "two of them have the same sword");
        helper.succeed();
    }

    /** Soi Fon's first sting leaves a butterfly, the second does far more and takes it away, and one that comes too late is a first again. */
    @GameTest(template = "field", timeoutTicks = 700)
    public static void theSecondStingIsTheWorse(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        Captain soiFon = against(helper, Person.SOI_FON, soul);
        double first = CaptainArt.STING.harm(soiFon);
        soiFon.begin(CaptainArt.STING);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(soiFon.style().stung(), "the first left no butterfly")).thenExecute(() -> {
            helper.assertTrue(CaptainArt.STING.harm(soiFon) > first * 2.0, "the second does " + CaptainArt.STING.harm(soiFon));
            soul.setHealth(soul.getMaxHealth());
            soul.invulnerableTime = 0;
            soiFon.begin(CaptainArt.STING);
        }).thenWaitUntil(() -> helper.assertFalse(soiFon.style().stung(), "the second left it there")).thenExecute(() -> {
            helper.assertTrue(CaptainArt.STING.harm(soiFon) == first, "a third is as bad");
            soul.setHealth(soul.getMaxHealth());
            soul.invulnerableTime = 0;
            soiFon.begin(CaptainArt.STING);
        }).thenWaitUntil(() -> helper.assertTrue(soiFon.style().stung(), "the third left none")).thenExecute(() -> soiFon.setNoAi(true))
                .thenExecuteAfter(CaptainStyle.BUTTERFLY + 2, () -> {
                    helper.assertFalse(soiFon.style().stung(), "it stays for good");
                    soiFon.discard();
                }).thenSucceed();
    }

    /** What Kira strikes grows heavier with each blow, and Unohana's ray heals her. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void kiraWeighsAndUnohanaHeals(GameTestHelper helper) {
        Player heavy = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 4.5)), other = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 11.5));
        Captain kira = captain(helper, Person.KIRA, new Vec3(9.5, 2.0, 4.5)), unohana = captain(helper, Person.UNOHANA, new Vec3(8.5, 2.0, 11.5));
        kira.takeUp(heavy);
        unohana.takeUp(other);
        for (Captain each : List.of(kira, unohana)) {
            each.fight();
            each.setTarget(each.foe());
        }
        double plain = CaptainArt.BOWED.harm(kira);
        unohana.setHealth(unohana.getMaxHealth() * 0.5F);
        float hurt = unohana.getHealth();
        kira.begin(CaptainArt.WABISUKE);
        unohana.begin(CaptainArt.MINAZUKI);
        helper.onEachTick(() -> {
            heavy.setHealth(heavy.getMaxHealth());
            heavy.invulnerableTime = 0;
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(WeightEffect.of(heavy) == 2, "it bears " + WeightEffect.of(heavy))).thenExecute(() ->
                helper.assertTrue(CaptainArt.BOWED.harm(kira) > plain * 1.2, "a bowed head is no easier to take"))
                .thenWaitUntil(() -> helper.assertTrue(unohana.getHealth() > hurt + unohana.getMaxHealth() * 0.04F, "she has " + unohana.getHealth() + " of " + hurt))
                .thenExecute(() -> QuincyArtsTests.discardAll(List.of(kira, unohana))).thenSucceed();
    }

    /** What is shot at Ukitake does him little harm, and he gives it back once; a sword he does not catch, and nobody else catches anything. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void ukitakeGivesBackWhatIsShotAtHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5));
        Captain ukitake = against(helper, Person.UKITAKE, soul), byakuya = against(helper, Person.BYAKUYA, soul);
        byakuya.setNoAi(true);
        Marker from = new Marker(EntityType.MARKER, level);
        from.setPos(soul.getEyePosition());
        DamageSource shot = level.damageSources().source(DamageTypes.INDIRECT_MAGIC, from, soul), blow = level.damageSources().playerAttack(soul);
        double plain = CaptainArt.GIVEN_BACK.harm(ukitake);
        float cut = strike(ukitake, blow);
        helper.assertTrue(cut > 3.9F && !ukitake.style().caught(), "a sword does " + cut);
        float through = strike(ukitake, shot), whole = strike(byakuya, shot);
        helper.assertTrue(Math.abs(through / whole - CaptainStyle.PASSES) < 0.02F && ukitake.style().caught() && !byakuya.style().caught(), "of " + whole + " he feels " + through);
        helper.assertTrue(CaptainArt.GIVEN_BACK.harm(ukitake) > plain * 1.5, "he gives nothing of it back");
        ukitake.begin(CaptainArt.GIVEN_BACK);
        helper.startSequence().thenWaitUntil(() -> helper.assertFalse(ukitake.style().caught(), "he keeps it")).thenExecute(() -> {
            helper.assertTrue(CaptainArt.GIVEN_BACK.harm(ukitake) == plain, "he gives it back twice");
            QuincyArtsTests.discardAll(List.of(ukitake, byakuya));
        }).thenSucceed();
    }

    /** What a blow of four takes of this one. */
    private static float strike(Captain on, DamageSource with) {
        return strike(on, with, 4.0F);
    }

    private static float strike(Captain on, DamageSource with, float harm) {
        float before = on.getHealth();
        on.invulnerableTime = 0;
        on.hurt(with, harm);
        return before - on.getHealth();
    }

    /** The more Zaraki has lost, the harder he strikes. */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void zarakiLikesToBleed(GameTestHelper helper) {
        Captain zaraki = against(helper, Person.ZARAKI, RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 7.5)));
        double whole = CaptainArt.SWING.harm(zaraki);
        zaraki.setHealth(zaraki.getMaxHealth() * 0.2F);
        helper.assertTrue(CaptainArt.SWING.harm(zaraki) > whole * 1.25, "hurt, he strikes no harder");
        zaraki.discard();
        helper.succeed();
    }

    /** One of them that a blow has brought to half its health, and that is then in its Bankai. */
    private static Captain released(GameTestHelper helper, Person person, Player soul) {
        Captain captain = against(helper, person, soul);
        captain.hurt(captain.level().damageSources().playerAttack(soul), 100_000.0F);
        return captain;
    }

    /**
     * No blow takes one past half its health before it has called on all it has, and none does anything while it does. Then it is
     * stronger, with another sword if that is a Bankai, begins with what is its Bankai's, and is itself again after the fight.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void atHalfItsHealthEachCallsOnAllItHas(GameTestHelper helper) {
        List<Captain> all = new ArrayList<>();
        Map<Captain, Double> blows = new HashMap<>();
        Map<Captain, Integer> swords = new HashMap<>();
        Set<Captain> told = new HashSet<>();
        for (Person person : Person.values()) {
            Player soul = RoyalBoutTests.soul(helper, new Vec3(12.5, 2.0, 1.5 + person.ordinal()));
            Captain captain = against(helper, person, soul);
            captain.setPos(helper.absoluteVec(new Vec3(8.5, 2.0, 1.5 + person.ordinal())));
            blows.put(captain, captain.getAttributeValue(Attributes.ATTACK_DAMAGE));
            swords.put(captain, look(captain));
            strike(captain, captain.level().damageSources().playerAttack(soul), 100_000.0F);
            helper.assertTrue(Math.abs(captain.getHealth() / captain.getMaxHealth() - CaptainStyle.RELEASES_AT) < 0.01F && !captain.beaten() && captain.style().rousing(),
                    person + " is left with " + captain.getHealth() + " of " + captain.getMaxHealth());
            helper.assertTrue(strike(captain, captain.level().damageSources().playerAttack(soul), 4.0F) == 0.0F, person + " can be struck as it calls");
            all.add(captain);
        }
        helper.onEachTick(() -> all.stream().filter(captain -> !captain.isRemoved() && captain.telling() && captain.released()).forEach(told::add));
        helper.startSequence().thenExecuteAfter(CaptainStyle.ROUSES - 3, () -> helper.assertTrue(all.stream().noneMatch(Captain::released), "one is there too soon"))
                .thenExecuteAfter(6, () -> all.forEach(captain -> {
                    Person person = captain.person();
                    helper.assertTrue(captain.released() && captain.getAttributeValue(Attributes.ATTACK_DAMAGE) > blows.get(captain) * 1.05, person + " is no stronger");
                    helper.assertTrue((look(captain) != swords.get(captain)) == person.hasBankai(), person + " has in its hand " + look(captain));
                    helper.assertTrue(CaptainArt.of(person).stream().anyMatch(CaptainArt::released) == (person.hasBankai() || person == Person.ZARAKI), person + " has " + CaptainArt.of(person));
                    helper.assertTrue(strike(captain, captain.level().damageSources().playerAttack(captain.foe()), 4.0F) > 3.0F && !captain.beaten(), person + " can't be struck any more");
                })).thenWaitUntil(() -> helper.assertTrue(all.stream().filter(captain -> CaptainArt.of(captain.person()).stream().anyMatch(CaptainArt::released)).allMatch(told::contains),
                        "not all have begun what is their Bankai's, but " + told)).thenExecute(() -> all.forEach(captain -> {
                    captain.standDown();
                    helper.assertTrue(!captain.released() && captain.getMainHandItem().isEmpty() && captain.getAttribute(Attributes.ATTACK_DAMAGE).getModifiers().isEmpty(),
                            captain.person() + " keeps something of its Bankai");
                    captain.discard();
                })).thenSucceed();
    }

    private static int look(Captain captain) {
        return captain.getMainHandItem().get(DataComponents.CUSTOM_MODEL_DATA).value();
    }

    /** What touches Yamamoto burns, but not what shoots at him; and Kyōraku's wounds are his foe's too. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void someBankaiStrikeBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player near = RoyalBoutTests.soul(helper, new Vec3(14.5, 2.0, 2.5)), far = RoyalBoutTests.soul(helper, new Vec3(14.5, 2.0, 7.5)), third = RoyalBoutTests.soul(helper, new Vec3(14.5, 2.0, 12.5));
        Captain yamamoto = released(helper, Person.YAMAMOTO, near), other = released(helper, Person.YAMAMOTO, far), kyoraku = released(helper, Person.KYORAKU, third);
        List<Captain> all = List.of(yamamoto, other, kyoraku);
        float[] burnt = {0.0F};
        all.forEach(captain -> captain.setNoAi(true));
        Marker from = new Marker(EntityType.MARKER, level);
        from.setPos(far.getEyePosition());
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(all.stream().allMatch(Captain::released), "they are not in their Bankai")).thenExecute(() -> {
            strike(yamamoto, level.damageSources().playerAttack(near), 4.0F);
            strike(other, level.damageSources().source(DamageTypes.INDIRECT_MAGIC, from, far), 4.0F);
            helper.assertTrue(near.isOnFire() && !far.isOnFire(), "who touched him burns: " + near.isOnFire() + ", who shot at him: " + far.isOnFire());
            helper.assertTrue(third.getHealth() == third.getMaxHealth(), "hurt already");
            strike(kyoraku, level.damageSources().playerAttack(third), 20.0F);
            burnt[0] = near.getHealth();
        }).thenWaitUntil(() -> helper.assertTrue(near.getHealth() < burnt[0], "it burns, and it does nothing")).thenWaitUntil(() -> helper.assertTrue(third.getHealth() < third.getMaxHealth(), "nothing of his wound is his foe's"))
                .thenExecute(() -> QuincyArtsTests.discardAll(all)).thenSucceed();
    }

    /** Komamura's giant stands behind him, and what strikes it strikes him; Mayuri's caterpillar comes; and neither outlasts the fight. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theGiantAndTheCaterpillarStandByThem(GameTestHelper helper) {
        Player first = RoyalBoutTests.soul(helper, new Vec3(14.5, 2.0, 5.5)), second = RoyalBoutTests.soul(helper, new Vec3(14.5, 2.0, 11.5));
        Captain komamura = released(helper, Person.KOMAMURA, first), mayuri = released(helper, Person.MAYURI, second);
        komamura.setNoAi(true);
        mayuri.setNoAi(true);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(giants(helper).size() == 1 && caterpillars(helper).size() == 1, "there are " + giants(helper) + " and " + caterpillars(helper));
        }).thenExecute(() -> {
            Myoo giant = giants(helper).getFirst();
            helper.assertTrue(giant.form() == Myoo.Form.WHOLE, "it is " + giant.form());
            float before = komamura.getHealth();
            komamura.invulnerableTime = 0;
            giant.hurt(helper.getLevel().damageSources().playerAttack(first), 4.0F);
            helper.assertTrue(komamura.getHealth() < before - 3.0F, "he feels nothing of it");
            komamura.standDown();
            mayuri.standDown();
        }).thenWaitUntil(() -> helper.assertTrue(giants(helper).isEmpty() && caterpillars(helper).isEmpty(), "they stay after the fight"))
                .thenExecute(() -> QuincyArtsTests.discardAll(List.of(komamura, mayuri))).thenSucceed();
    }

    private static List<Myoo> giants(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Myoo.class, helper.getBounds().inflate(6.0));
    }

    private static List<Konjiki> caterpillars(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Konjiki.class, helper.getBounds().inflate(6.0));
    }

    /** The great missile leaves Soi Fon off balance, and then a blow does more; and Byakuya keeps the white blade for the end. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theMissileLeavesHerOpen(GameTestHelper helper) {
        Player soul = RoyalBoutTests.soul(helper, new Vec3(14.5, 2.0, 7.5));
        Captain soiFon = released(helper, Person.SOI_FON, soul), byakuya = against(helper, Person.BYAKUYA, soul);
        byakuya.setNoAi(true);
        helper.assertTrue(!CaptainArt.HAKUTEIKEN.suits(byakuya, 5.0, 0.5F) && CaptainArt.HAKUTEIKEN.suits(byakuya, 5.0, 0.2F), "when he makes the white blade");
        helper.assertTrue(!CaptainArt.now(byakuya).contains(CaptainArt.GOKEI), "he has it already");
        helper.onEachTick(() -> soul.setHealth(soul.getMaxHealth()));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(soiFon.style().open(), "she is not off balance")).thenExecute(() -> {
            float harm = strike(soiFon, soiFon.level().damageSources().playerAttack(soul), 4.0F);
            helper.assertTrue(Math.abs(harm - 4.0F * CaptainStyle.OPEN) < 0.2F, "a blow of 4 does " + harm);
            QuincyArtsTests.discardAll(List.of(soiFon, byakuya));
        }).thenSucceed();
    }
}
