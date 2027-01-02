package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.MaterialisedSpirit;
import io.github.masteryoga1.bleach.entity.PersonSpirit;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiMastery;
import io.github.masteryoga1.bleach.soul.Materialisation;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoBond;
import io.github.masteryoga1.bleach.zanpakuto.SwordColours;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Bankai of the swords that players make up: what each of them brings, its two arts, its name and its looks. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OwnBankaiTests {
    private OwnBankaiTests() {
    }

    private static SwordDesign of(SwordDesign.Might might) {
        return new SwordDesign("Test", "Go", "Big Test", 1, 2, 3, 4, SwordDesign.Shape.FANG, SwordDesign.Guard.NONE, SwordDesign.Element.STONE,
                SwordDesign.First.RING, SwordDesign.Second.WALL, SwordDesign.Feel.EVEN, might);
    }

    /** One in the Bankai of such a sword, at this stage of its mastery, in the middle of the field, who looks east. */
    private static Player wielder(GameTestHelper helper, SwordDesign design, int stage) {
        Player soul = OwnSwordTests.ready(helper);
        SoulData data = SoulLogic.get(soul);
        long now = helper.getLevel().getGameTime();
        String no = OwnSwords.make(soul, data, design, now);
        ZanpakutoSpirit spirit = ZanpakutoSpirits.get(helper.getLevel(), data.zanpakuto().spirit()).orElseThrow();
        BankaiLogic.reach(data, BankaiLogic.nameOf(spirit).orElseThrow(), now);
        ZanpakutoBond bond = data.zanpakuto();
        data.setZanpakuto(bond.withBankai(bond.bankai().withMastery(BankaiMastery.ticksFor(stage))));
        data.setReiryoku(data.maxReiryoku());
        BankaiSpiritTests.stand(helper, soul, new Vec3(4.0, 2.0, 8.0));
        GrimmjowKitTests.face(soul, -90.0F);
        BankaiReleaseTests.toBankai(helper, soul);
        soul.tickCount += ShikaiEvents.SETTLE_TICKS;
        data.setReiryoku(data.maxReiryoku());
        helper.assertTrue(no == null && BankaiForms.inBankai(soul, data), "it is not in Bankai: " + no);
        return soul;
    }

    /** These ticks after now, and what each of these lost in each in which one did. */
    private static List<String> run(GameTestHelper helper, Player soul, int first, int last, List<Husk> foes) {
        SoulData data = SoulLogic.get(soul);
        long now = helper.getLevel().getGameTime();
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.mindArts(helper.getLevel(), soul, data, now + tick);
            ShikaiEvents.tickArt(helper.getLevel(), soul, data, now + tick);
            List<Integer> lost = foes.stream().map(WhirlTests::lost).toList();
            if (lost.stream().anyMatch(each -> each != 0)) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    private static List<Integer> sweep(Player soul, List<Husk> foes) {
        soul.setOnGround(true);
        soul.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        soul.attack(foes.getFirst());
        return foes.stream().map(WhirlTests::lost).toList();
    }

    private static List<Integer> blow(Player soul, List<Husk> foes) {
        soul.setSprinting(true); // Such a blow does not sweep.
        soul.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        soul.attack(foes.getFirst());
        return foes.stream().map(WhirlTests::lost).toList();
    }

    private static List<Long> body(Player soul) {
        return List.of(Attributes.ENTITY_INTERACTION_RANGE, Attributes.KNOCKBACK_RESISTANCE, Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH,
                        Attributes.FALL_DAMAGE_MULTIPLIER, Attributes.GRAVITY).stream().map(each -> Math.round(1000.0 * soul.getAttributeValue(each))).toList();
    }

    /**
     * A storm strikes by itself, every other second, whoever is after him, and nobody who only stands by. Kills: one that
     * never strikes, or strikes those who did nothing.
     */
    @GameTest(template = "field")
    public static void aStormStrikesWhoFightsHim(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 4.0, 11.0), WhirlTests.husk(helper, 13.0, 8.0));
        Player soul = wielder(helper, of(SwordDesign.Might.STORM), 0);
        foes.getFirst().setTarget(soul);
        foes.getLast().setTarget(soul);
        List<String> log = run(helper, soul, 1, 90, foes);
        helper.assertTrue(log.equals(List.of("1=[98, 0, 0]", "41=[98, 0, 0]", "81=[98, 0, 0]")), "it struck " + log);
        helper.succeed();
    }

    /**
     * A full blow of a giant blade goes on to who stands by, and a swarm sends three little blades after whom he struck, one
     * after the other. Kills: one that adds nothing, strikes those far off, or is as strong as the blow.
     */
    @GameTest(template = "field")
    public static void aBlowBringsMore(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.0, 8.0), WhirlTests.husk(helper, 7.0, 9.5), WhirlTests.husk(helper, 6.0, 13.0));
        Player plain = wielder(helper, of(SwordDesign.Might.WINGS), 0);
        int whole = blow(plain, foes).getFirst();
        plain.discard();
        Player giant = wielder(helper, of(SwordDesign.Might.GIANT), 0);
        List<Integer> swept = blow(giant, foes);
        List<String> after = run(helper, giant, 1, 20, foes);
        giant.discard();
        Player swarm = wielder(helper, of(SwordDesign.Might.SWARM), 0);
        int struck = blow(swarm, foes).getFirst();
        List<String> blades = run(helper, swarm, 1, 20, foes);
        helper.assertTrue(swept.equals(List.of(whole + 39, 78, 0)) && after.isEmpty() && struck == whole
                        && blades.equals(List.of("3=[27, 0, 0]", "6=[27, 0, 0]", "9=[27, 0, 0]")),
                "a blow does " + whole + ", a giant one " + swept + " and " + after + ", one with a swarm " + struck + " and " + blades);
        helper.succeed();
    }

    /** A blow that sweeps on to those beside brings it once all the same, and for whom it was meant. Kills: one for each who is swept. */
    @GameTest(template = "field")
    public static void aSweepingBlowBringsItOnce(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.0, 8.0), WhirlTests.husk(helper, 6.0, 9.0), WhirlTests.husk(helper, 6.0, 7.0));
        Player giant = wielder(helper, of(SwordDesign.Might.GIANT), 0);
        List<Integer> swept = sweep(giant, foes);
        giant.discard();
        Player swarm = wielder(helper, of(SwordDesign.Might.SWARM), 0);
        List<Integer> struck = sweep(swarm, foes);
        List<String> blades = run(helper, swarm, 1, 20, foes);
        int whole = struck.getFirst(), by = struck.get(1);
        helper.assertTrue(by > 0 && by < 30 && swept.getFirst() == whole + 39 && Math.abs(swept.get(1) - 78) <= by && swept.get(2).equals(swept.get(1)),
                "a sweep does " + struck + ", a giant one " + swept);
        helper.assertTrue(blades.equals(List.of("3=[27, 0, 0]", "6=[27, 0, 0]", "9=[27, 0, 0]")), "the swarm did " + blades);
        helper.succeed();
    }

    /**
     * What each gives the body while he holds it: reach, a firm stand, or speed, a high jump and a soft fall, which sneaking
     * ends; and all of it goes with the Bankai. An armour lets three quarters of a blow through. Kills: what stays after a
     * seal, or is another's.
     */
    @GameTest(template = "field")
    public static void whatTheBodyHasOfIt(GameTestHelper helper) {
        List<Object> log = new ArrayList<>();
        List<Float> fallen = new ArrayList<>();
        Husk foe = WhirlTests.husk(helper, 7.0, 8.0);
        for (SwordDesign.Might might : SwordDesign.Might.values()) {
            Player soul = wielder(helper, of(might), 0);
            soul.fallDistance = 50.0F;
            BankaiForms.keep(soul, SoulLogic.get(soul));
            List<Long> on = body(soul);
            soul.invulnerableTime = 0;
            soul.setHealth(20.0F);
            soul.hurt(helper.getLevel().damageSources().mobAttack(foe), 5.0F);
            log.add(might + " " + on + " " + Math.round(10.0F * (20.0F - soul.getHealth())));
            soul.setShiftKeyDown(true);
            BankaiForms.keep(soul, SoulLogic.get(soul));
            log.add(body(soul).getLast());
            ShikaiEvents.forceSeal(soul, SoulLogic.get(soul), null);
            log.add(body(soul));
            fallen.add(soul.fallDistance);
            soul.discard();
        }
        List<Long> none = List.of(3000L, 0L, 100L, 420L, 1000L, 80L);
        helper.assertTrue(log.equals(List.of("STORM " + none + " 29", 80L, none, "GIANT [4500, 0, 100, 420, 1000, 80] 29", 80L, none,
                "ARMOUR [3000, 1000, 100, 420, 1000, 80] 22", 80L, none, "WINGS [3000, 0, 120, 570, 0, 48] 29", 80L, none,
                "SWARM " + none + " 29", 80L, none)), "they had " + log);
        helper.assertTrue(fallen.equals(List.of(50.0F, 50.0F, 50.0F, 1.5F, 50.0F)), "once it is over they have fallen " + fallen);
        helper.succeed();
    }

    /**
     * Dairin goes out in four rings, each of which meets whom it reaches first; Tenchū goes through all before him and bursts
     * where it ends. Each leaves the sword's element. Kills: an art that is not there, one that strikes twice, or strikes
     * behind him.
     */
    @GameTest(template = "field")
    public static void itsTwoArts(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.0, 8.0), WhirlTests.husk(helper, 10.0, 8.0), WhirlTests.husk(helper, 4.0, 13.5),
                WhirlTests.husk(helper, 1.5, 8.0), WhirlTests.husk(helper, 14.0, 8.0));
        foes.forEach(foe -> foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0));
        Player soul = wielder(helper, of(SwordDesign.Might.WINGS), 3);
        float before = SoulLogic.get(soul).reiryoku();
        BankaiArtsTests.comesTo(helper, soul, ShikaiEvents.Result.ART, "Dairin");
        int cost = Math.round(1000.0F * (before - SoulLogic.get(soul).reiryoku()) / SoulLogic.get(soul).maxReiryoku());
        List<String> rings = run(helper, soul, 0, 40, foes);
        BankaiArtsTests.comesTo(helper, soul, ShikaiEvents.Result.RESTING, "Dairin again");
        boolean heavy = foes.getFirst().hasEffect(ModEffects.WEIGHT);
        SoulLogic.get(soul).setReiryoku(SoulLogic.get(soul).maxReiryoku());
        soul.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, soul, ShikaiEvents.Result.ART, "Tenchū");
        List<String> pillar = run(helper, soul, 0, 40, foes);
        helper.assertTrue(cost == 200 && heavy && rings.equals(List.of("10=[586, 0, 0, 0, 0]", "12=[0, 0, 0, 586, 0]", "14=[0, 586, 586, 0, 0]"))
                && pillar.equals(List.of("20=[1000, 1000, 0, 0, 1000]")), "they did " + rings + " for " + cost + ", and " + pillar);
        helper.succeed();
    }

    /**
     * Its spirit stands out with the soul's own sword in hand, its Bankai goes by the name it was given and takes another
     * when the sword is changed, and the blade is the greater one. Kills: a sword with no road to Bankai; a great name that
     * is stuck.
     */
    @GameTest(template = "field")
    public static void itsNameAndItsSpirit(GameTestHelper helper) {
        SwordDesign design = of(SwordDesign.Might.GIANT);
        Player soul = wielder(helper, design, 0);
        SoulData data = SoulLogic.get(soul);
        int look = ZanpakutoTests.model(soul.getMainHandItem());
        ZanpakutoSpirit spirit = ZanpakutoSpirits.get(helper.getLevel(), data.zanpakuto().spirit()).orElseThrow();
        MaterialisedSpirit body = Materialisation.create(helper.getLevel(), spirit);
        helper.assertTrue(body instanceof PersonSpirit && look == OwnSwords.model(design.shape(), design.guard()) + OwnSwords.GIANT
                && data.zanpakuto().bankai().name().getString().equals("Big Test"), "it is " + body + ", " + look + ", " + data.zanpakuto().bankai());
        body.setUp(soul, data.zanpakuto().spirit().orElseThrow(), spirit);
        helper.assertTrue(design.colours().equals(body.getMainHandItem().get(ModComponents.SWORD_COLOURS.get()))
                && ((PersonSpirit) body).shown().equals(data.zanpakuto().spirit()), "its spirit holds " + body.getMainHandItem().getComponents());
        body.discard();
        SwordDesign other = design.named("Kumo");
        SwordDesign cut = design.named("Abcdefghijklmnopqrstuv");
        helper.assertTrue(cut.bankai().equals("Big Abcdefghijklmnopqr") && cut.named("Ab").bankai().equals("Big Ab"), "a long name came to " + cut);
        helper.assertTrue(other.bankai().equals("Big Kumo") && design.called("A", "B", "C").named("D").bankai().equals("C")
                && OwnSwords.make(soul, data, other, helper.getLevel().getGameTime()) == null && data.zanpakuto().bankai().achieved()
                && data.zanpakuto().bankai().name().getString().equals("Big Kumo"), "by another name it is " + data.zanpakuto().bankai());
        helper.succeed();
    }

    /** All looks have numbers of their own, every choice has words, and a blade saved before there were any is read. */
    @GameTest(template = "empty")
    public static void everyOneHasLooksAndWords(GameTestHelper helper) {
        Set<Integer> looks = new HashSet<>();
        for (SwordDesign.Shape shape : SwordDesign.Shape.values()) {
            for (SwordDesign.Guard guard : SwordDesign.Guard.values()) {
                int look = OwnSwords.model(shape, guard);
                looks.addAll(List.of(look, look + OwnSwords.GREAT, look + OwnSwords.GIANT));
            }
        }
        helper.assertTrue(looks.size() == 3 * OwnSwords.MODELS && looks.stream().allMatch(look -> look >= OwnSwords.FIRST_MODEL
                && look < OwnSwords.FIRST_MODEL + 3 * OwnSwords.MODELS), "they are " + looks);
        for (SwordDesign.Might might : SwordDesign.Might.values()) {
            helper.assertTrue(Language.getInstance().has(might.key()) && Language.getInstance().has(might.key() + ".desc"), might + " has no words");
        }
        helper.assertTrue(Language.getInstance().has("bankai_art.bleach.dairin") && Language.getInstance().has("bankai_art.bleach.tenchu"), "an art has no name");
        SwordColours old = SwordColours.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"blade\": 1, \"power\": 2, \"hilt\": 3, \"metal\": 4}")).getOrThrow();
        helper.assertTrue(old.equals(new SwordColours(1, 2, 3, 4, SwordDesign.Might.STORM)), "it was read as " + old);
        helper.succeed();
    }
}
