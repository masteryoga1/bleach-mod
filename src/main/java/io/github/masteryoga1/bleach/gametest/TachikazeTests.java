package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tachikaze's cut and its thrust, on empty fields. Losses are in tenths, of husks that wear nothing. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TachikazeTests {
    private TachikazeTests() {
    }

    private static Player kensei(GameTestHelper helper) {
        return WhirlTests.wielder(helper, ZanpakutoSpirits.TACHIKAZE, 4.0);
    }

    /**
     * The cut strikes whoever stands in its line at once; half a second later its way explodes from the hand outwards, and
     * strikes each it reaches once, those beside the line too, and throws them; who stands off is spared. Kills: a way that
     * explodes at once, or all of it at a time; one that strikes twice whom two of its blasts reach.
     */
    @GameTest(template = "field")
    public static void itsWayExplodesAfterIt(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 11.0, 10.0), WhirlTests.husk(helper, 8.0, 13.0));
        Player kensei = kensei(helper);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(kensei, false)));
        log.add(KazeshiniTests.run(helper, kensei, 0, 25, foes));
        log.add(foes.stream().map(foe -> foe.getDeltaMovement().y > 0.2).toList());
        log.add(KazeshiniTests.press(kensei, false).getFirst());
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 357), List.of("0=[78, 0, 0]", "9=[182, 0, 0]",
                "11=[0, 182, 0]"), List.of(true, true, false), GatherResult.COOLDOWN)), "it gave " + log);
        helper.succeed();
    }

    /**
     * Bakudantsuki waits for as long as the key is held; let go, it strikes the first it meets and bursts there, on who
     * stands near too, but goes no further. Let go at once it does half as much. Kills: a thrust that goes by itself at
     * once; one that goes through; one that strikes whom it meets twice.
     */
    @GameTest(template = "field")
    public static void theThrustIsChargedFirst(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 9.0, 8.0), WhirlTests.husk(helper, 10.0, 9.5), WhirlTests.husk(helper, 13.0, 8.0));
        Player kensei = kensei(helper);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(kensei, true)));
        log.add(KazeshiniTests.run(helper, kensei, 0, 35, foes));
        ShikaiEvents.fire(kensei);
        log.add(KazeshiniTests.run(helper, kensei, 36, 60, foes));
        log.add(KazeshiniTests.press(kensei, true).getFirst());
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 510), List.of(), List.of("36=[521, 521, 0]"),
                GatherResult.COOLDOWN)), "it gave " + log);
        helper.succeed();
    }

    /** At arm's length it does two fifths more, and held too long it goes by itself. Kills: a bonus from afar only. */
    @GameTest(template = "field")
    public static void itIsWorstAtArmsLength(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.0, 8.0), WhirlTests.husk(helper, 12.0, 8.0));
        Player kensei = kensei(helper);
        KazeshiniTests.press(kensei, true);
        List<String> log = KazeshiniTests.run(helper, kensei, 0, 70, foes);
        helper.assertTrue(log.equals(List.of("50=[730, 0]")), "it gave " + log);
        helper.succeed();
    }

    /** Sealed while it is charged, its light goes with it. Kills: one that shines on, and goes off by itself. */
    @GameTest(template = "field")
    public static void sealedItsLightGoes(GameTestHelper helper) {
        Player kensei = kensei(helper);
        List<Integer> log = new ArrayList<>();
        KazeshiniTests.press(kensei, true);
        KazeshiniTests.run(helper, kensei, 0, 5, List.of());
        for (boolean seals : new boolean[] {false, true}) {
            if (seals) {
                ShikaiEvents.seal(kensei);
            }
            log.add(helper.getLevel().getEntities(ModEntities.CERO_BEAM.get(), kensei.getBoundingBox().inflate(6.0),
                    beam -> !beam.isRemoved()).size());
        }
        helper.assertTrue(log.equals(List.of(1, 0)), "lights: " + log);
        helper.succeed();
    }

    /** A Hollow purified where the two bodies touch stirs what leads to it, and one further off does not. */
    @GameTest(template = "field")
    public static void whoComesCloseIsLedToIt(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.moveTo(helper.absoluteVec(new Vec3(3.5, 2.0, 6.0)));
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        List<Integer> log = new ArrayList<>();
        for (int z : new int[] {12, 5}) {
            HollowEvents.onPurified(soul, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 3, z), soul.getMainHandItem());
            log.add(data.zanpakuto().affinity(Nature.CLINCH));
        }
        helper.assertTrue(log.equals(List.of(0, 2)), "it stirred " + log);
        helper.succeed();
    }
}
