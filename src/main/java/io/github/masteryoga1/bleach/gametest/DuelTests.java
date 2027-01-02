package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.DuelCommand;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.github.masteryoga1.bleach.friends.FriendsPage.Act;
import io.github.masteryoga1.bleach.friends.FriendsPage.Dare;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.DuelRecord;
import io.github.masteryoga1.bleach.soul.FieldTrial;
import io.github.masteryoga1.bleach.soul.FieldTrialEvents;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for two players' practice duels ({@link Duel}): who may have one, who harms whom in it, and that it costs nobody anything. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DuelTests {
    private DuelTests() {
    }

    /** One with things of its own, that has been about for a while. */
    private static ServerPlayer worn(GameTestHelper helper, double x, double z) {
        ServerPlayer soul = FriendsTests.soul(helper, x, z);
        soul.getInventory().clearContent();
        soul.getInventory().add(new ItemStack(Items.IRON_SWORD));
        soul.getInventory().add(new ItemStack(Items.APPLE, 7));
        soul.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        soul.setHealth(7.0F);
        soul.getFoodData().setFoodLevel(11);
        soul.giveExperiencePoints(40);
        soul.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 9000));
        SoulLogic.get(soul).setReiryoku(123.0F);
        return soul;
    }

    /** The other tests here may have all the stages for a while. */
    static void free(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        helper.assertTrue(GameStage.DUELS.stream().anyMatch(stage -> !Duel.taken(level, stage)), "no stage is free");
    }

    private static String bag(ServerPlayer soul) {
        return soul.getInventory().save(new ListTag()).toString();
    }

    private static Tag kept(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul).copy();
        // It fills by itself, tick by tick.
        data.setReiryoku(0.0F);
        return SoulData.CODEC.encodeStart(soul.registryAccess().createSerializationContext(NbtOps.INSTANCE), data).getOrThrow();
    }

    private static void strike(ServerPlayer by, ServerPlayer of, float harm) {
        of.invulnerableTime = 0;
        of.hurt(by.damageSources().playerAttack(by), harm);
    }

    /** Two friends duel: only they harm each other, the last blow kills nobody, and both go home with all they came with. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void aDuelCostsNobodyAnything(GameTestHelper helper) {
        ServerPlayer one = worn(helper, 4.5, 4.5), two = worn(helper, 6.5, 4.5), other = FriendsTests.soul(helper, 8.5, 4.5);
        FriendsTests.team(helper, one, two);
        String[] bag = {bag(one), bag(two)};
        Tag[] soul = {kept(one), kept(two)};
        int points = one.totalExperience, levels = one.experienceLevel;
        Vec3 from = one.position();
        DuelRecord before = one.getData(SoulAttachments.DUELS);
        helper.startSequence().thenExecuteAfter(62, () -> {
            helper.assertTrue(Friends.spares(one, two) && !one.canHarmPlayer(two), "friends harm each other as it is");
        }).thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            // It filled by itself while they waited for a stage.
            SoulLogic.get(one).setReiryoku(123.0F);
            helper.assertTrue(DuelCommand.challenge(one, two) && DuelCommand.answer(two, null, true), "no duel came of a yes: " + Duel.refusal(one) + ", " + Duel.refusal(two));
            helper.assertTrue(Duel.of(one) != null && Duel.of(one) == Duel.of(two) && Duel.opposed(one, two) && !Duel.opposed(one, other)
                    && one.level().dimension() == BleachWorlds.DIGITAL_SPACE && two.level() == one.level(), "they are not on one stage");
            helper.assertTrue(one.getHealth() == one.getMaxHealth() && SoulLogic.get(one).reiryoku() == SoulLogic.get(one).maxReiryoku()
                    && !one.hasEffect(MobEffects.NIGHT_VISION) && bag(one).equals(bag[0]), "it does not begin whole and rested, with its own things");
            strike(one, two, 4.0F);
            two.hurt(two.damageSources().fall(), 4.0F);
            helper.assertTrue(two.getHealth() == two.getMaxHealth() && !one.canHarmPlayer(two), "they fight before the count is over");
        }).thenWaitUntil(() -> helper.assertTrue(Duel.of(one) != null && Duel.of(one).running(), "the count goes on")).thenExecute(() -> {
            helper.assertTrue(one.canHarmPlayer(two) && !one.canHarmPlayer(other) && !other.canHarmPlayer(one) && !Friends.spares(one, two), "who harms whom?");
            strike(one, two, 6.0F);
            strike(other, one, 6.0F);
            float left = two.getMaxHealth() * (1.0F - Duel.share(6.0F));
            helper.assertTrue(two.getHealth() < two.getMaxHealth() && two.getHealth() >= left - 0.01F && one.getHealth() == one.getMaxHealth(), "struck they have " + two.getHealth() + " and " + one.getHealth());
            // What they do with their things there does not count.
            one.getInventory().clearContent();
            one.getInventory().add(new ItemStack(Items.DIAMOND_BLOCK, 64));
            two.drop(new ItemStack(Items.APPLE, 7), false);
            one.giveExperiencePoints(500);
            SoulLogic.addStatXp(one, SoulLogic.get(one), Stat.KIDO, 500);
            two.setHealth(two.getMaxHealth());
            strike(one, two, 1000.0F);
            helper.assertTrue(two.getHealth() < two.getMaxHealth() && two.getHealth() >= two.getMaxHealth() * (1.0 - BleachConfig.DUEL_MOST.get())
                    && Duel.of(one) != null, "a mighty blow left " + two.getHealth());
        }).thenExecuteAfter(10, () -> {
            two.setHealth(1.0F);
            strike(one, two, 1000.0F);
            helper.assertTrue(two.isAlive() && Duel.of(one) == null && Duel.isGuest(two), "the last blow");
            helper.assertTrue(one.serverLevel().getEntitiesOfClass(ItemEntity.class, one.getBoundingBox().inflate(40.0)).isEmpty(), "what it threw down lies there still");
            ThrownEnderpearl pearl = new ThrownEnderpearl(one.level(), one);
            helper.assertTrue(!pearl(one, pearl) && pearl(other, pearl), "a pearl takes one into that world");
            strike(two, one, 1000.0F);
            two.hurt(two.damageSources().genericKill(), Float.MAX_VALUE);
            helper.assertTrue(one.getHealth() == one.getMaxHealth() && two.isAlive(), "it goes on after its end");
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one) && !Duel.isGuest(two), "they are not let go")).thenExecute(() -> {
            helper.assertTrue(one.level() == helper.getLevel() && one.position().closerThan(from, 2.0) && two.level() == helper.getLevel(), "home is at " + one.position() + ", not " + from);
            helper.assertTrue(bag(one).equals(bag[0]) && bag(two).equals(bag[1]), "it has " + bag(one) + " and " + bag(two) + ", not " + bag[0]);
            helper.assertTrue(one.getHealth() >= 7.0F && one.getHealth() < 9.0F && one.getFoodData().getFoodLevel() == 11 && one.totalExperience == points
                    && one.experienceLevel == levels && one.hasEffect(MobEffects.NIGHT_VISION), "it is not as it was: " + one.getHealth() + ", " + one.totalExperience);
            helper.assertTrue(SoulLogic.get(one).reiryoku() < 200.0F, "it is rested: " + SoulLogic.get(one).reiryoku());
            DuelRecord record = one.getData(SoulAttachments.DUELS);
            helper.assertTrue(record.won() == before.won() + 1 && record.lost() == before.lost() && two.getData(SoulAttachments.DUELS).lost() == 1, "the record says " + record);
            helper.assertTrue(DangaiTests.earned(one, Milestones.DUEL) && DangaiTests.earned(two, Milestones.DUEL) && DangaiTests.earned(one, Milestones.DUEL_WON)
                    && !DangaiTests.earned(two, Milestones.DUEL_WON), "the advancements");
            // Only the day's lesson is new.
            SoulData taught = SoulLogic.get(one);
            helper.assertTrue(taught.xp(Stat.HAKUDA) + taught.level(Stat.HAKUDA) > 0 && taught.xp(Stat.KIDO) == 0 && taught.level(Stat.KIDO) == 0 && !kept(one).equals(soul[0]), "what it learnt");
            helper.assertTrue(Friends.spares(one, two), "they are friends no more");
        }).thenSucceed();
    }

    /**
     * Many little blows at once take no more of a bar than one as strong as all of them, or whoever has such an art wins; half a
     * second later the next one counts in full. And a Fullbringer's party is not for a friend it duels.
     */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void aFlurryIsOneBlow(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5);
        FriendsTests.team(helper, one, two);
        FullbringArtsTests.parties(helper, one);
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> helper.assertTrue(Duel.begin(one, two), "no duel"))
                .thenWaitUntil(() -> helper.assertTrue(Duel.of(one) != null && Duel.of(one).running(), "the count goes on")).thenExecute(() -> {
            two.setHealth(two.getMaxHealth());
            for (int i = 0; i < 5; i++) {
                strike(one, two, 8.0F);
            }
            QuincyTests.assertNear(helper, two.getHealth(), two.getMaxHealth() * (1.0F - Duel.share(40.0F)), "what five at once leave");
        }).thenExecuteAfter(10, () -> {
            two.setHealth(two.getMaxHealth());
            strike(one, two, 8.0F);
            QuincyTests.assertNear(helper, two.getHealth(), two.getMaxHealth() * (1.0F - Duel.share(8.0F)), "what the next leaves");
            FullbringArtsTests.party(helper, one);
            helper.assertTrue(one.hasEffect(MobEffects.DAMAGE_RESISTANCE) && !two.hasEffect(MobEffects.DAMAGE_RESISTANCE), "its foe is at the party");
            helper.assertTrue(XcutionGame.leave(one) && XcutionGame.leave(two), "they are kept");
        }).thenSucceed();
    }

    /** One who gives up, or is gone from the stage some other way, loses, and has all it had all the same. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void whoeverLeavesLosesOnlyTheDuel(GameTestHelper helper) {
        ServerPlayer one = worn(helper, 4.5, 4.5), two = worn(helper, 6.5, 4.5);
        String[] bag = {bag(one), bag(two)};
        Tag[] soul = {kept(one), kept(two)};
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            helper.assertTrue(Duel.refusal(one) == null && Duel.begin(one, two), "no duel");
            two.getInventory().clearContent();
            // Another way out of that world, in the middle of the count.
            two.teleportTo(helper.getLevel(), one.getX(), helper.absolutePos(BlockPos.ZERO).getY() + 2.0, one.getZ(), 0.0F, 0.0F);
            Vec3 back = helper.absoluteVec(new Vec3(6.5, 2.0, 4.5));
            two.teleportTo(back.x, back.y, back.z);
        }).thenWaitUntil(() -> helper.assertTrue(Duel.of(one) == null && !Duel.isGuest(two), "it is still in one")).thenExecute(() -> {
            helper.assertTrue(bag(two).equals(bag[1]) && kept(two).equals(soul[1]), "gone, it has " + bag(two) + " and " + kept(two));
            helper.assertTrue(two.getData(SoulAttachments.DUELS).lost() == 1 && one.getData(SoulAttachments.DUELS).won() == 1, "who won?");
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one), "the other is not let go")).thenExecute(() -> {
            helper.assertTrue(one.level() == helper.getLevel() && bag(one).equals(bag[0]) && kept(one).equals(soul[0]), "the other has not what it had");
        }).thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            helper.assertTrue(Duel.begin(two, one) && XcutionGame.leave(one) && !Duel.isGuest(one) && Duel.of(two) == null && two.getData(SoulAttachments.DUELS).won() == 1, "let out by a word");
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(two), "it is kept")).thenSucceed();
    }

    /** A note taken of a player outlasts the session, so whoever left the game in a duel has all back as it returns. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theNoteIsSavedWithThePlayer(GameTestHelper helper) {
        ServerPlayer one = worn(helper, 4.5, 4.5), two = worn(helper, 6.5, 4.5);
        String bag = bag(one);
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            helper.assertTrue(Duel.begin(one, two), "no duel");
            CompoundTag saved = one.saveWithoutId(new CompoundTag());
            helper.assertTrue(saved.toString().contains("bleach:before_duel"), "the note is not saved");
            one.getInventory().clearContent();
            one.removeData(SoulAttachments.BEFORE_DUEL);
            one.load(saved);
            helper.assertTrue(Duel.isGuest(one) && XcutionGame.leave(one) && bag(one).equals(bag) && !one.saveWithoutId(new CompoundTag()).toString().contains("bleach:before_duel"),
                    "read again, it has " + bag(one));
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(two), "the other is kept")).thenSucceed();
    }

    /** A soul of any kind comes home as it was, whatever became of it on the stage, and its body with it. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void everyKindOfSoulIsWhatItWas(GameTestHelper helper) {
        ServerPlayer one = worn(helper, 4.5, 4.5), two = worn(helper, 6.5, 4.5);
        List<SoulData> kinds = List.of(QuincyArtsTests.voll(QuincyArtsTests.thirdTier()), GargantaTests.menos(HollowTier.VASTO_LORDE, 3000.0F), GargantaTests.arrancar(),
                XcutionTests.fullbringer(2), ShinigamiTests.substitute(500.0F), ShinigamiTests.soul(SoulState.PLUS, 60.0F));
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            for (SoulData kind : kinds) {
                one.setData(SoulAttachments.SOUL, kind);
                two.setData(SoulAttachments.SOUL, kind.copy());
                SoulEvents.refresh(one);
                SoulEvents.refresh(two);
                // Once for whatever it had released to end.
                through(helper, one, two, () -> { });
                Tag[] soul = {kept(one), kept(two)};
                String bag = bag(one);
                float whole = one.getMaxHealth(), had = one.getHealth();
                double blow = one.getAttributeValue(Attributes.ATTACK_DAMAGE);
                through(helper, one, two, () -> {
                    one.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HOLLOW, 9.0F));
                    SoulEvents.refresh(one);
                    one.getInventory().clearContent();
                    one.hurt(one.damageSources().genericKill(), Float.MAX_VALUE);
                });
                String of = kind.state() + ": ";
                helper.assertTrue(kept(one).equals(soul[0]) && kept(two).equals(soul[1]), of + kept(one) + " was " + soul[0]);
                helper.assertTrue(bag(one).equals(bag) && one.getMaxHealth() == whole && one.getHealth() == had && one.getAttributeValue(Attributes.ATTACK_DAMAGE) == blow
                        && !one.getAbilities().flying, of + one.getHealth() + " of " + one.getMaxHealth() + ", was " + had + " of " + whole);
            }
        }).thenSucceed();
    }

    /** What is easily lost on the way is not: a parrot on a shoulder, a gigai worn or left standing, and a student's gates home. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void nothingIsLostOnTheWay(GameTestHelper helper) {
        ServerPlayer one = worn(helper, 4.5, 4.5), two = worn(helper, 6.5, 4.5);
        CompoundTag parrot = new CompoundTag();
        parrot.putString("id", "minecraft:parrot");
        BodyRecord standing = BodyRecord.gigai(BodyRecord.Place.of(two), 0.0F, 1.0F, false);
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            one.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 500.0F));
            two.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 500.0F));
            SoulLogic.get(one).setBody(BodyRecord.WORN);
            SoulLogic.get(two).setBody(standing);
            one.setOnGround(true);
            helper.assertTrue(one.setEntityOnShoulder(parrot.copy()), "no parrot sits down");
            helper.assertTrue(Duel.begin(one, two), "no duel");
            helper.assertTrue(one.getShoulderEntityLeft().isEmpty() && !SoulForm.inGigai(SoulLogic.get(one)), "it fights with a parrot, or in a gigai");
            Vec3 beside = one.position().add(2.0, 0.0, 0.0);
            helper.assertTrue("held".equals(SoulForm.setDown(one.serverLevel(), one, beside)) && "held".equals(SoulForm.setDown(two.serverLevel(), two, beside)), "a gigai is set down there");
        }).thenWaitUntil(() -> helper.assertTrue(Duel.of(one) != null && Duel.of(one).running(), "the count goes on")).thenExecute(() -> {
            one.setHealth(1.0F);
            strike(two, one, 1000.0F);
            helper.assertTrue(Duel.of(one) == null && one.getData(SoulAttachments.DUELS).lost() == 1, "the last blow is none");
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one) && !Duel.isGuest(two), "they are not let go")).thenExecute(() -> {
            helper.assertTrue(one.getShoulderEntityLeft().equals(parrot), "the parrot is gone: " + one.getShoulderEntityLeft());
            helper.assertTrue(SoulLogic.get(one).body().equals(BodyRecord.WORN) && SoulLogic.get(two).body().kind() == BodyRecord.Kind.GIGAI
                    && SoulLogic.get(two).body().at().equals(standing.at()), "the gigai: " + SoulLogic.get(one).body() + " and " + SoulLogic.get(two).body());
            SoulLogic.get(two).setBody(BodyRecord.NONE);
        }).thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            one.setData(SoulAttachments.SOUL, ShinigamiTests.student(60.0F));
            FieldTrial owed = FieldTrial.NONE.sentOut();
            one.setData(SoulAttachments.FIELD_TRIAL, owed);
            through(helper, one, two, () -> FieldTrialEvents.step(one, one.level().getGameTime()));
            helper.assertTrue(one.getData(SoulAttachments.FIELD_TRIAL).equals(owed), "it is owed " + one.getData(SoulAttachments.FIELD_TRIAL));
            one.setData(SoulAttachments.FIELD_TRIAL, FieldTrial.NONE);
        }).thenSucceed();
    }

    /** Takes these two into a duel and, once this was done there, straight home. */
    private static void through(GameTestHelper helper, ServerPlayer one, ServerPlayer two, Runnable done) {
        helper.assertTrue(Duel.begin(one, two), "no duel");
        done.run();
        helper.assertTrue(XcutionGame.leave(one) && XcutionGame.leave(two) && !Duel.isGuest(one) && !Duel.isGuest(two) && one.level() == helper.getLevel(), "they are kept");
    }

    /** Time runs out, and nobody has won. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aLongDuelIsADraw(GameTestHelper helper) {
        ServerPlayer one = worn(helper, 4.5, 4.5), two = worn(helper, 6.5, 4.5);
        int before = BleachConfig.DUEL_SECONDS.get();
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            BleachConfig.DUEL_SECONDS.set(10);
            helper.assertTrue(Duel.begin(one, two), "no duel");
        }).thenWaitUntil(() -> helper.assertTrue(Duel.of(one) == null, "it goes on")).thenExecute(() -> {
            BleachConfig.DUEL_SECONDS.set(before);
            helper.assertTrue(one.getData(SoulAttachments.DUELS).drawn() == 1 && two.getData(SoulAttachments.DUELS).drawn() == 1, "who won?");
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one) && !Duel.isGuest(two), "they are kept")).thenSucceed();
    }

    /** Who may begin one, and the asking, by the page's buttons. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void aDuelIsAskedFor(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5);
        helper.assertTrue(!DuelCommand.challenge(one, one) && !DuelCommand.answer(two, null, true), "one alone duels");
        two.setGameMode(GameType.CREATIVE);
        helper.assertTrue(!DuelCommand.challenge(one, two) && "watching".equals(Duel.refusal(two)), "one whom nothing hurts duels");
        two.setGameMode(GameType.SURVIVAL);
        one.fallDistance = 9.0F;
        helper.assertTrue("danger".equals(Duel.refusal(one)), "it falls into a duel");
        one.fallDistance = 0.0F;
        helper.setBlock(4, 2, 4, Blocks.WATER);
        helper.assertTrue("unsteady".equals(Duel.refusal(one)), "one duels who could not be set down again where it swims: " + Duel.refusal(one));
        helper.setBlock(4, 2, 4, Blocks.AIR);
        FriendsPage.act(one, Act.DUEL, two.getUUID());
        helper.assertTrue(dare(one, two.getUUID()) == Dare.ASKED && dare(two, one.getUUID()) == Dare.ASKS && FriendsPage.rows(two).getFirst().asks(), "asked, and not said so");
        FriendsPage.act(two, Act.DUEL_NO, one.getUUID());
        helper.assertTrue(dare(one, two.getUUID()) == Dare.NONE && Duel.of(one) == null, "a no left something");
        helper.startSequence().thenWaitUntil(() -> free(helper)).thenExecute(() -> {
            FriendsPage.act(two, Act.DUEL, one.getUUID());
            FriendsPage.act(one, Act.DUEL_YES, two.getUUID());
            helper.assertTrue(Duel.of(one) != null && Duel.opposed(one, two) && "busy".equals(Duel.refusal(one)) && dare(one, two.getUUID()) == Dare.NONE, "a yes began nothing");
            helper.assertTrue(Duel.lost(one, true) && !Duel.lost(one, true), "it cannot give up");
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one) && !Duel.isGuest(two), "they are kept")).thenSucceed();
    }

    /** Whether it is refused that this pearl takes this one to it. */
    private static boolean pearl(ServerPlayer soul, ThrownEnderpearl pearl) {
        return NeoForge.EVENT_BUS.post(new EntityTeleportEvent.EnderPearl(soul, soul.getX(), soul.getY(), soul.getZ(), pearl, 5.0F, new BlockHitResult(soul.position(),
                Direction.UP, soul.blockPosition(), false))).isCanceled();
    }

    private static Dare dare(ServerPlayer viewer, UUID soul) {
        return FriendsPage.rows(viewer).stream().filter(row -> row.soul().equals(soul)).map(FriendsPage.Row::dare).findFirst().orElse(null);
    }
}
