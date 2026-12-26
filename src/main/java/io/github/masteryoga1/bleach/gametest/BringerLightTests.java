package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.QuincyStage;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BringerLight;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Bringer Light, the step an awakened Fullbringer takes off the soul of the ground under its feet: how far it
 * carries the soul and what it costs, when there is no ground to push off, and whose flash step key it answers for.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BringerLightTests {
    private BringerLightTests() {
    }

    /** An awakened Fullbringer of 100 reiryoku in its own body, joined at this x and standing on the floor. */
    private static ServerPlayer awakened(GameTestHelper helper, double x) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(x, 2.0, 1.5));
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 100.0F);
        data.setFullbring(new FullbringProgress(true));
        data.setTier(PowerPath.FULLBRING, 1);
        player.setData(SoulAttachments.SOUL, data);
        player.setOnGround(true);
        return player;
    }

    /** Whether this player was shown a line with this key on its action bar. */
    private static boolean shown(ServerPlayer player, String key) {
        for (Component line : TestPlayers.actionBar(player)) {
            if (line.getContents() instanceof TranslatableContents contents && key.equals(contents.getKey())) {
                return true;
            }
        }
        return false;
    }

    /**
     * An awakened Fullbringer stepping forward on the open floor is carried its full six blocks along the ground, pays
     * 3% of its reiryoku, and counts its cooldown from now: a second press at once is refused by that cooldown, moving
     * the soul nowhere and spending nothing more, as is one at 28 ticks, and a press once the cooldown's 30 ticks have
     * passed steps again.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void stepsAlongTheGround(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        Vec3 start = player.position();
        FlashStep.perform(player, 1.0F, 0.0F);
        double moved = Math.hypot(player.getX() - start.x, player.getZ() - start.z);
        helper.assertTrue(Math.abs(moved - 6.0) < 0.3,
                "Bringer Light carried the soul only " + moved + " blocks along the ground");
        helper.assertTrue(Math.abs(data.reiryoku() - 97.0F) < 0.01,
                "the step left " + data.reiryoku() + " reiryoku, not 97 for 3% of 100");
        player.setOnGround(true);
        Vec3 landed = player.position();
        float kept = data.reiryoku();
        FlashStep.perform(player, 1.0F, 0.0F);
        helper.assertTrue(Math.hypot(player.getX() - landed.x, player.getZ() - landed.z) < 0.01
                && data.reiryoku() == kept, "a second step at once still moved the soul, so the step counted no cooldown"
                + " from now");
        helper.runAfterDelay(28, () -> {
            player.setOnGround(true);
            Vec3 early = player.position();
            float before = data.reiryoku();
            FlashStep.perform(player, 1.0F, 0.0F);
            helper.assertTrue(player.position().distanceTo(early) < 0.01 && data.reiryoku() == before,
                    "a press 28 ticks after the step, inside its 30-tick cooldown, moved the soul or cost it reiryoku");
        });
        helper.runAfterDelay(31, () -> {
            player.setOnGround(true);
            Vec3 rested = player.position();
            FlashStep.perform(player, 1.0F, 0.0F);
            helper.assertTrue(Math.hypot(player.getX() - rested.x, player.getZ() - rested.z) > 1.0,
                    "a step once the 30-tick cooldown had passed did not move the soul");
            helper.succeed();
        });
    }

    /**
     * Bringer Light pushes off the soul of the ground under the feet, so a soul in the air with no ground there is not
     * carried at all: it stays where it was, is told so, and its reiryoku is untouched.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void needsGroundUnderFoot(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        player.teleportTo(player.getX(), player.getY() + 3.0, player.getZ());
        player.setOnGround(false);
        Vec3 start = player.position();
        FlashStep.perform(player, 1.0F, 0.0F);
        double moved = Math.hypot(player.getX() - start.x, player.getZ() - start.z);
        helper.assertTrue(moved < 0.01, "a soul with no ground under its feet was carried " + moved + " blocks");
        helper.assertTrue(shown(player, "message.bleach.bringer_light.ground"),
                "the soul in the air was not told there is no ground to push off");
        helper.assertTrue(data.reiryoku() == 100.0F,
                "a refused step spent reiryoku, leaving " + data.reiryoku());
        helper.succeed();
    }

    /**
     * A step is paid for in reiryoku, so a Fullbringer too weak to pay is left standing where it was, told it is too
     * weak, and loses nothing.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void tooWeakToStep(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        data.setReiryoku(2.0F);
        Vec3 start = player.position();
        FlashStep.perform(player, 1.0F, 0.0F);
        double moved = Math.hypot(player.getX() - start.x, player.getZ() - start.z);
        helper.assertTrue(moved < 0.01, "a soul too weak to pay was carried " + moved + " blocks");
        helper.assertTrue(shown(player, "message.bleach.bringer_light.too_weak"),
                "the soul too weak to pay was not told it is too weak");
        helper.assertTrue(data.reiryoku() == 2.0F,
                "a refused step spent reiryoku, leaving " + data.reiryoku());
        helper.succeed();
    }

    /**
     * The flash step key is Bringer Light only for an awakened Fullbringer in its own body: not for a soul born and
     * never awakened, and not for one whose soul is a Shinigami's rather than its own. A soul born, not awakened, that
     * presses the key is left standing and told it has not learned Shunpo.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void onlyForTheAwakenedInTheirBody(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue(BringerLight.answers(data),
                "Bringer Light did not answer the flash step key for an awakened Fullbringer");
        data.setTier(PowerPath.FULLBRING, 0);
        helper.assertTrue(!BringerLight.answers(data),
                "Bringer Light answered for a soul born and never awakened");
        data.setTier(PowerPath.FULLBRING, 1);

        SoulData shinigami = ShinigamiTests.soul(SoulState.SHINIGAMI, 100.0F);
        shinigami.setFullbring(new FullbringProgress(true));
        shinigami.setTier(PowerPath.FULLBRING, 1);
        helper.assertTrue(!BringerLight.answers(shinigami),
                "Bringer Light answered for a soul that is not in its own body");

        ServerPlayer born = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 1.5));
        SoulData bornData = ShinigamiTests.soul(SoulState.HUMAN, 100.0F);
        bornData.setFullbring(new FullbringProgress(true));
        born.setData(SoulAttachments.SOUL, bornData);
        born.setOnGround(true);
        Vec3 start = born.position();
        FlashStep.perform(born, 1.0F, 0.0F);
        double moved = Math.hypot(born.getX() - start.x, born.getZ() - start.z);
        helper.assertTrue(moved < 0.01, "a soul born, not awakened, was carried " + moved + " blocks");
        helper.assertTrue(shown(born, "message.bleach.flash_step.untrained"),
                "the soul born, not awakened, was not told it has not learned Shunpo");
        helper.succeed();
    }

    /**
     * A Quincy Fullbringer who knows Hirenkyaku keeps it on the key, paid in reishi and not reiryoku; one of the first
     * Quincy tier, with no Hirenkyaku yet, takes Bringer Light instead of being told Hirenkyaku is not ready.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void aQuincyKeepsHirenkyaku(GameTestHelper helper) {
        ServerPlayer quincy = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(quincy);
        data.setQuincy(data.quincy().withBloodline(Bloodline.GEMISCHT).withDecided(true));
        data.setTier(PowerPath.QUINCY, 2);
        QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
        float reishi = QuincyLogic.reishi(data);
        FlashStep.perform(quincy, 1.0F, 0.0F);
        helper.assertTrue(data.reiryoku() == 100.0F && QuincyLogic.reishi(data) < reishi,
                "a Quincy who knows Hirenkyaku stepped for " + (100.0F - data.reiryoku()) + " reiryoku and "
                        + (reishi - QuincyLogic.reishi(data)) + " reishi");

        ServerPlayer first = awakened(helper, 3.5);
        SoulData firstData = SoulLogic.get(first);
        firstData.setQuincy(firstData.quincy().withBloodline(Bloodline.GEMISCHT).withDecided(true));
        firstData.setTier(PowerPath.QUINCY, 1);
        FlashStep.perform(first, 1.0F, 0.0F);
        helper.assertTrue(Math.abs(firstData.reiryoku() - 97.0F) < 0.01F,
                "a first-tier Quincy Fullbringer did not take Bringer Light, its reiryoku is " + firstData.reiryoku());
        helper.succeed();
    }

    /** Whether this soul stepped from where it stood, and how far: carried about this many blocks for this reiryoku. */
    private static void assertStep(GameTestHelper helper, ServerPlayer player, double blocks, float left, String who) {
        SoulData data = SoulLogic.get(player);
        Vec3 start = player.position();
        player.setOnGround(true);
        FlashStep.perform(player, 1.0F, 0.0F);
        double moved = Math.hypot(player.getX() - start.x, player.getZ() - start.z);
        helper.assertTrue(Math.abs(moved - blocks) < 0.3 && Math.abs(data.reiryoku() - left) < 0.01F,
                who + " was carried " + moved + " blocks and left " + data.reiryoku() + " reiryoku, not " + blocks
                        + " and " + left);
    }

    /**
     * Shunpo kept by a Substitute Fullbringer who can flash step, with Hohō gained, and Bringer Light for one who has
     * not learnt Shunpo yet; Bringer Light for a Quincy Fullbringer whose power Letzt Stil sealed; a shorter step under
     * Slowness; and no step on reishi footing, nor for a body its inner Hollow holds, which is told why.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void whoElseSteps(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        ServerPlayer substitute = awakened(helper, 1.5);
        SoulData substituteData = SoulLogic.get(substitute);
        substituteData.setTier(PowerPath.SHINIGAMI, 1);
        substituteData.setLevel(Stat.HOHO, BleachConfig.get(BleachConfig.SHUNPO_MIN_HOHO_LEVEL));
        int hoho = substituteData.xp(Stat.HOHO);
        // Shunpo at the fifth Hohō level: 6 blocks and 0.2 for each level, for 5%.
        assertStep(helper, substitute, 7.0, 95.0F, "a Substitute Fullbringer who can flash step");
        helper.assertTrue(substituteData.xp(Stat.HOHO) > hoho, "the Substitute's Shunpo trained no Hohō");

        ServerPlayer novice = awakened(helper, 11.5);
        SoulData noviceData = SoulLogic.get(novice);
        noviceData.setTier(PowerPath.SHINIGAMI, 1);
        noviceData.setLevel(Stat.HOHO, BleachConfig.get(BleachConfig.SHUNPO_MIN_HOHO_LEVEL) - 1);
        assertStep(helper, novice, 6.0, 97.0F, "a Substitute Fullbringer who has not learnt Shunpo");

        ServerPlayer sealed = awakened(helper, 3.5);
        SoulData sealedData = SoulLogic.get(sealed);
        sealedData.setQuincy(sealedData.quincy().withBloodline(Bloodline.GEMISCHT).withDecided(true));
        sealedData.setTier(PowerPath.QUINCY, 2);
        QuincyArtsLogic.setArts(sealedData, QuincyArtsLogic.arts(sealedData).withStage(QuincyStage.SEALED, now));
        assertStep(helper, sealed, 6.0, 97.0F, "a Quincy Fullbringer sealed by Letzt Stil");

        ServerPlayer slowed = awakened(helper, 5.5);
        slowed.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
        assertStep(helper, slowed, 4.5, 97.0F, "a Fullbringer under Slowness I");

        ServerPlayer footed = awakened(helper, 7.5);
        footed.getData(SoulAttachments.FOOTING).active = true;
        assertStep(helper, footed, 0.0, 100.0F, "a Fullbringer on reishi footing");
        helper.assertTrue(shown(footed, "message.bleach.bringer_light.ground"),
                "the Fullbringer on reishi footing was not told it needs ground");

        ServerPlayer seized = awakened(helper, 9.5);
        FullbringReleaseTests.seize(helper, seized, SoulLogic.get(seized), now);
        assertStep(helper, seized, 0.0, 100.0F, "a Fullbringer whose Hollow holds its body");
        helper.assertTrue(shown(seized, "message.bleach.visored.takeover.sealed"),
                "the seized Fullbringer was not told its Hollow holds its body");
        helper.succeed();
    }

    /** A step facing a wall two blocks high goes nowhere, costs nothing and says the way is blocked. */
    @GameTest(template = "field", batch = "bringer_light")
    public static void aStepWithNowhereToGo(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 3, 2), Blocks.STONE);
        ServerPlayer player = awakened(helper, 1.5);
        player.setYRot(0.0F);
        assertStep(helper, player, 0.0, 100.0F, "a Fullbringer facing a wall");
        helper.assertTrue(shown(player, "message.bleach.flash_step.blocked"),
                "the Fullbringer facing a wall was not told the way is blocked");
        helper.succeed();
    }

    /**
     * A Quincy Fullbringer who can also flash step takes Hirenkyaku with the Cross in hand, paid in reishi; with the
     * hand emptied at once it keeps Shunpo, not Bringer Light: Shunpo waits out the same cooldown and steps once it has
     * passed.
     */
    @GameTest(template = "field", batch = "bringer_light")
    public static void hirenkyakuWithTheCross(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        data.setQuincy(data.quincy().withBloodline(Bloodline.GEMISCHT).withDecided(true));
        data.setTier(PowerPath.QUINCY, 2);
        data.setTier(PowerPath.SHINIGAMI, 1);
        data.setLevel(Stat.HOHO, BleachConfig.get(BleachConfig.SHUNPO_MIN_HOHO_LEVEL));
        QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
        float reishi = QuincyLogic.reishi(data);
        player.setYRot(0.0F);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.QUINCY_CROSS.get()));
        FlashStep.perform(player, 1.0F, 0.0F);
        helper.assertTrue(data.reiryoku() == 100.0F && QuincyLogic.reishi(data) < reishi,
                "with the Cross in hand the step cost " + (100.0F - data.reiryoku()) + " reiryoku and "
                        + (reishi - QuincyLogic.reishi(data)) + " reishi");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        assertStep(helper, player, 0.0, 100.0F, "Shunpo pressed at once after Hirenkyaku");
        helper.runAfterDelay(31, () -> {
            Vec3 start = player.position();
            player.setOnGround(true);
            FlashStep.perform(player, 1.0F, 0.0F);
            double moved = Math.hypot(player.getX() - start.x, player.getZ() - start.z);
            helper.assertTrue(Math.abs(data.reiryoku() - 95.0F) < 0.01F && Math.abs(moved - 7.0) < 0.3,
                    "Shunpo after the cooldown left " + data.reiryoku() + " reiryoku and moved " + moved
                            + " blocks, not 95 and 7");
            helper.succeed();
        });
    }
}
