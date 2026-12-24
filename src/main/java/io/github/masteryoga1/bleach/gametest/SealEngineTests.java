package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.SealEngine;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.QuincyArts;
import io.github.masteryoga1.bleach.soul.QuincyArtsEvents;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Szayelaporro's Sealing Engine: what it undoes and where, and how it breaks and goes. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SealEngineTests extends NamedEspadaSupport {
    /** The reach of a test's engine, so that it undoes no release of another test's; its place, one in reach, one past it. */
    private static final double REACH = 6.0;
    private static final Vec3 ENGINE = new Vec3(12.5, 2.0, 12.5), IN = new Vec3(9.5, 2.0, 9.5), OUT = new Vec3(2.5, 2.0, 2.5);

    private SealEngineTests() {
    }

    /**
     * Test E1. In an engine's reach a Shikai comes, but a Bankai, a mask and a Resurrección are undone, the soul told so and
     * its reiryoku and its waits as they were; past its reach each comes. Back in it all three still stand 5 ticks on, the
     * mask comes off by its key and a command's force calls it again. In his laboratory the reach is his ground: its far
     * corners and its doorway, not the stair or the halls overhead, both nearer it. Kills: a start that never asks, or asks
     * once it has cost; a Shikai, or a mask's taking off, undone; a standing release ended; a distance for that reach.
     */
    @GameTest(template = "field", batch = "seal_engine")
    public static void theRoomUndoesAGreatRelease(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(), hueco = LasNochesTests.hueco(helper);
        long now = level.getGameTime();
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 13, 2, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        helper.assertTrue(body.furnish(level, helper.absoluteVec(ENGINE), REACH) != null, "no engine was set");
        ServerPlayer shinigami = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZABIMARU, IN);
        ServerPlayer visored = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZANGETSU, IN);
        SoulData mask = SoulLogic.get(visored);
        VisoredLogic.setRecord(mask, VisoredLogic.record(mask).withRootedAt(now - 24_000L).withSubduedAt(now - 1L));
        Player arrancar = ArrancarTests.arrancar(helper, HollowTier.ADJUCHAS, STRIKER, IN);
        List<Player> souls = List.of(shinigami, visored, arrancar);
        Supplier<List<String>> state = () -> souls.stream().map(SoulLogic::get).<String>map(soul -> soul.reiryoku() + " "
                + soul.isBankaiActive() + soul.isResurreccionActive() + soul.shinigami() + soul.hollow()).toList();
        Supplier<ResurreccionEvents.Result> release = () -> {
            ShikaiEvents.onKey(shinigami, ZanpakutoKey.RELEASE);
            ShikaiEvents.onKey(visored, ZanpakutoKey.MASK);
            return ResurreccionEvents.release(arrancar, SoulLogic.get(arrancar), now);
        };
        Runnable stand = () -> helper.assertTrue(VisoredLogic.isMasked(mask) && SoulLogic.get(arrancar).isResurreccionActive()
                && BankaiReleaseTests.stage(shinigami.getMainHandItem()) == ZanpakutoStage.BANKAI,
                "not all three stand: " + state.get());

        ShikaiEvents.onKey(shinigami, ZanpakutoKey.RELEASE);
        shinigami.tickCount += ShikaiEvents.SETTLE_TICKS;
        helper.assertTrue(BankaiReleaseTests.stage(shinigami.getMainHandItem()) == ZanpakutoStage.SHIKAI, "no Shikai came");
        List<String> before = state.get();
        ResurreccionEvents.Result undone = release.get();
        helper.assertTrue(undone == ResurreccionEvents.Result.UNDONE && before.equals(state.get()),
                "the Resurrección came to " + undone + ", and the three went from " + before + " to " + state.get());
        helper.assertTrue(BankaiReleaseTests.lastSaid(shinigami, ShikaiEvents.Result.UNDONE.messageKey())
                        && BankaiReleaseTests.lastSaid(visored, "message.bleach.visored.mask.undone"),
                "they were told " + TestPlayers.actionBar(shinigami) + " and " + TestPlayers.actionBar(visored));
        souls.forEach(each -> each.moveTo(helper.absoluteVec(OUT)));
        release.get();
        stand.run();
        souls.forEach(each -> each.moveTo(helper.absoluteVec(IN)));

        SealEngine home = ModEntities.SEAL_ENGINE.get().create(hueco);
        home.moveTo(HuecoMundoPlan.SZAYELAPORRO_ENGINE);
        Player soul = soul(hueco, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, Vec3.ZERO, new ArrayList<>());
        for (Vec3 cell : List.of(new Vec3(-9.5, 82, 26.5), new Vec3(-9.5, 82, 48.5), new Vec3(-9.5, 82, 37.5),
                new Vec3(-8.5, 82, 37.5), new Vec3(-29.5, 96, 37.5))) {
            soul.moveTo(cell);
            helper.assertTrue(home.reaches(soul) == (cell.x != -8.5 && cell.y == 82), "his room's reach is wrong at " + cell);
        }
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            stand.run();
            ShikaiEvents.onKey(visored, ZanpakutoKey.MASK);
            helper.assertTrue(!VisoredLogic.isMasked(mask) && VisoredEvents.putOnMask(visored, mask, now + 5L, true)
                    == VisoredEvents.MaskStart.PUT_ON, "the room kept a mask on, or undid a command's force");
        }).thenSucceed();
    }

    /**
     * Test E6, E1's Quincy half. By the key, in an engine's reach, a glove is not torn and no Vollständig comes: each soul is
     * told so, its reiryoku, its reishi, its glove and its waits as they were. Past that reach each comes, and in it a
     * command's force brings each. Kills: a start that never asks, or asks once it has cost; a force undone.
     */
    @GameTest(template = "field", batch = "seal_engine")
    public static void theRoomUndoesAQuincysRelease(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 13, 2, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        helper.assertTrue(body.furnish(level, helper.absoluteVec(ENGINE), REACH) != null, "no engine was set");
        SoulData gloved = QuincyArtsTests.gloved(QuincyArtsTests.thirdTier(), true);
        SoulData restored = QuincyArtsTests.restored(QuincyArtsTests.thirdTier());
        restored.setQuincy(restored.quincy().withTraining(1100));
        for (SoulData data : List.of(gloved, restored)) {
            boolean letzt = data == gloved;
            QuincyLogic.setReishi(data, 40.0F);
            List<Component> told = new ArrayList<>();
            Player soul = soul(level, GameType.SURVIVAL, SoulState.HUMAN, STRIKER, helper.absoluteVec(IN), told);
            soul.setData(SoulAttachments.SOUL, data);
            Supplier<String> state = () -> data.reiryoku() + " " + QuincyLogic.reishi(data) + QuincyArtsLogic.arts(data);
            String before = state.get(), key = "message.bleach." + (letzt ? "letzt_stil" : "vollstandig") + ".undone";
            QuincyArts arts = QuincyArtsLogic.arts(data);
            // A glove's first press only arms it, its second would tear it, and the third arms it again.
            for (int press = 0; press < 3; press++) {
                QuincyArtsEvents.onFormKey(soul, false, now + press * 30L);
            }
            helper.assertTrue(before.equals(state.get()) && BankaiReleaseTests.keys(told).get(1).equals(key),
                    "it went from " + before + " to " + state.get() + ", told " + told);
            soul.moveTo(helper.absoluteVec(OUT));
            QuincyArtsEvents.onFormKey(soul, false, now + 90L);
            helper.assertTrue(letzt ? QuincyArtsLogic.inLetzt(data) && !QuincyArtsLogic.arts(data).glove().worn()
                    : QuincyArtsLogic.inVollstandig(data) && QuincyLogic.reishi(data) == 20.0F, "outside: " + state.get());
            QuincyArtsLogic.setArts(data, arts);
            soul.moveTo(helper.absoluteVec(IN));
            helper.assertTrue(letzt ? QuincyArtsEvents.startLetzt(soul, data, now, true)
                    : QuincyArtsEvents.startVollstandig(soul, data, now, true), "the room undid a command's force");
        }
        helper.succeed();
    }

    /**
     * Test E2. A fist harms an engine, neither its Espada nor his Cero does, and nothing mends it. It holds the room until
     * the blow that breaks it and lets go in that tick, and he is given no other. One goes when he falls, one when he goes;
     * none is made with {@code szayelaporro_seal} off, and none despawns. In his laboratory a blow from the stair does
     * nothing, its soul told so, and one from on his ground lands. Kills: one set up again, outliving him or him beaten, or
     * mending; a broken one still asked; one his own arts break; a blow that never asks his ground.
     */
    @GameTest(template = "field", batch = "seal_engine")
    public static void theEngineStaysBrokenForTheFight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(), hueco = LasNochesTests.hueco(helper);
        Vec3 at = helper.absoluteVec(ENGINE);
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 13, 2, 9);
        Szayelaporro beaten = espada(helper, ModEntities.SZAYELAPORRO.get(), 2, 2, 13);
        Szayelaporro gone = espada(helper, ModEntities.SZAYELAPORRO.get(), 13, 2, 2);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, beaten, gone));
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_SEAL, false, () -> helper.assertTrue(
                body.furnish(level, at, REACH) == null, "an engine was set with szayelaporro_seal off"));
        SealEngine engine = body.furnish(level, at, REACH), second = beaten.furnish(level, beaten.position(), REACH),
                third = gone.furnish(level, gone.position(), REACH);
        helper.assertTrue(second != null && third != null && engine.getType().is(SoulLogic.SPIRITS) && engine.getHealth()
                == 60.0F && !engine.getType().canSerialize() && !engine.removeWhenFarAway(1.0E9), "one was made wrong");
        ServerPlayer fist = joined(helper, GameType.SURVIVAL, IN.x, IN.z);
        helper.assertFalse(engine.hurt(body.damageSources().mobAttack(body), 20.0F) || CeroBeam.mayStrike(body, engine),
                "his own blow or Cero struck his engine");
        fist.attack(engine);
        float left = engine.getHealth();
        engine.heal(5.0F);
        helper.assertTrue(left < 60.0F && engine.getHealth() == left, "a fist left " + left + ", now " + engine.getHealth());
        int blows = 0;
        for (; blows <= 60 && SealEngine.undoes(fist); blows++) {
            engine.invulnerableTime = 0;
            engine.hurt(fist.damageSources().playerAttack(fist), 1.0F);
        }
        helper.assertTrue(blows > 1 && !engine.isAlive() && !SealEngine.undoes(fist)
                && body.furnish(level, at, REACH) == null, "after " + blows + " blows it is at " + engine.getHealth());

        List<Component> told = new ArrayList<>();
        Player soul = soul(hueco, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, new Vec3(-8.5, 82.0, 37.5), told);
        SealEngine home = ModEntities.SEAL_ENGINE.get().create(hueco);
        helper.assertTrue(!home.hurt(soul.damageSources().playerAttack(soul), 5.0F)
                && BankaiReleaseTests.keys(told).equals(List.of(NamedEspada.FAR)), "from the stair it was told " + told);
        soul.moveTo(HuecoMundoPlan.SZAYELAPORRO_POST);
        helper.assertTrue(home.hurt(soul.damageSources().playerAttack(soul), 5.0F), "no blow from on his ground harms it");

        gone.discard();
        helper.assertTrue(fell(beaten, fist.damageSources().playerAttack(fist)) && beaten.isBeaten(), "he did not fall");
        helper.startSequence().thenIdle(3).thenExecute(() -> helper.assertTrue(engine.isRemoved() && second.isRemoved()
                && third.isRemoved() && body.furnish(level, at, REACH) == null, "one stayed or came again")).thenSucceed();
    }
}
