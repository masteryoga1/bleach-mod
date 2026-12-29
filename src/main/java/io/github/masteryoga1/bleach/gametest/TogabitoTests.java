package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellBeing;
import io.github.masteryoga1.bleach.entity.Togabito;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.HellDwellers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The chained sinners of Hell: their three kinds, the chain, the fists, their fall and what it gives, and when they come. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TogabitoTests {
    private TogabitoTests() {
    }

    /** One of this kind standing here in the test's box, with no will of its own. */
    static Togabito sinner(GameTestHelper helper, Togabito.Kind kind, Vec3 at) {
        Togabito sinner = helper.spawnWithNoFreeWill(ModEntities.TOGABITO.get(), at);
        sinner.become(kind);
        return sinner;
    }

    /** One of this kind with its own will. */
    static Togabito willed(GameTestHelper helper, Togabito.Kind kind, Vec3 at) {
        Togabito sinner = helper.spawn(ModEntities.TOGABITO.get(), at);
        sinner.become(kind);
        return sinner;
    }

    /** A joined player is spared all harm for its first 60 ticks. */
    static final int HURTABLE = 65;

    static ServerPlayer soul(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, at);
        SoulData data = SoulLogic.get(player);
        SoulLogic.initialize(data);
        SoulLogic.changeState(data, SoulState.SHINIGAMI);
        player.setHealth(player.getMaxHealth());
        return player;
    }

    @GameTest(template = "field")
    public static void togabitoComeInThreeKinds(GameTestHelper helper) {
        double health = 0.0;
        for (Togabito.Kind kind : Togabito.Kind.values()) {
            Togabito sinner = sinner(helper, kind, new Vec3(7.5, 2.0, 5.5));
            helper.assertTrue(sinner.kind() == kind && sinner.getMaxHealth() > health && sinner.getHealth() == sinner.getMaxHealth()
                            && SoulLogic.hasSoul(sinner) && SoulLogic.reiatsu(sinner) >= 150.0F && SoulLogic.isSpirit(sinner)
                            && sinner.fireImmune() && !sinner.canUsePortal(true),
                    "a " + kind + " is not set up as one: " + sinner.getMaxHealth() + " health");
            health = sinner.getMaxHealth();
            CompoundTag saved = new CompoundTag();
            sinner.addAdditionalSaveData(saved);
            Togabito loaded = ModEntities.TOGABITO.get().create(helper.getLevel());
            loaded.readAdditionalSaveData(saved);
            helper.assertTrue(loaded.kind() == kind, "a saved " + kind + " came back a " + loaded.kind());
            sinner.discard();
        }
        Togabito one = sinner(helper, Togabito.Kind.WRETCH, new Vec3(7.5, 2.0, 5.5));
        Togabito other = sinner(helper, Togabito.Kind.BRUTE, new Vec3(7.5, 2.0, 5.5));
        helper.assertTrue(!one.canAttack(other) && other.getScale() > 1.4F, "a sinner may turn on another, or a brute is small");
        helper.succeed();
    }

    @GameTest(template = "field", timeoutTicks = 120)
    public static void aLashersChainDragsWhoItCatches(GameTestHelper helper) {
        Togabito lasher = sinner(helper, Togabito.Kind.LASHER, new Vec3(7.5, 2.0, 2.5));
        ServerPlayer soul = soul(helper, new Vec3(7.5, 2.0, 8.5));
        helper.runAtTickTime(HURTABLE, () -> {
            lasher.setTarget(soul);
            Vec3 way = soul.getBoundingBox().getCenter().subtract(lasher.getEyePosition()).normalize();
            // A way that leads past them catches nothing, and the chain is seen all the same.
            helper.assertTrue(!lasher.lash(way.yRot(0.6F)) && soul.getHealth() == soul.getMaxHealth() && lasher.lash() != null,
                    "a chain swung wide caught its foe");
            helper.assertTrue(lasher.lash(way) && soul.getHealth() < soul.getMaxHealth(), "the chain did not catch its foe at "
                    + lasher.distanceTo(soul) + ": seen " + lasher.hasLineOfSight(soul) + ", fair " + lasher.canAttack(soul)
                    + ", health " + soul.getHealth() + " of " + soul.getMaxHealth() + ", " + TravelTests.where(soul));
            Vec3 pulled = soul.getDeltaMovement();
            helper.assertTrue(pulled.z < -0.5 && pulled.y > 0.1, "the chain did not drag its foe in: " + pulled);
            helper.assertTrue(lasher.lash().distanceTo(soul.getBoundingBox().getCenter().subtract(lasher.position())) < 0.01,
                    "the chain does not end at who it caught");
        });
        helper.runAtTickTime(HURTABLE + 20, () -> {
            helper.assertTrue(lasher.lash() == null, "the chain stays out");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 120)
    public static void aBrutesFistsShakeTheGround(GameTestHelper helper) {
        Togabito brute = sinner(helper, Togabito.Kind.BRUTE, new Vec3(7.5, 2.0, 5.5));
        ServerPlayer near = soul(helper, new Vec3(7.5, 2.0, 8.5)), over = soul(helper, new Vec3(9.5, 3.6, 5.5));
        ServerPlayer far = soul(helper, new Vec3(7.5, 2.0, 12.5));
        over.setNoGravity(true);
        helper.runAtTickTime(HURTABLE, () -> {
            int struck = brute.slam();
            helper.assertTrue(struck == 1, "the fists did not strike just the one on the ground near them: "
                    + near.getHealth() + ", " + over.getHealth() + ", " + far.getHealth() + ", " + brute.canAttack(near));
            double blow = brute.getAttributeValue(Attributes.ATTACK_DAMAGE);
            helper.assertTrue(near.getHealth() < near.getMaxHealth() && near.getDeltaMovement().y > 0.2 && blow == 14.0,
                    "the one near the fists was not thrown up, or their blow is " + blow);
            helper.assertTrue(over.getHealth() == over.getMaxHealth() && far.getHealth() == far.getMaxHealth(),
                    "one in the air or out of reach was struck");
            helper.succeed();
        });
    }

    /** With its own will it tells its art, then lets it go. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aLasherTellsItsChain(GameTestHelper helper) {
        Togabito lasher = helper.spawn(ModEntities.TOGABITO.get(), new Vec3(7.5, 2.0, 2.5));
        lasher.become(Togabito.Kind.LASHER);
        ServerPlayer soul = soul(helper, new Vec3(7.5, 2.0, 8.5));
        lasher.setTarget(soul);
        long[] told = {0L};
        helper.onEachTick(() -> {
            if (told[0] == 0L && lasher.winds()) {
                told[0] = helper.getTick();
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(told[0] > 0L && lasher.lash() != null
                && helper.getTick() - told[0] >= Togabito.LASH_TICKS - 2, "the lasher has not told and swung its chain"));
    }

    @GameTest(template = "field")
    public static void aFelledSinnerSinksAndTeaches(GameTestHelper helper) {
        ServerPlayer soul = soul(helper, new Vec3(7.5, 2.0, 9.5));
        SoulData data = SoulLogic.get(soul);
        Togabito wretch = sinner(helper, Togabito.Kind.WRETCH, new Vec3(7.5, 2.0, 5.5));
        float before = data.maxReiryoku();
        int xp = soul.totalExperience;
        wretch.hurt(helper.getLevel().damageSources().playerAttack(soul), 1000.0F);
        helper.assertTrue(wretch.isDeadOrDying() && data.maxReiryoku() > before && soul.totalExperience == xp + wretch.experience(),
                "felling a sinner taught its slayer nothing");
        helper.assertTrue(DangaiTests.earned(soul, "togabito"), "felling a sinner earned nothing");
        helper.runAfterDelay(HellBeing.SINK_TICKS / 2, () -> helper.assertFalse(wretch.isRemoved(), "the sinner went at once"));
        helper.runAfterDelay(HellBeing.SINK_TICKS + 5, () -> {
            helper.assertTrue(wretch.isRemoved(), "the ground never closed over the sinner");
            helper.succeed();
        });
    }

    /** None comes in a world whose mob spawning is off, as the tests' is, and they are counted about a soul only. */
    @GameTest(template = "field")
    public static void sinnersKeepToTheRules(GameTestHelper helper) {
        Player soul = helper.makeMockPlayer(GameType.SURVIVAL);
        Togabito sinner = sinner(helper, Togabito.Kind.WRETCH, new Vec3(7.5, 2.0, 5.5));
        Vec3 here = helper.absoluteVec(new Vec3(7.5, 2.0, 5.5));
        helper.assertTrue(HellDwellers.count(helper.getLevel(), here) >= 1
                && HellDwellers.look(helper.getLevel(), helper.getLevel().getRandom(), here) == null,
                "a sinner came with mob spawning off, or none are counted");
        helper.assertFalse(sinner.canAttack(soul), "a sinner turns on one that cannot see it");
        SoulData data = SoulLogic.get(soul);
        SoulLogic.initialize(data);
        SoulLogic.changeState(data, SoulState.SHINIGAMI);
        helper.assertTrue(sinner.canAttack(soul), "a sinner spares a soul");
        // Read back, it keeps its share of whatever health its kind has now.
        sinner.become(Togabito.Kind.BRUTE);
        sinner.setHealth(sinner.getMaxHealth() * 0.5F);
        CompoundTag saved = sinner.saveWithoutId(new CompoundTag());
        sinner.become(Togabito.Kind.WRETCH);
        sinner.load(saved);
        helper.assertTrue(sinner.kind() == Togabito.Kind.BRUTE && sinner.getHealth() == sinner.getMaxHealth() * 0.5F,
                "a brute read back is a " + sinner.kind() + " with " + sinner.getHealth());
        BlockPos in = BlockPos.containing(here);
        helper.assertTrue(helper.getLevel().getServer().getLevel(BleachWorlds.HELL) != null && helper.getLevel().isInWorldBounds(in),
                "no Hell to come in");
        helper.succeed();
    }
}
