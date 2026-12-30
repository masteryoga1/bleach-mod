package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Suzumushi, whose wielder is a mock with its ticks given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SuzumushiTests {
    private SuzumushiTests() {
    }

    private static List<Integer> felled(List<Husk> foes) {
        return foes.stream().map(foe -> foe.hasEffect(ModEffects.BAKUDO_HELD) && foe.hasEffect(ModEffects.BAKUDO_BOUND)
                ? foe.getEffect(ModEffects.BAKUDO_HELD).getDuration() : 0).toList();
    }

    /**
     * It sings, for 8%, and all who are near fall down for three seconds, before him and behind, unhurt; nobody further
     * off does, nor behind a wall. It does not sing again at once, but may rain. Kills: a song that is aimed; one that
     * wounds; one that only holds the feet.
     */
    @GameTest(template = "field")
    public static void whoHearsItFalls(GameTestHelper helper) {
        for (int y = 2; y < 6; y++) {
            for (int z = 2; z < 5; z++) {
                helper.setBlock(5, y, z, Blocks.STONE);
            }
        }
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 2.5, 9.0),
                WhirlTests.husk(helper, 5.5, 1.5), WhirlTests.husk(helper, 15.4, 14.0));
        Player kaname = WhirlTests.wielder(helper, ZanpakutoSpirits.SUZUMUSHI, 5.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(kaname, false), felled(foes),
                foes.stream().allMatch(foe -> foe.getHealth() == foe.getMaxHealth()), KazeshiniTests.press(kaname, false).getFirst(),
                KazeshiniTests.press(kaname, true).getFirst()));
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 408), List.of(60, 60, 0, 0), true,
                GatherResult.COOLDOWN, GatherResult.GATHERING)), "the song gave " + log);
        helper.succeed();
    }

    /**
     * Whom it has just felled hears it no more for a while. Kills: a song that keeps one body down for ever.
     */
    @GameTest(template = "field")
    public static void itFellsNobodyTwice(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0));
        Player kaname = WhirlTests.wielder(helper, ZanpakutoSpirits.SUZUMUSHI, 5.0);
        KazeshiniTests.press(kaname, false);
        foes.getFirst().removeAllEffects();
        ShikaiEvents.forgetWaits(SoulLogic.get(kaname));
        List<Object> log = List.of(KazeshiniTests.press(kaname, false).getFirst(), felled(foes));
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of(0))), "it gave " + log);
        helper.succeed();
    }

    /**
     * Sneaking, for 12%, blades come down where he looks, five times, on whoever is under them, and on nobody beside; they
     * are gone after that, and at once if his blade is. Kills: a rain on him who called it, or with no end; one that a
     * body's first wound keeps off it; one that goes on without him.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void bladesRain(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 10.0, 8.0), WhirlTests.husk(helper, 12.5, 8.0),
                WhirlTests.husk(helper, 10.0, 13.0));
        Player kaname = WhirlTests.wielder(helper, ZanpakutoSpirits.SUZUMUSHI, 2.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(kaname, true)));
        foes.forEach(foe -> foe.setNoGravity(true));
        log.add(KazeshiniTests.run(helper, kaname, 0, 80, foes));
        log.add(KazeshiniTests.press(kaname, true).getFirst());
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 612), List.of("12=[78, 78, 0]", "24=[78, 78, 0]",
                "36=[78, 78, 0]", "48=[78, 78, 0]", "60=[78, 78, 0]"), GatherResult.COOLDOWN)), "the rain gave " + log);
        helper.succeed();
    }

    /** A Hollow purified in the dark stirs what leads to it, and one by torchlight does not. */
    @GameTest(template = "field")
    public static void theDarkLeadsToIt(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.moveTo(helper.absoluteVec(new Vec3(8.5, 2.0, 8.5)));
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        List<Object> log = new ArrayList<>();
        for (BlockPos each : BlockPos.betweenClosed(new BlockPos(7, 2, 7), new BlockPos(9, 5, 9))) {
            if (each.getX() != 8 || each.getZ() != 8 || each.getY() == 5) {
                helper.setBlock(each, Blocks.STONE);
            }
        }
        IntSupplier light = () -> helper.getLevel().getMaxLocalRawBrightness(soul.blockPosition()); // Worked out on another thread.
        helper.startSequence().thenIdle(5).thenWaitUntil(() -> GateTests.patiently(helper, light.getAsInt() == 0, "it is not dark")).thenExecute(() -> {
            HollowEvents.onPurified(soul, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 3, 3), soul.getMainHandItem());
            log.add(data.zanpakuto().affinity(Nature.GLOOM));
            helper.setBlock(8, 4, 8, Blocks.GLOWSTONE);
        }).thenWaitUntil(() -> GateTests.patiently(helper, light.getAsInt() > 10, "it is not light")).thenExecute(() -> {
            HollowEvents.onPurified(soul, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 3, 3), soul.getMainHandItem());
            log.add(data.zanpakuto().affinity(Nature.GLOOM));
            helper.assertTrue(log.equals(List.of(2, 2)), "the dark gave " + log);
        }).thenSucceed();
    }
}
