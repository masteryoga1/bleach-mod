package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.LongBlade;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Shinsō's blade, run out by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ShinsoTests {
    private ShinsoTests() {
    }

    /** The key's answer to this soul, whole. */
    private static GatherResult press(Player gin) {
        SoulLogic.get(gin).setReiryoku(SoulLogic.get(gin).maxReiryoku());
        return ShikaiEvents.gather(gin);
    }

    /** What each of these has lost, in tenths, once the ticks from one after the press to another have run. */
    private static List<Integer> run(GameTestHelper helper, Player gin, int first, int last, List<Husk> foes) {
        long now = helper.getLevel().getGameTime();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), gin, SoulLogic.get(gin), now + tick);
        }
        return foes.stream().map(WhirlTests::lost).toList();
    }

    private static List<LongBlade> blades(GameTestHelper helper, Player gin) {
        return helper.getLevel().getEntities(ModEntities.LONG_BLADE.get(), gin.getBoundingBox().inflate(16.0),
                blade -> blade.owner() == gin);
    }

    /**
     * Tapped, it is levelled for 5 ticks, runs 6 blocks a tick through all three in its line, and past the one beside it,
     * throws them back along it, stands at the wall 15 blocks off, and is home after its fourth, and its look soon after.
     * It costs 8%, and can go again 50 ticks after. Kills: another tick, pace, harm or price; one that stops at the first; a body struck again each tick; no
     * throw; a wait from the press; a blade never drawn, drawn short, or left standing.
     */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void itRunsThroughAllInItsWay(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 4.5, 8.0), WhirlTests.husk(helper, 7.0, 8.0),
                WhirlTests.husk(helper, 12.0, 8.0), WhirlTests.husk(helper, 7.0, 5.5));
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 1.5);
        SoulData data = SoulLogic.get(gin);
        List<Object> log = new ArrayList<>(List.of(press(gin), Math.round(10.0F * (data.maxReiryoku() - data.reiryoku()))));
        ShikaiEvents.fire(gin);
        log.addAll(List.of(run(helper, gin, 0, 4, foes), run(helper, gin, 5, 5, foes)));
        Vec3 driven = foes.get(0).getDeltaMovement();
        helper.assertTrue(driven.x > 0.6 && Math.abs(driven.z) < 0.01, "it threw the first " + driven);
        log.addAll(List.of(run(helper, gin, 6, 8, foes), press(gin), blades(helper, gin).stream().map(blade ->
                Math.round(blade.getX() - gin.getX())).toList(), run(helper, gin, 9, 9, foes)));
        helper.startSequence().thenExecuteAfter(58, () -> log.addAll(List.of(press(gin), blades(helper, gin).size())));
        helper.startSequence().thenExecuteAfter(59, () -> {
            log.add(press(gin));
            GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
            helper.assertTrue(log.equals(List.of(yes, 408, List.of(0, 0, 0, 0), List.of(182, 182, 0, 0),
                    List.of(0, 0, 182, 0), wait, List.of(15L), List.of(0, 0, 0, 0), wait, 0, yes)), "the blade gave " + log);
        }).thenSucceed();
    }

    /**
     * Held, it swings after his look 6 degrees a tick and cuts who stands some 40 degrees round, once and for less, but
     * nobody the thrust met or a wall hides. It is home on the 34th tick of it, and at once when he turns his back on it, or
     * the blade is not where he is. Kills: a swing as quick as his eyes; the thrust's harm for it; a body cut each tick; a
     * wall that hides nobody; one held for ever, or behind him.
     */
    @GameTest(template = "field")
    public static void heldItSwingsAfterHisLook(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 7.5, 3.0), WhirlTests.husk(helper, 12.0, 8.0),
                WhirlTests.husk(helper, 2.5, 2.0));
        helper.setBlock(2, 2, 4, Blocks.STONE);
        helper.setBlock(2, 3, 4, Blocks.STONE);
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 2.5);
        SoulData data = SoulLogic.get(gin);
        List<Object> log = new ArrayList<>(List.of(press(gin), run(helper, gin, 0, 8, foes)));
        GrimmjowKitTests.face(gin, -180.0F);
        log.addAll(List.of(run(helper, gin, 9, 13, foes), run(helper, gin, 14, 15, foes), run(helper, gin, 16, 38, foes),
                data.isGathering(), run(helper, gin, 39, 39, foes), data.isGathering()));
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of(0, 182, 0), List.of(0, 0, 0),
                List.of(104, 0, 0), List.of(0, 0, 0), true, List.of(0, 0, 0), false)), "the blade gave " + log);
        for (int end = 0; end < 2; end++) {
            Player other = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 2.5);
            press(other);
            run(helper, other, 0, 9, foes);
            boolean out = SoulLogic.get(other).isGathering();
            if (end == 0) {
                GrimmjowKitTests.face(other, 90.0F);
            } else {
                blades(helper, other).forEach(LongBlade::discard);
            }
            run(helper, other, 10, 10, foes);
            helper.assertTrue(out && !SoulLogic.get(other).isGathering(), "it is out still, " + (end == 0 ? "behind him"
                    : "with no blade there"));
        }
        helper.succeed();
    }

    /**
     * A raised shield takes the thrust, loses it none of its health and sends the blade home, though the key is still down;
     * the foe behind it is not touched. Kills: a blade that goes round a shield, through it, or wears it down each tick.
     */
    @GameTest(template = "field")
    public static void aShieldTurnsItBack(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 6.0, 8.0), WhirlTests.husk(helper, 9.0, 8.0));
        GrimmjowKitTests.face(foes.get(0), 90.0F);
        foes.get(0).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foes.get(0).startUsingItem(InteractionHand.MAIN_HAND);
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 1.5);
        helper.startSequence().thenExecuteAfter(8, () -> {
            List<Object> log = List.of(press(gin), run(helper, gin, 0, 5, foes), SoulLogic.get(gin).isGathering(),
                    run(helper, gin, 6, 12, foes));
            helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, List.of(0, 0), false, List.of(0, 0))),
                    "against a shield the blade gave " + log);
        }).thenSucceed();
    }
}
