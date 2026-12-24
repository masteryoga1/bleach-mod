package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AmorGoal;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.QuincyRansotengai;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Zommari's Amor ({@link AmorGoal}): what an eye of his takes, what it leaves, and all that ends its hold. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AmorTests extends NamedEspadaSupport {
    private AmorTests() {
    }

    /**
     * Test Z9. No eye would open while he is sealed, nor on a soul in creative; released, on one he may fight, it would. It
     * looks at a rider for 29 ticks and takes nothing; after the 30th the rider's leg is his, no other's: it is told, set
     * down, slowed to half on foot and in water, and neither sprints, jumps, mounts nor steps, but may strike, use and cast.
     * It is held still at 69 ticks and free at 91, and no eye opens until his wait is over. Kills: an eye that opens sealed;
     * a shorter tell, or a hold with no end; every soul near taken; each loss left out; its hands taken; his wait not asked.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 140)
    public static void anEyeTakesALeg(GameTestHelper helper) {
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 4, 2, 1);
        Entity mount = helper.spawnWithNoFreeWill(EntityType.PIG, 4, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, mount));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 4.5, 8.5), other = joined(helper, GameType.SURVIVAL, 9.5, 8.5);
        SoulLogic.get(soul).setLevel(Stat.HOHO, 10);
        AmorGoal amor = amor(his);
        his.setTarget(soul);
        helper.assertTrue(his.mayArt(soul) && !amor.canUse(), "sealed, an eye of his would open");
        his.release(0);
        soul.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
        helper.assertFalse(amor.canUse(), "an eye would open on one in creative");
        soul.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        helper.assertTrue(amor.canUse(), "released, no eye of his would open");

        helper.assertTrue(soul.startRiding(mount, true) && strike(his, soul, 20.0F), "it neither rode nor struck him");
        double pace = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double swim = soul.getAttributeValue(NeoForgeMod.SWIM_SPEED);
        soul.setSprinting(true);
        KidoTests.withConfig(BleachConfig.ZOMMARI_AMOR_SECONDS, 5, () -> opens(his, soul, 29));
        helper.assertTrue(his.windingUp() && his.eye() > 0 && said(TestPlayers.chat(soul), his.line("amor")) == 1,
                "his eye " + his.eye() + " did not open as it should, or took the leg before the 30th tick");
        amor.tick();
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            helper.assertTrue(soul.hasEffect(ModEffects.AMOR_LEG) && !other.hasEffect(ModEffects.AMOR_LEG)
                    && TestPlayers.actionBar(soul).contains(Component.translatable("message.bleach.amor.taken"))
                    && !soul.isPassenger() && !soul.isSprinting(), "no leg is taken, or two, or it rides or sprints on");
            soul.setSprinting(true);
            soul.setDeltaMovement(0.2, 0.52, 0.2);
            NeoForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(soul));
            helper.assertTrue(!soul.isSprinting() && soul.getDeltaMovement().equals(new Vec3(0.2, 0.0, 0.2))
                    && soul.getAttributeValue(Attributes.JUMP_STRENGTH) == 0.0 && !soul.startRiding(mount, true)
                    && !steps(soul), "it sprints, jumps at " + soul.getDeltaMovement() + ", mounts or steps");
            HollowPlayerTests.assertClose(helper, soul.getAttributeValue(Attributes.MOVEMENT_SPEED), pace * 0.5, "its pace");
            HollowPlayerTests.assertClose(helper, soul.getAttributeValue(NeoForgeMod.SWIM_SPEED), swim * 0.5, "its swimming");
            helper.assertTrue(!NeoForge.EVENT_BUS.post(new AttackEntityEvent(soul, his)).isCanceled() && !NeoForge.EVENT_BUS
                    .post(new PlayerInteractEvent.RightClickItem(soul, InteractionHand.MAIN_HAND)).isCanceled()
                    && KidoLogic.mayCast(soul, SoulLogic.get(soul), 0L) == null, "its hands are not its own");
        }).thenIdle(67).thenExecute(() -> helper.assertTrue(soul.hasEffect(ModEffects.AMOR_LEG) && his.eye() > 0,
                "at 69 ticks it is free")).thenIdle(22).thenExecute(() -> {
            helper.assertTrue(!soul.hasEffect(ModEffects.AMOR_LEG) && his.eye() == 0, "at 91 ticks it is held");
            helper.assertTrue(his.mayArt(soul) && !amor.canUse(), "an eye would open again before its wait is over");
            helper.assertTrue(steps(soul) && soul.startRiding(mount, true), "freed, it may not step or mount");
        }).thenIdle(11).thenExecute(() -> helper.assertTrue(amor.canUse(), "his wait over, no eye would open")).thenSucceed();
    }

    /**
     * Test Z10. A stone, a Dankū or a friend between his eye and the soul, or over the eye itself, for one tick as it opens
     * shuts it. Any of those, a Bakudō on him, Ransōtengai's threads or his fall ends a hold about to be renewed within ten
     * ticks, his eye shut; so does his being discarded, for another of him; and no friend between is taken instead. Kills:
     * sight not asked each tick, in either; a Dankū or a body no bar to it, or one over the eye; one between taken; the bind
     * or the threads not asked; and an effect given at once for all of its time.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 160)
    public static void stoneOrDankuBreaksItsHold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 3, 2, 2);
        Zommari gone = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 10, 2, 2);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, gone));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 3.5, 10.5);
        ServerPlayer friend = joined(helper, GameType.SURVIVAL, 10.5, 10.5);
        his.release(0);
        gone.release(0);
        // Turned to him, so its Dankū rises between them.
        soul.setYRot(180.0F);
        Vec3 aside = friend.position();
        Map<String, Runnable> cuts = new LinkedHashMap<>();
        cuts.put("a stone", () -> ZommariImageTests.stone(helper, 3, 9, Blocks.STONE));
        cuts.put("a Dankū", () -> DankuWall.raise(level, soul, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F,
                level.getGameTime()));
        // Right before it: his eyes are so high that they see over a head further off.
        cuts.put("a friend", () -> friend.setPos(soul.position().add(0.0, 0.0, -0.7)));
        cuts.put("a friend over his eye", () -> friend.setPos(his.eyeSpot(his.eye(), 1.0F).subtract(0.0, 1.0, 0.0)));
        Runnable mend = () -> {
            ZommariImageTests.stone(helper, 3, 9, Blocks.AIR);
            level.getEntitiesOfClass(DankuWall.class, helper.getBounds()).forEach(Entity::discard);
            friend.setPos(aside);
            his.removeAllEffects();
            soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRIKER));
        };
        cuts.forEach((what, cut) -> {
            AmorGoal amor = opens(his, soul, 28);
            helper.assertTrue(his.windingUp() && his.eye() > 0, "no eye of his opened");
            cut.run();
            amor.tick();
            mend.run();
            helper.assertTrue(!his.windingUp() && his.eye() == 0, what + " did not shut his eye as it opened");
        });

        cuts.put("a Bakudō", () -> his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100)));
        cuts.put("Ransōtengai", () -> {
            soul.setData(SoulAttachments.SOUL, QuincyNpcTests.known(QuincyArtsTests.thirdTier()));
            QuincyRansotengai.start(soul, SoulLogic.get(soul), level.getGameTime(), false);
        });
        cuts.put("his fall", () -> fell(his, soul.damageSources().playerAttack(soul)));
        opens(gone, friend, 30);
        GameTestSequence run = helper.startSequence().thenIdle(5).thenExecute(() -> {
            helper.assertTrue(friend.hasEffect(ModEffects.AMOR_LEG), "the other of him took no leg");
            gone.discard();
        });
        cuts.forEach((what, cut) -> run.thenExecute(() -> opens(his, soul, 30)).thenIdle(5).thenExecute(() -> {
            helper.assertTrue(soul.hasEffect(ModEffects.AMOR_LEG), "before " + what + " his eye took no leg");
            cut.run();
        }).thenIdle(10).thenExecute(() -> {
            helper.assertTrue(!soul.hasEffect(ModEffects.AMOR_LEG) && !friend.hasEffect(ModEffects.AMOR_LEG)
                    && his.eye() == 0, what + " did not end his hold, or the other of him holds on");
            mend.run();
        }));
        run.thenSucceed();
    }

    private static AmorGoal amor(Zommari his) {
        return (AmorGoal) his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(AmorGoal.class::isInstance).findFirst().orElseThrow();
    }

    /** An eye of his opens on this soul for so many ticks, all in this one: at 30 its leg is his from his next on. */
    private static AmorGoal opens(Zommari his, ServerPlayer soul, int ticks) {
        AmorGoal amor = amor(his);
        his.setTarget(soul);
        amor.start();
        for (int tick = 0; tick < ticks; tick++) {
            amor.tick();
        }
        return amor;
    }

    /** Whether it flash steps as its key would have it. */
    private static boolean steps(ServerPlayer soul) {
        Vec3 stood = soul.position();
        soul.setOnGround(true);
        FlashStep.perform(soul, 0.0F, 0.0F);
        return !soul.position().equals(stood);
    }
}
