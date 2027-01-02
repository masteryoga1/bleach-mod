package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.HidePage;
import io.github.masteryoga1.bleach.soul.RacePage;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests that the server does not stand still, with everyone in it, for land nobody needs yet. Each asks about land of its
 * own, far from any other test's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LandWaitTests {
    /** Noon, when Keigo is on his school's roof. */
    private static final long NOON = 6_000L;

    private LandWaitTests() {
    }

    /** Whether this land is made and loaded, asked without waiting for it. */
    private static boolean made(ServerLevel level, BlockPos at) {
        return level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null;
    }

    /** A soul that changes worlds leaves the block it stood on behind: the land at the same spot of the new world stays unmade. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theBlockStoodOnStaysBehind(GameTestHelper helper) {
        ServerLevel digital = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        ServerPlayer soul = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 2.0, 1.5));
        BlockPos stood = new BlockPos(-90_000, 64, 90_000);
        helper.runAtTickTime(5, () -> {
            soul.mainSupportingBlockPos = Optional.of(stood);
            soul.setOnGround(true);
            soul.teleportTo(digital, -80_000.5, 200.0, 80_000.5, 0.0F, 0.0F);
            helper.assertTrue(soul.level() == digital && soul.mainSupportingBlockPos.isEmpty(),
                    "the soul came into " + soul.level().dimension().location() + " still on " + soul.mainSupportingBlockPos);
        });
        helper.runAtTickTime(15, () -> {
            helper.assertFalse(made(digital, stood), "the land where the soul stood in the world it left was made in the new one");
            helper.succeed();
        });
    }

    /** A townsperson whose land is asked for, but not made, is not looked for there, so nobody waits until it is. */
    @GameTest(template = "empty")
    public static void nobodyIsLookedForOnLandNotMade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos roof = BlockPos.containing(KarakuraFolk.post(Person.KEIGO, NOON).at());
        int[] asked = new int[1];
        boolean[] done = new boolean[1];
        // New land each tick, until some asked for on one tick is on its way, and not made, on the next.
        helper.onEachTick(() -> {
            BlockPos corner = new BlockPos(-90_000, 64, -90_000 + 1_000 * asked[0]);
            BlockPos post = corner.offset(roof);
            if (!done[0] && asked[0] > 0 && level.isLoaded(post) && !made(level, post)) {
                done[0] = true;
                helper.assertTrue(KarakuraFolk.keep(level, corner, Person.KEIGO, NOON) == null, "Keigo stands on land that is not made");
                helper.assertFalse(made(level, post), "the server waited for land to be made to see whether Keigo stands there");
                helper.succeed();
            }
            BlockPos next = post.offset(0, 0, 1_000);
            asked[0]++;
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(next), 0, next);
        });
    }

    /** The land where a way comes out is made with nobody there and nobody waiting. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theLandAheadIsMadeInTheBackground(GameTestHelper helper) {
        ServerLevel digital = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        Vec3 out = new Vec3(90_000.5, 80.0, 90_000.5);
        BlockPos at = BlockPos.containing(out);
        helper.assertFalse(made(digital, at), "that land was made already");
        TravelEvents.makeAhead(digital, out);
        helper.assertFalse(made(digital, at), "the server waited for that land");
        helper.succeedWhen(() -> GateTests.patiently(helper, made(digital, at) && made(digital, at.offset(32, 0, -32)),
                "the land ahead is not made yet"));
    }

    /** Where a game is played is made while one still looks at its page, or all in the world stand still as it begins. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void whereAGameIsPlayedIsMadeWhileItsPageIsOpen(GameTestHelper helper) {
        ServerLevel digital = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        RacePage.open(soul);
        ArenaPage.open(soul);
        // Off the page of fun things a page opens by itself, and only asks how things stand.
        HidePage.act(soul, HidePage.Act.LOOK, HidePlace.STREET, HideWish.LOTS, Util.NIL_UUID);
        TournamentPage.act(soul, TournamentPage.Act.LOOK, Cup.BRONZE, Util.NIL_UUID);
        helper.succeedWhen(() -> {
            for (RaceTrack track : RaceTrack.values()) {
                GateTests.patiently(helper, near(digital, BlockPos.containing(track.start(0))), "the start of " + track + " is not made yet");
            }
            for (HidePlace place : HidePlace.values()) {
                GateTests.patiently(helper, near(digital, place.middle()), place + " is not made yet");
            }
            GateTests.patiently(helper, GameStage.ARENAS.stream().anyMatch(stage -> near(digital, stage.middle())), "no arena is made yet");
            GateTests.patiently(helper, GameStage.CUPS.stream().anyMatch(stage -> near(digital, stage.middle())), "no stage of the tournament is made yet");
        });
    }

    /** Whether this land and that next to it is made. */
    private static boolean near(ServerLevel level, BlockPos at) {
        return ChunkPos.rangeClosed(new ChunkPos(at), 1).allMatch(each -> made(level, each.getWorldPosition()));
    }
}
