package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Boulder;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.entity.Maw;
import io.github.masteryoga1.bleach.entity.RisenDead;
import io.github.masteryoga1.bleach.quincy.Schrift;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.EmperorsCup;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyForms;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyProgress;
import io.github.masteryoga1.bleach.soul.SchriftEvents;
import io.github.masteryoga1.bleach.soul.SchriftLogic;
import io.github.masteryoga1.bleach.soul.SchriftRecord;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TheLove;
import io.github.masteryoga1.bleach.soul.TheZombie;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/**
 * Tests for a Quincy player's own letter: how it is saved, the emperor's cup that gives it, the key that calls on it, what a
 * call costs and teaches, and what each letter does.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SchriftTests {
    private static final double EPSILON = 0.01;
    /** The ticks after which a player who has just joined can be hurt. */
    static final int LANDED = 62;

    private SchriftTests() {
    }

    // ---- Shared helpers ----

    /** A player whose Vollständig has come, full of reishi, in the world at this spot, looking south. */
    static ServerPlayer quincy(GameTestHelper helper, Vec3 at) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, at);
        become(soul, unlocked());
        return soul;
    }

    /** The same, bearing this letter. */
    static ServerPlayer bearer(GameTestHelper helper, Vec3 at, Schrift letter) {
        ServerPlayer soul = quincy(helper, at);
        SoulData data = SoulLogic.get(soul);
        SchriftLogic.set(data, SchriftLogic.record(data).withLetter(Optional.of(letter)));
        return soul;
    }

    /** A restored Quincy that has trained enough for its full form. */
    static SoulData unlocked() {
        SoulData data = QuincyArtsTests.restored(QuincyArtsTests.thirdTier());
        QuincyProgress quincy = data.quincy();
        data.setQuincy(quincy.withTraining(quincy.training() + QuincyArtsLogic.vollTrainingLeft(data)));
        return data;
    }

    private static void become(ServerPlayer soul, SoulData like) {
        SoulData data = SoulLogic.get(soul);
        SoulLogic.initialize(data);
        SoulLogic.changeState(data, like.state());
        data.setMaxReiryoku(like.maxReiryoku());
        data.setTier(PowerPath.QUINCY, QuincyLogic.tier(like));
        data.setQuincy(like.quincy());
        QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
        soul.setHealth(soul.getMaxHealth());
    }

    /** A creature that neither moves nor dies soon, with 400 health. */
    static Mob foe(GameTestHelper helper, Vec3 at) {
        Mob foe = helper.spawnWithNoFreeWill(EntityType.HUSK, at);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        foe.setHealth(400.0F);
        return foe;
    }

    /** This foe wounds him, whatever wounded him just before. */
    static void wound(LivingEntity foe, ServerPlayer soul, float harm) {
        soul.invulnerableTime = 0;
        soul.hurt(foe.damageSources().mobAttack(foe), harm);
    }

    /** The key of the last line over his hand, or "none". */
    static String said(ServerPlayer soul) {
        var lines = TestPlayers.actionBar(soul);
        return lines.isEmpty() ? "none" : lines.getLast().getContents() instanceof TranslatableContents words ? words.getKey()
                : lines.getLast().getString();
    }

    private static void assertSaid(GameTestHelper helper, ServerPlayer soul, String key) {
        helper.assertTrue(said(soul).equals(key), "he was told " + said(soul) + ", not " + key);
    }

    private static boolean call(ServerPlayer soul) {
        return SchriftEvents.press(soul, SoulLogic.get(soul), soul.level().getGameTime());
    }

    // ---- The record ----

    /** A letter is saved with its soul, one from before there were letters has none, and a bad value spoils only itself. */
    @GameTest(template = "empty")
    public static void aLetterIsSaved(GameTestHelper helper) {
        QuincyProgress plain = unlocked().quincy();
        SchriftRecord borne = new SchriftRecord(Optional.of(Schrift.ANTITHESIS), Map.of(Schrift.ANTITHESIS, 42), 77L, 55L);
        CompoundTag saved = (CompoundTag) QuincyProgress.CODEC.encodeStart(NbtOps.INSTANCE, plain.withSchrift(borne)).getOrThrow();
        QuincyProgress read = QuincyProgress.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.schrift().equals(borne) && read.training() == plain.training(), "read back " + read);
        CompoundTag bad = saved.copy();
        bad.getCompound("schrift").putString("letter", "nonsense");
        SchriftRecord spoiled = QuincyProgress.CODEC.parse(NbtOps.INSTANCE, bad).getOrThrow().schrift();
        helper.assertTrue(spoiled.letter().isEmpty() && spoiled.mastery().equals(borne.mastery()), "a bad letter gave " + spoiled);
        saved.remove("schrift");
        helper.assertTrue(QuincyProgress.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().schrift().equals(SchriftRecord.NONE),
                "an old save has a letter");
        helper.succeed();
    }

    /** Mastery makes a letter stronger and its rest shorter, and never passes its bounds. */
    @GameTest(template = "empty")
    public static void masteryStrengthensALetter(GameTestHelper helper) {
        SoulData data = unlocked();
        SchriftLogic.set(data, SchriftRecord.NONE.withLetter(Optional.of(Schrift.ANTITHESIS)));
        float harm = SchriftLogic.harm(data, 1.0);
        int rest = SchriftLogic.rest(data, Schrift.ANTITHESIS);
        helper.assertTrue(harm == QuincyArtsLogic.boostedFullDamage(data) && rest == Schrift.ANTITHESIS.rest(), "a new letter: " + harm + ", " + rest);
        SchriftLogic.set(data, SchriftLogic.record(data).withMastered(1000));
        helper.assertTrue(SchriftLogic.record(data).mastered() == SchriftRecord.FULL, "mastered " + SchriftLogic.record(data).mastered());
        helper.assertTrue(Math.abs(SchriftLogic.harm(data, 1.0) - harm * 1.5F) < EPSILON
                && SchriftLogic.rest(data, Schrift.ANTITHESIS) == Math.round(rest * 0.75F), "a mastered one is no better");
        helper.succeed();
    }

    // ---- The cup ----

    /** The cup answers only a Quincy whose full form has come. */
    @GameTest(template = "empty")
    public static void theCupKnowsWhoMayDrink(GameTestHelper helper) {
        SoulData shinigami = ShinigamiTests.soul(SoulState.SHINIGAMI, 800.0F);
        assertRefuses(helper, shinigami, "message.bleach.emperors_cup.no_quincy");
        assertRefuses(helper, QuincyArtsTests.thirdTier(), "message.bleach.emperors_cup.not_yet");
        assertRefuses(helper, QuincyArtsTests.restored(QuincyArtsTests.thirdTier()), "message.bleach.emperors_cup.not_yet");
        assertRefuses(helper, unlocked(), null);
        helper.succeed();
    }

    private static void assertRefuses(GameTestHelper helper, SoulData data, String key) {
        String refusal = SchriftLogic.cupRefusal(data);
        helper.assertTrue(Objects.equals(refusal, key), "the cup says " + refusal + ", not " + key);
    }

    /** Used, it shows a letter; used while sneaking, it gives that one, once; and the next only after the days it takes to settle. */
    @GameTest(template = "field")
    public static void aLetterIsDrunkFromTheCup(GameTestHelper helper) {
        BlockPos cup = new BlockPos(8, 2, 8);
        helper.setBlock(cup, ModBlocks.EMPERORS_CUP.get());
        ServerPlayer soul = quincy(helper, new Vec3(8.5, 2.0, 6.5));
        SoulData data = SoulLogic.get(soul);
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 3));
        helper.runAfterDelay(2, () -> {
            soul.setShiftKeyDown(true);
            use(helper, soul, cup);
            helper.assertTrue(SchriftLogic.letter(data).isEmpty(), "it drank what it had not seen");
            soul.setShiftKeyDown(false);
            use(helper, soul, cup);
            assertSaid(helper, soul, "message.bleach.emperors_cup.drink");
            for (int i = 0; i < SchriftLogic.offered().size() - 1; i++) {
                use(helper, soul, cup);
            }
            helper.assertTrue(SchriftLogic.letter(data).isEmpty() && !DangaiTests.earned(soul, "schrift"), "looking gave a letter");
            soul.setShiftKeyDown(true);
            use(helper, soul, cup);
            helper.assertTrue(SchriftLogic.letter(data).isPresent() && DangaiTests.earned(soul, "schrift"), "drinking gave none");
            helper.assertTrue(soul.getMainHandItem().getCount() == 3, "the stone in the hand was laid");
            use(helper, soul, cup);
            assertSaid(helper, soul, "message.bleach.emperors_cup.borne");
            long now = helper.getLevel().getGameTime(), days = BleachConfig.get(BleachConfig.SCHRIFT_CHANGE_DAYS);
            helper.assertTrue(SchriftLogic.settles(data, now) == days * Level.TICKS_PER_DAY
                    && SchriftLogic.settles(data, now + days * Level.TICKS_PER_DAY) == 0L, "it settles in " + SchriftLogic.settles(data, now));
            helper.succeed();
        });
    }

    private static void use(GameTestHelper helper, ServerPlayer soul, BlockPos relative) {
        BlockPos at = helper.absolutePos(relative);
        soul.gameMode.useItemOn(soul, soul.level(), soul.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(at.getCenter(), Direction.NORTH, at, false));
    }

    // ---- The key ----

    /** The advanced art key is a Quincy's letter's, but one trained as a Shinigami too must hold the Cross for it. */
    @GameTest(template = "field")
    public static void theKeyCallsOnTheLetter(GameTestHelper helper) {
        ServerPlayer soul = quincy(helper, new Vec3(8.5, 2.0, 8.5));
        SoulData data = SoulLogic.get(soul);
        helper.runAfterDelay(2, () -> {
            AdvancedArt.onKey(soul);
            assertSaid(helper, soul, "message.bleach.schrift.none");
            SchriftLogic.set(data, SchriftLogic.record(data).withLetter(Optional.of(Schrift.ANTITHESIS)));
            AdvancedArt.onKey(soul);
            assertSaid(helper, soul, "message.bleach.antithesis.nobody");
            SoulLogic.changeState(data, SoulState.SHINIGAMI);
            helper.assertTrue(ShinigamiLogic.hasShinigamiPower(data) && QuincyLogic.isAwakened(data), "no hybrid");
            soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
            AdvancedArt.onKey(soul);
            assertSaid(helper, soul, "message.bleach.advanced_art.hands");
            soul.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.QUINCY_CROSS.get()));
            AdvancedArt.onKey(soul);
            helper.assertTrue(said(soul).startsWith("message.bleach.antithesis") || said(soul).startsWith("message.bleach.schrift"),
                    "with the Cross he was told " + said(soul));
            helper.succeed();
        });
    }

    /** A call takes reishi, teaches, and lets the letter rest; one that did nothing is free. The last lesson is told. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aCallIsPaidFor(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.ANTITHESIS);
        SoulData data = SoulLogic.get(soul);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 9.5));
        helper.runAfterDelay(LANDED, () -> {
            float full = QuincyLogic.reishi(data);
            helper.assertTrue(!call(soul) && QuincyLogic.reishi(data) == full && SchriftLogic.record(data).readyAt() == 0L,
                    "a call that did nothing was paid for");
            SchriftLogic.set(data, SchriftLogic.record(data).withMastered(SchriftRecord.FULL - 1));
            wound(foe, soul, 6.0F);
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            helper.assertTrue(Math.abs(full - QuincyLogic.reishi(data) - SchriftLogic.cost(data, Schrift.ANTITHESIS)) < EPSILON,
                    "it took " + (full - QuincyLogic.reishi(data)));
            helper.assertTrue(SchriftLogic.record(data).mastered() == SchriftRecord.FULL
                    && DangaiTests.earned(soul, "schrift_called") && DangaiTests.earned(soul, "schrift_mastered"), "nothing was learnt");
            wound(foe, soul, 6.0F);
            helper.assertFalse(call(soul), "it answered again at once");
            assertSaid(helper, soul, "message.bleach.schrift.rests");
            SchriftLogic.set(data, SchriftLogic.record(data).withReadyAt(0L));
            QuincyLogic.setReishi(data, 0.0F);
            helper.assertFalse(call(soul), "it answered for nothing");
            assertSaid(helper, soul, "message.bleach.schrift.reishi");
            helper.succeed();
        });
    }

    // ---- "A", The Antithesis ----

    /** His wounds close and open in the one he looks at, as great a share of its life. Another that wounded him keeps none of it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theAntithesisTurnsWounds(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.ANTITHESIS);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 9.5)), other = foe(helper, new Vec3(12.5, 2.0, 4.5));
        helper.runAfterDelay(LANDED, () -> {
            wound(foe, soul, 8.0F);
            wound(other, soul, 4.0F);
            float hurt = soul.getMaxHealth() - soul.getHealth();
            QuincyArtsTests.face(soul, foe.getEyePosition());
            helper.assertTrue(hurt > 0.0F && call(soul), "it did not answer: " + said(soul));
            helper.assertTrue(foe.getHealth() < 400.0F && other.getHealth() == 400.0F, "the foes have " + foe.getHealth() + " and " + other.getHealth());
            float left = soul.getMaxHealth() - soul.getHealth();
            helper.assertTrue(left > 0.0F && left < hurt, "he was hurt " + hurt + " and is hurt " + left);
            helper.succeed();
        });
    }

    /** A foe that nothing can harm just now takes no wounds, so he keeps them, and the call is not spent: a moment later it works. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theAntithesisIsNotSpentOnOneNothingHarms(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.ANTITHESIS);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 9.5));
        helper.runAfterDelay(LANDED, () -> {
            wound(foe, soul, 8.0F);
            float left = soul.getHealth();
            QuincyArtsTests.face(soul, foe.getEyePosition());
            foe.setInvulnerable(true);
            helper.assertTrue(!call(soul) && soul.getHealth() == left, "it is healed to " + soul.getHealth() + " though the foe took nothing");
            assertSaid(helper, soul, "message.bleach.antithesis.refused");
            foe.setInvulnerable(false);
            helper.assertTrue(call(soul) && soul.getHealth() > left && foe.getHealth() < 400.0F, "later it did not answer: " + said(soul));
            helper.succeed();
        });
    }

    /** In Vollständig it turns the wounds of all who gave him any, wherever he looks. One too old is forgotten. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void inFullFormItTurnsAll(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.ANTITHESIS);
        SoulData data = SoulLogic.get(soul);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 9.5)), other = foe(helper, new Vec3(12.5, 2.0, 4.5));
        int remembers = (int) (BleachConfig.get(BleachConfig.ANTITHESIS_REMEMBERS_SECONDS) * 20.0);
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            wound(foe, soul, 6.0F);
            wound(other, soul, 6.0F);
            QuincyArtsTests.voll(data);
            QuincyArtsTests.face(soul, soul.getEyePosition().add(0.0, 0.0, -5.0));
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            helper.assertTrue(foe.getHealth() < 400.0F && other.getHealth() < 400.0F, "the foes have " + foe.getHealth() + " and " + other.getHealth());
            QuincyArtsTests.forms(data, QuincyForms.NONE);
            SchriftLogic.set(data, SchriftLogic.record(data).withReadyAt(0L));
            QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
            wound(foe, soul, 2.0F);
        }).thenExecuteAfter(remembers + 5, () -> {
            helper.assertFalse(call(soul), "it turned a wound of " + (remembers + 5) + " ticks ago");
            assertSaid(helper, soul, "message.bleach.antithesis.nobody");
        }).thenSucceed();
    }

    // ---- "W", The Wind ----

    /** Neither a blow nor an arrow reaches him while it is about him; harm that no creature does him still does, and so do blows after it. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theWindTurnsAll(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.WIND);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 7.5));
        Arrow[] shot = new Arrow[1];
        int lasts = (int) (BleachConfig.get(BleachConfig.WIND_SECONDS) * 20.0);
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            wound(foe, soul, 6.0F);
            helper.assertTrue(soul.getHealth() == soul.getMaxHealth() && foe.getHealth() == 400.0F, "a blow went home");
            shot[0] = shoot(foe, soul);
        }).thenExecuteAfter(10, () -> {
            helper.assertTrue(soul.getHealth() == soul.getMaxHealth() && soul.getArrowCount() == 0, "an arrow went home");
            helper.assertTrue(!shot[0].isRemoved() && shot[0].getOwner() == foe, "the arrow is gone, or his");
            soul.hurt(soul.damageSources().magic(), 1.0F);
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth(), "it kept off what no creature did");
            soul.setHealth(soul.getMaxHealth());
        }).thenExecuteAfter(lasts, () -> {
            wound(foe, soul, 6.0F);
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth(), "it never ends");
        }).thenSucceed();
    }

    /** In Vollständig a blow and an arrow go back to who sent them, and two who both have it do not send one to and fro for ever. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void inFullFormTheWindSendsBack(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.WIND), other = bearer(helper, new Vec3(11.5, 2.0, 4.5), Schrift.WIND);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 8.5));
        float[] left = new float[1];
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            for (ServerPlayer each : List.of(soul, other)) {
                helper.assertTrue(call(each), "it did not answer: " + said(each));
                QuincyArtsTests.voll(SoulLogic.get(each));
            }
            wound(foe, soul, 6.0F);
            left[0] = foe.getHealth();
            helper.assertTrue(left[0] < 400.0F && soul.getHealth() == soul.getMaxHealth(), "the foe has " + left[0]);
            wound(other, soul, 6.0F);
            helper.assertTrue(soul.getHealth() == soul.getMaxHealth(), "the other's blow went home");
            foe.invulnerableTime = 0;
            // The form is on its record only, so a tick ends it: what comes is put to him at once.
            Arrow shot = shoot(foe, soul);
            Vec3 way = shot.getDeltaMovement();
            helper.assertTrue(NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(shot, new EntityHitResult(soul))).isCanceled()
                    && shot.getOwner() == soul && shot.getDeltaMovement().dot(way) < 0.0, "the arrow flies on " + shot.getDeltaMovement());
        }).thenSucceed();
    }

    /** What is more than a shot to its owner stays its owner's in Vollständig too, and what would only come again is gone. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theWindGivesNothingAway(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 4.5), Schrift.WIND);
        ServerLevel level = helper.getLevel();
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 8.5));
        helper.runAfterDelay(LANDED, () -> {
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            QuincyArtsTests.voll(SoulLogic.get(soul));
            Projectile trident = new ThrownTrident(level, foe, new ItemStack(Items.TRIDENT)), pearl = new ThrownEnderpearl(level, foe),
                    bullet = new ShulkerBullet(level, foe, soul, Direction.Axis.Y);
            for (Projectile shot : List.of(trident, pearl, bullet)) {
                shot.setDeltaMovement(0.0, 0.0, -1.0);
                helper.assertTrue(NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(shot, new EntityHitResult(soul))).isCanceled(),
                        shot + " went home");
            }
            helper.assertTrue(trident.getOwner() == foe && pearl.getOwner() == foe && bullet.isRemoved(), "they are "
                    + trident.getOwner() + "'s and " + pearl.getOwner() + "'s, and the bullet is gone: " + bullet.isRemoved());
            Arrow arrow = shoot(foe, soul);
            NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(arrow, new EntityHitResult(soul)));
            helper.assertTrue(arrow.getOwner() == soul && arrow.pickup == AbstractArrow.Pickup.DISALLOWED, "the arrow may be picked up: " + arrow.pickup);
            helper.succeed();
        });
    }

    /** Under a low roof the boulder is thrown from below it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aBoulderIsThrownUnderARoof(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 3.5), Schrift.POWER);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 9.5));
        BlockPos.betweenClosed(new BlockPos(6, 4, 1), new BlockPos(10, 4, 11)).forEach(at -> helper.setBlock(at, Blocks.STONE));
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            QuincyArtsTests.face(soul, foe.getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
        }).thenWaitUntil(() -> helper.assertTrue(foe.getHealth() < 400.0F, "it did not land on the foe")).thenSucceed();
    }

    /** An arrow of this foe's at him. */
    private static Arrow shoot(LivingEntity foe, ServerPlayer soul) {
        Arrow shot = new Arrow(foe.level(), foe, new ItemStack(Items.ARROW), null);
        shot.setPos(foe.getEyePosition());
        Vec3 way = soul.getBoundingBox().getCenter().subtract(shot.position());
        shot.shoot(way.x, way.y, way.z, 1.2F, 0.0F);
        foe.level().addFreshEntity(shot);
        return shot;
    }

    /** His own arrow, loosed past a foe, winds its way to it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void hisArrowsWindToAFoe(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 3.5), Schrift.WIND);
        Mob foe = foe(helper, new Vec3(11.5, 2.0, 11.5));
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            HeiligPfeil.launch(helper.getLevel(), soul, soul.getEyePosition(), new Vec3(0.0, 0.05, 1.0), 1.0F, 10.0F, 0, 1.2F, 0.0F);
        }).thenWaitUntil(() -> helper.assertTrue(foe.getHealth() < 400.0F, "it flew by")).thenSucceed();
    }

    // ---- "P", The Power ----

    /** A boulder comes up out of the ground, which stays whole, and falls on whoever he looks at. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void thePowerThrowsABoulder(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 3.5), Schrift.POWER);
        SoulData data = SoulLogic.get(soul);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 11.5)), far = foe(helper, new Vec3(2.5, 2.0, 3.5));
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            QuincyArtsTests.face(soul, foe.getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            List<Boulder> out = boulders(helper, soul);
            helper.assertTrue(out.size() == 1 && out.getFirst().ground().is(Blocks.STONE), "there are " + out);
        }).thenWaitUntil(() -> helper.assertTrue(foe.getHealth() < 400.0F, "it did not land")).thenExecute(() -> {
            float harm = SchriftLogic.harm(data, BleachConfig.get(BleachConfig.POWER_SHARE));
            helper.assertTrue(400.0F - foe.getHealth() > harm * 0.3F && 400.0F - foe.getHealth() < harm * 1.05F && far.getHealth() == 400.0F,
                    "of " + harm + " it did " + (400.0F - foe.getHealth()) + ", and " + (400.0F - far.getHealth()) + " far off");
            helper.assertTrue(boulders(helper, soul).isEmpty(), "it is still there");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(8, 1, 4));
        }).thenSucceed();
    }

    /** His own blows land harder. In Vollständig he tears out three. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void thePowerIsInHisBlows(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 3.5), Schrift.POWER);
        SoulData data = SoulLogic.get(soul);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 5.5)), other = foe(helper, new Vec3(10.5, 2.0, 5.5));
        helper.runAfterDelay(LANDED, () -> {
            foe.hurt(soul.damageSources().playerAttack(soul), 10.0F);
            SchriftRecord record = SchriftLogic.record(data);
            SchriftLogic.set(data, record.withLetter(Optional.empty()));
            other.hurt(soul.damageSources().playerAttack(soul), 10.0F);
            float with = 400.0F - foe.getHealth(), without = 400.0F - other.getHealth();
            helper.assertTrue(with > without * 1.2F, "his blow does " + with + ", and " + without + " without the letter");
            SchriftLogic.set(data, record);
            QuincyArtsTests.voll(data);
            helper.assertTrue(call(soul) && boulders(helper, soul).size() == 3, "he throws " + boulders(helper, soul).size());
            helper.succeed();
        });
    }

    private static List<Boulder> boulders(GameTestHelper helper, ServerPlayer soul) {
        return helper.getLevel().getEntitiesOfClass(Boulder.class, soul.getBoundingBox().inflate(12.0));
    }

    // ---- "G", The Glutton ----

    /** The mouth bites the first it meets, which feeds and mends him, and comes home. In Vollständig it bites all in its way. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theGluttonBites(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.GLUTTON);
        SoulData data = SoulLogic.get(soul);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 8.5)), behind = foe(helper, new Vec3(8.5, 2.0, 11.5));
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            soul.setHealth(4.0F);
            soul.getFoodData().setFoodLevel(6);
            QuincyArtsTests.face(soul, foe.getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
        }).thenExecuteAfter(30, () -> {
            float bitten = 400.0F - foe.getHealth();
            helper.assertTrue(bitten > 0.0F && behind.getHealth() == 400.0F, "it bit off " + bitten + ", and " + (400.0F - behind.getHealth()) + " behind");
            helper.assertTrue(soul.getHealth() > 4.0F && soul.getFoodData().getFoodLevel() > 6 && !soul.hasEffect(MobEffects.DAMAGE_BOOST),
                    "he has " + soul.getHealth() + " and " + soul.getFoodData().getFoodLevel());
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(Maw.class, soul.getBoundingBox().inflate(16.0)).isEmpty(), "it is still out");
            SchriftLogic.set(data, SchriftLogic.record(data).withReadyAt(0L));
            QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
            QuincyArtsTests.voll(data);
            helper.assertTrue(call(soul), "it did not answer again: " + said(soul));
        }).thenExecuteAfter(30, () -> helper.assertTrue(behind.getHealth() < 400.0F, "the great maw stopped at the first")).thenSucceed();
    }

    /** Whoever it eats whole gives him strength, and the letter is ready sooner. A wall stops it. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theGluttonEatsWhole(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.GLUTTON);
        SoulData data = SoulLogic.get(soul);
        Mob walled = foe(helper, new Vec3(8.5, 2.0, 9.5)), foe = foe(helper, new Vec3(12.5, 2.0, 2.5));
        foe.setHealth(1.0F);
        BlockPos.betweenClosed(new BlockPos(6, 2, 6), new BlockPos(10, 5, 6)).forEach(at -> helper.setBlock(at, Blocks.STONE));
        long[] called = new long[1];
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            QuincyArtsTests.face(soul, walled.getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
        }).thenExecuteAfter(30, () -> {
            helper.assertTrue(walled.getHealth() == 400.0F, "it bit through the wall");
            SchriftLogic.set(data, SchriftLogic.record(data).withReadyAt(0L));
            QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
            QuincyArtsTests.face(soul, foe.getEyePosition());
            called[0] = helper.getLevel().getGameTime();
            helper.assertTrue(call(soul), "it did not answer again: " + said(soul));
        }).thenExecuteAfter(10, () -> {
            helper.assertTrue(foe.isDeadOrDying() && soul.hasEffect(MobEffects.DAMAGE_BOOST), "it was not eaten");
            long rests = SchriftLogic.record(data).readyAt() - called[0];
            helper.assertTrue(rests < SchriftLogic.rest(data, Schrift.GLUTTON) * 0.8, "it still rests " + rests);
        }).thenSucceed();
    }

    // ---- "Z", The Zombie ----

    /** Whoever dies with his blood on it gets up again as it was, and fights for him; whoever dies without stays dead. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theZombieRaisesTheDead(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.ZOMBIE);
        ServerLevel level = helper.getLevel();
        Mob wetted = foe(helper, new Vec3(8.5, 2.0, 7.5)), behind = foe(helper, new Vec3(8.5, 2.0, 0.6)), foe = foe(helper, new Vec3(8.5, 2.0, 13.5));
        wetted.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            QuincyArtsTests.face(soul, wetted.getEyePosition());
            float had = soul.getHealth();
            helper.assertTrue(call(soul) && soul.getHealth() < had, "it did not answer: " + said(soul));
            helper.assertTrue(wetted.getHealth() < 400.0F && behind.getHealth() == 400.0F && foe.getHealth() == 400.0F, "it wetted the wrong ones");
            behind.kill();
            wetted.kill();
            List<RisenDead> his = TheZombie.his(level, soul);
            helper.assertTrue(his.size() == 1 && his.getFirst().was() == EntityType.HUSK, "there rose " + his);
        }).thenWaitUntil(() -> helper.assertTrue(foe.getHealth() < 400.0F, "it does not fight")).thenExecute(() -> {
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
            TheZombie.his(level, soul).getFirst().writeSpawnData(buffer);
            RisenDead told = new RisenDead(ModEntities.RISEN_DEAD.get(), level);
            told.readSpawnData(buffer);
            LivingEntity picture = told.picture();
            helper.assertTrue(buffer.readableBytes() == 0 && picture instanceof Husk && picture.isAlive()
                    && picture.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "a client sees " + picture);
        }).thenSucceed();
    }

    /** He has no more than so many, the oldest making room; they go with him; and with nobody near there is no blood to pay. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theRisenAreCounted(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.ZOMBIE);
        ServerLevel level = helper.getLevel();
        int most = BleachConfig.get(BleachConfig.ZOMBIE_MOST);
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            helper.assertTrue(!call(soul) && soul.getHealth() == soul.getMaxHealth(), "it bled for nobody");
            assertSaid(helper, soul, "message.bleach.zombie.nobody");
            List<Mob> foes = new ArrayList<>();
            for (int i = 0; i < most + 1; i++) {
                foes.add(foe(helper, new Vec3(7.0 + i, 2.0, 6.5)));
            }
            QuincyArtsTests.face(soul, foes.get(1).getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            foes.forEach(Mob::kill);
            helper.assertTrue(TheZombie.his(level, soul).size() == most, "he has " + TheZombie.his(level, soul).size());
            soul.setHealth(0.0F);
        }).thenExecuteAfter(3, () -> helper.assertTrue(level.getEntitiesOfClass(RisenDead.class, new AABB(helper.absolutePos(new BlockPos(8, 2, 8))).inflate(9.0)).isEmpty(),
                "they are left without him")).thenSucceed();
    }

    /** One gets up as large as it was; what never was alive does not, nor stays any up without the letter. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theRisenAreAsLargeAsTheyWere(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.ZOMBIE);
        ServerLevel level = helper.getLevel();
        SoulData data = SoulLogic.get(soul);
        Slime slime = helper.spawnWithNoFreeWill(EntityType.SLIME, new Vec3(8.5, 2.0, 6.5));
        slime.setSize(3, true);
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            helper.assertTrue(EntityType.WITHER.is(BleachTags.STAYS_DEAD) && ModEntities.LEFT_BODY.get().is(BleachTags.STAYS_DEAD), "those get up too");
            QuincyArtsTests.face(soul, slime.getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            if (slime.isAlive()) {
                slime.kill();
            }
            List<RisenDead> his = TheZombie.his(level, soul);
            helper.assertTrue(his.size() == 1 && Math.abs(his.getFirst().getBbWidth() - slime.getBbWidth()) < EPSILON,
                    "there rose " + his + " as wide as " + (his.isEmpty() ? 0.0F : his.getFirst().getBbWidth()));
            SchriftLogic.set(data, SchriftLogic.record(data).withLetter(Optional.of(Schrift.WIND)));
        }).thenExecuteAfter(3, () -> helper.assertTrue(TheZombie.his(level, soul).isEmpty(), "it stays up without the letter")).thenSucceed();
    }

    // ---- "L", The Love ----

    /** The first the heart meets falls in love with him: it goes for his foes, does him no harm, and a blow of his ends it. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theLoveTurnsAFoe(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.LOVE);
        SoulData data = SoulLogic.get(soul);
        Mob loving = foe(helper, new Vec3(8.5, 2.0, 7.5)), foe = foe(helper, new Vec3(8.5, 2.0, 9.0));
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            QuincyArtsTests.face(soul, soul.getEyePosition().add(0.0, 4.0, 0.5));
            helper.assertTrue(!call(soul), "it met somebody in the sky");
            assertSaid(helper, soul, "message.bleach.love.nobody");
            loving.setTarget(soul);
            QuincyArtsTests.face(soul, loving.getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            helper.assertTrue(loving.getHealth() < 400.0F && foe.getHealth() == 400.0F, "it struck the wrong ones");
            helper.assertTrue(TheLove.his(soul).equals(List.of(loving)) && loving.getTarget() == null, "in love are " + TheLove.his(soul));
            loving.setTarget(soul);
            helper.assertTrue(loving.getTarget() == null, "it hunts him");
            wound(loving, soul, 6.0F);
            helper.assertTrue(soul.getHealth() == soul.getMaxHealth(), "it harmed him");
        }).thenWaitUntil(() -> helper.assertTrue(foe.getHealth() < 400.0F, "it does not fight for him")).thenExecute(() -> {
            helper.assertTrue(loving.getHealth() > 300.0F && TheLove.his(soul).contains(loving), "it is over already");
            float had = loving.getHealth();
            loving.invulnerableTime = 0;
            soul.attack(foe);
            loving.hurt(soul.damageSources().playerAttack(soul), 5.0F);
            helper.assertTrue(TheLove.his(soul).contains(loving) && loving.getHealth() == had, "the sweep of a blow at another ended it");
            soul.attack(loving);
            helper.assertTrue(TheLove.his(soul).isEmpty() && loving.getHealth() < had, "he struck it, and it still loves him");
            loving.setTarget(soul);
            helper.assertTrue(loving.getTarget() == soul, "it may not hunt him any more");
            wound(loving, soul, 6.0F);
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth(), "it still cannot harm him");
            // It got over him just now, and does not fall for him again.
            SchriftLogic.set(data, SchriftLogic.record(data).withReadyAt(0L));
            QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
            helper.assertTrue(call(soul) && TheLove.his(soul).isEmpty(), "it fell for him again at once: " + said(soul));
        }).thenSucceed();
    }

    /** In Vollständig all it meets fall for him, but no more than so many; and none loves who has another letter now. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theLoveHasItsBounds(GameTestHelper helper) {
        ServerPlayer soul = bearer(helper, new Vec3(8.5, 2.0, 2.5), Schrift.LOVE);
        SoulData data = SoulLogic.get(soul);
        int most = BleachConfig.get(BleachConfig.LOVE_MOST) * 2;
        List<Mob> foes = new ArrayList<>();
        for (int i = 0; i < most + 1; i++) {
            foes.add(foe(helper, new Vec3(8.5, 2.0, 5.0 + i * 1.5)));
        }
        helper.startSequence().thenExecuteAfter(LANDED, () -> {
            QuincyArtsTests.voll(data);
            QuincyArtsTests.face(soul, foes.getLast().getEyePosition());
            helper.assertTrue(call(soul), "it did not answer: " + said(soul));
            helper.assertTrue(foes.stream().allMatch(each -> each.getHealth() < 400.0F), "it did not meet them all");
            helper.assertTrue(TheLove.his(soul).size() == most, "in love are " + TheLove.his(soul).size());
            helper.assertTrue(QuincyArtsLogic.letterOf(QuincyArtsLogic.quincyLook(data)) == Schrift.LOVE, "his wings do not show it");
            SchriftLogic.set(data, SchriftLogic.record(data).withLetter(Optional.of(Schrift.WIND)));
        }).thenExecuteAfter(2, () -> helper.assertTrue(TheLove.his(soul).isEmpty(), "they still love him")).thenSucceed();
    }

    // ---- The city ----

    /** A city from before there was a cup gets one, on its stand. */
    @GameTest(template = "empty", batch = "emperorsCup")
    public static void anOldCityGetsItsCup(GameTestHelper helper) {
        ServerLevel city = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        BlockPos cup = SilbernPlan.CUP;
        city.getChunk(cup);
        city.removeBlock(cup, false);
        city.removeBlock(cup.below(), false);
        EmperorsCup.stand(city);
        helper.assertTrue(city.getBlockState(cup).is(ModBlocks.EMPERORS_CUP.get())
                && city.getBlockState(cup.below()).is(ModBlocks.SILBERN_PILLAR.get()), "no cup was put up");
        helper.succeed();
    }
}
