package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.NelFriend;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.NelBond;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EndlessTag;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of little Nel's Endless Tag: how a soul wins and loses it, what a blow does, how they play and when they come. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class EndlessTagTests {
    private static final Vec3 MIDDLE = new Vec3(8.0, 2.0, 8.0), CORNER = new Vec3(1.5, 2.0, 1.5);

    /** Just outside Las Noches' wall. */
    private static final int WALL_FOOT = 126;

    private EndlessTagTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper) {
        return ShakonmakuTests.soulAt(helper, helper.getLevel(), GameType.SURVIVAL, helper.absoluteVec(CORNER));
    }

    /** The three, in the middle of the field and kept near it, taken away when the test ends. */
    private static EndlessTag gather(GameTestHelper helper) {
        Vec3 middle = helper.absoluteVec(MIDDLE);
        EndlessTag band = EndlessTag.gather(helper.getLevel(), middle, middle, 3.0);
        GrimmjowFallTests.Ends.atEnd(helper, band::leave);
        return band;
    }

    private static void ticks(EndlessTag band, int count) {
        for (int i = 0; i < count; i++) {
            band.tick();
        }
    }

    private static void ask(ServerPlayer soul, NelFriend one) {
        soul.setPos(one.position());
        soul.interactOn(one, InteractionHand.MAIN_HAND);
    }

    /**
     * Test N1. A soul that asks Nel is it: nobody is caught in the head start; then by a hand, a blow or by running into one, but not from afar,
     * unhurt, and only once each. Nobody else may join. With the third caught the soul has won: Nel is its friend from then on.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void whoCatchesAllThreeIsHerFriend(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            ServerPlayer soul = soul(helper), other = soul(helper);
            EndlessTag band = gather(helper);
            NelFriend nel = band.three().getFirst(), pesche = band.three().get(1), third = band.three().get(2);
            ask(soul, nel);
            helper.assertTrue(band.isPlayed() && band.left() == 3, "Nel did not begin the game");
            ask(soul, nel);
            helper.assertTrue(band.left() == 3, "one was caught in the head start");
            soul.setPos(helper.absoluteVec(CORNER));
            ticks(band, EndlessTag.HEAD_START);
            int left = band.left(); // One may have run right into the soul.
            ask(other, nel);
            helper.assertTrue(band.left() == left, "one who does not play caught Nel");
            ask(soul, nel);
            helper.assertTrue(nel.mood() == NelFriend.Mood.CAUGHT, "a hand laid on Nel did not catch her");
            soul.setPos(pesche.position().add(0.0, 9.0, 0.0));
            pesche.hurt(soul.damageSources().playerAttack(soul), 5.0F);
            helper.assertTrue(pesche.mood() != NelFriend.Mood.CAUGHT, "a blow from nine blocks off caught Pesche");
            soul.setPos(pesche.position());
            soul.attack(pesche);
            helper.assertTrue(pesche.mood() == NelFriend.Mood.CAUGHT && pesche.getHealth() == pesche.getMaxHealth(),
                    "a blow did not catch Pesche, or hurt him");
            if (third.mood() != NelFriend.Mood.CAUGHT) {
                helper.assertTrue(band.left() == 1 && !NelBond.of(soul).friend(), "two caught are " + (3 - band.left()));
                soul.setPos(third.position());
                band.tick();
            }
            helper.assertTrue(!band.isPlayed() && NelBond.of(soul).friend() && DangaiTests.earned(soul, "nel"),
                    "running into the last did not win the game");
            helper.assertTrue(band.isHere() && nel.mood() == NelFriend.Mood.WELL && !NelBond.of(other).friend(),
                    "they are gone after the game, or who stood by won it too");
            helper.succeed();
        });
    }

    /** Test N2. Once the time is out the soul has lost, may ask again at once, and is nobody's friend. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void whoIsTooSlowMayTryAgain(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            ServerPlayer soul = soul(helper);
            EndlessTag band = gather(helper);
            NelFriend nel = band.three().getFirst();
            ask(soul, nel);
            soul.setPos(helper.absoluteVec(CORNER).add(0.0, 5.0, 0.0));
            int given = EndlessTag.HEAD_START + 20 * BleachConfig.get(BleachConfig.NEL_TAG_SECONDS);
            ticks(band, given - 1);
            helper.assertTrue(band.isPlayed(), "the game ended before its time");
            ticks(band, 1);
            helper.assertTrue(!band.isPlayed() && band.isHere() && !NelBond.of(soul).friend(), "the time ran out and the game went on");
            ask(soul, nel);
            helper.assertTrue(band.isPlayed(), "Nel would not play again");
            helper.succeed();
        });
    }

    /** Test N3. A blow outside the game hurts none of them, but all three cry, run from it, and are soon gone. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aBlowMakesThemCryAndGo(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            ServerPlayer soul = soul(helper);
            EndlessTag band = gather(helper);
            NelFriend nel = band.three().getFirst();
            helper.assertFalse(nel.hurt(helper.getLevel().damageSources().lava(), 20.0F), "lava hurt Nel");
            helper.assertTrue(nel.mood() == NelFriend.Mood.WELL, "lava made Nel cry");
            soul.attack(nel);
            helper.assertTrue(band.three().stream().allMatch(one -> one.mood() == NelFriend.Mood.CRIES
                    && one.getHealth() == one.getMaxHealth()), "struck, they do not cry, or are hurt");
            ask(soul, nel);
            helper.assertFalse(band.isPlayed(), "Nel plays with one who struck her");
            ticks(band, EndlessTag.AWAY_TICKS);
            helper.assertTrue(band.isHere(), "they were gone too soon to be seen running");
            ticks(band, 1);
            helper.assertTrue(!band.isHere() && band.three().stream().allMatch(NelFriend::isRemoved), "they did not go");
            helper.succeed();
        });
    }

    /**
     * Test N4. Left alone they run about their ground, all three and never far from it; with nobody to see them they go. A batch of
     * its own, so that no other test's soul looks on.
     */
    @GameTest(template = "field", timeoutTicks = 400, batch = "endless_tag")
    public static void theyPlayAmongThemselves(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        EndlessTag[] band = new EndlessTag[1];
        double[] ran = new double[3];
        Vec3[] last = new Vec3[3];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(MIDDLE), 7.0), "the field does not tick creatures")).thenExecute(() -> {
            soul[0] = soul(helper);
            soul[0].setPos(helper.absoluteVec(MIDDLE).add(0.0, 12.0, 0.0));
            soul[0].setNoGravity(true);
            band[0] = gather(helper);
        }).thenExecuteFor(200, () -> {
            soul[0].setPos(helper.absoluteVec(MIDDLE).add(0.0, 12.0, 0.0));
            for (int i = 0; i < 3; i++) {
                Vec3 at = band[0].three().get(i).position();
                ran[i] += last[i] == null ? 0.0 : at.distanceTo(last[i]);
                last[i] = at;
                helper.assertTrue(at.distanceTo(helper.absoluteVec(MIDDLE)) < 12.0, "one ran off to " + at);
            }
        }).thenExecute(() -> {
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(ran[i] > 3.0, band[0].three().get(i).who() + " ran no more than " + ran[i]);
            }
            soul[0].setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 10.0F));
            helper.assertFalse(SoulLogic.seesSpirits(soul[0]), "a Human sees spirits");
            band[0].tick();
            helper.assertFalse(band[0].isHere(), "they play where nobody sees them");
        }).thenSucceed();
    }

    /**
     * Test N5. By themselves they come only to a soul on the open dunes, in no fight, with no others about; and they come
     * from a way off, all three, on the sand. What they are: spirits, never saved, no Hollows.
     */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void theyComeOverTheDunes(GameTestHelper helper) {
        ServerLevel sands = LasNochesTests.hueco(helper);
        helper.assertTrue(EndlessTag.open(300, 40) && !EndlessTag.open(WALL_FOOT, 0), "the open sand is not where it should be");
        for (EntityType<?> type : List.of(ModEntities.NEL.get(), ModEntities.PESCHE.get(), ModEntities.DONDOCHAKKA.get())) {
            helper.assertTrue(type.is(SoulLogic.SPIRITS) && !type.is(BleachTags.HOLLOWS)
                    && !type.canSerialize() && !type.canSummon(), type + " is no unsaved spirit");
        }
        ChunkPos middle = new ChunkPos(-40, 60);
        BlockPos column = middle.getMiddleBlockPosition(0);
        sands.getChunkSource().addRegionTicket(TicketType.FORCED, middle, 6, middle);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sands.getChunkSource().removeRegionTicket(TicketType.FORCED, middle, 6, middle));
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, ChunkPos.rangeClosed(middle, 3)
                .allMatch(chunk -> sands.isPositionEntityTicking(chunk.getMiddleBlockPosition(100))), "the dunes never ticked"))
                .thenExecute(() -> {
            Vec3 at = Vec3.atBottomCenterOf(sands.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column));
            ServerPlayer soul = ShakonmakuTests.soulAt(helper, sands, GameType.SURVIVAL, at);
            soul.tickCount = 1000;
            helper.assertTrue(EndlessTag.mayCome(soul), "they may not come to a soul on the dunes");
            soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 10.0F));
            helper.assertFalse(EndlessTag.mayCome(soul), "they may come to one who sees no spirits");
            soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 100.0F));
            soul.setPos(at.subtract(0.0, 8.0, 0.0));
            helper.assertFalse(EndlessTag.mayCome(soul), "they may come to one under the ground");
            soul.setPos(at);
            EndlessTag band = EndlessTag.come(soul);
            helper.assertTrue(band != null && band.three().size() == 3, "no place was found for them on the dunes");
            GrimmjowFallTests.Ends.atEnd(helper, band::leave);
            for (NelFriend one : band.three()) {
                double off = one.position().subtract(at).horizontalDistance();
                helper.assertTrue(off > 30.0 && off < 48.0 && sands.noCollision(one), one.who() + " came at " + off);
            }
            helper.assertFalse(EndlessTag.mayCome(soul), "three more may come where three are");
        }).thenSucceed();
    }
}
