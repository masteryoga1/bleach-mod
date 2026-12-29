package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.BlackSun;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Noose;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Fushi no Kōjō, Kazeshini's Bankai, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NooseTests {
    private NooseTests() {
    }

    /** A mock near the west side of the field, looking east, in the Bankai, whole and so far mastered. */
    private static Player hisagi(GameTestHelper helper, int stage) {
        Player hisagi = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.KAZESHINI, stage);
        BankaiSpiritTests.stand(helper, hisagi, new Vec3(1.5, 2.0, 8.0));
        GrimmjowKitTests.face(hisagi, -90.0F);
        return hisagi;
    }

    /** The key's answer to this soul, whole and with no wait, and what it cost him, in tenths. */
    private static List<Object> press(Player hisagi, boolean sneaks) {
        SoulData data = SoulLogic.get(hisagi);
        data.setReiryoku(data.maxReiryoku());
        hisagi.setShiftKeyDown(sneaks);
        GatherResult result = ShikaiEvents.gather(hisagi);
        hisagi.setShiftKeyDown(false);
        return List.of(result, Math.round(10.0F * (data.maxReiryoku() - data.reiryoku())));
    }

    private static List<BlackSun> suns(GameTestHelper helper, Player hisagi) {
        return helper.getLevel().getEntities(ModEntities.BLACK_SUN.get(), hisagi.getBoundingBox().inflate(8.0), sun -> true);
    }

    /** What each tick of the rope, counted from now, has this husk lose, in tenths, if it does. */
    private static List<String> mind(GameTestHelper helper, Player hisagi, int first, int last, Husk foe) {
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.mindArts(helper.getLevel(), hisagi, SoulLogic.get(hisagi), helper.getLevel().getGameTime() + tick);
            int lost = WhirlTests.lost(foe);
            if (lost != 0) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    /**
     * The sun is over him from the first tick. The key ties the husk he looks at, for 10%, and from then on it loses blood
     * each second, of which he has half; pressed again it drags it to him, for 5%. A husk past the rope's end is pulled
     * back. Sealed, the rope and the sun are gone. Kills: no sun, or two; a tie for nobody; a rope that does nothing, or each
     * tick; a drag that ties again; one that outlives the Bankai.
     */
    @GameTest(template = "field")
    public static void oneRopeTwoNecks(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 9.0, 8.0);
        Player hisagi = hisagi(helper, 1);
        SoulData data = SoulLogic.get(hisagi);
        GrimmjowKitTests.face(hisagi, 90.0F);
        List<Object> log = new ArrayList<>(List.of(press(hisagi, false)));
        GrimmjowKitTests.face(hisagi, -90.0F);
        log.addAll(List.of(mind(helper, hisagi, 0, 2, foe), suns(helper, hisagi).size(), press(hisagi, false),
                WhirlTests.lost(foe), Noose.tied(hisagi, data) == foe));
        hisagi.setHealth(10.0F);
        log.addAll(List.of(mind(helper, hisagi, 1, 45, foe), Math.round(10.0F * hisagi.getHealth()), press(hisagi, false)));
        ShikaiEvents.forgetWaits(data);
        GrimmjowKitTests.face(hisagi, 90.0F);
        log.addAll(List.of(press(hisagi, false), WhirlTests.lost(foe), foe.getDeltaMovement().x < -0.8));
        foe.setPos(helper.absoluteVec(new Vec3(14.9, 2.0, 8.0)));
        foe.setDeltaMovement(Vec3.ZERO);
        mind(helper, hisagi, 46, 47, foe);
        log.add(Math.round(100.0 * foe.getDeltaMovement().x));
        ShikaiEvents.forceSeal(hisagi, data, null);
        mind(helper, hisagi, 48, 48, foe);
        log.add(Noose.tied(hisagi, data) == null);
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.NOBODY, 0), List.of(), 1,
                List.of(GatherResult.GATHERING, 510), 235, true, List.of("20=59", "40=59"), 159, List.of(GatherResult.COOLDOWN, 0),
                List.of(GatherResult.GATHERING, 255), 313, true, -45L, true)), "the rope gave " + log);
        helper.succeed();
    }

    /**
     * With somebody tied, a blow that would kill him leaves him at 1 health and takes a fifth of his reiryoku; with too
     * little left, or nobody tied, it kills him; and an armour stand cannot be tied, nor does
     * a try at one let go whom he has. Kills: a life for nothing; one that never ends.
     */
    @GameTest(template = "field")
    public static void hisBloodDoesNotStop(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 6.0, 8.0);
        List<Object> log = new ArrayList<>();
        for (int way = 0; way < 3; way++) {
            Player hisagi = hisagi(helper, 1);
            SoulData data = SoulLogic.get(hisagi);
            if (way != 1) {
                press(hisagi, false);
            }
            data.setReiryoku(data.maxReiryoku() * (way == 2 ? 0.1F : 1.0F));
            hisagi.invulnerableTime = 0;
            hisagi.hurt(hisagi.damageSources().generic(), 500.0F);
            log.addAll(List.of(hisagi.isAlive(), Math.round(hisagi.getHealth()),
                    Math.round(100.0F * data.reiryoku() / data.maxReiryoku())));
        }
        foe.setPos(helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)));
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new Vec3(6.0, 2.0, 8.0));
        Player hisagi = hisagi(helper, 1);
        SoulData data = SoulLogic.get(hisagi);
        log.addAll(List.of(press(hisagi, false).getFirst(), Noose.tied(hisagi, data) == null, stand.isAlive()));
        stand.setPos(stand.position().add(0.0, 0.0, 4.0));
        ShikaiEvents.forgetWaits(data);
        log.add(press(hisagi, false).getFirst());
        stand.setPos(stand.position().add(0.0, 0.0, -4.0));
        ShikaiEvents.forgetWaits(data);
        log.addAll(List.of(press(hisagi, false).getFirst(), Noose.tied(hisagi, data) == foe));
        helper.assertTrue(log.equals(List.of(true, 1, 80, false, 0, 100, false, 0, 10, GatherResult.GATHERING, true, true,
                GatherResult.GATHERING, GatherResult.GATHERING, true)), "he had " + log);
        helper.succeed();
    }

    /**
     * Kusari Arashi closes on the husk and one beside it after its ticks, and holds both; one further off is spared. Kōshukei
     * asks for somebody tied, lifts him, and drops him for 6 of a Getsuga Tenshō's base and half again, at a third of his
     * wielder's own health. Kills: a tick or a share off; a hold on nobody; a hanging for free, or of nobody.
     */
    @GameTest(template = "field")
    public static void theStormAndTheGallows(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 8, 8), BankaiArtsTests.stout(helper, 8, 10),
                BankaiArtsTests.stout(helper, 8, 14));
        Player hisagi = hisagi(helper, 3);
        SoulData data = SoulLogic.get(hisagi);
        long now = helper.getLevel().getGameTime();
        List<Object> log = new ArrayList<>();
        BankaiArtsTests.face(hisagi, foes.getFirst());
        BankaiArtsTests.comesTo(helper, hisagi, Result.ART, "the storm");
        ShikaiEvents.tickArt(helper.getLevel(), hisagi, data, now + 29);
        log.add(foes.stream().map(each -> Math.round(2000.0F - 10.0F * each.getHealth())).toList());
        ShikaiEvents.tickArt(helper.getLevel(), hisagi, data, now + 30);
        log.add(foes.stream().map(each -> Math.round(2000.0F - 10.0F * each.getHealth())).toList());
        log.add(foes.stream().map(each -> each.hasEffect(ModEffects.BAKUDO_HELD)).toList());
        foes.forEach(LivingEntity::removeAllEffects);
        foes.forEach(each -> each.setHealth(200.0F));
        hisagi.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, hisagi, Result.NO_NOOSE, "the gallows with nobody tied");
        press(hisagi, false);
        data.setReiryoku(data.maxReiryoku());
        foes.getFirst().getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        foes.getFirst().setHealth(400.0F);
        hisagi.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, hisagi, Result.ART, "the gallows");
        ShikaiEvents.tickArt(helper.getLevel(), hisagi, data, now + 1);
        log.addAll(List.of(foes.getFirst().getDeltaMovement().y > 0.2, Math.round(400.0F - foes.getFirst().getHealth())));
        ShikaiEvents.tickArt(helper.getLevel(), hisagi, data, now + 40);
        log.addAll(List.of(foes.getFirst().getDeltaMovement().y < -1.0, Math.round(4000.0F - 10.0F * foes.getFirst().getHealth()),
                Math.round(10.0F * hisagi.getHealth()), Math.round(10.0F * (float) hisagi.getAttributeValue(Attributes.MAX_HEALTH))));
        helper.assertTrue(log.equals(List.of(List.of(0, 0, 0), List.of(586, 586, 0), List.of(true, true, false), true, 0, true,
                2346, 140, 200)), "the arts gave " + log);
        helper.succeed();
    }
}
