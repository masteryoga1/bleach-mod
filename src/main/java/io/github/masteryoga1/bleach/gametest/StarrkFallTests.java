package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Lilynette;
import io.github.masteryoga1.bleach.entity.PackGoal;
import io.github.masteryoga1.bleach.entity.PackWolf;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Negacion;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Starrk goes, Lilynette with him, and for what he says, woken, of the ten who are away beaten. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StarrkFallTests extends NamedEspadaSupport {
    private StarrkFallTests() {
    }

    private static <T extends Entity> List<T> all(GameTestHelper helper, Class<T> kind) {
        return helper.getLevel().getEntitiesOfClass(kind, helper.getBounds().inflate(3.0, 12.0, 3.0));
    }

    /**
     * Test S18. He falls with six wolves out: at once she is by him, the one of her. Blows at her do nothing; 20 ticks on
     * she stands where she stood, he sits in the light, no wolf is left and each has had one word; 50 on she waves; and as
     * he is gone so is she. Another body of his then lies down with her by, at nobody, the soul who beat him still near.
     * Kills: her not back, made twice, moved or struck, or there after him; an end of his call that has him up; a wolf that
     * outlasts him; a line untold.
     */
    @GameTest(template = "field", batch = "starrk_fall", timeoutTicks = 300)
    public static void theyGoTogether(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, all(helper, Starrk.class).toArray(new Entity[0])));
        ServerPlayer soul = StarrkSealedTests.strong(helper, GameType.SURVIVAL, 10.5, 8.5);
        his.setPos(helper.absoluteVec(new Vec3(8.5, 2.0, 8.5))); // Off his bed.
        his.release(0);
        StarrkSealedTests.struckBy(his, soul);
        his.setTarget(soul);
        Goal pack = YammyFistTests.goal(his, PackGoal.class);
        pack.start();
        IntStream.range(0, 30).forEach(tick -> pack.tick());
        helper.assertTrue(all(helper, PackWolf.class).size() == 6 && all(helper, Lilynette.class).isEmpty()
                && fell(his, ZommariImageTests.blow(soul)) && his.isBeaten(), "no six wolves are out, or he does not fall");
        pack.stop();
        List<Lilynette> her = all(helper, Lilynette.class);
        helper.assertTrue(her.size() == 1 && her.getFirst().state() == Lilynette.SCOLDS, "as he falls there are " + her);
        Vec3 stands = her.getFirst().position();
        soul.attack(her.getFirst());
        helper.assertTrue(!her.getFirst().hurt(ZommariImageTests.blow(soul), 5.0F), "a blow lands on her");
        helper.startSequence().thenExecuteAfter(20, () -> {
            helper.assertTrue(all(helper, Lilynette.class).equals(her) && her.getFirst().position().equals(stands)
                    && stands.subtract(his.position()).horizontalDistance() < 1.5 && her.getFirst().by() == his,
                    all(helper, Lilynette.class) + ", not her by him where she stood, " + stands);
            helper.assertTrue(his.act() == Starrk.SITS && Negacion.held(his) && all(helper, PackWolf.class).isEmpty()
                    && told(soul, "lilynette.home") == 1 && told(soul, "starrk.fall") == 1, "he does " + his.act() + ", held "
                    + Negacion.held(his) + ", with " + all(helper, PackWolf.class) + "; told " + TestPlayers.chat(soul));
        }).thenExecuteAfter(30, () -> helper.assertTrue(her.getFirst().state() == Lilynette.WAVES
                && her.getFirst().position().equals(stands), "she does not wave where she stood"))
        .thenWaitUntil(() -> helper.assertTrue(his.isRemoved(), "he is not gone")).thenExecute(() -> {
            helper.assertTrue(all(helper, Lilynette.class).isEmpty(), "he has gone without her");
            Starrk next = espadaWithGoals(helper, ModEntities.STARRK.get(), 3, 2, 8);
            next.setBed(next.position());
            next.setNoAi(false);
        }).thenWaitUntil(() -> helper.assertTrue(all(helper, Starrk.class).stream().allMatch(next -> next.asleep()
                && next.getTarget() == null && !next.hunts(soul)) && all(helper, Lilynette.class).size() == 1,
                "the next does not lie down with her by")).thenSucceed();
    }

    /** How many of the lines told this soul have this in them, written as their keys and arguments. */
    private static long told(ServerPlayer soul, String part) {
        return TestPlayers.chat(soul).stream().filter(line -> line.toString().contains(part)).count();
    }

    /**
     * Test S19. Three of him sleep, and are woken in one tick, each by the ledger as it then is: with himself alone away the
     * first says nothing of beds, with Grimmjow and Yammy too the second says two, once for two blows, and with Yammy back
     * the third says one, in its own words. The server's ledger is a fresh one for that tick, so no other test's marks are
     * counted, then its own again. Kills: a count of none; himself counted, or Grimmjow left out; a line at each blow.
     */
    @GameTest(template = "field", batch = "starrk_fellows", timeoutTicks = 200)
    public static void heCountsTheEmptyBeds(GameTestHelper helper) {
        ServerPlayer soul = StarrkSealedTests.strong(helper, GameType.SURVIVAL, 8.5, 12.5);
        List<Starrk> three = IntStream.of(2, 6, 10).mapToObj(x -> {
            Starrk his = espadaWithGoals(helper, ModEntities.STARRK.get(), x, 2, 4);
            his.setBed(his.position());
            his.setNoAi(false);
            return his;
        }).toList();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, three.toArray(new Entity[0])));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(three.stream().allMatch(Starrk::asleep),
                "they do not all sleep")).thenExecute(() -> {
            DimensionDataStorage data = soul.server.overworld().getDataStorage();
            BossLedger kept = BossLedger.get(soul.server), fresh = new BossLedger();
            long now = BossLedger.now(soul.server);
            data.set(BossLedger.NAME, fresh);
            try {
                fresh.markAway("starrk", now, 3, List.of());
                StarrkSealedTests.struckBy(three.get(0), soul);
                long none = told(soul, "starrk.fellow");
                fresh.markAway("grimmjow", now, 3, List.of());
                fresh.markAway("yammy", now, 3, List.of());
                StarrkSealedTests.struckBy(three.get(1), soul);
                StarrkSealedTests.struckBy(three.get(1), soul);
                fresh.reset("yammy");
                StarrkSealedTests.struckBy(three.get(2), soul);
                helper.assertTrue(none == 0 && told(soul, "starrk.woken") == 3 && told(soul, "starrk.fellow") == 2
                        && told(soul, "starrk.fellows', args=[2]") == 1 && told(soul, "starrk.fellow', args=[1]") == 1,
                        none + " lines on beds with none away; and in all he said " + TestPlayers.chat(soul));
            } finally {
                data.set(BossLedger.NAME, kept);
            }
        }).thenSucceed();
    }
}
