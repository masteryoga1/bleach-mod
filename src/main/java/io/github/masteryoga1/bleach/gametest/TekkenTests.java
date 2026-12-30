package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.Result;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tekken Tachikaze, Tachikaze's Bankai, on empty fields. Losses are in tenths, of husks that wear nothing. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TekkenTests {
    private TekkenTests() {
    }

    /** A soul in his Bankai in the middle of the field, at this stage of his mastery, that looks at this one. */
    private static Player kensei(GameTestHelper helper, int stage, LivingEntity on) {
        Player kensei = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.TACHIKAZE, stage);
        BankaiSpiritTests.stand(helper, kensei, new Vec3(8.0, 2.0, 8.0));
        BankaiArtsTests.face(kensei, on);
        return kensei;
    }

    /**
     * A blow swung in full explodes: who stands by the one it lands on takes half of that, and who stands off nothing; one
     * struck again at once, with no swing in it, does not. Kills: a blade that explodes at any touch; one that spares the
     * one beside.
     */
    @GameTest(template = "field")
    public static void everyFullBlowExplodes(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 10.0, 8.0), WhirlTests.husk(helper, 11.0, 9.0), WhirlTests.husk(helper, 13.0, 13.0));
        Player kensei = kensei(helper, 1, foes.getFirst());
        kensei.setSprinting(true); // Such a blow does not sweep.
        kensei.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        kensei.attack(foes.getFirst());
        List<Integer> full = foes.stream().map(WhirlTests::lost).toList();
        kensei.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(4.0);
        kensei.attack(foes.getFirst());
        List<Integer> half = foes.stream().map(WhirlTests::lost).toList();
        helper.assertTrue(full.get(0) > 78 + half.get(0) && full.subList(1, 3).equals(List.of(39, 0)) && half.get(0) > 0
                && half.subList(1, 3).equals(List.of(0, 0)), "the blows did " + full + " and " + half);
        helper.succeed();
    }

    /**
     * With the key held, and somebody in reach, his fist goes off every fifth of a second for as long as it is, three seconds
     * at the most, and rests after; with nobody in reach there is nothing to pay for. Kills: one that goes on when let go, or
     * for ever; one that wants no foe.
     */
    @GameTest(template = "field")
    public static void hisFistStaysAndGoesOff(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 10.0, 8.0), WhirlTests.husk(helper, 11.0, 9.0));
        Player kensei = kensei(helper, 1, foes.getFirst());
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(kensei, false).getFirst()));
        log.add(KazeshiniTests.run(helper, kensei, 0, 10, foes));
        ShikaiEvents.fire(kensei);
        log.add(KazeshiniTests.run(helper, kensei, 11, 40, foes).size());
        log.add(KazeshiniTests.press(kensei, false).getFirst());
        ShikaiEvents.forgetWaits(SoulLogic.get(kensei));
        log.add(KazeshiniTests.press(kensei, false).getFirst());
        log.add(KazeshiniTests.run(helper, kensei, 0, 100, foes).size());
        ShikaiEvents.fire(kensei);
        ShikaiEvents.forgetWaits(SoulLogic.get(kensei));
        GrimmjowKitTests.face(kensei, 90.0F);
        log.add(KazeshiniTests.press(kensei, false));
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of("4=[59, 29]", "8=[59, 29]"), 0, GatherResult.COOLDOWN,
                GatherResult.GATHERING, 15, List.of(GatherResult.NOBODY, 0))), "it gave " + log);
        helper.succeed();
    }

    /**
     * Sandbag Beat wants a foe in sight, brings its wielder to him, and gives him twelve blows, the last of which throws him.
     * Kills: one that beats from afar with nobody there; blows that swallow each other.
     */
    @GameTest(template = "field")
    public static void twelveBlowsForOne(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 13.0, 8.0), WhirlTests.husk(helper, 8.0, 13.0));
        Player kensei = kensei(helper, 2, foes.getFirst());
        GrimmjowKitTests.face(kensei, 90.0F);
        BankaiArtsTests.comesTo(helper, kensei, Result.NO_TARGET, "Sandbag Beat for nobody");
        BankaiArtsTests.face(kensei, foes.getFirst());
        BankaiArtsTests.comesTo(helper, kensei, Result.ART, "Sandbag Beat");
        List<String> log = KazeshiniTests.run(helper, kensei, 0, 80, foes);
        List<Object> state = List.of(log.size(), log.getFirst(), log.getLast(), kensei.getDeltaMovement().x > 0.5,
                foes.getFirst().getDeltaMovement().x > 1.0);
        helper.assertTrue(state.equals(List.of(12, "6=[55, 0]", "39=[55, 0]", true, true)), "it gave " + state + " of " + log);
        helper.succeed();
    }

    /**
     * Danchi goes off in rings, one after another, about him: whoever stands near is met by the first that reaches him, and
     * by none after, and thrown up. Kills: a blast all at once; one that strikes with every ring.
     */
    @GameTest(template = "field")
    public static void theGroundGoesOffInRings(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 9.0, 8.0), WhirlTests.husk(helper, 4.0, 8.0), WhirlTests.husk(helper, 8.0, 14.0));
        Player kensei = kensei(helper, 3, foes.getFirst());
        kensei.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, kensei, Result.ART, "Danchi");
        List<String> log = KazeshiniTests.run(helper, kensei, 0, 60, foes);
        List<Boolean> up = foes.stream().map(foe -> foe.getDeltaMovement().y > 0.5).toList();
        helper.assertTrue(log.equals(List.of("14=[977, 0, 0]", "16=[0, 977, 0]", "18=[0, 0, 977]")) && up.equals(List.of(true, true, true)),
                "they lost " + log + ", thrown up " + up);
        helper.succeed();
    }
}
