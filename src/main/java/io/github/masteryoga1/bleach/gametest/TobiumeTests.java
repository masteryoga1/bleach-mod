package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.Tobiume;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Tobiume's balls of fire and its net, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TobiumeTests {
    private TobiumeTests() {
    }

    /** The key's answer to this soul, whole, sneaking or not. */
    private static GatherResult press(Player momo, boolean sneaking) {
        SoulLogic.get(momo).setReiryoku(SoulLogic.get(momo).maxReiryoku());
        momo.setShiftKeyDown(sneaking);
        GatherResult result = ShikaiEvents.gather(momo);
        ShikaiEvents.fire(momo);
        return result;
    }

    private static long paid(Player momo) {
        return Math.round(10.0 * (SoulLogic.get(momo).maxReiryoku() - SoulLogic.get(momo).reiryoku()));
    }

    /** What each of these has lost, in tenths, once these ticks after the press have run, as a player's own run them. */
    private static List<Integer> run(GameTestHelper helper, Player momo, int first, int last, List<Husk> foes) {
        SoulData data = SoulLogic.get(momo);
        long now = helper.getLevel().getGameTime();
        for (int tick = first; tick <= last; tick++) {
            Tobiume.mind(helper.getLevel(), momo, data, now + tick);
            ShikaiEvents.tickArt(helper.getLevel(), momo, data, now + tick);
        }
        return foes.stream().map(WhirlTests::lost).toList();
    }

    /**
     * A ball costs 5%, flies 1.5 blocks a tick, and bursts on the first body it meets: 0.5 of a Getsuga Tenshō's base to that
     * one, 13.03 at a maximum of 510, 0.6 of that to who stands within 2 blocks, and nothing to who stands further off, or
     * behind. The next can be thrown 25 ticks after it, and bursts as well on a body that nothing hurts. Kills:
     * another price, pace, harm or reach; one that goes through; a wait from its burst.
     */
    @GameTest(template = "field")
    public static void aBallBurstsOnWhomItMeets(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 8.0, 9.5),
                WhirlTests.husk(helper, 12.0, 8.0), WhirlTests.husk(helper, 8.0, 4.5));
        Player momo = WhirlTests.wielder(helper, ZanpakutoSpirits.TOBIUME, 1.5);
        List<Object> log = new ArrayList<>(List.of(press(momo, false), paid(momo), run(helper, momo, 1, 2, foes),
                run(helper, momo, 3, 10, foes), press(momo, false)));
        helper.startSequence().thenExecuteAfter(24, () -> log.add(press(momo, false))).thenExecuteAfter(1, () -> {
            foes.getFirst().setInvulnerable(true);
            log.addAll(List.of(press(momo, false), run(helper, momo, 1, 10, foes)));
            GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
            helper.assertTrue(log.equals(List.of(yes, 255L, List.of(0, 0, 0, 0), List.of(130, 78, 0, 0), wait, wait, yes,
                    List.of(0, 78, 0, 0))), "the ball gave " + log);
        }).thenSucceed();
    }

    /**
     * The net costs 10% and harms nobody by itself. Once whole, half a second on, his ball sets it off: 1.3 of a Getsuga
     * Tenshō's base, 33.89, to all within 3 blocks of where he looked, and to nobody past them, and takes the ball with it. One
     * set off is gone. A ball through it before it is whole does not, nor does one that never comes near. Kills: a net that harms whom it hangs on; one
     * that goes off at once, twice or from afar; a ball that flies on out of it.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aNetWaitsForHisFire(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 8.0, 10.3),
                WhirlTests.husk(helper, 8.0, 3.5));
        Player momo = WhirlTests.wielder(helper, ZanpakutoSpirits.TOBIUME, 1.5);
        List<Object> log = new ArrayList<>(List.of(press(momo, true), paid(momo), press(momo, true), press(momo, false),
                run(helper, momo, 1, 9, foes)));
        helper.startSequence().thenExecuteAfter(26, () -> {
            log.add(run(helper, momo, 0, 0, foes));
            GrimmjowKitTests.face(momo, 180.0F);
            log.addAll(List.of(press(momo, false), run(helper, momo, 1, 9, foes)));
        }).thenExecuteAfter(26, () -> {
            GrimmjowKitTests.face(momo, -90.0F);
            log.addAll(List.of(press(momo, false), run(helper, momo, 1, 9, foes)));
        }).thenExecuteAfter(26, () -> {
            log.addAll(List.of(press(momo, false), run(helper, momo, 1, 9, foes)));
            GatherResult yes = GatherResult.GATHERING;
            helper.assertTrue(log.equals(List.of(yes, 510L, GatherResult.COOLDOWN, yes, List.of(130, 0, 0), List.of(0, 0, 0),
                    yes, List.of(0, 0, 0), yes, List.of(339, 339, 0), yes, List.of(130, 0, 0))), "the net gave " + log);
        }).thenSucceed();
    }

    /**
     * A Hadō that burns sets it off, Shakkahō and not Byakurai, his own net and another's who has joined the level, each with
     * its whole harm; and so does a body alight within it, though not one beside it, and though he has put the blade away. It
     * comes undone after 20 seconds, or as the blade is sealed. Kills: any Hadō; one that only its weaver's fire touches; a net
     * for ever, one that outlives his Shikai, or one lost with the blade out of hand.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void anyFireSetsItOff(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 13.0, 10.0), beside = WhirlTests.husk(helper, 8.0, 3.5);
        List<Husk> foes = List.of(foe);
        List<Player> momos = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Player momo = WhirlTests.wielder(helper, ZanpakutoSpirits.TOBIUME, 1.5);
            SoulLogic.get(momo).setLevel(Stat.KIDO, 20);
            helper.assertTrue(press(momo, true) == GatherResult.GATHERING, "no net");
            momos.add(momo);
        }
        // One who has joined the level, as fire looks for others' nets among its players; and not in the way of theirs.
        ServerPlayer another = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        another.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(another, SoulLogic.get(another), ZanpakutoSpirits.TOBIUME.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.TOBIUME), another.getMainHandItem());
        BankaiSpiritTests.stand(helper, another, new Vec3(1.5, 2.0, 9.2));
        GrimmjowKitTests.face(another, -90.0F);
        BankaiReleaseTests.released(helper, another, ShikaiEvents.Result.RELEASED, "another's Shikai");
        helper.assertTrue(press(another, true) == GatherResult.GATHERING, "no net of another's");
        helper.startSequence().thenExecuteAfter(12, () -> {
            long now = helper.getLevel().getGameTime();
            List<Object> log = new ArrayList<>();
            for (KidoSpell spell : List.of(KidoTests.spell(helper, KidoSpell.BYAKURAI).value(),
                    KidoTests.spell(helper, KidoSpell.SHAKKAHO).value())) {
                Player momo = momos.get(log.size());
                momo.setShiftKeyDown(false);
                helper.assertTrue(KidoEvents.cast(momo, spell, KidoLogic.Form.NAME, now, 1.0) == null, "it was not cast");
                log.add(WhirlTests.lost(foe));
            }
            momos.get(2).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            beside.igniteForSeconds(5.0F);
            log.add(run(helper, momos.get(2), 1, 1, foes));
            foe.igniteForSeconds(5.0F);
            log.add(run(helper, momos.get(2), 2, 2, foes));
            log.add(run(helper, momos.get(3), 389, 389, foes));
            ShikaiEvents.forceSeal(momos.get(4), SoulLogic.get(momos.get(4)), null);
            log.add(run(helper, momos.get(4), 1, 1, foes));
            helper.assertTrue(log.equals(List.of(0, 678, List.of(0), List.of(339), List.of(0), List.of(0))),
                    "fire about the nets gave " + log);
        }).thenSucceed();
    }

    /**
     * Shakkahō on a Hollow, with a nameless Asauchi about him, is 1 towards Tobiume, and Byakurai none, nor Shakkahō on a pig or
     * in creative. Kills: any Hadō, any foe or a creative soul's.
     */
    @GameTest(template = "field")
    public static void burningHollowsLeansToIt(GameTestHelper helper) {
        List<Integer> leant = new ArrayList<>();
        long now = helper.getLevel().getGameTime();
        for (int i = 0; i < 4; i++) {
            SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F);
            data.setLevel(Stat.KIDO, 20);
            Player soul = KidoTests.caster(helper, i == 3 ? GameType.CREATIVE : GameType.SURVIVAL, data);
            soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            LivingEntity foe = i == 2 ? HollowPlayerTests.placed(helper, EntityType.PIG, 4, 8)
                    : HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 4, 8);
            soul.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
            helper.assertTrue(KidoEvents.cast(soul, KidoTests.spell(helper, i == 1 ? KidoSpell.BYAKURAI : KidoSpell.SHAKKAHO).value(),
                    KidoLogic.Form.NAME, now, 1.0) == null && foe.getHealth() < foe.getMaxHealth(), "cast " + i + " struck nothing");
            leant.add(data.zanpakuto().affinity(Nature.SPARK));
            foe.discard();
        }
        helper.assertTrue(leant.equals(List.of(1, 0, 0, 0)), "Shakkahō, Byakurai, a pig and creative leant it " + leant);
        helper.succeed();
    }
}
