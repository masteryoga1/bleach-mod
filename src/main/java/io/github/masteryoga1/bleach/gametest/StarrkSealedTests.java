package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Starrk is met sealed: asleep, at war with nobody who has not struck him; and for the Cero he then has. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StarrkSealedTests extends NamedEspadaSupport {
    private StarrkSealedTests() {
    }

    /** Him with his goals, his bed where he stands, facing east, and a wall there to end a Cero; all put back after. He is 40
     * ticks old, so he lies down at once: younger, he may stroll off first, and be back only when he is some 80 old. */
    static Starrk his(GameTestHelper helper) {
        Starrk his = espadaWithGoals(helper, ModEntities.STARRK.get(), 3, 2, 8);
        SekkisekiTests.Restore.on(helper).fill(15, 2, 4, 15, 5, 12, Blocks.BEDROCK);
        GrimmjowKitTests.face(his, -90.0F);
        his.setBed(his.position());
        his.tickCount = 40;
        return his;
    }

    /** A soul of his own reiryoku standing here, so that neither's reiatsu turns the other's blow. */
    static ServerPlayer strong(GameTestHelper helper, GameType mode, double x, double z) {
        ServerPlayer soul = joined(helper, mode, x, z);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 3_000.0F));
        return soul;
    }

    /** A blow of 40 on him, which he does not step aside from after. */
    static void struckBy(Starrk his, ServerPlayer soul) {
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_CHANCE, 0.0, () -> strike(his, soul, 40.0F));
    }

    /** Whom his Cero strikes, let go from over his bed at this soul. */
    private static Set<LivingEntity> fires(Starrk his, ServerPlayer at) {
        return Set.copyOf(CeroBeam.fire(at.serverLevel(), his, null, his.bed().add(0.0, 1.0, 0.0),
                at.position().subtract(his.bed()), his.ceroSpec(), CeroBeam.Kind.CERO).struck());
    }

    private static void is(GameTestHelper helper, Starrk his, boolean so, String what) {
        helper.assertTrue(so, what + ": he does " + his.act() + " at " + his.position() + ", his bed at " + his.bed()
                + ", with " + his.getHealth() + " health, after " + his.getTarget());
    }

    /**
     * Test S5. A soul stands 3 off for 200 ticks: she greets it once, he opens an eye as another comes, slides back when
     * shoved off his bed's middle, and sleeps on, even through a blow that takes nothing. A blow of the first's wakes him,
     * and he hunts it; his Cero passes the other, in its line, till that one strikes him too, 60 ticks later. Each has its
     * own 20 seconds: 395 ticks from the first's blow he fights both, at 405 only the other. He does not mend till he sleeps
     * again; then a quarter of him is back in 50 ticks, and he sleeps on whole. Kills: waking by nearness; one set or clock
     * for all; a bystander struck, or one whose blow took nothing; a step aside asleep; a heal while he fights, or at once.
     */
    @GameTest(template = "field", batch = "starrk_sleeps", timeoutTicks = 1_000)
    public static void heBeginsNothingAndLetsBe(GameTestHelper helper) {
        Starrk his = his(helper);
        ServerPlayer one = strong(helper, GameType.SURVIVAL, 6.5, 8.5), two = strong(helper, GameType.CREATIVE, 5.0, 9.3);
        float whole = his.getMaxHealth();
        float[] left = new float[1];
        his.setNoAi(false);
        helper.onEachTick(() -> List.of(one, two).stream().filter(his::hunts).forEach(foe -> {
            foe.setHealth(20.0F);
            foe.invulnerableTime = 0;
        }));
        helper.startSequence().thenExecuteAfter(100, () -> {
            is(helper, his, his.act() == Starrk.ASLEEP, "he is not asleep with a soul 3 off");
            his.setPos(his.bed().add(0.5, 0.0, 0.0));
            two.setGameMode(GameType.SURVIVAL);
        }).thenExecuteAfter(25, () -> is(helper, his, his.act() == Starrk.PEEKS && List.of(one, two).stream().allMatch(
                soul -> said(TestPlayers.chat(soul), "message.bleach.lilynette.greet") == 1), "no eye opens, or no greeting"))
        .thenExecuteFor(75, () -> is(helper, his, his.asleep() && his.getTarget() == null && his.chargingBeam() == null
                && his.position().distanceTo(his.bed()) < 0.1, "he stirs at a soul who does nothing")).thenExecute(() -> {
            KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_CHANCE, 1.0, () -> helper.assertTrue(
                    strike(his, two, 0.0F) && his.getLastHurtByMobTimestamp() == his.tickCount, "it was no blow"));
            is(helper, his, his.asleep() && !his.canAttack(one) && !his.canAttack(two)
                    && his.position().distanceTo(his.bed()) < 0.1, "a blow of nothing woke him, or he stepped aside of it");
            struckBy(his, one);
            is(helper, his, his.getHealth() < whole && his.act() == Starrk.UP && his.canAttack(one) && !his.canAttack(two)
                    && said(TestPlayers.chat(two), his.line("woken")) == 1 && fires(his, one).equals(Set.of(one)),
                    "a blow does not wake him, or not with his words, or his Cero strikes another too");
            his.setHealth(whole * 0.7F);
        }).thenExecuteAfter(60, () -> {
            is(helper, his, his.getTarget() == one && two.getLastHurtByMob() == null && his.getHealth() == whole * 0.7F,
                    "60 ticks on he hunts another, has harmed it or mends");
            struckBy(his, two);
            is(helper, his, fires(his, one).equals(Set.of(one, two)), "his Cero strikes not both who struck him");
            left[0] = his.getHealth();
        }).thenExecuteAfter(335, () -> is(helper, his, his.hunts(one) && his.hunts(two) && his.getHealth() == left[0],
                "395 ticks on he has let one be, or mends as he fights")).thenExecuteAfter(10, () -> is(helper, his,
                !his.hunts(one) && his.hunts(two) && !his.asleep(), "405 ticks on he has not let the first alone be"))
        .thenWaitUntil(() -> is(helper, his, his.asleep(), "he is not asleep again")).thenExecuteAfter(50, () -> {
            float mended = (his.getHealth() - left[0]) / whole;
            is(helper, his, mended > 0.2F && mended < 0.3F, "in 50 ticks asleep he mended " + mended + " of himself");
        }).thenExecuteAfter(100, () -> is(helper, his, his.getHealth() == whole && his.act() == Starrk.ASLEEP
                && his.position().distanceTo(his.bed()) < 0.1, "he is not whole and asleep on his bed")).thenSucceed();
    }

    /**
     * Test S6. Nnoitra fires a Bala where he fires none. His Cero is an orb for 16 ticks: its aim follows the soul he fires
     * at, 8 off, who comes 4 across 2 ticks in, to stand behind another; 8 in, that soul steps 2 aside; 15 in it gathers
     * still, and at 16 it strikes the other alone, for 13. The next may not begin 99 ticks after, and may 141 after. Kills:
     * his Bala left on; a lock of 0 or of 16; a gather of 1, or the kind's 24; the kind's 18 harm, or its 9 seconds.
     */
    @GameTest(template = "field", batch = "starrk_cero", timeoutTicks = 340)
    public static void hisCeroIsSoonButTold(GameTestHelper helper) {
        Starrk his = his(helper);
        NamedEspada other = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 3, 2, 3);
        ServerPlayer one = strong(helper, GameType.SURVIVAL, 11.5, 4.5), two = strong(helper, GameType.SURVIVAL, 7.5, 8.5);
        var cero = his.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1).toList().get(1);
        CeroBeam[] beam = new CeroBeam[1];
        struckBy(his, two);
        struckBy(his, one);
        his.setTarget(one);
        // A body with no AI never finds its feet on the ground, where alone a Cero begins.
        helper.onEachTick(() -> his.setOnGround(true));
        helper.assertTrue(other.fireBala(one) && !his.fireBala(one), "he fires a Bala, or Nnoitra none");
        TravelTests.discard(other);
        helper.startSequence().thenExecuteAfter(125, () -> {
            helper.assertTrue(cero.canUse(), "his first Cero does not begin");
            cero.start();
            beam[0] = his.chargingBeam();
        }).thenExecuteAfter(2, () -> one.setPos(one.position().add(0.0, 0.0, 4.0))).thenExecuteAfter(6, () -> {
            helper.assertTrue(beam[0].tickCount == 8 && beam[0].isCharging(), "8 ticks in it fired, or is not 8 old");
            one.setPos(one.position().add(0.0, 0.0, 2.0));
        }).thenExecuteAfter(7, () -> helper.assertTrue(beam[0].isCharging(), "it fired before its 16 ticks"))
        .thenExecuteAfter(1, () -> {
            CeroBeam.Shot shot = beam[0].lastShot();
            float harm = two.getMaxHealth() - two.getHealth();
            helper.assertTrue(shot != null && shot.struck().equals(List.of(two)) && Math.abs(harm - 13.0F) < 0.5F,
                    "16 ticks in it did " + shot + ", " + harm + " harm");
            cero.stop();
        }).thenExecuteAfter(99, () -> helper.assertTrue(!cero.canUse(), "his next Cero begins before 5 seconds"))
        .thenExecuteAfter(42, () -> helper.assertTrue(cero.canUse(), "his next Cero does not begin in 7 seconds"))
        .thenSucceed();
    }
}
