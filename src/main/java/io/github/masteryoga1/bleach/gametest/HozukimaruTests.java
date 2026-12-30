package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.entity.SplitStaff;
import io.github.masteryoga1.bleach.registry.ModEntities;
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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Hōzukimaru, whose wielder is a mock with its ticks given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HozukimaruTests {
    private HozukimaruTests() {
    }

    private static int out(GameTestHelper helper, Player ikkaku) {
        return helper.getLevel().getEntities(ModEntities.SPLIT_STAFF.get(), ikkaku.getBoundingBox().inflate(10.0),
                (SplitStaff staff) -> staff.owner() == ikkaku).size();
    }

    /**
     * Split and held, it strikes whom he faces and who is at his side, twice, and then everybody round him, harder, and
     * throws them back; nobody ever beyond the end of it. Let go, no other blow follows. It costs 7%, and does not split
     * again at once. Kills: a first blow behind him, or a third that is not; one with no end; a hold that is not asked.
     */
    @GameTest(template = "field")
    public static void heldItStrikesThreeTimes(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 11.0, 8.0), WhirlTests.husk(helper, 7.0, 4.5),
                WhirlTests.husk(helper, 3.5, 8.0), WhirlTests.husk(helper, 13.0, 8.0));
        Player ikkaku = WhirlTests.wielder(helper, ZanpakutoSpirits.HOZUKIMARU, 7.0);
        SoulData data = SoulLogic.get(ikkaku);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(ikkaku, false),
                KazeshiniTests.run(helper, ikkaku, 0, 30, foes), out(helper, ikkaku), data.isGathering(),
                foes.get(2).getDeltaMovement().x < -0.2, foes.get(3).getDeltaMovement().x > 0.2,
                KazeshiniTests.run(helper, ikkaku, 31, 40, foes), data.isGathering(),
                KazeshiniTests.press(ikkaku, false).getFirst()));
        ShikaiEvents.forgetWaits(data);
        foes.forEach(foe -> foe.invulnerableTime = 0);
        log.add(KazeshiniTests.press(ikkaku, false).getFirst());
        log.add(KazeshiniTests.run(helper, ikkaku, 0, 3, foes));
        ShikaiEvents.fire(ikkaku);
        log.add(KazeshiniTests.run(helper, ikkaku, 4, 40, foes));
        GatherResult yes = GatherResult.GATHERING;
        helper.assertTrue(log.equals(List.of(List.of(yes, 357), List.of("5=[130, 130, 0, 0]", "16=[130, 130, 0, 0]",
                "27=[209, 209, 209, 0]"), 1, true, true, false, List.of(), false, GatherResult.COOLDOWN, yes, List.of(),
                List.of("5=[130, 130, 0, 0]"))), "the staves gave " + log);
        helper.succeed();
    }

    /** The end stave comes round a raised shield. Kills: a blow that a shield is asked for from the front. */
    @GameTest(template = "field")
    public static void noShieldKeepsItOff(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 6.0, 8.0);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            Player ikkaku = WhirlTests.wielder(helper, ZanpakutoSpirits.HOZUKIMARU, 2.5);
            List<Object> log = List.of(foe.isBlocking(), KazeshiniTests.press(ikkaku, false).getFirst(),
                    KazeshiniTests.run(helper, ikkaku, 0, 8, List.of(foe)));
            helper.assertTrue(log.equals(List.of(true, GatherResult.GATHERING, List.of("5=[130]"))), "a shield gave " + log);
            helper.succeed();
        });
    }

    /**
     * Sneaking he puts the salve on: a quarter of his health back once he has been let be for thirty ticks, for nothing,
     * and not again for a minute. A blow before that spills it, and he can try again after a quarter of the time. Kills:
     * one that heals at once, or the unhurt; one that a blow does not spill; one that rests the other key.
     */
    @GameTest(template = "field")
    public static void theSalveWantsPeace(GameTestHelper helper) {
        Player ikkaku = WhirlTests.wielder(helper, ZanpakutoSpirits.HOZUKIMARU, 7.0);
        SoulData data = SoulLogic.get(ikkaku);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(ikkaku, true).getFirst()));
        ikkaku.setHealth(8.0F);
        log.add(KazeshiniTests.press(ikkaku, true));
        KazeshiniTests.run(helper, ikkaku, 0, 29, List.of());
        log.add(ikkaku.getHealth());
        KazeshiniTests.run(helper, ikkaku, 30, 31, List.of());
        log.addAll(List.of(ikkaku.getHealth(), KazeshiniTests.press(ikkaku, true).getFirst()));
        long now = helper.getLevel().getGameTime();
        ShikaiEvents.forgetWaits(data);
        log.add(KazeshiniTests.press(ikkaku, true).getFirst());
        helper.runAfterDelay(2, () -> {
            ikkaku.hurt(ikkaku.damageSources().generic(), 3.0F);
            float left = ikkaku.getHealth();
            ShikaiEvents.tickArt(helper.getLevel(), ikkaku, data, now + 3);
            KazeshiniTests.run(helper, ikkaku, 4, 60, List.of());
            log.addAll(List.of(ikkaku.getHealth() == left, KazeshiniTests.press(ikkaku, true).getFirst(),
                    KazeshiniTests.press(ikkaku, false).getFirst()));
            helper.assertTrue(log.equals(List.of(GatherResult.UNHURT, List.of(GatherResult.GATHERING, 0), 8.0F, 13.0F,
                    GatherResult.COOLDOWN, GatherResult.GATHERING, true, GatherResult.COOLDOWN, GatherResult.GATHERING)),
                    "the salve gave " + log);
            helper.succeed();
        });
    }

    /**
     * A blow of the nameless blade stirs what leads to him if that Hollow has just struck, and once in two seconds. Kills:
     * one that counts any blow, or another Hollow's.
     */
    @GameTest(template = "field")
    public static void blowForBlowLeadsToHim(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        SpiderHollow one = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 8, 2, 8);
        SpiderHollow other = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 4, 2, 4);
        long now = helper.getLevel().getGameTime();
        List<Integer> log = new ArrayList<>();
        Runnable cuts = () -> {
            ZanpakutoEvents.onHollowCut(soul, one, soul.damageSources().playerAttack(soul), now);
            log.add(data.zanpakuto().affinity(Nature.BRAWL));
        };
        cuts.run();
        soul.setLastHurtByMob(other);
        cuts.run();
        soul.setLastHurtByMob(one);
        cuts.run();
        cuts.run();
        helper.assertTrue(log.equals(List.of(0, 0, 1, 1)), "it stirred " + log);
        helper.succeed();
    }
}
