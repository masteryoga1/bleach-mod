package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.Ryujin;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for what Ryūjin Jakka burns, by a mock whose ticks are given it one by one. In a batch of their own: a Wonderweiss
 * that another test has released near by would take the flames in.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RyujinTests {
    private RyujinTests() {
    }

    /** The key's answer to this soul, whole, sneaking or not, and what it paid, in tenths. */
    static List<Object> press(Player yama, boolean sneaking) {
        SoulData data = SoulLogic.get(yama);
        data.setReiryoku(data.maxReiryoku());
        yama.setShiftKeyDown(sneaking);
        GatherResult result = ShikaiEvents.gather(yama);
        ShikaiEvents.fire(yama);
        return List.of(result, Math.round(10.0 * (data.maxReiryoku() - data.reiryoku())));
    }

    /** What each of these has lost, in tenths, once these ticks after the press have run, as a player's own run them. */
    static List<Integer> run(GameTestHelper helper, Player yama, int first, int last, List<Husk> foes) {
        SoulData data = SoulLogic.get(yama);
        long now = helper.getLevel().getGameTime();
        for (int tick = first; tick <= last; tick++) {
            foes.forEach(foe -> foe.invulnerableTime = 0);
            Ryujin.mind(helper.getLevel(), yama, data, now + tick);
            ShikaiEvents.tickArt(helper.getLevel(), yama, data, now + tick);
        }
        return foes.stream().map(WhirlTests::lost).toList();
    }

    /**
     * Taimatsu costs 10% and goes out a block a tick: whoever is before him within 12 blocks and 50 degrees to either side is
     * burnt once as it comes to them, by a whole Getsuga Tenshō's base, 26.06 at a maximum of 510, and set alight; nobody
     * behind him, past the 12 or behind stone. The next waits 60 ticks. Kills: another price, pace, harm, reach or breadth; one
     * that burns twice, burns through stone, or sets nobody alight.
     */
    @GameTest(template = "field", batch = "ryujin")
    public static void aTorchBurnsAllBeforeHim(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 5.5, 8.0), WhirlTests.husk(helper, 7.0, 12.0),
                WhirlTests.husk(helper, 3.0, 13.5), WhirlTests.husk(helper, 1.2, 5.0), WhirlTests.husk(helper, 7.0, 3.0));
        for (int y = 2; y < 7; y++) {
            for (int x = 5; x < 10; x++) {
                helper.setBlock(x, y, 4, Blocks.STONE);
            }
        }
        Husk past = WhirlTests.husk(helper, 14.8, 8.0);
        List<Husk> all = new ArrayList<>(foes);
        all.add(past);
        Player yama = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 1.5);
        List<Object> log = new ArrayList<>(List.of(press(yama, false), run(helper, yama, 1, 4, all), run(helper, yama, 5, 30, all),
                all.stream().map(foe -> foe.getRemainingFireTicks() == 80).toList(), press(yama, false)));
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 510L), List.of(261, 0, 0, 0, 0, 0),
                List.of(0, 261, 0, 0, 0, 0), List.of(true, true, false, false, false, false), List.of(GatherResult.COOLDOWN, 0L))),
                "the torch gave " + log);
        helper.succeed();
    }

    /** Whether this body moves away from the middle of the ring, 1, back to it, -1, or neither. */
    private static int thrown(Husk foe, Vec3 middle) {
        return (int) Math.signum(Math.round(100.0 * foe.getDeltaMovement().multiply(1.0, 0.0, 1.0).dot(foe.position().subtract(middle))));
    }

    /**
     * Jōkaku Enjō costs 15% and stands about whom he looks at, 5 blocks off all round: who is in its fire from within is burnt,
     * for 0.35 of a Getsuga Tenshō's base, 9.12, set alight and thrown back in, who is from without, out; whom it holds and who
     * keeps off, or is behind stone, is not, nor is he. A torch may be swung while it burns. It is out after 8 seconds, and as he seals the blade.
     * Kills: another price, place, breadth or harm; one that throws all the one way; one that burns whom it holds, or him, or
     * through stone, or for ever.
     */
    @GameTest(template = "field", batch = "ryujin")
    public static void aRingHoldsWhoeverIsInIt(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 8.0, 12.6),
                WhirlTests.husk(helper, 8.0, 2.6), WhirlTests.husk(helper, 8.0, 14.6), WhirlTests.husk(helper, 12.6, 8.0));
        for (int y = 2; y < 7; y++) {
            for (int z = 6; z < 11; z++) {
                helper.setBlock(11, y, z, Blocks.STONE);
            }
        }
        Player yama = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 3.0);
        float health = yama.getHealth();
        List<Object> log = new ArrayList<>(List.of(press(yama, true), run(helper, yama, 1, 1, foes)));
        Vec3 middle = foes.getFirst().position();
        log.addAll(List.of(foes.stream().map(foe -> thrown(foe, middle)).toList(),
                foes.stream().map(foe -> foe.getRemainingFireTicks() == 80).toList(), yama.getHealth() == health,
                press(yama, true), press(yama, false).getFirst()));
        run(helper, yama, 2, 159, List.of());
        foes.forEach(WhirlTests::lost);
        log.addAll(List.of(run(helper, yama, 159, 159, foes), run(helper, yama, 160, 170, foes)));
        ShikaiEvents.forgetWaits(SoulLogic.get(yama));
        log.add(press(yama, true).getFirst());
        ShikaiEvents.seal(yama);
        log.add(run(helper, yama, 1, 1, foes));
        List<Integer> burnt = List.of(0, 91, 91, 0, 0), none = List.of(0, 0, 0, 0, 0);
        GatherResult yes = GatherResult.GATHERING;
        helper.assertTrue(log.equals(List.of(List.of(yes, 765L), burnt, List.of(0, -1, 1, 0, 0), List.of(false, true, true, false, false),
                true, List.of(GatherResult.COOLDOWN, 0L), yes, burnt, none, yes, none)), "the ring gave " + log);
        helper.succeed();
    }

    /**
     * The front sets off a net of Tobiume's that any of it goes through, 41 degrees off the middle, for the net's 33.89 on top
     * of its own 26.06, and none behind stone. Kills: only the middle of it touching nets, or one that touches them through a
     * wall.
     */
    @GameTest(template = "field", batch = "ryujin", timeoutTicks = 100)
    public static void aTorchSetsOffTheNetsItReaches(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 3.0));
        Player yama = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 1.5);
        // Joined, as fire looks for others' nets among the level's players.
        ServerPlayer momo = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        momo.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(momo, SoulLogic.get(momo), ZanpakutoSpirits.TOBIUME.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.TOBIUME), momo.getMainHandItem());
        BankaiSpiritTests.stand(helper, momo, new Vec3(1.2, 2.0, 3.0));
        GrimmjowKitTests.face(momo, -90.0F);
        BankaiReleaseTests.released(helper, momo, ShikaiEvents.Result.RELEASED, "her Shikai");
        List<Object> log = new ArrayList<>(List.of(press(momo, true).getFirst()));
        List<BlockPos> wall = BlockPos.betweenClosedStream(4, 2, 1, 4, 6, 15).map(BlockPos::immutable).toList();
        wall.forEach(at -> helper.setBlock(at, Blocks.STONE));
        helper.startSequence().thenExecuteAfter(12, () -> {
            log.addAll(List.of(press(yama, false).getFirst(), run(helper, yama, 1, 12, foes)));
            wall.forEach(at -> helper.setBlock(at, Blocks.AIR));
            ShikaiEvents.forgetWaits(SoulLogic.get(yama));
            log.addAll(List.of(press(yama, false).getFirst(), run(helper, yama, 1, 12, foes), run(helper, yama, 1, 12, foes)));
            GatherResult yes = GatherResult.GATHERING;
            helper.assertTrue(log.equals(List.of(yes, yes, List.of(0), yes, List.of(600), List.of(0))), "torch and net gave " + log);
        }).thenSucceed();
    }

    /**
     * A full swing sets its foe alight and melts the rime on it, and a hurried one does neither. No fire harms him with it in
     * hand, and any does without. A Hollow purified by a soul that is itself on fire is 2 towards it, and by one that is not,
     * none. Kills: a blow that lights nothing, or any that does; one whose own fire harms him; the habit for all.
     */
    @GameTest(template = "field", batch = "ryujin")
    public static void fireIsHisAlone(GameTestHelper helper) {
        List<Object> log = new ArrayList<>();
        for (double haste : List.of(4.0, 1024.0)) {
            Husk foe = WhirlTests.husk(helper, 5.0, 8.0);
            Player yama = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 3.5);
            yama.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(haste);
            yama.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0);
            foe.addEffect(new MobEffectInstance(ModEffects.RIME, 100));
            yama.attack(foe);
            log.addAll(List.of(foe.isOnFire(), foe.hasEffect(ModEffects.RIME), yama.hurt(yama.damageSources().lava(), 1.0F)));
            yama.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            log.add(yama.hurt(yama.damageSources().lava(), 1.0F));
            foe.discard();
        }
        for (int fire : List.of(0, 100)) {
            var hollow = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 8, 8);
            SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 200.0F);
            Player soul = ZanpakutoTests.mock(helper, data);
            soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            soul.setRemainingFireTicks(fire);
            HollowEvents.onPurified(soul, hollow, soul.getMainHandItem());
            log.add(data.zanpakuto().affinity(Nature.PYRE));
            hollow.discard();
        }
        helper.assertTrue(log.equals(List.of(false, true, false, true, true, false, false, true, 0, 2)), "his fire gave " + log);
        helper.succeed();
    }
}
