package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ChainedSickle;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Kazeshini's sickles, thrown by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KazeshiniTests {
    private KazeshiniTests() {
    }

    /** The key's answer to this soul, whole, sneaking as said, and what it cost him, in tenths. */
    private static List<Object> press(Player hisagi, boolean sneaks) {
        SoulData data = SoulLogic.get(hisagi);
        data.setReiryoku(data.maxReiryoku());
        hisagi.setShiftKeyDown(sneaks);
        GatherResult result = ShikaiEvents.gather(hisagi);
        hisagi.setShiftKeyDown(false);
        return List.of(result, Math.round(10.0F * (data.maxReiryoku() - data.reiryoku())));
    }

    /** Each tick, counted from the press, in which one of these lost something, with what each did, in tenths. */
    private static List<String> run(GameTestHelper helper, Player hisagi, int first, int last, List<Husk> foes) {
        long now = helper.getLevel().getGameTime();
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), hisagi, SoulLogic.get(hisagi), now + tick);
            List<Integer> lost = foes.stream().map(WhirlTests::lost).toList();
            if (lost.stream().anyMatch(each -> each != 0)) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    private static List<ChainedSickle> out(GameTestHelper helper, Player hisagi) {
        return helper.getLevel().getEntities(ModEntities.CHAINED_SICKLE.get(), hisagi.getBoundingBox().inflate(20.0),
                sickle -> sickle.owner() == hisagi);
    }

    /**
     * Thrown at a post 5 blocks off and held, it cuts the husk on its way there, whirls round him at that length and cuts
     * the one to his side once a round, but not one further out or nearer in, and goes home when let go, through the first
     * again. It costs 7%, and nothing else can be thrown meanwhile. Kills: one that stops in the first; a round at the whole
     * chain's length; a cut every tick; one that hangs where it was thrown, or never comes home.
     */
    @GameTest(template = "field")
    public static void heldItWhirlsRoundHim(GameTestHelper helper) {
        helper.setBlock(13, 2, 8, Blocks.STONE);
        helper.setBlock(13, 3, 8, Blocks.STONE);
        List<Husk> foes = List.of(WhirlTests.husk(helper, 10.5, 8.0), WhirlTests.husk(helper, 8.0, 3.3),
                WhirlTests.husk(helper, 8.0, 14.6), WhirlTests.husk(helper, 6.0, 8.0));
        Player hisagi = WhirlTests.wielder(helper, ZanpakutoSpirits.KAZESHINI, 8.0);
        SoulData data = SoulLogic.get(hisagi);
        List<Object> log = new ArrayList<>(List.of(press(hisagi, false), run(helper, hisagi, 0, 45, foes),
                out(helper, hisagi).size(), press(hisagi, false)));
        ShikaiEvents.fire(hisagi);
        log.addAll(List.of(run(helper, hisagi, 46, 60, foes), data.isGathering()));
        GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
        helper.assertTrue(log.equals(List.of(List.of(yes, 357), List.of("0=[182, 0, 0, 0]", "8=[0, 182, 0, 0]",
                "29=[0, 182, 0, 0]"), 1, List.of(wait, 0), List.of("46=[182, 0, 0, 0]"), false)), "the sickle gave " + log);
        helper.succeed();
    }

    /**
     * Sneaking, the chain takes the husk he looks at by the neck, throws it up and towards him, has it hang ten ticks, and
     * pulls it down five before the ground strikes it, though a harder blow struck it just before. It costs 8%, and looks for somebody first. Kills: a throw for nobody;
     * one blow for two; no way up, or none down; a chain that takes the husk beside.
     */
    @GameTest(template = "field")
    public static void theChainTakesANeck(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 8.0, 10.0));
        Player hisagi = WhirlTests.wielder(helper, ZanpakutoSpirits.KAZESHINI, 1.5);
        GrimmjowKitTests.face(hisagi, 90.0F);
        List<Object> log = new ArrayList<>(List.of(press(hisagi, true)));
        GrimmjowKitTests.face(hisagi, -90.0F);
        log.addAll(List.of(press(hisagi, true), run(helper, hisagi, 0, 1, foes)));
        foes.get(0).hurt(hisagi.damageSources().generic(), 50.0F);
        foes.get(0).setHealth(100.0F);
        log.addAll(List.of(run(helper, hisagi, 2, 3, foes),
                Math.round(10.0 * foes.get(0).getDeltaMovement().y), foes.get(0).getDeltaMovement().x < -0.2));
        log.addAll(List.of(run(helper, hisagi, 4, 12, foes), Math.round(10.0 * foes.get(0).getDeltaMovement().y),
                run(helper, hisagi, 13, 20, foes), SoulLogic.get(hisagi).isGathering(), press(hisagi, true).getFirst(),
                press(hisagi, false).getFirst()));
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.NOBODY, 0), List.of(GatherResult.GATHERING, 408), List.of(),
                List.of("2=[156, 0]"), 8L, true, List.of(), -16L, List.of("17=[235, 0]"), false, GatherResult.COOLDOWN,
                GatherResult.GATHERING)), "the chain gave " + log);
        helper.succeed();
    }

    /** A raised shield turns either: the sickle flies home by itself, and the chain finds no neck. Kills: one that goes on. */
    @GameTest(template = "field")
    public static void aShieldTurnsIt(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 6.0, 8.0);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            List<Object> log = new ArrayList<>(List.of(foe.isBlocking()));
            for (boolean sneaks : List.of(false, true)) {
                Player hisagi = WhirlTests.wielder(helper, ZanpakutoSpirits.KAZESHINI, 1.5);
                log.addAll(List.of(press(hisagi, sneaks).getFirst(), run(helper, hisagi, 0, 8, List.of(foe)),
                        SoulLogic.get(hisagi).isGathering(), out(helper, hisagi).size(), foe.getDeltaMovement().y > 0.0));
            }
            helper.assertTrue(log.equals(List.of(true, GatherResult.GATHERING, List.of(), false, 1, false,
                    GatherResult.GATHERING, List.of(), false, 1, false)), "a shield gave " + log);
            helper.succeed();
        });
    }

    /** A second Hollow purified within ten seconds of the first stirs the nature that leads to him, and one later does not. */
    @GameTest(template = "field", timeoutTicks = 260)
    public static void reapingLeadsToHim(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        List<Integer> log = new ArrayList<>();
        Runnable fells = () -> {
            SpiderHollow hollow = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 8, 2, 8);
            HollowEvents.onPurified(soul, hollow, soul.getMainHandItem());
            hollow.discard();
            log.add(data.zanpakuto().affinity(Nature.REAP));
        };
        fells.run();
        helper.runAfterDelay(5, fells);
        helper.runAfterDelay(210, () -> {
            fells.run();
            helper.assertTrue(log.equals(List.of(0, 2, 2)), "it stirred " + log);
            helper.succeed();
        });
    }
}
