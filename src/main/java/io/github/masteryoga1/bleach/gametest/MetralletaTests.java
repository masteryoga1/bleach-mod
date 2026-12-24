package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.MetralletaGoal;
import io.github.masteryoga1.bleach.entity.PackWolf;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Starrk's Cero Metralleta: whom its lines meet, how often, and what stops it. Its ticks are called by hand. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class MetralletaTests extends NamedEspadaSupport {
    private MetralletaTests() {
    }

    private static ServerPlayer strong(GameTestHelper helper, double x, double z) {
        return StarrkSealedTests.strong(helper, GameType.SURVIVAL, x, z);
    }

    /**
     * Test S11. He begins at a soul 6 off, all but one here having struck him, and turns 60 degrees to a side; for 29 ticks
     * his 41 lights go out, 2.5 from his middle, and nobody is struck. Over in 40 ticks and back in 40 his lines strike for 6
     * each way, with no half second's grace between two, a soul 4 off and that first one, who now runs with them; not one 2.5
     * off, behind stone, at his back, who never struck him, or behind a Dankū that would not hold his Cero, and which stands;
     * one with a shield up has it struck but twice. For 30 ticks he then stands with his arms down. Kills: a blow for every
     * line, or by the half second; one crossing; a sweep that follows; harm in the tell or right by him; stone not asked; a
     * bystander struck; a wall weighed as by a Cero; a shield struck by every line; an art over with its last line.
     */
    @GameTest(template = "field", batch = "starrk_rain", timeoutTicks = 200)
    public static void theRainCrossesTwice(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        SekkisekiTests.Restore.on(helper).fill(6, 2, 4, 6, 4, 6, Blocks.STONE);
        ServerPlayer runs = strong(helper, 9.5, 8.5), open = strong(helper, 7.0, 10.5), close = strong(helper, 6.0, 8.5),
                hid = strong(helper, 7.6, 5.5), behind = strong(helper, 0.7, 11.3), guard = strong(helper, 6.7, 12.3),
                ward = strong(helper, 12.5, 8.5), idle = strong(helper, 8.4, 9.5);
        List<ServerPlayer> souls = List.of(runs, open, close, hid, behind, guard, ward, idle);
        guard.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        GrimmjowKitTests.face(guard, 140.0F);
        guard.startUsingItem(InteractionHand.MAIN_HAND);
        ward.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 2_000.0F));
        GrimmjowKitTests.face(ward, 90.0F);
        TestPlayers.watchEffects(close);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, guard.isBlocking() && souls.stream()
                .allMatch(soul -> soul.tickCount > 61), "no shield is up, or no blow lands on them yet")).thenExecute(() -> {
            his.release(0);
            souls.stream().filter(soul -> soul != idle).forEach(soul -> StarrkSealedTests.struckBy(his, soul));
            his.setTarget(runs);
            DankuWall wall = DankuWall.raise(helper.getLevel(), ward, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU),
                    1.0F, helper.getLevel().getGameTime());
            Goal rain = YammyFistTests.goal(his, MetralletaGoal.class);
            helper.assertTrue(wall != null && rain.canUse(), "no wall is raised, or he may not begin");
            TestPlayers.takeEffects(close);
            rain.start();
            float side = Mth.wrapDegrees(his.getYRot() + 90.0F);
            helper.assertTrue(Math.abs(Math.abs(side) - 60.0F) < 0.1F, "he begins " + side + " degrees from his foe");
            for (int tick = 1; tick <= 140; tick++) {
                souls.forEach(soul -> soul.invulnerableTime = 0);
                runs.setPos(his.position().add(Vec3.directionFromRotation(0.0F, his.getYRot()).scale(6.0)));
                helper.assertTrue(rain.canContinueToUse(), "he is done after " + tick);
                rain.tick();
                int harm = tick < 70 ? 0 : tick < 110 ? 6 : 12;
                float now = Mth.wrapDegrees(his.getYRot() + 90.0F);
                List<?> lost = souls.stream().map(soul -> Math.round(soul.getMaxHealth() - soul.getHealth())).toList();
                helper.assertTrue(tick != 29 && tick != 70 && tick < 110 || lost.equals(List.of(harm, harm, 0, 0, 0, 0, 0, 0))
                        && Math.abs(now - (tick == 70 ? -side : side)) < 0.1F && his.act() == (tick > 110 ? Starrk.LOWERS
                        : Starrk.SWEEPS), "after " + tick + " ticks they lost " + lost + ", he does " + his.act() + " and is "
                        + now + " from his foe, from " + side);
                if (tick == 30) {
                    List<Vec3> lights = GranReyCeroTests.dust(TestPlayers.takeEffects(close));
                    Vec3 middle = his.getBoundingBox().getCenter();
                    helper.assertTrue(new HashSet<>(lights).size() == 41 && lights.stream().allMatch(light ->
                            Math.abs(light.distanceTo(middle) - 2.5) < 0.01), "his lights, about " + middle + ": " + lights);
                }
            }
            int worn = guard.getUseItem().getDamageValue();
            helper.assertTrue(!rain.canContinueToUse() && wall.standing() && worn == 14, "he goes on, or the wall is gone: "
                    + wall.isRemoved() + ", or the shield is worn by " + worn);
            rain.stop();
            helper.assertTrue(his.act() == Starrk.UP, "he does " + his.act() + " after it");
        }).thenSucceed();
    }

    /**
     * Test S12. Five lines in, three blows from 10 off stop nothing, nor do two from 2 off; the third from there does: he is
     * 5 or more away at once, his arms free, and no line comes for the soul in his arc's middle. His next is due 14 seconds
     * from this one's beginning all the same. Kills: a blow from afar counted; another number than three; a rain that goes on
     * without him; no step, or one his own art keeps him from; a wait let off.
     */
    @GameTest(template = "field", batch = "starrk_rain", timeoutTicks = 500)
    public static void threeBlowsFromNearStopIt(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        Vec3 stands = helper.absoluteVec(new Vec3(5.5, 2.0, 8.5));
        his.setPos(stands);
        ServerPlayer far = strong(helper, 13.5, 14.5), near = strong(helper, 3.5, 8.5);
        Goal rain = YammyFistTests.goal(his, MetralletaGoal.class);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, far.tickCount > 61 && near.tickCount > 61,
                "no blow lands on them yet")).thenExecute(() -> {
            his.release(0);
            Stream.of(far, near).forEach(soul -> StarrkSealedTests.struckBy(his, soul));
            his.setHealth(his.getMaxHealth());
            his.setTarget(far);
            helper.assertTrue(rain.canUse(), "he may not begin");
            rain.start();
            IntStream.range(0, 34).forEach(tick -> rain.tick());
            for (ServerPlayer soul : List.of(far, far, far, near, near)) {
                StarrkSealedTests.struckBy(his, soul);
                helper.assertTrue(rain.canContinueToUse() && his.position().equals(stands), "he is stopped too soon");
            }
            his.setNoAi(false);
            StarrkSealedTests.struckBy(his, near);
            his.setNoAi(true);
            helper.assertTrue(!rain.canContinueToUse() && his.act() == Starrk.UP && his.position().distanceTo(stands) >= 5.0,
                    "struck three times from near he does " + his.act() + ", " + his.position().distanceTo(stands) + " away");
            IntStream.range(0, 80).forEach(tick -> rain.tick());
            helper.assertTrue(far.getHealth() == far.getMaxHealth(), "his lines come on");
            rain.stop();
        }).thenExecuteAfter(275, () -> helper.assertTrue(!rain.canUse(), "his next begins before 14 seconds"))
        .thenExecuteAfter(6, () -> helper.assertTrue(rain.canUse(), "his next does not begin after them")).thenSucceed();
    }

    private static List<PackWolf> wolves(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(PackWolf.class, helper.getBounds().inflate(2.0));
    }

    /** Begins his rain with so much of his bar left: what he then does. */
    private static byte begins(Starrk his, Goal rain, float share) {
        rain.stop();
        his.setHealth(his.floor() + share * (his.getMaxHealth() - his.floor()));
        rain.start();
        return his.act();
    }

    /**
     * Test S17. With half his bar left he levels both, and with 0.35 of it where the key is 0. Else with 0.35 he levels one:
     * for 29 ticks nothing comes, on the 30th three wolves, and a blow takes no more than ever. A soul 6 off loses 6 in the
     * next 40 and one 2.5 off nothing; after 30 more with his arms down he is done. Begun again, he is stopped by three blows
     * from near, and three wolves run on till he is gone; and he said it once. Kills: another share; no tell; six wolves; a
     * line back; his hands empty in it; wolves that go with the rain, or outlive him.
     */
    @GameTest(template = "field", batch = "starrk_rain", timeoutTicks = 200)
    public static void bothAtOnceOnlyLate(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        ServerPlayer open = strong(helper, 9.5, 8.5), close = strong(helper, 6.0, 8.5);
        Goal rain = YammyFistTests.goal(his, MetralletaGoal.class);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, close.tickCount > 61, "no blow lands yet"))
        .thenExecute(() -> {
            his.release(0);
            StarrkSealedTests.struckBy(his, close);
            float plain = YammyDownTests.taken(his, open.damageSources().playerAttack(open), 40.0F);
            his.setTarget(open);
            KidoTests.withConfig(BleachConfig.STARRK_BOTH_SHARE, 0.0, () -> helper.assertTrue(
                    begins(his, rain, 0.35F) == Starrk.SWEEPS, "0 is not never"));
            helper.assertTrue(plain > 1.0F && begins(his, rain, 0.5F) == Starrk.SWEEPS
                    && begins(his, rain, 0.35F) == Starrk.ONE_GUN, "with half his bar, or 0.35, he does " + his.act());
            for (int tick = 1; tick <= 100; tick++) {
                open.invulnerableTime = close.invulnerableTime = 0;
                helper.assertTrue(rain.canContinueToUse(), "he is done after " + tick);
                rain.tick();
                int lost = Math.round(open.getMaxHealth() - open.getHealth());
                helper.assertTrue((lost == 6 || tick < 70 && lost == 0) && (tick >= 30 || lost == 0) && close.getHealth()
                        == close.getMaxHealth() && wolves(helper).size() == (tick < 30 ? 0 : 3) && his.act() == (tick > 70
                        ? Starrk.LOWERS : Starrk.ONE_GUN), "after " + tick + " he does " + his.act() + ", with "
                        + wolves(helper).size() + " wolves, and they lost " + lost);
                helper.assertTrue(tick != 40 || Math.abs(YammyDownTests.taken(his, open.damageSources().playerAttack(open),
                        40.0F) - plain) < 0.05F, "his hands are empty in it");
            }
            helper.assertTrue(!rain.canContinueToUse() && begins(his, rain, 0.35F) == Starrk.ONE_GUN, "he goes on");
            IntStream.range(0, 34).forEach(tick -> rain.tick());
            IntStream.range(0, 3).forEach(blow -> StarrkSealedTests.struckBy(his, close));
            wolves(helper).forEach(PackWolf::tick);
            helper.assertTrue(his.act() == Starrk.UP && !rain.canContinueToUse() && wolves(helper).size() == 3
                    && said(TestPlayers.chat(open), his.line("both")) == 1, "struck thrice he does " + his.act() + ", with "
                    + wolves(helper).size() + " wolves, or says it twice");
            his.discard();
            wolves(helper).forEach(PackWolf::tick);
            helper.assertTrue(wolves(helper).isEmpty(), "they outlive him");
        }).thenSucceed();
    }
}
