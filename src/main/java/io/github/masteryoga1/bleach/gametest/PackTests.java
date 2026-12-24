package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.MetralletaGoal;
import io.github.masteryoga1.bleach.entity.PackGoal;
import io.github.masteryoga1.bleach.entity.PackWolf;
import io.github.masteryoga1.bleach.entity.Starrk;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Starrk's pack: how its wolves come at a soul and round stone, and what sends them home. His goal is by hand. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class PackTests extends NamedEspadaSupport {
    private PackTests() {
    }

    private static ServerPlayer strong(GameTestHelper helper, double x, double z) {
        return StarrkSealedTests.strong(helper, GameType.SURVIVAL, x, z);
    }

    private static List<PackWolf> wolves(GameTestHelper helper, ServerPlayer soul) {
        return helper.getLevel().getEntitiesOfClass(PackWolf.class, helper.getBounds().inflate(2.0),
                wolf -> wolf.soul() == soul.getId());
    }

    private static List<PackWolf> crouched(GameTestHelper helper, ServerPlayer soul) {
        return wolves(helper, soul).stream().filter(wolf -> wolf.state() == PackWolf.CROUCHES).toList();
    }

    /** So many ticks of his goal and one of every wolf there: then he does this, and so many hunt this soul and that. */
    private static void after(GameTestHelper helper, int ticks, Starrk his, byte act, ServerPlayer one, int ones,
                              ServerPlayer two, int twos) {
        IntStream.range(0, ticks).forEach(tick -> YammyFistTests.goal(his, PackGoal.class).tick());
        List.of(one, two).forEach(soul -> wolves(helper, soul).forEach(PackWolf::tick));
        helper.assertTrue(his.act() == act && wolves(helper, one).size() == ones && wolves(helper, two).size() == twos,
                "he does " + his.act() + ", with " + wolves(helper, one).size() + " and " + wolves(helper, two).size());
    }

    /**
     * Test S13. Two who struck him have three wolves each, which crouch by turns, 27 ticks from one to the next. One soul
     * stands, and is struck by all, for 4, no sooner than 13 ticks after; one steps 2 off 10 ticks into each crouch and is
     * not, nor is one by the first who never struck him. Kills: a bite untold, or that follows; two at once; a burst wider,
     * at a bystander, or no Bala's.
     */
    @GameTest(template = "field", batch = "starrk_pack", timeoutTicks = 260)
    public static void aWolfCrouchesBeforeItSprings(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        List<ServerPlayer> souls = List.of(strong(helper, 3.5, 1.5), strong(helper, 8.5, 14.5), strong(helper, 4.5, 1.5));
        Goal pack = YammyFistTests.goal(his, PackGoal.class);
        long[] began = {-99, -99, -99};
        int[] seen = new int[2];
        helper.onEachTick(() -> IntStream.range(0, 3).forEach(one -> {
            ServerPlayer soul = souls.get(one);
            float harm = soul.getMaxHealth() - soul.getHealth();
            List<PackWolf> flat = crouched(helper, soul);
            long since = helper.getTick() - began[one];
            helper.assertTrue((harm == 0.0F || one == 0 && Math.abs(harm - 4.0F) < 0.01F && since > 12) && (flat.isEmpty()
                    || one < 2 && flat.size() == 1 && (since < 12 || since > 26)), since + " ticks after a crouch soul " + one
                    + " loses " + harm + ", with " + flat.size() + " more");
            soul.setHealth(soul.getMaxHealth());
            seen[0] += harm > 0.0F ? 1 : 0;
            if (flat.size() == 1 && since > 26) {
                began[one] = helper.getTick();
                seen[1]++;
            } else if (one == 1 && since == 10) {
                soul.setPos(soul.position().add(soul.getX() > flat.getFirst().getX() ? 2.0 : -2.0, 0.0, 0.0));
            }
        }));
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, souls.getLast().tickCount > 61, "no blow yet"))
        .thenExecute(() -> {
            his.release(0);
            souls.subList(0, 2).forEach(soul -> StarrkSealedTests.struckBy(his, soul));
            his.setTarget(souls.getFirst());
            helper.assertTrue(pack.canUse(), "he may not call it");
            pack.start();
            after(helper, 30, his, Starrk.SPREADS, souls.get(1), 3, souls.get(2), 0);
        }).thenWaitUntil(() -> helper.assertTrue(!pack.canContinueToUse() && seen[0] == 3 && seen[1] == 6 && DankuWall.artOf(
                new CeroBeam.Kind(PackWolf.BURST, true, 1)) == DankuWall.Art.BALA, seen[0] + " bites of " + seen[1]
                + " crouches, or his call goes on, or no Bala")).thenSucceed();
    }

    /**
     * Test S14. He calls for 30 ticks, never sealed or with a key of 0; two who struck him then have three wolves each. A
     * blow and an arrow send one home each, no kill and no experience. One soul turns to creative, and its own go. 200 ticks
     * on all are gone. Called again for one alone they are six, with no second line; at his fall none is left, and a still
     * one stands till he goes. Kills: no tell; a pack that grows; a wolf that bears a blow, or outlives its foe, call or him.
     */
    @GameTest(template = "field", batch = "starrk_pack")
    public static void oneBlowSendsAWolfHome(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        ServerPlayer one = strong(helper, 8.5, 3.5), two = strong(helper, 8.5, 13.5);
        Goal pack = YammyFistTests.goal(his, PackGoal.class);
        List.of(one, two).forEach(soul -> StarrkSealedTests.struckBy(his, soul));
        his.setTarget(one);
        helper.assertTrue(!pack.canUse(), "he calls it sealed");
        his.release(0);
        KidoTests.withConfig(BleachConfig.STARRK_PACK_SECONDS, 0, () -> helper.assertTrue(!pack.canUse(), "0 is not never"));
        helper.assertTrue(pack.canUse(), "he may not call it");
        pack.start();
        after(helper, 29, his, Starrk.CALLS, one, 0, two, 0);
        after(helper, 1, his, Starrk.SPREADS, one, 3, two, 3);
        one.attack(wolves(helper, one).getFirst());
        PackWolf shot = wolves(helper, two).getFirst();
        helper.assertTrue(shot.canBeHitByProjectile() && shot.hurt(one.damageSources().arrow(null, one), 2.0F), "no arrow");
        after(helper, 0, his, Starrk.SPREADS, one, 2, two, 2);
        helper.assertTrue(one.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)) == 0 && one.totalExperience == 0,
                "a wolf sent home is a kill");
        two.setGameMode(GameType.CREATIVE);
        after(helper, 200, his, Starrk.SPREADS, one, 2, two, 0);
        after(helper, 1, his, Starrk.DRAWS, one, 0, two, 0);
        pack.start();
        after(helper, 30, his, Starrk.SPREADS, one, 6, two, 0);
        PackWolf still = PackWolf.send(his, -1, new Vec3(0.0, 0.0, 1.0));
        fell(his, ZommariImageTests.blow(one));
        after(helper, 0, his, his.act(), one, 0, two, 0);
        still.tick();
        helper.assertTrue(!still.isRemoved() && said(TestPlayers.chat(one), his.line("pack")) == 1, "it goes, or no 1 line");
        his.discard();
        still.tick();
        helper.assertTrue(still.isRemoved(), "a wolf outlives him");
        helper.succeed();
    }

    /**
     * Test S15. Of two who struck him one is behind a wall 7 wide and 3 high and one shut in on every side; each has three
     * wolves, none ever in stone. Within 80 ticks one is out on the first's open side, and two are in his sight a right angle
     * or more apart; all three crouch in his sight, and strike him, never within 13 ticks of a crouch. The other is reached
     * by none; his are about him yet at 80 ticks, and then go home by themselves, the call being held open. Kills: a wolf
     * that goes home at stone, into it, or springs through it or at its edge; a pack that keeps to the wall's ends; one left.
     */
    @GameTest(template = "field", batch = "starrk_pack", timeoutTicks = 330)
    public static void thePackComesRound(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        SekkisekiTests.Restore stone = SekkisekiTests.Restore.on(helper);
        ServerPlayer behind = strong(helper, 8.5, 8.5), shut = strong(helper, 12.5, 2.5);
        Goal pack = YammyFistTests.goal(his, PackGoal.class);
        long[] began = {-99};
        int[] seen = new int[4];
        helper.onEachTick(() -> {
            List<PackWolf> flat = crouched(helper, behind);
            List<Vec3> open = wolves(helper, behind).stream().filter(behind::hasLineOfSight)
                    .map(wolf -> wolf.position().subtract(behind.position())).toList();
            long since = helper.getTick() - began[0];
            boolean struck = behind.getHealth() < behind.getMaxHealth();
            helper.assertTrue(flat.stream().allMatch(behind::hasLineOfSight) && (!struck || since > 12)
                    && crouched(helper, shut).isEmpty() && shut.getHealth() == shut.getMaxHealth(), since + " ticks after a"
                    + " crouch: struck " + struck + ", or a wolf springs through stone");
            helper.assertTrue(Stream.of(behind, shut).flatMap(soul -> wolves(helper, soul).stream()).allMatch(wolf ->
                    helper.getLevel().noCollision(wolf, wolf.getBoundingBox().deflate(0.01))), "a wolf is in stone");
            behind.setHealth(behind.getMaxHealth());
            seen[0] += struck ? 1 : 0;
            seen[1] += open.stream().anyMatch(at -> at.x > 1.0) ? 1 : 0;
            seen[2] += open.stream().anyMatch(at -> open.stream().anyMatch(other -> at.dot(other) <= 0.0)) ? 1 : 0;
            if (!flat.isEmpty() && since > 26) {
                began[0] = helper.getTick();
                seen[3]++;
            }
        });
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, shut.tickCount > 61, "no blow yet"))
        .thenExecute(() -> {
            his.release(0);
            List.of(behind, shut).forEach(soul -> StarrkSealedTests.struckBy(his, soul));
            his.setTarget(behind);
            helper.assertTrue(pack.canUse(), "he may not call it");
            pack.start(); // Before the wall: he calls it only at a target in sight.
            stone.fill(7, 2, 5, 7, 4, 11, Blocks.STONE);
            stone.fill(11, 2, 1, 13, 4, 3, Blocks.STONE);
            stone.fill(12, 2, 2, 12, 4, 2, Blocks.AIR);
            after(helper, 30, his, Starrk.SPREADS, behind, 3, shut, 3);
        }).thenExecuteAfter(80, () -> helper.assertTrue(seen[1] > 0 && seen[2] > 0 && wolves(helper, shut).size() == 3,
                "out on his open side for " + seen[1] + " ticks, on two sides for " + seen[2] + ", or gone home at stone"))
        .thenWaitUntil(() -> helper.assertTrue(!pack.canContinueToUse() && seen[0] == 3 && seen[3] == 3, seen[0]
                + " bites of " + seen[3] + " crouches, or a wolf is left")).thenSucceed();
    }

    /** What a blow of this much takes from him, who does not go with it. */
    private static float blow(Starrk his, ServerPlayer soul, float amount) {
        float took = YammyDownTests.taken(his, soul.damageSources().playerAttack(soul), amount);
        his.setDeltaMovement(Vec3.ZERO);
        return took;
    }

    /**
     * Test S16. A soul is 2 off him, and his Cero is due at another. As he calls, with six wolves out, with one, as he draws
     * and 36 ticks on a blow of 40 takes what one of 60 did, and 42 on what it did before. Till then he fires nothing and
     * stays where he is, and then he does both; and he said it, once. Kills: harder blows for the wolves' time alone, or for
     * good, or twice as much so; his pistols back while a wolf runs; a Cero or a step as he draws.
     */
    @GameTest(template = "field", batch = "starrk_pack", timeoutTicks = 400)
    public static void hisHandsAreEmptyWhileTheyRun(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        his.goalSelector.removeAllGoals(MetralletaGoal.class::isInstance);
        Vec3 stands = helper.absoluteVec(new Vec3(11.5, 2.5, 8.5)); // Over the floor: so high up only his pack may begin.
        his.setPos(stands);
        ServerPlayer near = strong(helper, 13.5, 8.5), far = strong(helper, 7.0, 14.5);
        float[] takes = new float[2];
        boolean[] fired = new boolean[1];
        Runnable open = () -> {
            float took = blow(his, far, 40.0F);
            helper.assertTrue(his.handsEmpty() && Math.abs(took - takes[1]) < 0.05F, "at " + his.act() + " he loses " + took);
        };
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, far.tickCount > 61 && helper.getLevel()
                .getGameTime() >= his.ceroReadyAt(), "no blow lands yet, or no Cero is due")).thenExecute(() -> {
            his.release(0);
            takes[1] = blow(his, near, 60.0F);
            takes[0] = blow(his, far, 40.0F);
            helper.assertTrue(takes[0] > 1.0F && takes[1] > 1.4F * takes[0], "they take " + takes[0] + " and " + takes[1]);
            his.setTarget(far);
            his.setNoAi(false);
            helper.onEachTick(() -> {
                List.of(near, far).forEach(soul -> soul.setHealth(soul.getMaxHealth()));
                fired[0] |= his.chargingBeam() != null;
                helper.assertTrue(!his.handsEmpty() || !fired[0] && his.position().subtract(stands).horizontalDistance()
                        < 0.1, "his hands empty he fires, or is at " + his.position() + " from " + stands);
            });
        }).thenWaitUntil(() -> helper.assertTrue(his.act() == Starrk.CALLS, "he calls none")).thenExecute(open)
        .thenWaitUntil(() -> helper.assertTrue(his.act() == Starrk.SPREADS, "none is out")).thenExecute(() -> {
            open.run();
            Stream.of(near, far).flatMap(soul -> wolves(helper, soul).stream()).skip(1).forEach(PackWolf::discard);
        }).thenExecuteAfter(4, () -> {
            open.run();
            List<PackWolf> last = wolves(helper, near);
            helper.assertTrue(his.act() == Starrk.SPREADS && last.size() == 1, "he does " + his.act() + " at " + last);
            last.getFirst().discard();
        }).thenWaitUntil(() -> helper.assertTrue(his.act() == Starrk.DRAWS, "he does not draw")).thenExecute(open)
        .thenExecuteAfter(36, open).thenExecuteAfter(6, () -> {
            float took = blow(his, far, 40.0F);
            helper.assertTrue(!his.handsEmpty() && Math.abs(took - takes[0]) < 0.05F, "then too he loses " + took);
        }).thenWaitUntil(() -> helper.assertTrue(fired[0] && his.position().distanceTo(stands) > 4.0
                && said(TestPlayers.chat(far), his.line("empty")) == 1, "no Cero, no step or not 1 line")).thenSucceed();
    }
}
