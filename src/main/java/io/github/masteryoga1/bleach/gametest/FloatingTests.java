package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for whom a server that does not allow flying throws out, as the test server does not: who hangs in the air for 80
 * ticks, and never who falls, however slowly, or whose client still loads the world it came into. Players move by move
 * packets the server handles as a client's own.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FloatingTests {
    /** More ticks than the 80 a server lets a player hang in the air. */
    private static final int TOO_LONG = 90;

    private FloatingTests() {
    }

    /** One soul sinks for longer than the server lets a player hang in the air, and stays; one that hangs there is out. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aSlowFallIsNoFlight(GameTestHelper helper) {
        helper.assertFalse(helper.getLevel().getServer().isFlightAllowed(), "this server lets players fly");
        ServerPlayer faller = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 11.0, 3.5));
        ServerPlayer hoverer = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 11.0, 8.5));
        // A step to the side first: a client that has not moved its soul yet may still be loading.
        Vec3 there = hoverer.position().add(0.1, 0.0, 0.0);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                })
                .thenExecuteFor(TOO_LONG, () -> {
                    helper.assertFalse(faller.hasDisconnected(), "the soul that fell was thrown out for flying");
                    ShakonmakuTests.move(faller, faller.position().add(0.0, -0.05, 0.0));
                    if (!hoverer.hasDisconnected()) {
                        ShakonmakuTests.move(hoverer, there);
                    }
                })
                .thenExecute(() -> helper.assertTrue(hoverer.hasDisconnected(), "a soul may hang in the air for ever"))
                .thenSucceed();
    }

    /**
     * A soul goes into another world in the middle of a jump and comes out high in the air there. Its client says so once
     * and then loads that world for longer than the server lets a player hang in the air: it stays. Once it has moved
     * there and hangs in the air again, it is out.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void whoStillLoadsAWorldDoesNotFly(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "the test server has no Nether");
        Vec3 high = new Vec3(8.5, 200.0, 8.5), moved = high.add(0.0, 0.0, 3.0);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(high));
        nether.getChunk(chunk.x, chunk.z);
        nether.getChunkSource().addRegionTicket(TicketType.FORCED, chunk, 2, chunk);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 8.0, 3.5));
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                })
                .thenExecuteFor(TOO_LONG / 2, () -> ShakonmakuTests.move(player, player.position()))
                .thenExecute(() -> player.teleportTo(nether, high.x, high.y, high.z, 0.0F, 0.0F))
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(player.level() == nether && !player.isChangingDimension(), "it never came there");
                    ShakonmakuTests.move(player, high);
                })
                // Set down a little way off before it has the land there, as by a friend's command, it still waits for it.
                .thenExecute(() -> player.teleportTo(nether, moved.x, moved.y, moved.z, 0.0F, 0.0F))
                .thenExecuteAfter(3, () -> ShakonmakuTests.move(player, moved))
                .thenExecuteFor(TOO_LONG, () -> helper.assertFalse(player.hasDisconnected(),
                        "a soul was thrown out for flying while its world loaded"))
                .thenExecuteFor(TOO_LONG, () -> {
                    if (!player.hasDisconnected()) {
                        ShakonmakuTests.move(player, moved.add(0.1, 0.0, 0.0));
                    }
                })
                .thenExecute(() -> {
                    nether.getChunkSource().removeRegionTicket(TicketType.FORCED, chunk, 2, chunk);
                    helper.assertTrue(player.hasDisconnected(), "a soul may hang in the air for ever once it came there");
                })
                .thenSucceed();
    }
}
