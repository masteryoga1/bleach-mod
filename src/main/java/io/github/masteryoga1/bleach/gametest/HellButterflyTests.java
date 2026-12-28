package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HellButterfly;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.HellButterflies;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import io.github.masteryoga1.bleach.world.Shakonmaku;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Hell Butterflies about Seireitei: that they flit about and settle, shy from a soul that comes close, go
 * where no soul sees them, cross the Shakonmaku neither way, and come out only where and when they may. All in the test
 * server's Soul Society, each on ground of its own too far from the others' for one's soul to keep another's butterflies.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HellButterflyTests {
    private static final String BATCH = "hell_butterflies";

    private HellButterflyTests() {
    }

    // ---- Helpers ----

    /** A place this high over the ground, or what stands on it, in the middle of the held chunk, this far off it. */
    private static Vec3 over(ShakonmakuTests.Cleanup held, ChunkPos chunk, double x, double up, double z) {
        BlockPos column = chunk.getMiddleBlockPosition(0).offset((int) x, 0, (int) z);
        return Vec3.atBottomCenterOf(held.soul.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column)).add(0.0, up, 0.0);
    }

    /** A butterfly let out here, to be taken away when the test ends. */
    private static HellButterfly loose(GameTestHelper helper, ShakonmakuTests.Cleanup held, Vec3 at) {
        HellButterfly butterfly = HellButterfly.loose(held.soul, at);
        helper.assertTrue(butterfly != null, "no butterfly was let out at " + at);
        held.atEnd(butterfly::discard);
        return butterfly;
    }

    /** Waits for the held chunk and those about it to tick their creatures, as nothing let out there flies before. */
    private static void ticking(GameTestHelper helper, ServerLevel soul, ChunkPos chunk) {
        GateTests.patiently(helper, ChunkPos.rangeClosed(chunk, 1)
                        .allMatch(pos -> soul.isPositionEntityTicking(pos.getMiddleBlockPosition(SeireiteiPlan.PLATEAU_Y))),
                "the ground about " + chunk + " never ticked its creatures");
    }

    // ---- What one is ----

    /** It is a spirit and no creature, never saved, and no blow or blast finds it. */
    @GameTest(template = "empty")
    public static void aHellButterflyIsNoCreature(GameTestHelper helper) {
        EntityType<HellButterfly> type = ModEntities.HELL_BUTTERFLY.get();
        Entity butterfly = type.create(helper.getLevel());
        helper.assertTrue(type.is(SoulLogic.SPIRITS) && !type.canSerialize() && type.fireImmune()
                        && !(butterfly instanceof LivingEntity),
                "a Hell Butterfly is no spirit, is saved, burns or is a creature");
        helper.assertFalse(butterfly.isPickable() || butterfly.isPushable() || butterfly.hurt(helper.getLevel()
                .damageSources().generic(), 1.0F), "a blow finds a Hell Butterfly, or something pushes it");
        helper.succeed();
    }

    // ---- How one flies ----

    /**
     * Of four let out by a soul, each flies off and one settles, on something, still about the soul. It stays for a soul
     * that sneaks up to it and is off as soon as that soul stands.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void theyFlitAboutSettleAndShy(GameTestHelper helper) {
        ChunkPos chunk = new ChunkPos(14, 14);
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, chunk.x, chunk.z);
        ServerPlayer player = ShakonmakuTests.soulAt(helper, held.soul, GameType.SURVIVAL, over(held, chunk, 0, 0, 0));
        Vec3 out = over(held, chunk, 8, 1.5, 0);
        HellButterfly[] settled = new HellButterfly[1];
        List<HellButterfly>[] loosed = new List[1];
        helper.startSequence()
                .thenWaitUntil(() -> ticking(helper, held.soul, chunk))
                .thenExecute(() -> loosed[0] = IntStream.range(0, 4).mapToObj(i -> loose(helper, held, out)).toList())
                .thenIdle(40)
                .thenExecute(() -> loosed[0].forEach(each -> helper.assertTrue(each.isAlive()
                        && (each.isSettled() || each.position().distanceTo(out) > 0.5), "one never flew: " + each)))
                .thenWaitUntil(() -> {
                    settled[0] = loosed[0].stream().filter(HellButterfly::isSettled).findFirst().orElse(null);
                    helper.assertTrue(settled[0] != null, "none settled");
                })
                .thenExecute(() -> {
                    HellButterfly one = settled[0];
                    helper.assertFalse(held.soul.noCollision(one, one.getBoundingBox().move(0.0, -0.1, 0.0)),
                            "one settled on nothing at " + one.position());
                    helper.assertTrue(one.position().subtract(player.position()).horizontalDistance() < 40.0,
                            "one strayed from the soul to " + one.position());
                    one.settle(1000);
                    player.setShiftKeyDown(true);
                    Vec3 beside = one.position().add(1.5, 0.0, 0.0);
                    player.teleportTo(beside.x, beside.y, beside.z);
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(settled[0].isSettled(), "a soul that sneaks up to one scares it");
                    player.setShiftKeyDown(false);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.assertFalse(settled[0].isSettled(), "a soul beside one does not scare it"))
                .thenIdle(25)
                .thenExecute(() -> helper.assertTrue(settled[0].distanceTo(player) > HellButterfly.SHY_RANGE,
                        "one scared off is still " + settled[0].distanceTo(player) + " from the soul"))
                .thenSucceed();
    }

    /** One goes where the only soul about cannot see it, or only watches; it stays for one that sees it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void oneGoesWhereNoSoulSeesIt(GameTestHelper helper) {
        ChunkPos chunk = new ChunkPos(-14, -14);
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, chunk.x, chunk.z);
        ServerPlayer player = ShakonmakuTests.soulAt(helper, held.soul, GameType.SURVIVAL, over(held, chunk, 0, 0, 0));
        Vec3 out = over(held, chunk, 8, 1.5, 0);
        HellButterfly[] one = new HellButterfly[1];
        helper.startSequence()
                .thenWaitUntil(() -> ticking(helper, held.soul, chunk))
                .thenExecute(() -> one[0] = loose(helper, held, out))
                .thenIdle(45)
                .thenExecute(() -> {
                    helper.assertTrue(one[0].isAlive(), "one went from a soul that sees it");
                    player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 1.0F));
                    helper.assertFalse(SoulLogic.seesSpirits(player), "the Human of the test sees spirits");
                })
                .thenIdle(22)
                .thenExecute(() -> {
                    helper.assertTrue(one[0].isRemoved(), "one stayed by a soul that cannot see it");
                    player.setGameMode(GameType.SPECTATOR);
                    one[0] = loose(helper, held, out);
                })
                .thenIdle(22)
                .thenExecute(() -> helper.assertTrue(one[0].isRemoved(), "one stayed for a spectator"))
                .thenSucceed();
    }

    /** Sent at the Shakonmaku again and again from either side, over the east gate, one never crosses it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void noneCrossesTheShakonmaku(GameTestHelper helper) {
        ChunkPos chunk = new ChunkPos(32, 0);
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, chunk.x, chunk.z);
        Vec3 inside = new Vec3(524.5, 120.5, 4.5), outside = new Vec3(528.5, 120.5, 4.5);
        helper.assertTrue(Shakonmaku.side(inside) == Shakonmaku.Side.INSIDE
                && Shakonmaku.side(outside) == Shakonmaku.Side.OUTSIDE, "the membrane is not between the test's places");
        ShakonmakuTests.soulAt(helper, held.soul, GameType.SURVIVAL, new Vec3(518.5, 124.0, -6.5));
        HellButterfly[] pair = new HellButterfly[2];
        var sequence = helper.startSequence()
                .thenWaitUntil(() -> ticking(helper, held.soul, chunk))
                .thenExecute(() -> {
                    pair[0] = loose(helper, held, inside);
                    pair[1] = loose(helper, held, outside);
                });
        for (int i = 0; i < 6; i++) {
            sequence = sequence.thenExecute(() -> {
                pair[0].headFor(outside, false);
                pair[1].headFor(inside, true);
            }).thenExecuteFor(30, () -> helper.assertTrue(
                    Shakonmaku.side(pair[0].position()) == Shakonmaku.Side.INSIDE
                            && Shakonmaku.side(pair[1].position()) == Shakonmaku.Side.OUTSIDE,
                    "one crossed the membrane: " + pair[0].position() + ", " + pair[1].position()));
        }
        sequence.thenSucceed();
    }

    // ---- Where they come ----

    /**
     * One comes out under the open sky a little way from a soul in Seireitei, never past the number about it, with the
     * number at none or mob spawning off, nor where the soul stands far over or under the ground.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void theyComeOnlyWhereTheyMay(GameTestHelper helper) {
        ChunkPos chunk = new ChunkPos(14, -14);
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, chunk.x, chunk.z);
        ServerLevel soul = held.soul;
        helper.assertTrue(HellButterflies.keptAt(0, 500) && !HellButterflies.keptAt(0, SeireiteiPlan.SEIREITEI_RADIUS)
                && !HellButterflies.keptAt(-540, 0), "Seireitei's butterflies are kept on or past its wall");
        helper.startSequence()
                .thenWaitUntil(() -> ticking(helper, soul, chunk))
                .thenExecute(() -> {
                    Vec3 about = new Vec3(chunk.getMiddleBlockX(), SeireiteiPlan.PLATEAU_Y, chunk.getMiddleBlockZ());
                    GameRules.BooleanValue spawning = soul.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
                    boolean was = spawning.get();
                    try {
                        KidoTests.withConfig(BleachConfig.HELL_BUTTERFLIES, 2, () -> {
                            spawning.set(false, soul.getServer());
                            helper.assertTrue(look(held, about) == null, "one came with mob spawning off");
                            spawning.set(true, soul.getServer());
                            helper.assertTrue(look(held, about.add(0.0, 60.0, 0.0)) == null, "one came far under a soul");
                            List<HellButterfly> two = Arrays.asList(look(held, about), look(held, about));
                            two.forEach(one -> {
                                helper.assertTrue(one != null, "none came about a soul in Seireitei");
                                double across = one.position().subtract(about).horizontalDistance();
                                helper.assertTrue(across > HellButterflies.NEAREST - 1.0 && across < HellButterflies.FURTHEST + 1.0
                                                && soul.canSeeSky(one.blockPosition()) && soul.noCollision(one),
                                        "one came " + across + " blocks off, or not in the open, at " + one.position());
                            });
                            helper.assertTrue(look(held, about) == null && HellButterflies.count(soul, about) == 2,
                                    "a third came past two");
                            two.forEach(Entity::discard);
                        });
                        KidoTests.withConfig(BleachConfig.HELL_BUTTERFLIES, 0, () -> helper.assertTrue(
                                HellButterflies.count(soul, about) == 0 && look(held, about) == null,
                                "one came with the number at none"));
                    } finally {
                        spawning.set(was, soul.getServer());
                    }
                })
                .thenSucceed();
    }

    /** The first to come in many looks about this place, taken away when the test ends; null if none does. */
    @Nullable
    private static HellButterfly look(ShakonmakuTests.Cleanup held, Vec3 about) {
        for (int i = 0; i < 40; i++) {
            HellButterfly one = HellButterflies.look(held.soul, held.soul.getRandom(), about);
            if (one != null) {
                held.atEnd(one::discard);
                return one;
            }
        }
        return null;
    }
}
