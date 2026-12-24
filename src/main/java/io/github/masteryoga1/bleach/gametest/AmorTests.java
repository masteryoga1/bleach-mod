package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AmorGoal;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.QuincyRansotengai;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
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

    /**
     * Test Z11. 4 blocks off as the eye opens, the blade hand is taken, though it is 7 off by the last tick, and 9 off the
     * leg. The hand strikes, uses and digs no more, each use refused with the PASS that lets a client send the other hand's,
     * lowers its shield and looses no Getsuga Tenshō; but it holds what it held, and the other hand, Kidō, a step and what
     * a shot breaks stay free. He begins no Cero and no Bala for 40 ticks, then may; at 91 the hand is free. Kills: the limb
     * settled as he takes it, or one for all; each refusal left out, put to either hand or answered FAIL; the other hand's
     * shield lowered; the rest left out, or longer.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 140)
    public static void anEyeTakesTheBladeHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 4, 2, 1);
        Zommari far = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 10, 2, 1);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, far));
        his.release(0);
        far.release(0);
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 4.5, 5.5), peer = joined(helper, GameType.SURVIVAL, 10.5, 10.5);
        SoulLogic.get(soul).setLevel(Stat.HOHO, 10);
        Vec3 near = soul.position();
        // Never in the world and high over him, so his Bala at it harms no one.
        Player foe = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, his.position().add(0.0, 9.0, 0.0),
                new ArrayList<>());
        ZommariImageTests.stone(helper, 8, 3, Blocks.DIRT);
        BlockPos dirt = helper.absolutePos(new BlockPos(8, 2, 3)), over = dirt.above();
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        soul.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        soul.startUsingItem(InteractionHand.MAIN_HAND);
        Player zangetsu = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        ShikaiEvents.release(zangetsu);
        helper.assertTrue(ShikaiEvents.gather(zangetsu) == ShikaiEvents.GatherResult.GATHERING, "a free hand gathers none");
        zangetsu.addEffect(new MobEffectInstance(ModEffects.AMOR_ARM, 10));
        helper.assertTrue(ShikaiEvents.fire(zangetsu) == null && ShikaiEvents.gather(zangetsu)
                == ShikaiEvents.GatherResult.TAKEN, "a taken hand looses or gathers a Getsuga Tenshō");
        zangetsu.removeEffect(ModEffects.AMOR_ARM);
        ShikaiEvents.gather(zangetsu);
        Objects.requireNonNull(ShikaiEvents.fire(zangetsu), "freed, it looses none").discard();

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            his.setTarget(soul);
            helper.assertTrue(refused(soul, InteractionHand.MAIN_HAND, his) == 0 && soul.isUsingItem()
                    && !NeoForge.EVENT_BUS.post(new AttackEntityEvent(soul, his)).isCanceled()
                    && soul.gameMode.destroyBlock(dirt), "its free hand is refused something");
            helper.assertTrue(his.keepsCharging() && his.fireBala(foe), "he may begin no Cero or no Bala before");
            AmorGoal amor = opens(his, soul, 29);
            soul.setPos(near.add(0.0, 0.0, 3.0));
            amor.tick();
            soul.setPos(near);
            opens(far, peer, 30);
        }).thenIdle(2).thenExecute(() -> {
            helper.assertTrue(soul.hasEffect(ModEffects.AMOR_ARM) && !soul.hasEffect(ModEffects.AMOR_LEG)
                    && peer.hasEffect(ModEffects.AMOR_LEG) && !peer.hasEffect(ModEffects.AMOR_ARM)
                    && TestPlayers.actionBar(soul).contains(Component.translatable("message.bleach.amor.taken.arm")),
                    "the wrong limb is taken, or the hand untold");
            helper.assertTrue(refused(soul, InteractionHand.MAIN_HAND, his) == 4 && !soul.isUsingItem()
                    && NeoForge.EVENT_BUS.post(new AttackEntityEvent(soul, his)).isCanceled()
                    && !soul.gameMode.destroyBlock(over) && TestPlayers.actionBar(soul).contains(Component.translatable(
                    "message.bleach.amor.arm").withStyle(ChatFormatting.GRAY)),
                    "its taken hand strikes, digs, uses or keeps up its shield, or is refused untold or with no PASS");
            helper.assertTrue(refused(soul, InteractionHand.OFF_HAND, his) == 0 && soul.getMainHandItem().is(Items.SHIELD)
                    && KidoLogic.mayCast(soul, SoulLogic.get(soul), 0L) == null && steps(soul)
                    && GetsugaTensho.permitted(level, over, level.getBlockState(over), soul, soul, true),
                    "it lost its shield, its other hand, its Kidō, its step or what its shot may break");
            soul.teleportTo(near.x, near.y, near.z);
            soul.startUsingItem(InteractionHand.OFF_HAND);
        }).thenIdle(36).thenExecute(() -> helper.assertTrue(his.eye() > 0 && soul.isUsingItem() && !his.keepsCharging()
                && !his.fireBala(foe), "at 38 ticks its other shield is down, or a Cero or a Bala of his may begin"))
                .thenIdle(4).thenExecute(() -> helper.assertTrue(his.eye() > 0 && his.keepsCharging() && his.fireBala(foe),
                "at 42 ticks no Cero or no Bala of his may begin")).thenIdle(49).thenExecute(() ->
                helper.assertTrue(!soul.hasEffect(ModEffects.AMOR_ARM) && refused(soul, InteractionHand.MAIN_HAND, his) == 0,
                "at 91 ticks its hand is held")).thenSucceed();
    }

    /**
     * Test Z12. A blow or an arrow at the open eye, a friend's too, does its harm and shuts it: as it opens, so nothing is
     * taken, and in the hold, so the hand is free within ten ticks. One at the bulb's foot, though its archer looks at the
     * eye, one at the eye from behind him, or a soul's thorns, does its harm and shuts nothing. His wait has begun all the
     * same. Kills: any blow shuts it, or only the soul's own; the wind-up or the hold spared; an arrow judged by its archer's
     * look, or no further than its next tick; the eye struck through his back, or by thorns; a wait that the blow ends.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 220)
    public static void aBlowAtTheEyeShutsIt(GameTestHelper helper) {
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 4, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        his.release(0);
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 4.5, 7.5), friend = joined(helper, GameType.SURVIVAL, 5.7, 7.0);
        Vec3 beside = friend.position();
        GameTestSequence run = helper.startSequence().thenIdle(2);
        lands(helper, run, his, soul, true, "its own blow", () -> blow(his, soul, spot(his, true)));
        lands(helper, run, his, soul, true, "a friend's blow", () -> blow(his, friend, spot(his, true)));
        lands(helper, run, his, soul, true, "an arrow", () -> shot(his, friend, spot(his, true), spot(his, false)));
        lands(helper, run, his, soul, false, "a low blow", () -> blow(his, soul, spot(his, false)));
        lands(helper, run, his, soul, false, "a low arrow", () -> shot(his, friend, spot(his, false), spot(his, true)));
        lands(helper, run, his, soul, false, "a blow from behind", () -> {
            friend.setPos(his.position().add(0.0, 0.0, -3.0));
            blow(his, friend, spot(his, true));
            friend.setPos(beside);
        });
        lands(helper, run, his, soul, false, "its thorns, as it looks at the eye", () -> {
            soul.lookAt(EntityAnchorArgument.Anchor.EYES, spot(his, true));
            strike(his, soul.damageSources().thorns(soul), 10.0F);
        });
        run.thenExecute(() -> KidoTests.withConfig(BleachConfig.ZOMMARI_AMOR_SECONDS, 5, () -> {
            opens(his, soul, 10);
            blow(his, soul, spot(his, true));
        })).thenIdle(50).thenExecute(() -> helper.assertTrue(his.eye() == 0 && his.mayArt(soul) && !amor(his).canUse(),
                "his eye shut by a blow, one would open before his wait is over")).thenIdle(51).thenExecute(() ->
                helper.assertTrue(amor(his).canUse(), "his wait over, no eye would open")).thenSucceed();
    }

    /** This blow, given as an eye of his opens on the soul and again in the hold, harms him and shuts it, or does not. */
    private static void lands(GameTestHelper helper, GameTestSequence run, Zommari his, ServerPlayer soul, boolean shuts,
                              String what, Runnable blow) {
        run.thenExecute(() -> {
            AmorGoal amor = opens(his, soul, 28);
            float health = his.getHealth();
            blow.run();
            amor.tick();
            amor.tick();
            helper.assertTrue(his.getHealth() < health && his.eye() == 0 == shuts, what + " as it opens: eye " + his.eye());
            if (shuts) {
                opens(his, soul, 30);
            }
        }).thenIdle(3).thenExecute(() -> {
            float health = his.getHealth();
            helper.assertTrue(soul.hasEffect(ModEffects.AMOR_ARM) && his.eye() > 0, "before " + what + " its hand is free");
            blow.run();
            helper.assertTrue(his.getHealth() < health && his.eye() == 0 == shuts, what + " in the hold: eye " + his.eye());
        }).thenIdle(10).thenExecute(() -> helper.assertTrue(soul.hasEffect(ModEffects.AMOR_ARM) != shuts,
                "after " + what + " its hand is not as it should be"));
    }

    /** A blow by hand of this soul's, who looks at this spot. */
    private static void blow(Zommari his, ServerPlayer soul, Vec3 at) {
        soul.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        strike(his, soul, 10.0F);
    }

    /** An arrow of this soul's that flies at the one spot while it looks at the other. */
    private static void shot(Zommari his, ServerPlayer soul, Vec3 at, Vec3 looks) {
        soul.lookAt(EntityAnchorArgument.Anchor.EYES, looks);
        Arrow arrow = new Arrow(his.level(), soul, new ItemStack(Items.ARROW), null);
        arrow.setDeltaMovement(at.subtract(arrow.position()).normalize());
        strike(his, soul.damageSources().arrow(arrow, soul), 10.0F);
    }

    /** The middle of his open eye, or else a spot low on the front of his bulb, between its two eyes and under them. */
    private static Vec3 spot(Zommari his, boolean eye) {
        return eye ? his.eyeSpot(his.eye(), 1.0F)
                : his.position().add(Vec3.directionFromRotation(0.0F, his.yBodyRot).scale(0.9)).add(0.0, 0.1, 0.0);
    }

    /** How many of this hand's four uses are refused with the result after which a client sends the other hand's. */
    private static long refused(ServerPlayer soul, InteractionHand hand, Zommari his) {
        BlockPos floor = soul.blockPosition().below();
        PlayerInteractEvent.RightClickBlock block = CommonHooks.onRightClickBlock(soul, hand, floor,
                new BlockHitResult(soul.position(), Direction.UP, floor, false));
        return Stream.of(CommonHooks.onItemRightClick(soul, hand), CommonHooks.onInteractEntity(soul, his, hand),
                CommonHooks.onInteractEntityAt(soul, his, Vec3.ZERO, hand), block.isCanceled() ? block.getCancellationResult()
                : null).filter(InteractionResult.PASS::equals).count();
    }

    private static AmorGoal amor(Zommari his) {
        return (AmorGoal) his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(AmorGoal.class::isInstance).findFirst().orElseThrow();
    }

    /** An eye of his opens on this soul for so many ticks, all in this one: at 30 its limb is his from his next on. */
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
