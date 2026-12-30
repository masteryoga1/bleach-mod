package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.RyumonAxe;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.Result;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Ryūmon Hōzukimaru, Hōzukimaru's Bankai, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RyumonTests {
    private RyumonTests() {
    }

    /** A mock in the middle of the field, looking east, in the Bankai, hardy and so far mastered. */
    private static Player ikkaku(GameTestHelper helper, int stage) {
        Player his = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.HOZUKIMARU, stage);
        BankaiSpiritTests.stand(helper, his, new Vec3(8.0, 2.0, 8.0));
        GrimmjowKitTests.face(his, -90.0F);
        his.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        his.setHealth(200.0F);
        run(helper, his, 0, 0, List.of());
        return his;
    }

    /** What each of these lost, in tenths, tick by tick from now, where any lost anything. They are whole after each. */
    private static List<String> run(GameTestHelper helper, Player his, int first, int last, List<Husk> foes) {
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            long now = helper.getLevel().getGameTime() + tick;
            ShikaiEvents.tickArt(helper.getLevel(), his, SoulLogic.get(his), now);
            ShikaiEvents.mindArts(helper.getLevel(), his, SoulLogic.get(his), now);
            List<Integer> lost = foes.stream().map(foe -> {
                int gone = Math.round(10.0F * (foe.getMaxHealth() - foe.getHealth()));
                foe.setHealth(foe.getMaxHealth());
                return gone;
            }).toList();
            if (lost.stream().anyMatch(gone -> gone != 0)) {
                log.add(tick + "=" + lost);
            }
            foes.forEach(foe -> foe.invulnerableTime = Math.max(0, foe.invulnerableTime - 1));
        }
        return log;
    }

    /** How much of the crest is red, in hundredths, by the axes he has out: one, while he holds the Bankai. */
    private static List<Integer> crest(GameTestHelper helper, Player his) {
        return helper.getLevel().getEntities(ModEntities.RYUMON_AXE.get(), his.getBoundingBox().inflate(12.0),
                (RyumonAxe axe) -> axe.owner() == his).stream().map(axe -> Math.round(100.0F * axe.crest())).toList();
    }

    /**
     * The key held, the axe goes round him three times and strikes everybody within its chain, before and behind, a little
     * harder each time as the dragon wakes, and nobody further off; let go, it comes back after the round it is in, and
     * swung at nobody it wakes the dragon a little all the same. Kills: a blow on one side; the Shikai's staves in Bankai;
     * a crest that adds nothing, or that only a wound fills.
     */
    @GameTest(template = "field")
    public static void theAxeGoesRound(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 12, 8), BankaiArtsTests.stout(helper, 4, 8),
                BankaiArtsTests.stout(helper, 8, 15));
        Player his = ikkaku(helper, 1);
        SoulData data = SoulLogic.get(his);
        List<Object> log = new ArrayList<>(List.of(crest(helper, his), KazeshiniTests.press(his, false)));
        log.add(run(helper, his, 0, 60, foes));
        log.addAll(List.of(crest(helper, his), KazeshiniTests.press(his, false).getFirst()));
        ShikaiEvents.forgetWaits(data);
        foes.forEach(Husk::discard);
        log.add(KazeshiniTests.press(his, false).getFirst());
        run(helper, his, 0, 3, List.of());
        ShikaiEvents.fire(his);
        run(helper, his, 4, 60, List.of());
        log.add(crest(helper, his));
        helper.assertTrue(log.equals(List.of(List.of(0), List.of(GatherResult.GATHERING, 357), List.of("7=[282, 282, 0]",
                "21=[323, 323, 0]", "35=[368, 368, 0]"), List.of(61), GatherResult.COOLDOWN, GatherResult.GATHERING, List.of(65))),
                "the axe gave " + log);
        helper.succeed();
    }

    /**
     * A wound he gives fills the crest by its share of ten arts' worth, and one he takes by twice that; a fall does not.
     * All red, his blade cuts 1.8 times as hard as before. Sealed, axe and red are gone, and called again it starts grey.
     * Kills: a crest that a fall fills, that ebbs or that outlives the Bankai; a blade that is no harder for it.
     */
    @GameTest(template = "field")
    public static void theDragonWakes(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 10, 8);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900.0);
        foe.setHealth(900.0F);
        Player his = ikkaku(helper, 1);
        List<Object> log = new ArrayList<>();
        foe.hurt(his.damageSources().playerAttack(his), 20.0F);
        log.addAll(List.of(run(helper, his, 0, 200, List.of(foe)), crest(helper, his)));
        his.hurt(his.damageSources().fall(), 40.0F);
        his.invulnerableTime = 0;
        his.setHealth(200.0F);
        run(helper, his, 0, 1, List.of());
        log.add(crest(helper, his));
        his.hurt(foe.damageSources().mobAttack(foe), 40.0F);
        double wound = 200.0 - his.getHealth();
        run(helper, his, 0, 1, List.of());
        log.addAll(List.of(Math.round(wound), crest(helper, his)));
        foe.hurt(his.damageSources().playerAttack(his), 400.0F);
        run(helper, his, 0, 20, List.of(foe));
        foe.hurt(his.damageSources().playerAttack(his), 20.0F);
        log.addAll(List.of(crest(helper, his), run(helper, his, 0, 1, List.of(foe))));
        ShikaiEvents.forceSeal(his, SoulLogic.get(his), null);
        run(helper, his, 0, 1, List.of());
        helper.runAfterDelay(3, () -> {
            log.add(crest(helper, his));
            his.tickCount += ShikaiEvents.SETTLE_TICKS;
            BankaiReleaseTests.toBankai(helper, his);
            run(helper, his, 0, 1, List.of());
            log.add(crest(helper, his));
            helper.assertTrue(log.equals(List.of(List.of("0=[200]"), List.of(5), List.of(5), 40L, List.of(25), List.of(100),
                    List.of("0=[360]"), List.of(), List.of(0))), "the dragon gave " + log);
            helper.succeed();
        });
    }

    /**
     * The dance cuts whoever is near him five times and turns an arrow back, and fills half the crest by itself; the bloom
     * is refused before the dragon is red all over, and then falls on everybody before him for seven arts' worth, once, and
     * leaves the crest grey. Kills: a dance that lets a shot through; a bloom too early, behind him, or that keeps the red.
     */
    @GameTest(template = "field")
    public static void theDanceAndTheBloom(GameTestHelper helper) {
        Husk near = BankaiArtsTests.stout(helper, 11, 8), behind = BankaiArtsTests.stout(helper, 2, 8),
                far = BankaiArtsTests.stout(helper, 15, 10);
        List<Husk> foes = List.of(near, behind, far);
        foes.forEach(foe -> {
            foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900.0);
            foe.setHealth(900.0F);
        });
        Player his = ikkaku(helper, 3);
        SoulData data = SoulLogic.get(his);
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.NO_CREST, "the bloom of a grey dragon");
        his.setShiftKeyDown(false);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the dance");
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        arrow.setPos(helper.absoluteVec(new Vec3(8.0, 3.0, 10.5)));
        arrow.setDeltaMovement(0.0, 0.0, -1.0);
        helper.getLevel().addFreshEntity(arrow);
        List<Object> log = new ArrayList<>(List.of(run(helper, his, 0, 70, foes), arrow.getDeltaMovement().z > 0.0,
                crest(helper, his)));
        near.hurt(his.damageSources().playerAttack(his), 400.0F);
        run(helper, his, 0, 20, foes);
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        log.add(crest(helper, his));
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the bloom");
        his.setShiftKeyDown(false);
        log.addAll(List.of(run(helper, his, 0, 40, foes), crest(helper, his)));
        helper.assertTrue(log.equals(List.of(List.of("6=[148, 0, 0]", "18=[163, 0, 0]", "30=[178, 0, 0]", "42=[194, 0, 0]",
                "54=[211, 0, 0]"), true, List.of(72), List.of(100), List.of("20=[2737, 0, 2737]"), List.of(0))), "the arts gave " + log);
        helper.succeed();
    }

    /**
     * With nobody near, a dance wakes half of the dragon all the same, and a second one the rest, begun as in the game, a
     * tick before the first of its own. Kills: a dance that leaves it a hair short, so that the bloom is refused.
     */
    @GameTest(template = "field")
    public static void twoDancesWakeAllOfIt(GameTestHelper helper) {
        Player his = ikkaku(helper, 3);
        SoulData data = SoulLogic.get(his);
        List<Object> log = new ArrayList<>();
        for (int dance = 0; dance < 2; dance++) {
            ShikaiEvents.forgetWaits(data);
            data.setReiryoku(data.maxReiryoku());
            BankaiArtsTests.comesTo(helper, his, Result.ART, "a dance");
            run(helper, his, 1, 61, List.of());
            log.add(crest(helper, his));
        }
        ShikaiEvents.forgetWaits(data);
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the bloom");
        helper.assertTrue(log.equals(List.of(List.of(50), List.of(100))), "the dances woke " + log);
        helper.succeed();
    }
}
