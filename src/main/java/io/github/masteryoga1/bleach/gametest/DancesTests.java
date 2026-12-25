package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Sode no Shirayuki's dances, begun by a mock and driven by the tick the game gives a soul with an art out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DancesTests {
    private DancesTests() {
    }

    /** A mock at the floor's west side, Sode no Shirayuki released. */
    private static Player wielder(GameTestHelper helper) {
        Player rukia = ZanpakutoTests.named(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI);
        BankaiSpiritTests.stand(helper, rukia, new Vec3(2.5, 2.0, 8.0));
        BankaiReleaseTests.released(helper, rukia, ShikaiEvents.Result.RELEASED, "Sode no Shirayuki's Shikai");
        return rukia;
    }

    private static ShikaiEvents.GatherResult dance(Player rukia, Vec3 on) {
        QuincyArtsTests.face(rukia, on);
        return ShikaiEvents.gather(rukia);
    }

    /** A still husk, so far from a spot of the floor eight blocks in from either side. */
    private static Husk husk(GameTestHelper helper, double x, double y, double z) {
        Husk foe = MenosTests.husk(helper, 8, 8);
        foe.setPos(helper.absoluteVec(new Vec3(8.0 + x, 2.0 + y, 8.0 + z)));
        return foe;
    }

    /** So many ticks of the soul with her art out, after this game time. */
    private static void ticks(GameTestHelper helper, Player rukia, long after, int ticks) {
        for (int tick = 1; tick <= ticks; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), rukia, SoulLogic.get(rukia), after + tick);
        }
    }

    /** What each has lost, in tenths, and its coats. */
    private static List<Integer> took(List<Husk> foes) {
        return foes.stream().flatMap(foe -> Stream.of(Math.round(200 - 10 * foe.getHealth()), RimeEffect.of(foe))).toList();
    }

    /**
     * The ring closes on its 24th tick on who is in it then. One with its shield up towards the wielder and the middle, one
     * with only its edge inside, one on a step and one 4.9 up are struck, and wear two coats. One who left at the 20th tick,
     * one in the corner of the square about it, one just outside, one 5.1 up, one on a floor 4 up and his own wolf are not.
     * He gathers nothing, and has moved meanwhile. Kills: whom it strikes picked as it begins; a tick too soon; a square; no
     * height, or no end to it; one struck through a floor, or kept from it by a step; a ring that a shield stops, that asks
     * not whom he may strike, that holds the soul as a gather does or that ends or goes with him as he moves.
     */
    @GameTest(template = "field")
    public static void theRingClosesOnWhoStaysInIt(GameTestHelper helper) {
        helper.setBlock(6, 2, 6, Blocks.STONE);
        helper.setBlock(9, 5, 9, Blocks.STONE);
        List<Husk> foes = List.of(husk(helper, 1.5, 0.0, 0.0), husk(helper, 2.75, 0.0, 0.0), husk(helper, -1.5, 1.0, -1.5),
                husk(helper, 0.0, 4.9, 0.0), husk(helper, 0.0, 0.0, 1.5), husk(helper, 2.2, 0.0, 2.2),
                husk(helper, 0.0, 0.0, -2.85), husk(helper, 0.0, 5.1, -1.2), husk(helper, 1.5, 4.0, 1.4));
        Husk shield = foes.getFirst();
        GrimmjowKitTests.face(shield, 90.0F);
        shield.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        shield.startUsingItem(InteractionHand.MAIN_HAND);
        Player rukia = wielder(helper);
        Wolf wolf = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.WOLF, 6, 2, 9));
        wolf.tame(rukia);
        helper.runAfterDelay(8, () -> {
            Vec3 middle = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
            helper.assertTrue(shield.isBlocking() && dance(rukia, middle) == ShikaiEvents.GatherResult.GATHERING
                    && !SoulLogic.get(rukia).isGathering(), "no ring was laid, or it holds the soul as a gather would");
            long now = helper.getLevel().getGameTime();
            ticks(helper, rukia, now, 19);
            foes.get(4).setPos(middle.add(0.0, 0.0, 3.5));
            BankaiSpiritTests.stand(helper, rukia, new Vec3(2.0, 2.0, 14.0));
            ticks(helper, rukia, now + 19, 4);
            List<Integer> before = took(foes);
            ticks(helper, rukia, now + 23, 1);
            helper.assertTrue(before.stream().allMatch(none -> none == 0) && took(foes).equals(List.of(180, 2, 180, 2, 180, 2,
                    180, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)) && wolf.getHealth() == wolf.getMaxHealth(), "a tick before it"
                    + " closed they had lost and wore " + before + ", then " + took(foes) + ", his wolf " + wolf.getHealth());
            helper.succeed();
        });
    }

    /**
     * No ring lies on Sekkiseki, more than 12 blocks off or under a husk 3.5 over a wall, and asking costs nothing. On the
     * wall under one 2 over it, it does, for 8% of maximum, which must be there. The next can be laid once the wait has run
     * from its closing, and ends if the wall is dug out. Kills: any of the three allowed, or paid for; a ring where the husk
     * is, or that no wall, a block and a half high, can bear; another price; a wait from the press alone, or none.
     */
    @GameTest(template = "field")
    public static void aRingNeedsGroundAPriceAndAWait(GameTestHelper helper) {
        helper.setBlock(5, 1, 8, ModBlocks.SEKKISEKI.get());
        helper.setBlock(8, 2, 8, Blocks.COBBLESTONE_WALL);
        Husk foe = husk(helper, 0.5, 5.0, 0.5);
        Player rukia = wielder(helper);
        SoulData data = SoulLogic.get(rukia);
        data.setReiryoku(500.0F);
        List<Object> log = new ArrayList<>(List.of(dance(rukia, helper.absoluteVec(new Vec3(5.5, 2.0, 8.5))),
                dance(rukia, helper.absoluteVec(new Vec3(14.9, 2.0, 8.0))), dance(rukia, foe.getEyePosition()),
                Math.round(data.reiryoku())));
        foe.setPos(foe.position().add(0.0, -1.5, 0.0));
        long now = helper.getLevel().getGameTime();
        KidoTests.withConfig(BleachConfig.SODE_NO_SHIRAYUKI_RING_TICKS, 4, () ->
                KidoTests.withConfig(BleachConfig.SODE_NO_SHIRAYUKI_WAIT_TICKS, 3, () -> {
                    for (float had : new float[] {41.0F, 42.0F}) { // It costs 40.8, and he keeps a half.
                        data.setReiryoku(had);
                        log.add(dance(rukia, foe.getEyePosition()));
                    }
                }));
        log.add(Math.round(10.0F * data.reiryoku()));
        ticks(helper, rukia, now, 4);
        log.addAll(took(List.of(foe)));
        data.setReiryoku(500.0F);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= now + 6, "too soon"))
                .thenExecute(() -> log.add(dance(rukia, foe.getEyePosition()))).thenExecuteAfter(1, () -> {
            log.add(dance(rukia, foe.getEyePosition()));
            foe.setHealth(20.0F);
            foe.invulnerableTime = 0;
            helper.setBlock(8, 2, 8, Blocks.AIR);
            ticks(helper, rukia, now + 7, 24);
            log.add(foe.getHealth());
            ShikaiEvents.GatherResult no = ShikaiEvents.GatherResult.NO_GROUND, yes = ShikaiEvents.GatherResult.GATHERING;
            helper.assertTrue(log.equals(List.of(no, no, no, 500, ShikaiEvents.GatherResult.TOO_WEAK, yes, 12, 180, 2,
                    ShikaiEvents.GatherResult.COOLDOWN, yes, 20.0F)), "on Sekkiseki, 12.5 blocks off, 3.5 under a husk and"
                    + " 2 under it, then 6 and 7 ticks on, and with its ground dug out, her rings gave " + log);
        }).thenSucceed();
    }
}
