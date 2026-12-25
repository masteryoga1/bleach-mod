package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.WeightEffect;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Wabisuke's weight, on still husks and on a joined soul, whose shield goes up and down as a player's does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class WabisukeTests {
    private WabisukeTests() {
    }

    /** Turns this body west and has it raise a shield. */
    private static void guard(LivingEntity body) {
        GrimmjowKitTests.face(body, 90.0F);
        body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        body.startUsingItem(InteractionHand.MAIN_HAND);
    }

    /** The weights on a body after a blow of his, 6 if swung in full, from the west, and 10 more with a shield still up. */
    private static int blow(Player his, LivingEntity on, boolean full) {
        his.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(full ? 1024.0 : 4.0);
        his.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0);
        his.setPos(on.position().add(-1.5, 0.0, 0.0));
        on.invulnerableTime = 0;
        his.attack(on);
        return WeightEffect.of(on) + (on.isBlocking() ? 10 : 0);
    }

    /**
     * On a raised shield neither another's Shikai nor a hurried blow of his lays any weight. A full one lays one, on a husk
     * and on a soul, and the next brings the shield down, the soul's for 60 ticks. None of it harms, all three full ones wear
     * the soul's shield by 7, and it is told of both weights. Kills: weight only from harm; any blade, or any swing; a shield
     * down at the first, or never, or a mob's alone, or for an axe's 100 ticks, or unworn by what brings it down; no word.
     */
    @GameTest(template = "field", timeoutTicks = 240)
    public static void aBlockOnlyMakesItHeavier(GameTestHelper helper) {
        Player izuru = WhirlTests.wielder(helper, ZanpakutoSpirits.WABISUKE, 6.5);
        Player hitsugaya = WhirlTests.wielder(helper, ZanpakutoSpirits.HYORINMARU, 6.5);
        Husk foe = WhirlTests.husk(helper, 8.5, 4.5);
        ServerPlayer soul = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        BankaiSpiritTests.stand(helper, soul, new Vec3(8.5, 2.0, 8.5));
        Stream.of(foe, soul).forEach(WabisukeTests::guard);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61 && soul.isBlocking(),
                "newly joined")).thenExecute(() -> {
            boolean pvp = helper.getLevel().getServer().isPvpAllowed();
            helper.getLevel().getServer().setPvpAllowed(true);
            List<Integer> log = Stream.of(foe, soul).flatMap(on -> Stream.of(blow(hitsugaya, on, true),
                    blow(izuru, on, false), blow(izuru, on, true), blow(izuru, on, true))).toList();
            helper.getLevel().getServer().setPvpAllowed(pvp);
            List<String> told = TestPlayers.actionBar(soul).stream().map(line -> line.getString())
                    .filter(line -> line.contains(" of 4")).map(line -> line.replaceAll("\\D*(\\d) of 4.*", "$1")).toList();
            String seen = log + ", " + (foe.getHealth() + soul.getHealth()) + " health, worn "
                    + soul.getMainHandItem().getDamageValue() + ", told " + told;
            helper.assertTrue(seen.equals("[10, 10, 11, 2, 10, 10, 11, 2], 120.0 health, worn 21, told [1, 2]"), seen);
        }).thenExecuteAfter(58, () -> helper.assertTrue(soul.getCooldowns().isOnCooldown(Items.SHIELD), "it is ready at 58"))
                .thenExecuteAfter(4, () -> helper.assertFalse(soul.getCooldowns().isOnCooldown(Items.SHIELD), "not at 62"))
                .thenSucceed();
    }

    /** The key's answer to this soul, whole, and what it cost him, in tenths. */
    private static String press(Player izuru) {
        SoulData data = SoulLogic.get(izuru);
        data.setReiryoku(data.maxReiryoku());
        return ShikaiEvents.gather(izuru) + " " + Math.round(10.0F * (data.maxReiryoku() - data.reiryoku()));
    }

    /** What this husk has lost, in tenths, and the weights it bears, once the hook has been up for so many ticks. */
    private static String hook(GameTestHelper helper, Player izuru, Husk foe, int ticks) {
        ShikaiEvents.tickArt(helper.getLevel(), izuru, SoulLogic.get(izuru), helper.getLevel().getGameTime() + ticks);
        return Math.round(1000.0F - 10.0F * foe.getHealth()) + " " + WeightEffect.of(foe);
    }

    /**
     * With one weighed behind him and one past his reach the hook is refused, for nothing. On one of three blows it lands on
     * the 10th tick and not the 9th, for 0.9, fresh as the last blow is, and takes the weight; and past a raised shield for
     * 0.3. It can be raised again 80 ticks after it landed, not 79. Kills: another share, cost, wait or tick; a hook on any
     * in reach, or on none for a price; weights kept; one that a shield or a fresh blow takes.
     */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void theHookLiftsWhatItWeighed(GameTestHelper helper) {
        Player izuru = WhirlTests.wielder(helper, ZanpakutoSpirits.WABISUKE, 6.5);
        Husk foe = WhirlTests.husk(helper, 8.0, 8.0), guarded = WhirlTests.husk(helper, 8.0, 12.0);
        guard(guarded);
        Stream.of(WhirlTests.husk(helper, 4.5, 8.0), WhirlTests.husk(helper, 10.5, 8.0), guarded)
                .forEach(each -> WeightEffect.lay(each, izuru));
        List<Object> log = new ArrayList<>(List.of(press(izuru), blow(izuru, foe, true), blow(izuru, foe, true),
                blow(izuru, foe, true)));
        foe.setHealth(100.0F);
        log.addAll(List.of(press(izuru), hook(helper, izuru, foe, 9), hook(helper, izuru, foe, 10)));
        izuru.setPos(guarded.position().add(-1.5, 0.0, 0.0));
        helper.startSequence().thenExecuteAfter(89, () -> log.add(press(izuru))).thenExecuteAfter(1, () -> {
            log.addAll(List.of(press(izuru), hook(helper, izuru, guarded, 10)));
            helper.assertTrue(guarded.isBlocking() && log.toString().equals("[UNWEIGHED 0, 1, 2, 3, GATHERING 408, 0 3, "
                    + "235 0, COOLDOWN 0, GATHERING 408, 78 0]"), "the key, three blows, the key, its 9th tick and its 10th,"
                    + " the key 79 and 80 ticks on, and past a shield: " + log);
        }).thenSucceed();
    }

    /**
     * Of five touches a soul as strong bears four, which leave it 0.6 of its swing, one of ten times his reiatsu a single
     * one, and a husk four, with a coat of rime over them. They last 160 ticks from the last; a weak soul's touch takes none
     * away; no milk lifts them; and they go together, with all they took. Kills: a fifth, or no grip; four made one by a
     * weaker hand; another share, or one that shuts out the rime's; another time; a cure; weights that go one by one.
     */
    @GameTest(template = "field")
    public static void allTheWeightGoesAtOnce(GameTestHelper helper) {
        Player izuru = ZanpakutoTests.named(helper, ZanpakutoSpirits.WABISUKE);
        Player even = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F));
        Player great = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 5100.0F));
        Husk foe = WhirlTests.husk(helper, 8.0, 8.0);
        double pace = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int touch = 0; touch < 5; touch++) {
            Stream.of(even, great, foe).forEach(on -> WeightEffect.lay(on, izuru));
        }
        List<Integer> log = new ArrayList<>(List.of(WeightEffect.of(even), WeightEffect.of(great), WeightEffect.of(foe),
                foe.getEffect(ModEffects.WEIGHT).getDuration()));
        RimeEffect.lay(foe, 1, izuru);
        HollowPlayerTests.assertClose(helper, foe.getAttributeValue(Attributes.MOVEMENT_SPEED), pace * 0.4 * 0.88, "pace");
        HollowPlayerTests.assertClose(helper, foe.getAttributeValue(Attributes.JUMP_STRENGTH), 0.0, "its jump");
        HollowPlayerTests.assertClose(helper, even.getAttributeValue(Attributes.ATTACK_SPEED), 4.0 * 0.6, "a swing");
        KidoTests.withConfig(BleachConfig.WABISUKE_LASTS_SECONDS, 1, () -> WeightEffect.lay(foe,
                ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 5.0F))));
        foe.removeEffectsCuredBy(EffectCures.MILK);
        helper.startSequence().thenExecuteAfter(18, () -> log.add(WeightEffect.of(foe))).thenExecuteAfter(4, () -> {
            log.add(WeightEffect.of(foe));
            helper.assertTrue(log.equals(List.of(4, 1, 4, 160, 4, 0)) && foe.getAttributeValue(Attributes.JUMP_STRENGTH)
                    > 0.0, "two souls and a husk bore, for how long, and 18 and 22 ticks after a touch of 1 second: " + log);
        }).thenSucceed();
    }
}
