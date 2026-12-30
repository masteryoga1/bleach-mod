package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Myoo;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Tenken, whose wielder is a mock with its ticks given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TenkenTests {
    private TenkenTests() {
    }

    private static int out(GameTestHelper helper, Player komamura) {
        return helper.getLevel().getEntities(ModEntities.MYOO.get(), komamura.getBoundingBox().inflate(10.0),
                (Myoo giant) -> giant.owner() == komamura).size();
    }

    /** These ticks, as his arm hangs, or, if it swings, has just begun to at the first of them. */
    private static List<String> run(GameTestHelper helper, Player his, int first, int last, boolean swings, List<Husk> foes) {
        his.swinging = false;
        List<String> log = new ArrayList<>();
        if (swings) {
            his.swing(InteractionHand.MAIN_HAND);
            log.addAll(KazeshiniTests.run(helper, his, first, first, foes));
            his.swinging = false;
        }
        log.addAll(KazeshiniTests.run(helper, his, swings ? first + 1 : first, last, foes));
        return log;
    }

    /**
     * Called, the giant's sword falls at once on all who stand before him in a line of ten blocks, and on nobody beside it
     * or behind him; then it waits, and falls again as he swings, wherever he faces by then; after its third blow it is
     * gone, and cannot be called at once. His own blade just before takes nothing from it. Kills: a sword that strikes by
     * itself, or every tick of one swing; a fourth blow; one that is lost on whom he has just struck himself.
     */
    @GameTest(template = "field")
    public static void theGiantStrikesAsHeDoes(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 14.0, 8.5),
                WhirlTests.husk(helper, 8.0, 11.0), WhirlTests.husk(helper, 2.0, 8.0));
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.TENKEN, 5.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(his, false), run(helper, his, 0, 30, false, foes),
                out(helper, his), run(helper, his, 31, 36, true, foes)));
        foes.getFirst().hurt(his.damageSources().playerAttack(his), 12.0F);
        foes.getFirst().setHealth(foes.getFirst().getMaxHealth());
        log.add(run(helper, his, 37, 45, false, foes));
        GrimmjowKitTests.face(his, 90.0F);
        log.addAll(List.of(run(helper, his, 46, 70, true, foes), KazeshiniTests.press(his, false).getFirst()));
        helper.runAfterDelay(2, () -> {
            log.add(out(helper, his));
            helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 408), List.of("6=[156, 156, 0, 0]"), 1, List.of(),
                    List.of("37=[156, 156, 0, 0]"), List.of("52=[0, 0, 0, 156]"), GatherResult.COOLDOWN, 0)), "the sword gave " + log);
            helper.succeed();
        });
    }

    /**
     * Five seconds after its last blow, with none asked for, it goes by itself. Kills: an arm that stays, and keeps the key,
     * for ever; one that goes five seconds after the call, however he fights.
     */
    @GameTest(template = "field")
    public static void unaskedItGoes(GameTestHelper helper) {
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.TENKEN, 5.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(his, false).getFirst()));
        run(helper, his, 0, 89, false, List.of());
        run(helper, his, 90, 189, true, List.of());
        log.add(out(helper, his));
        run(helper, his, 190, 191, false, List.of());
        ShikaiEvents.forgetWaits(SoulLogic.get(his));
        log.add(KazeshiniTests.press(his, false).getFirst());
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING, 1, GatherResult.GATHERING)), "it gave " + log);
        helper.succeed();
    }

    /**
     * Sneaking, the fist goes out once, for 6%, harder, and takes whom it meets with it, away from him; it leaves the sword
     * its own wait. Kills: a fist that a swing calls again; one that throws to him or straight up.
     */
    @GameTest(template = "field")
    public static void theFistDrivesThemOff(GameTestHelper helper) {
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 5.0, 11.0));
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.TENKEN, 5.0);
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(his, true), run(helper, his, 0, 11, false, foes),
                foes.getFirst().getDeltaMovement().x > 1.0, foes.getLast().getDeltaMovement().x > 0.1,
                run(helper, his, 12, 30, true, foes), KazeshiniTests.press(his, true).getFirst(),
                KazeshiniTests.press(his, false).getFirst()));
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 306), List.of("6=[182, 0]"), true, false,
                List.of(), GatherResult.COOLDOWN, GatherResult.GATHERING)), "the fist gave " + log);
        helper.succeed();
    }

    /**
     * A blow of the nameless blade stirs what leads to him if that Hollow is after somebody else, and once in two seconds.
     * Kills: one that counts a Hollow after nobody, or after himself.
     */
    @GameTest(template = "field")
    public static void standingBetweenLeadsToHim(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        SpiderHollow hollow = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 8, 2, 8);
        Husk prey = WhirlTests.husk(helper, 4.0, 4.0);
        long now = helper.getLevel().getGameTime();
        List<Integer> log = new ArrayList<>();
        for (LivingEntity target : new LivingEntity[] {null, soul, prey, prey}) {
            hollow.setTarget(target);
            ZanpakutoEvents.onHollowCut(soul, hollow, soul.damageSources().playerAttack(soul), now);
            log.add(data.zanpakuto().affinity(Nature.GUARD));
        }
        helper.assertTrue(log.equals(List.of(0, 0, 1, 1)), "it stirred " + log);
        helper.succeed();
    }
}
