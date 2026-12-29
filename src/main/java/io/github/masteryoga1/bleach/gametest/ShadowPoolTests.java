package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.network.GateKeyPayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.QuincyNpcLogic;
import io.github.masteryoga1.bleach.soul.SchattenTravel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.soul.TravelLogic;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The way into the Schatten Bereich: a pool of shadow, who sinks in it, and who opens one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ShadowPoolTests {
    private ShadowPoolTests() {
    }

    /** Of three in a pool the one that sees spirits and sneaks sinks, to where a gate stands; and it closes by itself. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aPoolTakesTheSoulThatSneaks(GameTestHelper helper) {
        Vec3 middle = new Vec3(4.5, 2.0, 4.5);
        ServerPlayer soul = TogabitoTests.soul(helper, middle), stands = TogabitoTests.soul(helper, middle),
                bound = TogabitoTests.soul(helper, middle);
        ServerPlayer unaware = TestPlayers.join(helper, GameType.SURVIVAL, middle);
        SoulLogic.get(unaware).setMaxReiryoku(10.0F);
        helper.assertTrue(!SoulLogic.seesSpirits(unaware), "the third sees spirits");
        ShadowPool[] pool = {null};
        helper.runAtTickTime(5, () -> {
            pool[0] = ShadowPool.open(helper.getLevel(), soul.position(), 100);
            helper.assertTrue(pool[0] != null && pool[0].radius(0.0F) == 0.0F && !pool[0].saveAsPassenger(new net.minecraft.nbt.CompoundTag())
                    && ShadowPool.near(helper.getLevel(), soul.position()), "no pool opened, or one that is saved");
            soul.setShiftKeyDown(true);
            unaware.setShiftKeyDown(true);
            bound.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 200));
            bound.setShiftKeyDown(true);
        });
        helper.runAtTickTime(12, () -> helper.assertTrue(soul.level() == helper.getLevel(), "it sank at once"));
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(pool[0].radius(0.0F) == ShadowPool.RADIUS, "the pool did not spread: " + pool[0].radius(0.0F));
            helper.assertTrue(soul.level().dimension() == BleachWorlds.SCHATTEN_BEREICH && DangaiTests.earned(soul, "schatten_bereich"),
                    "the soul that sneaked in the pool is at " + TravelTests.where(soul));
            helper.assertTrue(stands.level() == helper.getLevel() && unaware.level() == helper.getLevel()
                    && bound.level() == helper.getLevel(), "the pool took one that did not sneak, sees no spirits or is bound");
        });
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(pool[0].isRemoved(), "the pool did not close");
            helper.succeed();
        });
    }

    /** The Sun Key opens none in the light; in the city's dark it opens one that leads out; the Gate key does it for a Quincy in uniform. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 300)
    public static void theSunKeyAndTheUniformOpenOne(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        BlockPos left = soul.blockPosition();
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUN_KEY.get()));
        ServerLevel level = helper.getLevel();
        // A light of its own: the test server's day runs on, and it may be night by now.
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.GLOWSTONE);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, level.getBrightness(LightLayer.BLOCK, left) > 12, "it is dark")).thenExecute(() -> {
            helper.assertTrue(SchattenTravel.open(soul, level) == TravelLogic.Refusal.NO_SHADOW, "a shadow opened in the light");
            helper.assertTrue(SchattenTravel.enter(soul), "the soul was not sent");
        // A pool opened before the city's chunk is shown is there, but no search finds it (see FieldTrialTests.onShownGround).
        }).thenWaitUntil(() -> GateTests.patiently(helper, soul.serverLevel().isPositionEntityTicking(soul.blockPosition()),
                "the street's creatures never tick")).thenExecuteAfter(20, () -> {
            ServerLevel shadow = soul.serverLevel();
            helper.assertTrue(soul.gameMode.useItem(soul, shadow, soul.getMainHandItem(), InteractionHand.MAIN_HAND).consumesAction()
                    && soul.getMainHandItem().is(ModItems.SUN_KEY.get()) && soul.getCooldowns().isOnCooldown(ModItems.SUN_KEY.get()), "the key was used up, or not used");
            List<ShadowPool> pools = shadow.getEntitiesOfClass(ShadowPool.class, soul.getBoundingBox().inflate(4.0));
            helper.assertTrue(pools.size() == 1 && SchattenTravel.open(soul, shadow) == TravelLogic.Refusal.CROWDED, "the key opened " + pools.size());
            pools.getFirst().discard();
            // Whoever passes for one of the Wandenreich needs no key.
            soul.setData(SoulAttachments.SOUL, new SoulData());
            QuincyNpcLogic.initSoul(SoulLogic.get(soul), Bloodline.ECHT, 3, 300.0F);
            soul.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.WANDENREICH_COAT.get()));
            soul.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
            soul.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
            long now = shadow.getGameTime();
            helper.assertTrue(TravelEvents.onKey(soul, GateKeyPayload.GateKey.PRESS, now) == null
                    && TravelEvents.onKey(soul, GateKeyPayload.GateKey.RELEASE, now + 5) == TravelLogic.Refusal.SLIPPED, "the call let go early opened one");
            helper.assertTrue(TravelEvents.onKey(soul, GateKeyPayload.GateKey.PRESS, now + 10) == null
                    && TravelEvents.onKey(soul, GateKeyPayload.GateKey.RELEASE, now + 10 + SchattenTravel.CALL_TICKS) == null, "the call was refused");
            pools = shadow.getEntitiesOfClass(ShadowPool.class, soul.getBoundingBox().inflate(4.0));
            helper.assertTrue(pools.size() == 1, "the call opened " + pools.size());
            soul.teleportTo(pools.getFirst().getX(), pools.getFirst().getY(), pools.getFirst().getZ());
            soul.setShiftKeyDown(true);
        }).thenWaitUntil(() -> helper.assertTrue(soul.level() == level && soul.blockPosition().closerThan(left, 3.0),
                "the soul that sank in the city is at " + TravelTests.where(soul))).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void shadowsLeadThereFromThreeWorlds(GameTestHelper helper) {
        helper.assertTrue(SchattenTravel.opensFrom(Level.OVERWORLD) && SchattenTravel.opensFrom(BleachWorlds.SOUL_SOCIETY)
                && SchattenTravel.opensFrom(BleachWorlds.HUECO_MUNDO) && !SchattenTravel.opensFrom(BleachWorlds.HELL)
                && !SchattenTravel.opensFrom(BleachWorlds.DANGAI) && !SchattenTravel.opensFrom(Level.NETHER) && !SchattenTravel.opensFrom(Level.END),
                "a shadow leads into the city from where none should");
        helper.succeed();
    }
}
