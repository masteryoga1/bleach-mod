package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Lilynette;
import io.github.masteryoga1.bleach.entity.MetralletaGoal;
import io.github.masteryoga1.bleach.entity.PackGoal;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Starrk released: Lilynette gone into his pistols, whom he lets stay near him, and how he goes back to bed. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LosLobosTests extends NamedEspadaSupport {
    private LosLobosTests() {
    }

    /** What Lilynette does, each of her about the test. */
    private static List<Byte> hers(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Lilynette.class, helper.getBounds().inflate(4.0)).stream()
                .map(Lilynette::state).toList();
    }

    /**
     * Test S9. A blow of 1,000 in his sleep, from 8 off, only releases him: 363 health, a blue bar in his new name, his floor
     * a tenth of that, awake with no word of it, and she laughs. The hold over she is gone. His next two Ceros come from his
     * right pistol, then his left, which say once in her name who they are and what comes; till then he stays; nobody makes
     * her again. Kills: another share; a release asleep; her kept, or made anew; one pistol for both; the kind's walk at him.
     */
    @GameTest(template = "field", batch = "los_lobos", timeoutTicks = 500)
    public static void sheGoesIntoHisGuns(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        his.goalSelector.removeAllGoals(MetralletaGoal.class::isInstance); // MetralletaTests has it.
        his.goalSelector.removeAllGoals(PackGoal.class::isInstance);
        ServerPlayer foe = StarrkSealedTests.strong(helper, GameType.SURVIVAL, 11.5, 8.5);
        List<Double> aside = new ArrayList<>();
        CeroBeam[] last = new CeroBeam[1];
        Vec3[] stands = new Vec3[1];
        his.setNoAi(false);
        helper.onEachTick(() -> {
            helper.assertTrue(stands[0] == null || hers(helper).isEmpty(), "she is made again");
            if (his.chargingBeam() != null && his.chargingBeam() != last[0]) {
                last[0] = his.chargingBeam();
                aside.add(last[0].getZ() - his.getZ());
            }
        });
        helper.startSequence().thenExecuteAfter(70, () -> {
            helper.assertTrue(his.asleep() && hers(helper).size() == 1 && strike(his, foe, FELLING), "he was not asleep with "
                    + "her by, or not struck: he does " + his.act() + " at " + his.position() + ", his bed at " + his.bed()
                    + ", she " + hers(helper));
            helper.assertTrue(his.isReleased() && his.act() == Starrk.JOINS && Math.abs(his.getHealth() - 363.0F) < 0.01F
                    && Math.abs(his.floor() - 36.3F) < 0.01F && his.hunts(foe) && said(TestPlayers.chat(foe),
                    his.line("woken")) == 0 && shows(his, "bossbar.bleach.starrk.released", BossEvent.BossBarColor.BLUE),
                    "struck asleep he does " + his.act() + " at " + his.getHealth() + ", his floor " + his.floor());
        }).thenExecuteAfter(3, () -> helper.assertTrue(hers(helper).equals(List.of(Lilynette.LAUGHS)), "she does "
                + hers(helper))).thenExecuteAfter(40, () -> stands[0] = his.position()).thenWaitUntil(() ->
                helper.assertTrue(aside.size() == 2, "not two Ceros: " + aside)).thenExecute(() -> {
            long told = said(TestPlayers.chat(foe), "message.bleach.lilynette.ducks")
                    * said(TestPlayers.chat(foe), "message.bleach.lilynette.guns");
            helper.assertTrue(aside.get(0) > 0.3 && aside.get(1) < -0.3 && told == 1
                    && his.position().distanceTo(stands[0]) < 0.1, "his Ceros came from " + aside + " south of him, he now "
                    + his.position().subtract(stands[0]) + " from where he stood; heard " + told);
        }).thenSucceed();
    }

    /**
     * Test S10. A blow he steps aside from sealed does not move him released. Then a soul keeps 2 off: walled in with it he
     * neither harms it nor goes in 80 ticks; a wall gone, he is 5 to 9 off at once, and again 3 seconds on, not before,
     * along the field's end. Left alone at his post for 60 seconds his kept body goes 2 later, and no other. Kills: a chance
     * step kept; the kind's blade; a step through stone, or straight alone; another wait; one who stays alone, or any body
     * that goes.
     */
    @GameTest(template = "field", batch = "los_lobos_near", timeoutTicks = 400)
    public static void heDoesNotLetYouStay(GameTestHelper helper) {
        Starrk his = StarrkSealedTests.his(helper);
        his.goalSelector.removeAllGoals(MetralletaGoal.class::isInstance); // MetralletaTests has it.
        his.goalSelector.removeAllGoals(PackGoal.class::isInstance);
        SekkisekiTests.Restore stone = SekkisekiTests.Restore.on(helper);
        ServerPlayer foe = StarrkSealedTests.strong(helper, GameType.SURVIVAL, 13.5, 8.5);
        Vec3 stands = helper.absoluteVec(new Vec3(11.5, 2.0, 8.5));
        List<Double> steps = new ArrayList<>();
        Vec3[] last = {stands};
        Runnable struck = () -> KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_CHANCE, 1.0, () -> {
            his.setPos(stands);
            his.setNoAi(false);
            helper.assertTrue(strike(his, foe, 40.0F), "no blow lands");
        });
        his.setBed(null);
        struck.run();
        helper.assertTrue(his.position().distanceTo(stands) > 2.0, "sealed he does not step aside from a blow");
        his.setNoAi(true);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, foe.tickCount > 61, "no blow lands on it yet"))
        .thenExecute(() -> {
            his.release(0);
            struck.run();
            helper.assertTrue(his.position().equals(stands), "released he steps aside from a blow");
            his.setDeltaMovement(Vec3.ZERO);
            stone.fill(9, 2, 6, 14, 4, 10, Blocks.STONE);
            stone.fill(10, 2, 7, 14, 4, 9, Blocks.AIR);
            helper.onEachTick(() -> {
                if (his.position().distanceTo(last[0]) > 1.0) {
                    steps.add(his.position().distanceTo(last[0]));
                }
                last[0] = his.position();
                foe.setPos(last[0].add(2.0, 0.0, 0.0));
            });
        }).thenExecuteAfter(80, () -> {
            helper.assertTrue(steps.isEmpty() && foe.getHealth() == foe.getMaxHealth(), "walled in he went " + steps
                    + ", or struck the soul, now at " + foe.getHealth());
            stone.fill(9, 2, 7, 9, 4, 9, Blocks.AIR);
        }).thenExecuteAfter(6, () -> helper.assertTrue(steps.size() == 1, "with room he does not go: " + steps))
        .thenExecuteAfter(55, () -> helper.assertTrue(steps.size() == 1, "he goes again before 3 seconds: " + steps))
        .thenExecuteAfter(12, () -> {
            int kept = goesAfter(helper, true), other = goesAfter(helper, false);
            helper.assertTrue(steps.size() == 2 && steps.stream().allMatch(step -> step >= 5.0 && step < 9.1) && kept == 62
                    && other == 99, "he has gone " + steps + ", and alone at his post after " + kept + " or " + other);
        }).thenSucceed();
    }

    /** After how many seconds alone at his post, released, a body of his goes, the kept one or another; 99 if never. */
    private static int goesAfter(GameTestHelper helper, boolean kept) {
        Starrk his = QuincyTests.still(new Starrk(ModEntities.STARRK.get(), LasNochesTests.hueco(helper)));
        his.setUUID(kept ? BossLedger.get(helper.getLevel().getServer()).keptId("starrk") : his.getUUID());
        his.release(0);
        his.tickCount = 20;
        int seconds = 0;
        for (; seconds < 99 && !his.isRemoved(); seconds++) {
            his.everySecond(List.of());
        }
        return seconds;
    }
}
