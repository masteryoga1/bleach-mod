package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellBeing;
import io.github.masteryoga1.bleach.entity.Kushanada;
import io.github.masteryoga1.bleach.entity.Togabito;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.world.HellDwellers;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The wardens of Hell: what their jaws and feet catch, what brings them to their knees, how they come, and their fall. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KushanadaTests {
    private KushanadaTests() {
    }

    /** A warden with no will of its own on the field's floor. */
    private static Kushanada warden(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(ModEntities.KUSHANADA.get(), new Vec3(x, 2.0, z));
    }

    /** Its jaws swallow the sinner they come down on whole, strike a soul beside it, and pass over one behind it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aWardensJawsSwallowSinners(GameTestHelper helper) {
        Kushanada warden = warden(helper, 7.5, 4.5);
        ServerPlayer before = TogabitoTests.soul(helper, new Vec3(6.0, 2.0, 9.5));
        ServerPlayer behind = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 1.5));
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            Togabito brute = TogabitoTests.sinner(helper, Togabito.Kind.BRUTE, new Vec3(8.5, 2.0, 9.5));
            helper.assertFalse(brute.canAttack(warden), "a sinner turns on a warden");
            warden.setHealth(warden.getMaxHealth() * 0.5F);
            int caught = warden.bite(new Vec3(0.0, 0.0, 1.0));
            helper.assertTrue(caught == 2 && brute.isRemoved() && Math.abs(warden.getHealth() - warden.getMaxHealth() * 0.6F) < 0.5F,
                    "the jaws caught " + caught + ", and left the warden at " + warden.getHealth());
            helper.assertTrue(before.getHealth() < before.getMaxHealth() && behind.getHealth() == behind.getMaxHealth(),
                    "the jaws spared the soul before it or struck the one behind it");
            helper.succeed();
        });
    }

    /** Its foot strikes who stands on the ground within its reach, and no one over it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aWardensFootShakesTheGround(GameTestHelper helper) {
        Kushanada warden = warden(helper, 7.5, 7.5);
        ServerPlayer near = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 12.0));
        ServerPlayer over = TogabitoTests.soul(helper, new Vec3(3.0, 2.0, 7.5));
        helper.runAtTickTime(TogabitoTests.HURTABLE, () -> {
            over.moveTo(over.getX(), over.getY() + 1.3, over.getZ());
            int struck = warden.stomp();
            helper.assertTrue(struck == 1 && near.getHealth() < near.getMaxHealth() && over.getHealth() == over.getMaxHealth(),
                    "the foot struck " + struck + ", or the one that jumped it");
            helper.succeed();
        });
    }

    /** A quarter of its health lost brings it to its knees, where it is struck harder; in the ground nothing strikes it. */
    @GameTest(template = "field")
    public static void aWardenIsBroughtToItsKnees(GameTestHelper helper) {
        Kushanada warden = warden(helper, 7.5, 7.5);
        DamageSource magic = helper.getLevel().damageSources().magic();
        helper.runAfterDelay(2, () -> {
            warden.begin(Kushanada.Act.RISE);
            helper.assertFalse(warden.hurt(magic, 50.0F), "a warden in the ground was struck");
            warden.begin(Kushanada.Act.NONE);
            float full = warden.getHealth();
            helper.assertTrue(warden.getParts()[1].hurt(magic, 50.0F) && warden.getHealth() == full - 50.0F
                    && warden.act() == Kushanada.Act.NONE, "a blow to its skull did not strike it, or felled it to its knees");
            warden.invulnerableTime = 0;
            warden.hurt(magic, 50.0F);
            helper.assertTrue(warden.act() == Kushanada.Act.KNEEL, "a warden that lost over a quarter of its health still stands");
            warden.invulnerableTime = 0;
            warden.hurt(magic, 20.0F);
            helper.assertTrue(warden.getHealth() == full - 130.0F, "struck on its knees it is at " + warden.getHealth());
            helper.succeed();
        });
    }

    /** With its own will it comes up out of the ground, strides to a sinner, tells its bite and swallows them. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void aWardenHuntsSinners(GameTestHelper helper) {
        Togabito wretch = TogabitoTests.sinner(helper, Togabito.Kind.WRETCH, new Vec3(7.5, 2.0, 13.5));
        Kushanada warden = helper.spawn(ModEntities.KUSHANADA.get(), new Vec3(7.5, 2.0, 3.5));
        warden.begin(Kushanada.Act.RISE);
        boolean[] told = {false};
        helper.onEachTick(() -> told[0] |= warden.act() == Kushanada.Act.BITE && warden.actAge() < Kushanada.Act.BITE.strikes
                && wretch.isAlive());
        helper.succeedWhen(() -> helper.assertTrue(told[0] && wretch.isRemoved(), "the warden has not swallowed the sinner"));
    }

    /** Prey under a roof beside it, where it neither sees nor bites them, has it go into the ground; not while it is held. */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void aWardenDivesForHiddenPrey(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 11.5));
        for (int x = 6; x <= 8; x++) {
            for (int z = 10; z <= 12; z++) {
                helper.setBlock(x, 4, z, Blocks.STONE);
            }
        }
        Kushanada warden = helper.spawn(ModEntities.KUSHANADA.get(), new Vec3(7.5, 2.0, 4.0));
        // It first turns on whom it sees, and here has seen them already.
        warden.setTarget(soul);
        warden.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 150));
        helper.onEachTick(() -> {
            soul.setHealth(soul.getMaxHealth());
            helper.assertFalse(BakudoEffect.held(warden) && warden.act() == Kushanada.Act.DIVE, "a held warden dived");
        });
        helper.succeedWhen(() -> helper.assertTrue(!BakudoEffect.held(warden) && warden.act() == Kushanada.Act.DIVE,
                "the warden is at " + warden.act() + ", " + warden.distanceTo(soul) + " blocks from its hidden prey"));
    }

    /** A sinner with its own will runs from a warden near it. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void aSinnerFleesAWarden(GameTestHelper helper) {
        Kushanada warden = warden(helper, 3.5, 3.5);
        // It bites with no goals too, and might before the sinner is away.
        warden.setNoAi(true);
        Togabito wretch = TogabitoTests.willed(helper, Togabito.Kind.WRETCH, new Vec3(6.5, 2.0, 6.5));
        helper.succeedWhen(() -> helper.assertTrue(wretch.isAlive() && wretch.distanceTo(warden) > 9.0F,
                "the sinner is still " + wretch.distanceTo(warden) + " blocks from the warden"));
    }

    /** It comes only where mobs do, is felt as one of Hell's, counts for five, and teaches whoever fells it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aFelledWardenSinksAndTeaches(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 13.5));
        Kushanada warden = warden(helper, 7.5, 7.5);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(HellDwellers.shut(level) && HellDwellers.warden(level, level.getRandom(),
                warden.position().add(500.0, 0.0, 0.0)) == null, "a warden may come with mob spawning off");
        helper.assertTrue(SoulKind.of(warden) == SoulKind.HELL && warden.toll() == 5, "a warden is not one of Hell's");
        helper.runAfterDelay(2, () -> {
            float before = SoulLogic.get(soul).maxReiryoku();
            int xp = soul.totalExperience;
            warden.hurt(level.damageSources().playerAttack(soul), 5000.0F);
            helper.assertTrue(warden.isDeadOrDying() && SoulLogic.get(soul).maxReiryoku() > before
                    && soul.totalExperience == xp + warden.experience() && DangaiTests.earned(soul, "kushanada"),
                    "felling a warden taught its slayer nothing");
        });
        helper.runAfterDelay(HellBeing.SINK_TICKS + 10, () -> {
            helper.assertTrue(warden.isRemoved(), "the ground never closed over the warden");
            helper.succeed();
        });
    }
}
