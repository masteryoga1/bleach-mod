package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Yhwach;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import io.github.masteryoga1.bleach.world.WahrweltPlan;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Yhwach. What he shares with the other Sternritter is {@link SternritterTests}'. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class YhwachTests {
    private static final Vec3 HERE = new Vec3(7.5, 2.0, 3.5), BEFORE = new Vec3(7.5, 2.0, 7.5);
    private static final int THEN = TogabitoTests.HURTABLE;

    private YhwachTests() {
    }

    private static Yhwach king(GameTestHelper helper) {
        return SternritterTests.knight(helper, ModEntities.YHWACH.get(), HERE);
    }

    private static boolean struck(Yhwach king, Player by, float amount) {
        king.invulnerableTime = 0;
        return king.hurt(king.damageSources().playerAttack(by), amount);
    }

    private static boolean by(ServerPlayer soul, ResourceKey<DamageType> type) {
        DamageSource last = soul.getLastDamageSource();
        return last != null && last.is(type);
    }

    /** While Haschwalth bears his power he sleeps, and nothing harms him; when he is felled the empire marches on nobody. */
    @GameTest(template = "field", batch = "yhwach_1", timeoutTicks = 200)
    public static void heSleepsAndNothingHarmsHim(GameTestHelper helper) {
        Yhwach king = king(helper);
        ServerPlayer soul = SternritterTests.hardy(helper, BEFORE);
        helper.runAtTickTime(THEN, () -> {
            king.setHealth(100.0F);
            king.setAsleep(true);
            helper.assertTrue(king.getHealth() == king.getMaxHealth() && !struck(king, soul, 50.0F) && !king.hunts(soul) && !king.canAttack(soul),
                    "asleep he can be harmed, or hunts");
            king.setAsleep(false);
            helper.assertTrue(struck(king, soul, 50.0F) && king.getHealth() < king.getMaxHealth() && king.hunts(soul), "awake he cannot be harmed");
            MinecraftServer server = helper.getLevel().getServer();
            BossLedger ledger = BossLedger.get(server);
            helper.assertTrue(SternritterKeeper.stands(server, "yhwach") && !WandenreichComing.leaderless(server), "nobody felled him, and he is gone");
            ledger.markAway("yhwach", BossLedger.now(server), 3, List.of());
            boolean leaderless = WandenreichComing.leaderless(server);
            ledger.reset("yhwach");
            helper.assertTrue(leaderless && !WandenreichComing.leaderless(server), "the empire marches with no emperor");
            helper.assertTrue(WahrweltPlan.THRONE_HALL.holds(WahrweltPlan.THRONE_HALL.post()) && WahrweltPlan.THRONE_HALL.holds(WahrweltPlan.SEAT)
                    && !WahrweltPlan.THRONE_HALL.holds(WahrweltPlan.SCALES.post()), "his seat is not in his hall");
            helper.succeed();
        });
    }

    /** Felled he rewrites it, twice, and falls the third time; whoever fought him grows by it, once. */
    @GameTest(template = "field", batch = "yhwach_2", timeoutTicks = 400)
    public static void heRewritesHisDeathTwice(GameTestHelper helper) {
        Yhwach king = king(helper);
        ServerPlayer soul = SternritterTests.hardy(helper, BEFORE);
        for (int i = 0; i < Yhwach.REWRITTEN; i++) {
            int times = i + 1;
            helper.runAtTickTime(THEN + i * 70, () -> {
                king.setNoAi(false);
                struck(king, soul, 1.0F);
                king.setNoAi(true);
                king.begin(Yhwach.CUT);
                struck(king, soul, 100_000.0F);
                helper.assertTrue(king.isAlive() && king.released() && king.art() == Yhwach.REWRITES && king.rewritten() == times && !struck(king, soul, 50.0F),
                        "felled " + times + " times he does " + king.art() + ", alive: " + king.isAlive());
                CompoundTag saved = new CompoundTag();
                king.saveWithoutId(saved);
                Yhwach loaded = ModEntities.YHWACH.get().create(helper.getLevel());
                loaded.load(saved);
                helper.assertTrue(loaded.rewritten() == times && loaded.getHealth() > loaded.getMaxHealth() * 0.25F, "put away as he rewrote it he has " + loaded.getHealth());
                king.setNoAi(false);
            });
            helper.runAtTickTime(THEN + i * 70 + 50, () -> helper.assertTrue(king.getHealth() > king.getMaxHealth() * 0.25F
                    && king.getHealth() < king.getMaxHealth() * 0.45F, "he stands there with " + king.getHealth()));
        }
        helper.runAtTickTime(THEN + 140, () -> {
            SoulData data = SoulLogic.get(soul);
            float most = data.maxReiryoku();
            king.begin(Yhwach.CUT);
            struck(king, soul, 100_000.0F);
            helper.assertTrue(!king.isAlive() && DangaiTests.earned(soul, "yhwach") && data.maxReiryoku() > most * 1.15F,
                    "he does not fall for good, or nothing comes of it: " + most + " to " + data.maxReiryoku());
            helper.succeed();
        });
    }

    /** With still silver in him he sees nothing, and death is death; before he opens his eyes it only falls to the ground. */
    @GameTest(template = "field", batch = "yhwach_3", timeoutTicks = 200)
    public static void stillSilverShutsHisEyes(GameTestHelper helper) {
        Yhwach king = king(helper);
        ServerPlayer soul = SternritterTests.hardy(helper, BEFORE);
        helper.runAtTickTime(THEN, () -> {
            helper.assertTrue(!king.pierce(soul), "it shuts eyes that are not open");
            king.setReleased(true);
            Vec3 before = king.position();
            soul.lookAt(EntityAnchorArgument.Anchor.EYES, king.getBoundingBox().getCenter());
            float had = king.getHealth();
            helper.assertTrue(king.sees() && !struck(king, soul, 40.0F) && king.getHealth() == had && king.art() == Yhwach.CUT
                    && king.position().distanceTo(before) > 2.0, "he did not see the blow coming, at " + king.position() + ", with " + king.art());
            helper.assertTrue(struck(king, soul, 40.0F) && king.getHealth() < had, "he sees blows as he strikes");
            king.begin(null);
            king.moveTo(before);
            soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STILL_SILVER.get(), 2));
            soul.lookAt(EntityAnchorArgument.Anchor.EYES, king.getBoundingBox().getCenter());
            ModItems.STILL_SILVER.get().use(helper.getLevel(), soul, InteractionHand.MAIN_HAND);
            helper.assertTrue(soul.getMainHandItem().getCount() == 1, "it was not thrown");
        });
        helper.runAtTickTime(THEN + 8, () -> {
            helper.assertTrue(king.silvered() && !king.sees() && DangaiTests.earned(soul, "still_silver")
                    && helper.getLevel().getEntitiesOfClass(ItemEntity.class, king.getBoundingBox().inflate(8.0)).isEmpty(), "the silver did not stay in him");
            struck(king, soul, 100_000.0F);
            helper.assertTrue(!king.isAlive(), "with silver in him he rewrote his death");
            helper.succeed();
        });
    }

    /** Silver that meets nobody lies there to be picked up. */
    @GameTest(template = "field", batch = "yhwach_4", timeoutTicks = 100)
    public static void silverThatMissesIsNotLost(GameTestHelper helper) {
        ServerPlayer soul = SternritterTests.hardy(helper, BEFORE);
        helper.runAtTickTime(5, () -> {
            soul.setXRot(60.0F);
            helper.assertTrue(Yhwach.loose(soul), "it was not loosed");
        });
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(soul.getInventory().contains(new ItemStack(ModItems.STILL_SILVER.get())) || helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    soul.getBoundingBox().inflate(8.0), item -> item.getItem().is(ModItems.STILL_SILVER.get())).size() == 1, "the silver is gone");
            helper.succeed();
        });
    }

    /** Every other wedge of the floor drowns, and then the others. */
    @GameTest(template = "field", batch = "yhwach_5", timeoutTicks = 200)
    public static void theDarknessDrownsEveryOtherWedge(GameTestHelper helper) {
        Yhwach king = king(helper);
        ServerPlayer soul = SternritterTests.hardy(helper, BEFORE);
        ServerLevel level = helper.getLevel();
        helper.runAtTickTime(THEN, () -> {
            king.setTarget(soul);
            king.setReleased(true);
            king.begin(Yhwach.DARKNESS);
            int beat = king.drowns(soul.position(), 0) ? 0 : 1;
            helper.assertTrue(!king.drowns(soul.position(), beat + 1) && king.drowns(soul.position(), beat + 2), "a place drowns twice, or never");
            helper.assertTrue(king.drown(level, beat + 1).isEmpty() && soul.getHealth() == soul.getMaxHealth(), "it drowned one on dry ground");
            helper.assertTrue(king.drown(level, beat).equals(List.of(soul)) && soul.getHealth() < soul.getMaxHealth() && by(soul, Yhwach.ALMIGHTY),
                    "it left one in the dark alone");
            helper.succeed();
        });
    }

    /** Who crosses his ring of light is burned; who stays in it or out of it is not, by it. */
    @GameTest(template = "field", batch = "yhwach_6", timeoutTicks = 200)
    public static void hisRingBurnsWhoCrossesIt(GameTestHelper helper) {
        Yhwach king = king(helper);
        ServerPlayer soul = SternritterTests.hardy(helper, BEFORE);
        helper.runAtTickTime(THEN, () -> {
            king.setTarget(soul);
            king.setNoAi(false);
            king.raise(helper.getLevel());
        });
        helper.runAtTickTime(THEN + 3, () -> {
            helper.assertTrue(king.ringed() && !by(soul, Yhwach.RING), "it burned one who stood still in it");
            Vec3 out = helper.absoluteVec(new Vec3(7.5, 2.0, 3.5 + Yhwach.RING_WIDE + 1.5));
            soul.moveTo(out);
        });
        helper.runAtTickTime(THEN + 5, () -> {
            helper.assertTrue(by(soul, Yhwach.RING) && soul.getHealth() < soul.getMaxHealth(), "one crossed it unburned: " + soul.getLastDamageSource());
            helper.succeed();
        });
    }

    /** Auswählen comes down where one stood shortly before, takes reiryoku and mends him; one who steps aside is spared. */
    @GameTest(template = "field", batch = "yhwach_7", timeoutTicks = 200)
    public static void auswahlenTakesFromWhoStandsThere(GameTestHelper helper) {
        Yhwach king = king(helper);
        ServerPlayer stays = SternritterTests.hardy(helper, new Vec3(3.5, 2.0, 11.5)), steps = SternritterTests.hardy(helper, new Vec3(11.5, 2.0, 11.5));
        float[] had = new float[2];
        helper.runAtTickTime(THEN, () -> {
            king.setTarget(stays);
            king.setHealth(king.getMaxHealth() * 0.8F);
            had[0] = king.getHealth();
            had[1] = SoulLogic.get(stays).reiryoku();
            king.setNoAi(false);
            king.begin(Yhwach.AUSWAHLEN);
        });
        helper.runAtTickTime(THEN + Yhwach.AUSWAHLEN.tell() - 8, () -> steps.moveTo(helper.absoluteVec(new Vec3(11.5, 2.0, 7.0))));
        helper.runAtTickTime(THEN + Yhwach.AUSWAHLEN.tell() + 2, () -> {
            helper.assertTrue(by(stays, Yhwach.CHOSEN) && !by(steps, Yhwach.CHOSEN) && king.getHealth() > had[0] && SoulLogic.get(stays).reiryoku() < had[1],
                    "it struck " + stays.getLastDamageSource() + " and " + steps.getLastDamageSource() + ", he has " + king.getHealth() + " of " + had[0]);
            helper.succeed();
        });
    }

    /** A Bankai he has looked at long enough is broken; its soul may call it again, for it is not stolen. */
    @GameTest(template = "field", batch = "yhwach_8", timeoutTicks = 260)
    public static void heBreaksABankai(GameTestHelper helper) {
        ServerPlayer soul = MedallionTests.inBankai(helper);
        Yhwach king = king(helper);
        helper.runAtTickTime(THEN, () -> {
            king.setReleased(true);
            king.setTarget(soul);
            king.setNoAi(false);
            king.begin(Yhwach.BREAKS);
        });
        helper.runAtTickTime(THEN + Yhwach.BREAKS.tell() - 4, () -> helper.assertTrue(SoulLogic.get(soul).isBankaiActive(), "it broke too soon"));
        helper.runAtTickTime(THEN + Yhwach.BREAKS.tell() + 3, () -> {
            helper.assertTrue(!SoulLogic.get(soul).isBankaiActive() && BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SHIKAI
                    && !SoulLogic.get(soul).zanpakuto().bankai().theft().stolen(), "the Bankai was not broken, or was stolen");
            helper.succeed();
        });
    }
}
