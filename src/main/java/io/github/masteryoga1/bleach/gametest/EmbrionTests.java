package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for El Embrión, which shuts over Zommari once, and for the eyes of his brow, which open as it does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class EmbrionTests extends NamedEspadaSupport {
    private EmbrionTests() {
    }

    /**
     * Test Z13. It shuts at two fifths of his health: not sealed, not over that, not as he winds up. What he held is free,
     * his goals stop, 20 of harm does what 5 did, and 64 breaks it, not 59 with a blow that did not land: then no art for
     * 100 ticks. Left alone he may do nothing till it opens after 100, though a Bakudō came on him, Amor's wait over. It
     * shuts once, and not with its time at 0. In it a command's harm is whole, his fall is at a tenth and to both who struck
     * him, and /kill kills him. Kills: each of those left out.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 140)
    public static void elEmbrionShutsOnce(GameTestHelper helper) {
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 3, 2, 2);
        Zommari alone = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 8, 2, 2);
        Zommari felled = espada(helper, ModEntities.ZOMMARI.get(), 13, 2, 2);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, alone, felled));
        float line = his.getMaxHealth() * 0.4F;
        helper.assertTrue(at(felled, line * 0.5F) == Zommari.WHOLE, "sealed, it shuts over him");
        List.of(his, alone, felled).forEach(each -> each.release(0));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 3.5, 9.5), other = joined(helper, GameType.SURVIVAL, 8.5, 9.5);
        DamageSource blow = soul.damageSources().playerAttack(soul), kill = soul.damageSources().genericKill();
        his.setTarget(soul);
        alone.setTarget(other);
        helper.assertTrue(his.mayArt(soul) && alone.mayArt(other) && alone.keepsCharging() && alone.fireBala(his)
                && !alone.isImmobile(), "before it he may not do as he likes");

        float open = harm(his, blow, 5.0F);
        AmorTests.opens(his, soul, 30);
        helper.assertTrue(at(his, line + 1.0F) == Zommari.WHOLE && his.eye() > 0, "over two fifths it shuts, or he lets go");
        WrappedGoal looks = his.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof RandomLookAroundGoal).findFirst().orElseThrow();
        looks.start();
        helper.assertTrue(at(his, line) == Zommari.SHUT && his.eye() == 0 && !looks.isRunning()
                && said(TestPlayers.chat(soul), his.line("embrion")) == 1, "it does not shut, or he holds on, or is untold");
        float shut = harm(his, blow, 20.0F);
        helper.assertTrue(open > 0.0F && Math.abs(shut - open) < 0.2F, "20 does " + shut + " to it, and 5 did " + open);
        helper.assertTrue(strike(his, blow, 39.0F) && !his.hurt(blow, 39.0F) && his.embrion() == Zommari.SHUT
                && strike(his, blow, 5.0F) && his.embrion() == Zommari.SPENT,
                "59 of harm break it, or a blow that did not land, or 64 do not");

        KidoTests.withConfig(BleachConfig.ZOMMARI_AMOR_SECONDS, 5, () -> AmorTests.opens(alone, other, 10));
        helper.assertTrue(at(alone, line) == Zommari.WHOLE && alone.windingUp(), "it shuts as he winds up");
        AmorTests.amor(alone).stop();
        KidoTests.withConfig(BleachConfig.ZOMMARI_EMBRION_TICKS, 0, () -> helper.assertTrue(
                at(felled, line) == Zommari.SPENT, "with its time at 0 his brow does not open at once"));
        float whole = harm(felled, kill, 20.0F);
        felled.embrion(Zommari.SHUT);
        helper.assertTrue(whole > 0.0F && harm(felled, kill, 20.0F) == whole, "a command's harm is cut");
        helper.assertTrue(strike(felled, other, 20.0F) && at(felled, felled.floor() + 1.0F) == Zommari.SHUT
                && strike(felled, blow, 39.0F) && felled.isBeaten() && Math.abs(felled.getHealth() - felled.floor()) < 1.0E-3
                && DangaiTests.earned(soul, Milestones.ZOMMARI) && DangaiTests.earned(other, Milestones.ZOMMARI),
                "he does not fall in it at a tenth, or not to both");
        felled.kill();
        helper.assertFalse(felled.isAlive(), "/kill does not kill him in it");

        helper.startSequence().thenIdle(50).thenExecute(() -> {
            helper.assertTrue(alone.isImmobile() && !alone.mayArt(other) && !alone.keepsCharging() && !alone.fireBala(his),
                    "shut in, he may act");
            alone.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 200));
        }).thenIdle(48).thenExecute(() -> helper.assertTrue(alone.embrion() == Zommari.SHUT && !his.mayArt(soul),
                "at 98 ticks it is open, or he whose it broke may begin an art")).thenIdle(4).thenExecute(() -> {
            helper.assertTrue(alone.embrion() == Zommari.SPENT && his.embrion() == Zommari.SPENT && his.mayArt(soul),
                    "at 102 ticks it is shut, or shut again, or he whose it broke may begin no art");
            alone.removeAllEffects();
            helper.assertTrue(AmorTests.amor(alone).canUse(), "Amor's wait did not run on in it");
        }).thenSucceed();
    }

    /**
     * Test Z14. His brow's eyes never open in 40 openings before El Embrión is spent, and no others in 40 after, where his
     * head turns. They hold the leg and the blade hand at once, at 36 ticks yet and at 45 no more; a stone frees both, and a
     * blow at his brow shuts it, no low one. Kills: any eye in either; one limb, or one left by the stone; a hold as long as
     * the others'; the brow borne by his body, or no eye to a blow.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 140)
    public static void theBrowTakesBoth(GameTestHelper helper) {
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 3, 2, 2);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        his.release(0);
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 3.5, 10.5);
        for (int i = 0; i < 80; i++) {
            his.embrion(i < 40 ? Zommari.WHOLE : Zommari.SPENT);
            AmorTests.opens(his, soul, 1);
            helper.assertTrue(his.eye() > 0 && his.eye() == 8 == i >= 40, "eye " + his.eye() + " opens, the " + i + "th");
            AmorTests.amor(his).stop();
        }
        Vec3 brow = his.eyeSpot(8, 1.0F);
        his.setYHeadRot(his.yBodyRot + 90.0F);
        helper.assertTrue(his.eyeSpot(8, 1.0F).distanceTo(brow) > 0.2, "his brow does not turn with his head");
        AmorTests.opens(his, soul, 30);
        GameTestSequence run = helper.startSequence().thenIdle(36).thenExecute(() -> helper.assertTrue(taken(soul) == 2
                && TestPlayers.actionBar(soul).contains(Component.translatable("message.bleach.amor.taken.both")),
                "at 36 ticks it lost " + taken(soul) + " limbs, or was not told")).thenIdle(9).thenExecute(() -> {
            helper.assertTrue(taken(soul) == 0 && his.eye() == 0, "at 45 ticks his brow holds it");
            AmorTests.opens(his, soul, 30);
        }).thenIdle(5).thenExecute(() -> {
            helper.assertTrue(taken(soul) == 2, "before the stone it lost " + taken(soul) + " limbs");
            ZommariImageTests.stone(helper, 3, 9, Blocks.STONE);
        }).thenIdle(10).thenExecute(() -> {
            helper.assertTrue(taken(soul) == 0 && his.eye() == 0, "past a stone he holds " + taken(soul) + " limbs");
            ZommariImageTests.stone(helper, 3, 9, Blocks.AIR);
        });
        for (boolean high : new boolean[] {true, false}) {
            AmorTests.lands(helper, run, his, soul, high, high ? "a blow at his brow" : "a low blow",
                    () -> AmorTests.blow(his, soul, AmorTests.spot(his, high)));
        }
        run.thenSucceed();
    }

    /** How El Embrión stands after a tick of his at this health. */
    private static byte at(Zommari his, float health) {
        his.setHealth(health);
        his.tick();
        return his.embrion();
    }

    /** What a blow of this much takes of his health, past his last blow's immunity. */
    private static float harm(Zommari his, DamageSource source, float amount) {
        float before = his.getHealth();
        strike(his, source, amount);
        return before - his.getHealth();
    }

    private static long taken(ServerPlayer soul) {
        return Stream.of(ModEffects.AMOR_LEG, ModEffects.AMOR_ARM).filter(soul::hasEffect).count();
    }
}
