package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowPowers;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Pounce;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.Regrowth;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the late powers of a soul that stays a Hollow: its leap ({@link Pounce}) and its flesh growing back at once ({@link Regrowth}). */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowPowerTests {
    /** In the field, facing south. */
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);
    private static final Vec3 ROOM = new Vec3(1.5, 1.0, 1.5);

    private HollowPowerTests() {
    }

    /** This player made a fed Hollow of this form with 900 reiryoku, on its feet and unhurt. */
    private static SoulData become(Player player, HollowTier tier) {
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 900.0F);
        data.setTier(PowerPath.HOLLOW, tier.tier());
        player.setData(SoulAttachments.SOUL, data);
        HollowBody.setSatiety(data, 90.0F);
        HollowBody.reconcile(player, data);
        player.setHealth(player.getMaxHealth());
        player.setOnGround(true);
        return data;
    }

    private static ServerPlayer joined(GameTestHelper helper, HollowTier tier) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        become(player, tier);
        place(helper, player);
        return player;
    }

    private static void place(GameTestHelper helper, ServerPlayer player) {
        Vec3 at = helper.absoluteVec(SPOT);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setOnGround(true);
        SoulData data = SoulLogic.get(player);
        data.setReiryoku(data.maxReiryoku());
    }

    private static Player mock(GameTestHelper helper, HollowTier tier) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(ROOM);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        become(player, tier);
        return player;
    }

    private static DamageSource blow(GameTestHelper helper) {
        return helper.getLevel().damageSources().mobAttack(helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 1, 1));
    }

    /** It leaps to the side of the foe it looks at, no further, and strikes that one and whoever is on the way; then it rests. */
    @GameTest(template = "field")
    public static void anAdjuchasLeapsAtItsFoe(GameTestHelper helper) {
        ServerPlayer player = joined(helper, HollowTier.ADJUCHAS);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        Husk foe = WhirlTests.husk(helper, 8.5, 10.5), behind = WhirlTests.husk(helper, 8.5, 13.5), aside = WhirlTests.husk(helper, 12.5, 7.0);
        int struck = Pounce.perform(player, data, 0.0F, 0.0F, now);
        double gap = foe.getBoundingBox().minZ - player.getBoundingBox().maxZ;
        helper.assertTrue(struck == 1 && gap > 0.0 && gap < 1.0, "it struck " + struck + " and stands " + gap + " from its foe");
        HollowPlayerTests.assertClose(helper, 100.0 - foe.getHealth(), Pounce.harm(player, data), "its harm");
        helper.assertTrue(behind.getHealth() == 100.0F && aside.getHealth() == 100.0F, "it struck one it never reached");
        HollowPlayerTests.assertClose(helper, 900.0 - data.reiryoku(), 36.0, "what a leap costs at 900");
        int rest = Pounce.restTicks(data);
        helper.assertTrue(Pounce.perform(player, data, 0.0F, 0.0F, now + rest - 1) < 0, "it leapt again unrested");
        // Already at its throat: it strikes where it stands.
        foe.invulnerableTime = 0;
        foe.setHealth(100.0F);
        Vec3 stood = player.position();
        helper.assertTrue(Pounce.perform(player, data, 0.0F, 0.0F, now + rest) >= 1 && foe.getHealth() < 100.0F
                && player.position().distanceTo(stood) < 0.5, "it did not strike the one beside it");
        helper.succeed();
    }

    /** Steered, it goes that way and through whoever stands there; no wall is leapt through, and nothing behind it struck. */
    @GameTest(template = "field")
    public static void aLeapIsSteeredAndStopsAtAWall(GameTestHelper helper) {
        ServerPlayer player = joined(helper, HollowTier.VASTO_LORDE);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        Husk aside = WhirlTests.husk(helper, 11.5, 3.5);
        int struck = Pounce.perform(player, data, 0.0F, 1.0F, now);
        helper.assertTrue(struck == 1 && aside.getHealth() < 100.0F, "to its left it struck " + struck);
        place(helper, player);
        for (int x = 5; x <= 11; x++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(x, y, 7, Blocks.STONE);
            }
        }
        Husk beyond = WhirlTests.husk(helper, 8.5, 9.5);
        struck = Pounce.perform(player, data, 1.0F, 0.0F, now + 100L);
        helper.assertTrue(struck == 0 && beyond.getHealth() == 100.0F
                        && player.getZ() < helper.absoluteVec(new Vec3(0.0, 0.0, 7.0)).z, "through a wall it struck " + struck);
        double adjuchas = reach(helper, HollowTier.ADJUCHAS), vasto = Pounce.reach(player, data);
        helper.assertTrue(vasto > adjuchas && vasto <= BleachConfig.get(BleachConfig.POUNCE_MAX_DISTANCE),
                "a Vasto Lorde leaps " + vasto + ", an Adjuchas " + adjuchas);
        helper.succeed();
    }

    /** From a ledge it does not pay for a leap that goes nowhere; and with its arms bound it leaps, but strikes no one. */
    @GameTest(template = "field")
    public static void aLeapThatCannotStrike(GameTestHelper helper) {
        ServerPlayer player = joined(helper, HollowTier.ADJUCHAS);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        for (int y = 2; y <= 5; y++) {
            for (int x = 7; x <= 9; x++) {
                helper.setBlock(x, y, 3, Blocks.STONE);
                helper.setBlock(x, y, 2, Blocks.STONE);
            }
        }
        Husk below = WhirlTests.husk(helper, 8.5, 7.5);
        Vec3 ledge = helper.absoluteVec(new Vec3(8.5, 6.0, 3.0));
        player.moveTo(ledge.x, ledge.y, ledge.z, 0.0F, 0.0F);
        player.setOnGround(true);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, below.getEyePosition());
        Pounce.perform(player, data, 0.0F, 0.0F, now);
        helper.assertTrue(player.position().distanceTo(ledge) > 2.0, "it went nowhere from the ledge");
        place(helper, player);
        player.moveTo(player.getX() + 4.0, player.getY(), player.getZ(), 0.0F, 0.0F);
        Husk ahead = WhirlTests.husk(helper, 12.5, 7.0);
        player.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        Vec3 stood = player.position();
        int struck = Pounce.perform(player, data, 1.0F, 0.0F, now + 100L);
        helper.assertTrue(struck == 0 && ahead.getHealth() == 100.0F && player.position().distanceTo(stood) > 1.0,
                "with bound arms it struck " + struck);
        helper.succeed();
    }

    private static double reach(GameTestHelper helper, HollowTier tier) {
        Player player = mock(helper, tier);
        return Pounce.reach(player, SoulLogic.get(player));
    }

    /** The flash step key leaps for an Adjuchas, and neither for a plain Hollow nor for a Gillian. */
    @GameTest(template = "field")
    public static void onlyAGreaterHollowLeaps(GameTestHelper helper) {
        ServerPlayer player = joined(helper, HollowTier.HOLLOW);
        for (HollowTier tier : HollowTier.values()) {
            become(player, tier);
            place(helper, player);
            Vec3 stood = player.position();
            FlashStep.perform(player, 1.0F, 0.0F);
            boolean gone = player.position().distanceTo(stood) > 2.0;
            boolean greater = tier == HollowTier.ADJUCHAS || tier == HollowTier.VASTO_LORDE;
            helper.assertTrue(gone == greater, "a " + tier + (gone ? " leapt" : " did not leap"));
        }
        helper.succeed();
    }

    /** The Seal key grows an Adjuchas's flesh back over two seconds for hunger and reiryoku, and then it rests, which is saved. */
    @GameTest(template = "empty")
    public static void fleshGrowsBack(GameTestHelper helper) {
        Player player = mock(helper, HollowTier.ADJUCHAS);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        helper.assertTrue(Regrowth.press(player, data, now) == Regrowth.Result.WHOLE, "it grew back with nothing gone");
        player.setHealth(5.0F);
        ArrancarEvents.onKey(player, data, ZanpakutoKey.SEAL, now);
        helper.assertTrue(Regrowth.growing(data), "the Seal key grew nothing back");
        HollowPlayerTests.assertClose(helper, 900.0 - data.reiryoku(), 135.0, "what it costs at 900");
        HollowPlayerTests.assertClose(helper, HollowBody.satiety(data), 75.0, "the soul hunger left of 90");
        // Off the beat of its slow healing, which would add to it.
        player.tickCount = 1;
        for (int i = 0; i < Regrowth.GROW_TICKS + 5; i++) {
            HollowBody.tickBody(player, data, now + i);
        }
        HollowPlayerTests.assertClose(helper, player.getHealth(), 5.0 + player.getMaxHealth() * 0.4, "its health after");
        helper.assertFalse(Regrowth.growing(data), "it never stops growing");
        int rest = Regrowth.restTicks(data, false);
        helper.assertTrue(Regrowth.refusal(player, data, now + rest - 1) == Regrowth.Result.RESTING
                && Regrowth.refusal(player, data, now + rest) == Regrowth.Result.GROWING, "it rests for another time than " + rest);
        var tag = HollowProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow()).getOrThrow();
        helper.assertTrue(HollowProgress.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().equals(data.hollow()), "its rest was not saved");
        HollowBody.setSatiety(data, 10.0F);
        helper.assertTrue(Regrowth.press(player, data, now + rest) == Regrowth.Result.HUNGRY, "it grew back starving");
        HollowBody.setSatiety(data, 90.0F);
        data.setReiryoku(50.0F);
        helper.assertTrue(Regrowth.press(player, data, now + rest) == Regrowth.Result.TOO_WEAK, "it grew back with no reiryoku");
        data.setTier(PowerPath.HOLLOW, HollowTier.GILLIAN.tier());
        helper.assertTrue(Regrowth.press(player, data, now + rest) == Regrowth.Result.TOO_LOW, "a Gillian grew back");
        HollowBody.purify(data);
        helper.assertTrue(data.hollow().powers().equals(HollowPowers.NONE), "a purified soul kept its powers");
        helper.succeed();
    }

    /** A blow that cracks the mask stops what is growing; one to a tear under way is let go of first by the same key. */
    @GameTest(template = "empty")
    public static void aCrackedMaskStopsTheGrowing(GameTestHelper helper) {
        Player player = mock(helper, HollowTier.ADJUCHAS);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        player.setHealth(5.0F);
        ArrancarEvents.pressTear(player, data, now);
        ArrancarEvents.onKey(player, data, ZanpakutoKey.SEAL, now);
        helper.assertFalse(Regrowth.growing(data) || ArrancarEvents.tearArmed(data, now), "the key did both, or nothing");
        ArrancarEvents.onKey(player, data, ZanpakutoKey.SEAL, now);
        helper.assertTrue(Regrowth.growing(data), "it did not grow with no tear to let go of");
        float at = player.getHealth();
        HollowBody.onMaskStruck(data, now + 3L);
        HollowBody.tickBody(player, data, now + 3L);
        helper.assertTrue(!Regrowth.growing(data) && player.getHealth() == at, "a cracked mask did not stop it");
        helper.succeed();
    }

    /** A Vasto Lorde lives through a deadly blow once, and then rests three times as long; an Adjuchas, or one unready, dies of it. */
    @GameTest(template = "empty")
    public static void aVastoLordeLivesThroughADeadlyBlow(GameTestHelper helper) {
        DamageSource blow = blow(helper);
        Player player = mock(helper, HollowTier.VASTO_LORDE);
        SoulData data = SoulLogic.get(player);
        player.hurt(blow, 10_000.0F);
        helper.assertTrue(player.isAlive() && player.getHealth() <= 2.0F && Regrowth.growing(data), "it was left with "
                + player.getHealth());
        long now = HollowPlayerTests.now(helper);
        helper.assertTrue(Regrowth.secondsLeft(data, now) == Regrowth.restTicks(data, true) / 20
                && Regrowth.restTicks(data, true) == 3 * Regrowth.restTicks(data, false), "it rests for " + Regrowth.secondsLeft(data, now) + " s");
        player.invulnerableTime = 0;
        player.hurt(blow, 10_000.0F);
        helper.assertFalse(player.isAlive(), "it lived through a second");
        Player lesser = mock(helper, HollowTier.ADJUCHAS);
        lesser.hurt(blow, 10_000.0F);
        helper.assertFalse(lesser.isAlive(), "an Adjuchas lived through it");
        for (DamageSource source : new DamageSource[] {helper.getLevel().damageSources().fellOutOfWorld(),
                HollowBody.soulHunger(helper.getLevel())}) {
            Player doomed = mock(helper, HollowTier.VASTO_LORDE);
            doomed.hurt(source, 10_000.0F);
            helper.assertFalse(doomed.isAlive(), "it lived through " + source.getMsgId());
        }
        helper.succeed();
    }
}
