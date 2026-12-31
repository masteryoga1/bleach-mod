package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenGarrison;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Soldaten who walk the streets of the Schatten Bereich. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GarrisonTests {
    private GarrisonTests() {
    }

    /** From any crossing the rounds lead to any other, a plot's length at a time, and back the way they came only from a dead end. */
    @GameTest(template = "empty")
    public static void theRoundsLeadThroughTheWholeCity(GameTestHelper helper) {
        RandomSource random = helper.getLevel().getRandom();
        BlockPos first = new BlockPos(0, SchattenPlan.GROUND_Y, 256);
        helper.assertTrue(SchattenGarrison.crossing(first), "no streets cross at " + first.toShortString());
        Set<BlockPos> seen = new HashSet<>(Set.of(first));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            Set<BlockPos> ways = new HashSet<>();
            for (int i = 0; i < 40; i++) {
                ways.add(SchattenGarrison.next(random, at, null));
            }
            for (BlockPos to : ways) {
                helper.assertTrue(SchattenGarrison.crossing(to) && to.distManhattan(at) == SchattenPlan.PLOT,
                        "the rounds lead from " + at.toShortString() + " to " + to.toShortString());
                BlockPos on = SchattenGarrison.next(random, to, at);
                helper.assertTrue(!on.equals(at) || SchattenGarrison.next(random, to, null).equals(at), "they turn back at " + to.toShortString());
                if (seen.add(to)) {
                    next.add(to);
                }
            }
        }
        int half = SchattenPlan.RADIUS / SchattenPlan.PLOT;
        for (int i = -half; i <= half; i++) {
            for (int j = -half; j <= half; j++) {
                BlockPos at = new BlockPos(i * SchattenPlan.PLOT, SchattenPlan.GROUND_Y, j * SchattenPlan.PLOT);
                helper.assertTrue(!SchattenGarrison.crossing(at) || seen.contains(at), "no rounds lead to " + at.toShortString());
            }
        }
        helper.succeed();
    }

    /** A patrol comes onto a street, not close, no more than are allowed and none with mob spawning off; and it walks on together. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void aPatrolWalksTheStreets(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        ShakonmakuTests.hold(helper, shadow, 0, -16);
        Vec3 about = new Vec3(0.5, SchattenPlan.GROUND_Y, -209.5);
        List<Soldat> patrol = new ArrayList<>();
        Vec3[] from = {null};
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, shadow.isPositionEntityTicking(new BlockPos(0, 72, -256))
                        && shadow.isPositionEntityTicking(new BlockPos(-16, 72, -272)), "the street's creatures never tick"))
                .thenExecute(() -> {
                    helper.assertTrue(SchattenGarrison.look(shadow, shadow.getRandom(), about).isEmpty(), "a patrol came with mob spawning off");
                    GameRules.BooleanValue spawning = shadow.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
                    spawning.set(true, null);
                    for (int i = 0; i < 400 && patrol.isEmpty(); i++) {
                        patrol.addAll(SchattenGarrison.look(shadow, shadow.getRandom(), about));
                    }
                    int most = 0;
                    for (int i = 0; i < 400; i++) {
                        List<Soldat> more = SchattenGarrison.look(shadow, shadow.getRandom(), about);
                        most = Math.max(most, SchattenGarrison.count(shadow, about));
                        more.forEach(Entity::discard);
                    }
                    spawning.set(false, null);
                    helper.assertTrue(patrol.size() >= 2 || shadow.getDifficulty() == Difficulty.PEACEFUL, "a patrol of " + patrol.size() + " came");
                    helper.assertTrue(most <= BleachConfig.get(BleachConfig.GARRISON), most + " are about at once");
                    for (Soldat each : patrol) {
                        helper.assertTrue(each.position().distanceTo(about) >= SchattenGarrison.NEAREST - 4.0 && onStreet(each, 0),
                                "one came at " + each.blockPosition().toShortString());
                    }
                    from[0] = patrol.get(0).position();
                    // Another test's soul may walk the city far from here, and they vanish once every soul is far off.
                    patrol.forEach(Soldat::setPersistenceRequired);
                    // A world with nobody in it stops its creatures after a while.
                    shadow.resetEmptyTime();
                })
                // Asked as it goes: one that came between two crossings may walk to the one and be back by its place on the way to the other.
                // And one that came by the edge of the ground held here stands still for ever once over it, where nothing ticks: it has
                // walked there, for none comes where nothing ticks.
                .thenWaitUntil(() -> {
                    // A sequence goes on past a step that failed, and here an exception would bring the whole server down.
                    helper.assertTrue(from[0] != null, "no patrol came");
                    helper.assertTrue(patrol.get(0).position().distanceTo(from[0]) > 5.0
                                    || !shadow.isPositionEntityTicking(patrol.get(0).blockPosition()),
                            "the first of them stands at " + patrol.get(0).position() + ", as it came");
                })
                .thenIdle(100)
                // One may fall back a while where the first turns a corner; and one over the edge of the held ground stays behind for ever.
                .thenWaitUntil(() -> {
                    Soldat first = patrol.get(0);
                    for (Soldat each : patrol) {
                        boolean walks = shadow.isPositionEntityTicking(each.blockPosition()) && shadow.isPositionEntityTicking(first.blockPosition());
                        helper.assertTrue(onStreet(each, 3) && (!walks || each.distanceTo(first) < 10.0), "one walks at " + each.position() + ", the first at " + first.position());
                    }
                })
                .thenExecute(() -> {
                    patrol.forEach(Entity::discard);
                })
                .thenSucceed();
    }

    /** Whether it stands on a street, or so few blocks beside one: on its way it may cut a corner over the snow. */
    private static boolean onStreet(Soldat soldier, int beside) {
        return Math.abs(soldier.getY() - SchattenPlan.GROUND_Y) < 0.6 && BlockPos.betweenClosedStream(soldier.blockPosition().offset(-beside, 0, -beside),
                soldier.blockPosition().offset(beside, 0, beside)).anyMatch(at -> SchattenPlan.ground(at.getX(), at.getZ()) != SchattenPlan.Ground.SNOW);
    }
}
