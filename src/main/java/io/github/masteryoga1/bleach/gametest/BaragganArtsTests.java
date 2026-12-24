package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.HandOfTheClockGoal;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.RespiraGoal;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Baraggan fights: his axe, once round as a clock's hand, his walk, his one Sonído, his ring; and released. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BaragganArtsTests extends NamedEspadaSupport {
    private BaragganArtsTests() {
    }

    /**
     * Tells his axe at this foe, south of him, and lets it go round, the foe then this far off and, as it is loosed, so many
     * degrees on from where it begins, and so many more a tick. Asserts what he does and faces on every tick, and that the
     * foe was struck on this one alone, or on none for 0. Sealed 16 ticks, then 72; released 14, then 45.
     */
    private static void round(GameTestHelper helper, Baraggan his, LivingEntity foe, double off, double on, double runs,
                              int struck, String when) {
        Goal hand = YammyFistTests.goal(his, HandOfTheClockGoal.class);
        foe.moveTo(his.position().add(0.0, 0.0, 3.0));
        foe.setHealth(foe.getMaxHealth());
        foe.setDeltaMovement(Vec3.ZERO);
        hand.start();
        int tells = his.isReleased() ? 14 : 16, turns = his.isReleased() ? 45 : 72;
        for (int tick = 1; tick < tells + turns + 4; tick++) {
            float at = (float) (180.0 + on + runs * (tick - tells));
            foe.moveTo(his.position().add(Vec3.directionFromRotation(0.0F, at).scale(off)));
            foe.invulnerableTime = 0;
            float had = foe.getHealth(), yaw = 180.0F + 360.0F / turns * Mth.clamp(tick - tells, 0, turns);
            hand.tick();
            byte act = tick < tells ? Baraggan.BACK : tick <= tells + turns ? Baraggan.TURNS : Baraggan.STANDS;
            helper.assertTrue(foe.getHealth() < had == (tick == struck) && his.act() == act
                    && Math.abs(Mth.wrapDegrees(his.getYRot() - yaw)) < 0.1F, "tick " + tick + ", one who " + when + " has "
                    + foe.getHealth() + ", he does " + his.act() + " and faces " + his.getYRot());
        }
    }

    /**
     * Test B5. He may begin at a foe 3.9 off, not 4.1, but with another he fights near him. For 15 ticks he shows it his
     * back; from the 16th his axe goes once round clockwise in 72, and strikes once, for 12 less its armour, one that stands
     * anywhere, runs against it or barely before it, and pushes it level away, but not into a wall; and spares one out of
     * its reach or behind a pillar, and one he does not fight. Kills: a foe beside him let be; another tell, or his face; a
     * hand that turns the other way, stops short, follows, leaps a runner or strikes twice; another reach or harm; stone or
     * a bystander ignored; no push, or one up or into a wall.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theHandPassesOnce(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 11), bystander = MenosTests.husk(helper, 6, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, bystander));
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        for (double off : new double[] {3.9, 4.1}) {
            foe.moveTo(his.position().add(0.0, 0.0, off));
            boolean may = YammyFistTests.goal(his, HandOfTheClockGoal.class).canUse();
            helper.assertTrue(may == off < 4.0, "at a foe " + off + " off he may begin: " + may);
        }
        // He hunts a soul 6 off of his own will: a husk he fights only while it is the last to have struck him.
        his.setTarget(soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F,
                his.position().add(0.0, 0.0, 6.0), new ArrayList<>()));
        his.setLastHurtByMob(bystander);
        helper.assertTrue(YammyFistTests.goal(his, HandOfTheClockGoal.class).canUse(), "another he fights, 2 off, is let be");
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        round(helper, his, foe, 3.0, 180.0, 0.0, 51, "stands before him");
        Vec3 push = foe.getDeltaMovement();
        float harm = foe.getMaxHealth() - foe.getHealth();
        helper.assertTrue(harm > 11.0F && harm <= 12.0F && foe.getLastDamageSource().is(Baraggan.AXE_DAMAGE) && push.y == 0.0
                && push.z > 0.6 && push.z < 0.71, "it took " + harm + " by " + foe.getLastDamageSource() + ", then " + push);
        round(helper, his, foe, 4.2, 90.0, 0.0, 33, "stands to the east, at its edge");
        round(helper, his, foe, 3.0, 0.0, 0.0, 16, "stands where it begins");
        round(helper, his, foe, 3.0, 350.0, 0.0, 85, "stands where it ends");
        // It is 5.7 degrees to a side, and the line 7.5 short of it on one tick and 7.5 past it on the next.
        round(helper, his, foe, 3.0, 187.5, -10.0, 28, "runs against it");
        round(helper, his, foe, 3.0, 30.5, 4.0, 39, "runs before it");
        round(helper, his, foe, 4.5, 180.0, 0.0, 0, "is out of its reach");
        SekkisekiTests.Restore.on(helper).fill(8, 2, 10, 8, 3, 10, Blocks.STONE);
        round(helper, his, foe, 3.0, 180.0, 0.0, 0, "stands behind a pillar");
        round(helper, his, foe, 1.0, 180.0, 0.0, 49, "stands before it");
        helper.assertTrue(foe.getDeltaMovement().equals(Vec3.ZERO) && bystander.getHealth() == bystander.getMaxHealth(),
                "it was pushed into the pillar by " + foe.getDeltaMovement() + ", or another was struck");
        helper.succeed();
    }

    /**
     * Test B6. Struck from 2 blocks off, every dodge sure to come, Nnoitra steps aside and he does not. He walks 4 blocks in
     * 40 ticks to a foe 13 off and stands as it comes within 6; 8 seconds after he first had it he is 2.5 off it at once, his
     * back turned, and has not harmed it. In a batch of its own, as he hunts. Kills: his dodge or the kind's step left on;
     * another pace; no halt; no arrival, or one early, too near or untold.
     */
    @GameTest(template = "field", batch = "baraggan_walks", timeoutTicks = 220)
    public static void heArrivesAndNeverFlees(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 1);
        NamedEspada other = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, other, foe));
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_CHANCE, 1.0, () -> {
            for (NamedEspada each : List.of(other, his)) {
                each.setNoAi(false);
                Vec3 stood = each.position();
                helper.assertTrue(strike(each, soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F,
                        stood.add(0.0, 0.0, 2.0), new ArrayList<>()), 60.0F) && each.position().distanceTo(stood) > 1.0
                        == (each == other), each + " was not struck, or went from " + stood + " to " + each.position());
            }
        });
        TravelTests.discard(other);
        his.setDeltaMovement(Vec3.ZERO);
        helper.onEachTick(() -> {
            his.setLastHurtByMob(foe);
            his.setTarget(foe);
        });
        Vec3[] was = new Vec3[1];
        helper.startSequence().thenExecuteAfter(20, () -> was[0] = his.position()).thenExecuteAfter(40, () -> {
            double walked = his.position().distanceTo(was[0]);
            helper.assertTrue(walked > 3.6 && walked < 4.4, "in 40 ticks he walked " + walked);
        }).thenExecuteAfter(80, () -> helper.assertTrue(his.distanceTo(foe) > 5.2F && his.distanceTo(foe) <= 6.0F,
                "140 ticks in he is " + his.distanceTo(foe) + " off")).thenExecuteAfter(30, () -> helper.assertTrue(
                his.distanceTo(foe) > 2.4F && his.distanceTo(foe) < 3.1F && his.act() == Baraggan.BACK
                        && foe.getHealth() == foe.getMaxHealth(), "170 ticks in he is " + his.distanceTo(foe) + " off, does "
                        + his.act() + ", or has harmed it")).thenSucceed();
    }

    /**
     * Test B7. A soul 5.5 off has half its pace, on foot and in water, and no flash step, with the word; a villager, a
     * Número and one in creative beside him keep theirs, and never stop him. Even at three quarters of that pace it would be
     * past his axe, from beside him, before the axe is round to it. For 65 ticks he stands; by 120 he has walked to within 4
     * of it. Out of the ring it has all its pace and its step within 11 ticks. From 5.7 off, walking from him as he sets out,
     * it gets out and he no nearer, though he follows. And his fall shuts the ring. Kills: a ring that spares his foe, slows
     * another or outlasts its leaving or his fall; a deeper hush or a quicker king; one who never walks to it, or at once.
     */
    @GameTest(template = "field", batch = "baraggan_hush", timeoutTicks = 340)
    public static void nothingHurriesNearHim(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 1);
        LivingEntity villager = QuincyTests.still(helper.spawnWithNoFreeWill(EntityType.VILLAGER, 10, 2, 2));
        ArrancarNpc numero = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), 6, 2, 2));
        numero.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, villager, numero));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 10.0);
        ServerPlayer watcher = joined(helper, GameType.CREATIVE, 10.5, 3.5);
        SoulLogic.get(soul).setLevel(Stat.HOHO, 10);
        soul.setYRot(90.0F);
        helper.assertTrue(AmorTests.steps(soul), "8.5 off, before his ring is felt, it may not flash step");
        double pace = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double swim = soul.getAttributeValue(NeoForgeMod.SWIM_SPEED);
        // As if his axe had just gone round: for 7 seconds he can only walk.
        Goal hand = YammyFistTests.goal(his, HandOfTheClockGoal.class);
        hand.start();
        hand.stop();
        his.setNoAi(false);
        Vec3 stood = his.position();
        // By teleportTo, for the flash step's own teleport is still to be answered and would set it back.
        soul.teleportTo(stood.x, stood.y, stood.z + 5.5);
        Vec3[] from = new Vec3[1];
        double[] least = {5.7};
        helper.onEachTick(() -> {
            his.setLastHurtByMob(soul);
            his.setTarget(soul);
            if (from[0] != null && his.position().distanceTo(from[0]) > 0.02) {
                // A step on the flat, as its keys would take it: 2.158 times the attribute.
                soul.moveTo(soul.position().add(0.0, 0.0, 2.158 * soul.getAttributeValue(Attributes.MOVEMENT_SPEED)));
                least[0] = Math.min(least[0], his.distanceTo(soul));
            }
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(soul.hasEffect(ModEffects.HUSH),
                "5.5 off him it is not slowed")).thenExecute(() -> {
            double walks = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
            HollowPlayerTests.assertClose(helper, walks, pace * 0.5, "its pace");
            HollowPlayerTests.assertClose(helper, soul.getAttributeValue(NeoForgeMod.SWIM_SPEED), swim * 0.5, "its swimming");
            helper.assertTrue(!AmorTests.steps(soul) && TestPlayers.actionBar(soul).contains(Component.translatable(
                    "message.bleach.baraggan.hurry").withStyle(ChatFormatting.GRAY)), "it steps in his ring, or is not told");
            for (LivingEntity other : List.of(villager, numero, watcher)) {
                helper.assertFalse(other.hasEffect(ModEffects.HUSH), other + " is slowed by his ring");
            }
            helper.assertTrue(3.3 / (2.158 * walks * 0.75) < BleachConfig.get(BleachConfig.BARAGGAN_AXE_WIND_UP_TICKS)
                    + Baraggan.TURN_TICKS / 2, "at three quarters of " + walks + " his axe would catch it");
        }).thenExecuteAfter(60, () -> helper.assertTrue(his.position().distanceTo(stood) < 0.1,
                "he walks to it already, " + his.distanceTo(soul) + " off")).thenExecuteAfter(55, () -> {
            helper.assertTrue(his.distanceTo(soul) > 3.4F && his.distanceTo(soul) <= 4.0F && his.position().z > stood.z + 1.0,
                    "120 ticks in he is " + his.distanceTo(soul) + " off, at " + his.position());
            soul.moveTo(his.position().add(0.0, 0.0, 8.5));
        }).thenExecuteAfter(11, () -> {
            HollowPlayerTests.assertClose(helper, soul.getAttributeValue(Attributes.MOVEMENT_SPEED), pace, "its pace, out");
            helper.assertTrue(!soul.hasEffect(ModEffects.HUSH) && AmorTests.steps(soul), "out of his ring it may not step");
            soul.teleportTo(his.getX(), his.getY(), his.getZ() + 5.7);
        }).thenExecuteAfter(20, () -> {
            // He was walking to it, and is up to 0.32 on before he stands; had he walked on he would be 3.9 off.
            helper.assertTrue(soul.hasEffect(ModEffects.HUSH) && his.distanceTo(soul) > 5.2F, "slowed again: "
                    + soul.hasEffect(ModEffects.HUSH) + ", " + his.distanceTo(soul) + " off");
            from[0] = his.position();
            soul.moveTo(from[0].add(0.0, 0.0, 5.7));
        }).thenExecuteAfter(115, () -> {
            helper.assertTrue(his.position().z > from[0].z + 1.5 && his.distanceTo(soul) > 6.0F && least[0] > 5.5,
                    "it is " + his.distanceTo(soul) + " off and was " + least[0] + ", he at " + his.position());
            from[0] = null;
            soul.moveTo(his.position().add(0.0, 0.0, 3.0));
            helper.assertTrue(fell(his, soul.damageSources().playerAttack(soul)) && his.isBeaten(), "he did not fall");
        }).thenExecuteAfter(11, () -> helper.assertFalse(soul.hasEffect(ModEffects.HUSH), "his ring outlasts his fall"))
                .thenSucceed();
    }

    /**
     * Test B8. A blade's blow, an arrow's though it is at his face, or a Hadō's is dust while its soul stands 9 or 6.1 off,
     * or over his ring, and it is told so once in a second; from 5.9, 4.5 or a block below his floor it lands. A bind from
     * 9 holds him and leaves the ring open; and what nothing turns aside lands from 9. Kills: a ring that asks where the shot
     * is, not its soul; of another size, with no top, or that a step down ends; a word at every blow, or only once; a bind
     * made dust, or that shuts the ring; dust made of a command.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void onlyWhoStandsInHisRingHarmsHim(GameTestHelper helper) {
        Baraggan his = espada(helper, ModEntities.BARAGGAN.get(), 8, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        List<Component> told = new ArrayList<>();
        Player soul = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F, his.position(), told);
        Arrow arrow = new Arrow(helper.getLevel(), soul, new ItemStack(Items.ARROW), null);
        arrow.setPos(his.getEyePosition());
        List<DamageSource> blows = List.of(soul.damageSources().playerAttack(soul), soul.damageSources().arrow(arrow, soul),
                CeroBeam.sourceOf(helper.getLevel(), soul, null, new CeroBeam.Kind(KidoEvents.HADO, true, 1)));
        for (DamageSource blow : blows) {
            for (Vec3 off : List.of(new Vec3(0.0, 0.0, 9.0), new Vec3(6.1, 0.0, 0.0), new Vec3(0.0, 3.5, 5.0),
                    new Vec3(5.9, 0.0, 0.0), new Vec3(0.0, 0.0, 4.5), new Vec3(0.0, -1.0, 5.0))) {
                soul.moveTo(his.position().add(off));
                his.setHealth(his.getMaxHealth());
                boolean dust = off.horizontalDistance() > 6.0 || off.y > 3.0;
                helper.assertTrue(strike(his, blow, 60.0F) != dust && his.getHealth() == his.getMaxHealth() == dust,
                        blow + " from " + off + " leaves him " + his.getHealth());
            }
        }
        Component word = Component.translatable("message.bleach.baraggan.dust").withStyle(ChatFormatting.GRAY);
        soul.moveTo(his.position().add(0.0, 0.0, 9.0));
        for (int[] ask : new int[][] {{19, 1}, {1, 2}}) {
            his.tickCount += ask[0];
            helper.assertTrue(!strike(his, soul, 60.0F) && told.stream().filter(word::equals).count() == ask[1],
                    ask[0] + " ticks on it was told " + told);
        }
        helper.assertTrue(KidoEvents.bindOne(soul, his, KidoTests.spells(helper).getOrThrow(KidoSpell.HAINAWA), 10.0F,
                helper.getLevel().getGameTime()) == KidoLogic.BindResult.BOUND && his.hasEffect(ModEffects.BAKUDO_HELD)
                && !strike(his, soul, 60.0F), "from 9 off a bind did not hold him, or it shut his ring");
        his.setHealth(his.getMaxHealth());
        helper.assertTrue(strike(his, CeroBeam.sourceOf(helper.getLevel(), soul, null, new CeroBeam.Kind(
                DamageTypes.GENERIC_KILL, true, 1)), 60.0F) && his.getHealth() < his.getMaxHealth(), "a command is dust too");
        helper.succeed();
    }

    /**
     * Test B9. Over half his health he is sealed. The blow that would take him past it, as he chokes, releases him: whole at
     * 360, his bar purple and renamed, no larger, his call heard once, the choke over, the years its soul carries still its
     * own. Held, he is seen in his coat yet, no blow takes anything and no ring lies about him; then he is in his robe, his
     * ring on one 6.5 off, whose blow lands, but one from 7.5 is dust; his taunt is another, and he falls at 36. The config's
     * share is his, read as he releases. Kills: another share, or a key unread; a white bar; a choke or a ring that outlasts
     * it, or one shut for good or no wider; years given back by it; his robe at once, or never; the sealed taunt again.
     */
    @GameTest(template = "field", batch = "baraggan_released", timeoutTicks = 100)
    public static void arroganteIsAWholeOtherForm(GameTestHelper helper) {
        Baraggan his = espada(helper, ModEntities.BARAGGAN.get(), 4, 2, 4);
        Baraggan other = espada(helper, ModEntities.BARAGGAN.get(), 12, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, other));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 4.5, 6.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 2_800.0F));
        float whole = his.getMaxHealth();
        his.setHealth(whole * 0.7F);
        helper.assertTrue(strike(his, striker, 60.0F) && his.getHealth() < whole * 0.7F && !his.isReleased()
                && Math.abs(his.floor() - whole * 0.5F) < 1.0E-3, "over half his health he is in form " + his.form()
                + " at " + his.getHealth() + ", his floor " + his.floor());
        YearsEffect.give(striker, 4, his);
        his.setAct(Baraggan.CHOKES, 0.0F);
        boolean struck = strike(his, striker, FELLING);
        helper.assertTrue(struck && his.form() == NamedEspada.RELEASED && Math.abs(his.getMaxHealth() - 360.0F) < 1.0E-3
                        && his.getHealth() == his.getMaxHealth() && his.act() == Baraggan.CHANGES
                        && shows(his, "bossbar.bleach.baraggan.released", BossEvent.BossBarColor.PURPLE)
                        && his.getBbWidth() == 0.6F && his.getBbHeight() == 1.8F && YearsEffect.of(striker) == 4
                        && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.arrogante") == 1,
                "struck past half he is in form " + his.form() + " at " + his.getHealth() + " of " + his.getMaxHealth()
                        + ", doing " + his.act() + ", the soul's years " + YearsEffect.of(striker) + ", or not called once");
        helper.assertTrue(his.isImmobile() && !strike(his, striker, 60.0F) && his.getHealth() == his.getMaxHealth(),
                "held by his release he may act, or a blow took him to " + his.getHealth());
        // By teleportTo, for its joining is still to be answered and would set it back.
        striker.teleportTo(his.getX(), his.getY(), his.getZ() + 6.5);
        other.setAct(Baraggan.CHOKES, 0.0F);
        KidoTests.withConfig(BleachConfig.BARAGGAN_RELEASED_HEALTH_SHARE, 0.5, () -> other.release(0));
        helper.assertTrue(Math.abs(other.getMaxHealth() - whole * 0.5F) < 1.0E-3 && other.act() == Baraggan.STANDS,
                "released unheld as he choked he has " + other.getMaxHealth() + " and does " + other.act());
        helper.startSequence().thenExecuteAfter(36, () -> helper.assertTrue(his.act() == Baraggan.CHANGES
                && his.uniform().texture(false).getPath().endsWith("_layer_1.png") && !striker.hasEffect(ModEffects.HUSH),
                "36 ticks held he does " + his.act() + " in " + his.uniform().texture(false) + ", or his ring is open"))
                .thenExecuteAfter(12, () -> {
                    helper.assertTrue(his.act() == Baraggan.STANDS && striker.hasEffect(ModEffects.HUSH)
                            && his.uniform().texture(false).getPath().endsWith("_1_released.png"), "48 ticks on he does "
                            + his.act() + " in " + his.uniform().texture(false) + ", or his ring has not one 6.5 off");
                    striker.removeEffect(ModEffects.YEARS);
                    his.setHealth(his.getMaxHealth() * 0.7F);
                    boolean near = strike(his, striker, 60.0F);
                    striker.moveTo(his.position().add(0.0, 0.0, 7.5));
                    helper.assertTrue(near && !strike(his, striker, 60.0F) && said(TestPlayers.chat(striker),
                            his.line("taunt_released")) == 1 && said(TestPlayers.chat(striker), his.line("taunt")) == 1,
                            "from 6.5 his blow landed: " + near + ", from 7.5 it did, or his taunt was not another");
                    striker.moveTo(his.position().add(0.0, 0.0, 2.0));
                    helper.assertTrue(Math.abs(his.floor() - 36.0F) < 1.0E-3 && fell(his, striker.damageSources()
                            .playerAttack(striker)) && his.isBeaten(), "at " + his.floor() + " he did not fall");
                }).thenSucceed();
    }

    /**
     * Test B10. One 6.5 off is free of his ring sealed and in it released. Told 14 ticks, his axe is then round in 45, and
     * strikes once whoever stands anywhere, runs against it or runs before it; a soul that walks from beside him as it is
     * told, or with five years from 1.5 off, is past it before it comes. He walks 4 blocks in 40 ticks as he did sealed, to
     * one 13 off, bears it 4 seconds as it comes within 7, then walks to within 4 of it, slower under Slowness I, and in 240
     * ticks never once goes faster. In a batch of its own, as he hunts. Kills: a form that keeps a sealed number; a hand that
     * leaps a runner at its quicker pace; one that a slowed soul cannot leave; a walk that his release hastens, or lets no
     * Slowness slow; his Sonído left in.
     */
    @GameTest(template = "field", batch = "baraggan_arrogante", timeoutTicks = 340)
    public static void hisRingIsWiderAndHisHandQuicker(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 4);
        LivingEntity foe = MenosTests.husk(helper, 8, 11);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        foe.moveTo(his.position().add(0.0, 0.0, 6.5));
        Vec3[] was = new Vec3[2];
        double[] most = new double[1];
        helper.onEachTick(() -> {
            his.setLastHurtByMob(foe);
            his.setTarget(foe);
            most[0] = was[1] == null ? 0.0 : Math.max(most[0], his.position().distanceTo(was[1]));
            was[1] = was[1] == null ? null : his.position();
        });
        helper.startSequence().thenExecuteAfter(10, () -> {
            helper.assertFalse(foe.hasEffect(ModEffects.HUSH), "sealed, his ring is on one 6.5 off");
            his.release(0);
        }).thenExecuteAfter(8, () -> {
            helper.assertTrue(foe.hasEffect(ModEffects.HUSH), "released, his ring is not on one 6.5 off");
            round(helper, his, foe, 3.0, 180.0, 0.0, 36, "stands before him");
            round(helper, his, foe, 4.2, 90.0, 0.0, 25, "stands to the east, at its edge");
            round(helper, his, foe, 3.0, 0.0, 0.0, 14, "stands where it begins");
            round(helper, his, foe, 3.0, 350.0, 0.0, 57, "stands where it ends");
            round(helper, his, foe, 3.0, 189.0, -10.0, 24, "runs against it");
            round(helper, his, foe, 3.0, 30.0, 4.0, 20, "runs before it");
            round(helper, his, foe, 4.5, 180.0, 0.0, 0, "is out of its reach");
            Player soul = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, his.position(),
                    new ArrayList<>());
            double step = 2.158 * BleachConfig.get(BleachConfig.BARAGGAN_RING_PACE);
            double free = 3.3 / (step * soul.getAttributeValue(Attributes.MOVEMENT_SPEED));
            YearsEffect.give(soul, 5, his);
            double aged = 2.8 / (step * soul.getAttributeValue(Attributes.MOVEMENT_SPEED));
            helper.assertTrue(free < 36.0 && aged < 36.0 && aged > free, "it is past his axe after " + free
                    + " ticks, or with his years " + aged);
            his.moveTo(his.position().add(0.0, 0.0, -3.0));
            foe.moveTo(his.position().add(0.0, 0.0, 13.0));
            foe.setHealth(foe.getMaxHealth());
            was[1] = his.position();
            his.goalSelector.removeAllGoals(goal -> goal instanceof RespiraGoal); // Or he would stand to draw breath.
            his.setNoAi(false);
        }).thenExecuteAfter(20, () -> was[0] = his.position()).thenExecuteAfter(40, () -> {
            double walked = his.position().distanceTo(was[0]);
            helper.assertTrue(walked > 3.6 && walked < 4.4, "in 40 ticks he walked " + walked);
        }).thenExecuteAfter(70, () -> {
            helper.assertTrue(his.distanceTo(foe) > 6.2F && his.distanceTo(foe) <= 7.0F && most[0] > 0.09 && most[0] < 0.5,
                    "130 ticks in he is " + his.distanceTo(foe) + " off, and went " + most[0] + " in one tick");
            most[0] = 0.0;
            his.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
        }).thenExecuteAfter(110, () -> helper.assertTrue(his.distanceTo(foe) > 3.2F && his.distanceTo(foe) <= 4.0F
                && most[0] > 0.05 && most[0] < 0.09, "240 ticks in he is " + his.distanceTo(foe) + " off, and slowed went "
                + most[0] + " in one tick")).thenSucceed();
    }

    /**
     * New on his seat he sits, though a soul is there, facing west: he fights nobody, nor is his ring on one he would 5 off.
     * He rises for 30 ticks, 2.5 blocks forward, his ring then on it: for a soul 8 off after 10 seconds, not 9.5; for one
     * 6.5 off at once; and for a blow from 12 off, which lands, as the next in those ticks does, and none from there after.
     * With nobody to fight he sits again, but not hurt. In a batch of its own, as he hunts. Kills: a new one who stands; a
     * seated king who fights, or slows whoever is near; one who never rises, or for any who come, or stays up; a ring open
     * as he rises; dust made of what rouses him.
     */
    @GameTest(template = "field", batch = "baraggan_seat", timeoutTicks = 900)
    public static void theKingRisesToBeFought(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 13, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 13, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 5.5, 8.5);
        Vec3 seat = his.seat = his.position();
        his.setNoAi(false);
        IntConsumer does = act -> helper.assertTrue(his.act() == act && (act != Baraggan.SEATED || his.getYRot() == 90.0F
                && his.position().distanceTo(seat) < 0.05), "he does " + his.act() + ", not " + act + ", " + his.position());
        helper.onEachTick(() -> {
            if (his.act() >= Baraggan.SEATED && foe.isAlive()) {
                his.setLastHurtByMob(foe);
                helper.assertFalse(his.mayFight() || foe.hasEffect(ModEffects.HUSH), "he fights, doing " + his.act());
            }
        });
        helper.startSequence().thenExecuteAfter(195, () -> does.accept(Baraggan.SEATED))
                .thenExecuteAfter(15, () -> does.accept(Baraggan.RISES)).thenExecuteAfter(35, () -> {
            does.accept(Baraggan.STANDS);
            helper.assertTrue(foe.hasEffect(ModEffects.HUSH) && his.position().distanceTo(seat.add(-2.5, 0.0, 0.0)) < 0.2,
                    "up, he is at " + his.position() + ", or his ring is shut");
            foe.discard();
            soul.setGameMode(GameType.CREATIVE);
        }).thenWaitUntil(() -> does.accept(Baraggan.SEATED)).thenExecute(() -> {
            soul.setGameMode(GameType.SURVIVAL);
            soul.moveTo(seat.add(-6.5, 0.0, 0.0));
        }).thenExecuteAfter(3, () -> {
            does.accept(Baraggan.RISES);
            soul.setGameMode(GameType.CREATIVE);
            soul.moveTo(seat.add(-12.0, 0.0, 0.0));
        }).thenWaitUntil(() -> does.accept(Baraggan.SEATED)).thenExecute(() -> {
            helper.assertTrue(strike(his, soul, 60.0F) && strike(his, soul, 60.0F), "seated or rising no blow lands on him");
            does.accept(Baraggan.RISES);
        }).thenExecuteAfter(35, () -> helper.assertFalse(strike(his, soul, 60.0F), "up, he is struck from 12 off"))
                .thenExecuteAfter(60, () -> {
            does.accept(Baraggan.STANDS);
            his.setHealth(his.getMaxHealth());
        }).thenWaitUntil(() -> does.accept(Baraggan.SEATED)).thenSucceed();
    }
}
