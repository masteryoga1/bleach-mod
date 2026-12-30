package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.BloodlineChoice;
import io.github.masteryoga1.bleach.quincy.BloodlineMode;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyEvents;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Fullbring: the birth trait, how the bloodline question settles it, and how it is saved.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullbringTests {
    /** How many times each answer is rolled. */
    private static final int ROLLS = 2000;

    private FullbringTests() {
    }

    /**
     * A soul's Fullbring trait is saved with it and comes back whole, even beside the Hollow souls it
     * carries, and even from a save that never had one or holds a bad value.
     */
    @GameTest(template = "empty")
    public static void fullbringSurvivesSaving(GameTestHelper helper) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true));
        data.setHollow(HollowProgress.NONE.withSouls(7));

        Tag saved = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        SoulData loaded = SoulData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(loaded.fullbring().equals(data.fullbring()), "the Fullbring loaded as " + loaded.fullbring());
        helper.assertTrue(loaded.hollow().souls() == 7,
                "the Hollow souls beside the Fullbring loaded as " + loaded.hollow().souls());
        helper.assertTrue(data.copy().fullbring().born(), "copying the soul lost the Fullbring");
        helper.assertTrue(data.forClient().fullbring().born(), "the client's copy lost the Fullbring");

        helper.assertTrue(saved instanceof CompoundTag, "a soul did not save as a compound tag");
        // A save from before the Fullbring had no Fullbring record, and keeps the Hollow beside it.
        CompoundTag older = ((CompoundTag) saved).copy();
        older.remove("fullbring");
        SoulData old = SoulData.CODEC.parse(NbtOps.INSTANCE, older).getOrThrow();
        helper.assertTrue(old.fullbring().equals(FullbringProgress.NONE), "a save without a Fullbring loaded it");
        helper.assertTrue(old.hollow().souls() == 7, "a save without a Fullbring lost the souls");

        // One bad value falls back on its own and keeps the rest.
        CompoundTag bad = ((CompoundTag) saved).copy();
        CompoundTag fullbring = new CompoundTag();
        fullbring.putString("born", "nonsense");
        bad.put("fullbring", fullbring);
        SoulData read = SoulData.CODEC.parse(NbtOps.INSTANCE, bad).getOrThrow();
        helper.assertTrue(!read.fullbring().born(), "a bad Fullbring loaded as born");
        helper.assertTrue(read.hollow().souls() == 7, "a bad Fullbring wiped the souls");
        helper.succeed();
    }

    /**
     * A soul born with the trait wakes alive after death, before its Fullbring awakens and after, or its first death would
     * end the path; with {@code [fullbring] death_into_plus} it lingers as a Plus like anyone; a Substitute is a Shinigami.
     */
    @GameTest(template = "empty")
    public static void theTraitHoldsASoulToItsBody(GameTestHelper helper) {
        for (int tier = 0; tier <= 1; tier++) {
            SoulData born = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
            born.setFullbring(born.fullbring().withBorn(true));
            born.setTier(PowerPath.FULLBRING, tier);
            SoulData woken = SoulLogic.afterDeath(born);
            helper.assertTrue(woken.state() == SoulState.HUMAN && woken.wasBloodReborn() && FullbringLogic.canBond(woken),
                    "a Fullbringer of tier " + tier + " came back as a " + woken.state());
            KidoTests.withConfig(BleachConfig.FULLBRING_DEATH_INTO_PLUS, true, () -> helper.assertTrue(
                    SoulLogic.afterDeath(born).state() == SoulState.PLUS, "with death_into_plus it did not linger"));
            born.setTier(PowerPath.SHINIGAMI, 1);
            helper.assertTrue(SoulLogic.afterDeath(born).state() == SoulState.SHINIGAMI, "a Substitute did not pass on");
        }
        helper.succeed();
    }

    /**
     * The birth trait follows the answer to the bloodline question: always for a survivor's child, never
     * for one who answered Human or Quincy, and now and then when fate decides, whatever blood it gave.
     */
    @GameTest(template = "empty")
    public static void birthTraitFollowsTheAnswer(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42L);
        for (int i = 0; i < ROLLS; i++) {
            Bloodline blood = QuincyLogic.rollBloodline(BloodlineChoice.SURVIVOR, random);
            helper.assertTrue(blood == Bloodline.NONE, "answering survivor gave " + blood + " blood");
            helper.assertTrue(FullbringLogic.rollBorn(BloodlineChoice.SURVIVOR, random),
                    "a survivor's child was not born a Fullbringer");
        }
        for (BloodlineChoice choice : List.of(BloodlineChoice.HUMAN, BloodlineChoice.QUINCY)) {
            for (int i = 0; i < ROLLS; i++) {
                helper.assertFalse(FullbringLogic.rollBorn(choice, random),
                        "answering " + choice + " gave a Fullbring trait");
            }
        }
        int born = 0;
        for (int i = 0; i < ROLLS; i++) {
            if (FullbringLogic.rollBorn(BloodlineChoice.FATE, random)) {
                born++;
            }
        }
        double share = born / (double) ROLLS;
        helper.assertTrue(share >= 0.025 && share <= 0.075,
                "letting fate decide gave a Fullbringer " + share + " of the time");
        helper.succeed();
    }

    /**
     * A soul given Fullbring power by command counts as born and is not asked about its birth; an old
     * save like that is settled once and then left alone.
     */
    @GameTest(template = "empty")
    public static void fullbringPowerSettlesTheQuestion(GameTestHelper helper) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        helper.assertTrue(QuincyLogic.needsBloodlineChoice(data), "a new Human is not asked about its birth");
        helper.assertFalse(FullbringLogic.isBorn(data), "a new Human was born a Fullbringer");

        data.setTier(PowerPath.FULLBRING, 1);
        helper.assertFalse(QuincyLogic.needsBloodlineChoice(data), "a soul given Fullbring power is asked again");
        helper.assertTrue(FullbringLogic.isBorn(data), "a soul given Fullbring power is not a Fullbringer");
        helper.assertTrue(FullbringLogic.settleOldSave(data), "an old Fullbring save was not settled");
        helper.assertTrue(data.fullbring().born(), "an old Fullbring save did not settle as born");
        helper.assertTrue(data.quincy().decided(), "an old Fullbring save was left undecided");
        helper.assertFalse(FullbringLogic.settleOldSave(data), "a settled Fullbring save was settled again");

        SoulData answered = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        answered.setQuincy(answered.quincy().withDecided(true));
        answered.setTier(PowerPath.FULLBRING, 1);
        helper.assertFalse(FullbringLogic.settleOldSave(answered), "a Fullbringer who answered was settled again");
        helper.assertFalse(answered.fullbring().born(), "a Fullbringer who answered was written into the record");
        helper.assertTrue(FullbringLogic.isBorn(answered), "a soul given Fullbring power is not a Fullbringer");
        helper.succeed();
    }

    /**
     * A Human whose mother survived a Hollow is born a Fullbringer when it answers survivor, stays
     * without Quincy blood, and is told about it.
     */
    @GameTest(template = "field", batch = "fullbring_birth")
    public static void survivorsChildIsBornAFullbringer(GameTestHelper helper) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        player.setData(SoulAttachments.SOUL, data);

        BloodlineMode before = BleachConfig.get(BleachConfig.QUINCY_BLOODLINE_MODE);
        try {
            BleachConfig.QUINCY_BLOODLINE_MODE.set(BloodlineMode.CHOICE);
            QuincyEvents.onRefresh(player, data);
            QuincyEvents.chooseBloodline(player, BloodlineChoice.SURVIVOR);
        } finally {
            BleachConfig.QUINCY_BLOODLINE_MODE.set(before);
        }

        helper.assertTrue(data.fullbring().born(), "a survivor's child was not born a Fullbringer");
        helper.assertTrue(data.quincy().decided(), "a survivor's child was left undecided");
        helper.assertTrue(data.quincy().bloodline() == Bloodline.NONE,
                "a survivor's child has " + data.quincy().bloodline() + " blood");
        helper.assertFalse(QuincyLogic.needsBloodlineChoice(data), "a soul that answered is asked about its birth");
        boolean told = false;
        for (Component line : TestPlayers.chat(player)) {
            if (line.getContents() instanceof TranslatableContents contents
                    && "message.bleach.bloodline.survivor".equals(contents.getKey())) {
                told = true;
            }
        }
        helper.assertTrue(told, "the survivor's child was not told about the Fullbring");

        QuincyEvents.chooseBloodline(player, BloodlineChoice.QUINCY);
        helper.assertTrue(data.quincy().bloodline() == Bloodline.NONE,
                "answering again gave " + data.quincy().bloodline() + " blood");
        helper.succeed();
    }

    /**
     * Taking the Quincy power away asks a latent Fullbringer about its birth again, and the new answer settles
     * the trait; an awakened one stays born, decided and unasked.
     */
    @GameTest(template = "field", batch = "fullbring_birth")
    public static void resetAsksALatentFullbringerAgain(GameTestHelper helper) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true));
        data.setQuincy(data.quincy().withDecided(true));
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        player.setData(SoulAttachments.SOUL, data);

        BloodlineMode before = BleachConfig.get(BleachConfig.QUINCY_BLOODLINE_MODE);
        try {
            BleachConfig.QUINCY_BLOODLINE_MODE.set(BloodlineMode.CHOICE);
            QuincyEvents.resetQuincy(player);
            helper.assertTrue(QuincyLogic.needsBloodlineChoice(data), "a latent Fullbringer is not asked again");
            helper.assertTrue(data.fullbring().born(), "a latent Fullbring trait went before the new answer");
            QuincyEvents.chooseBloodline(player, BloodlineChoice.HUMAN);
            helper.assertFalse(data.fullbring().born(), "answering Human again kept the Fullbring trait");

            SoulData awakened = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
            awakened.setFullbring(new FullbringProgress(true));
            awakened.setQuincy(awakened.quincy().withDecided(true));
            awakened.setTier(PowerPath.FULLBRING, 1);
            ServerPlayer second = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 1.5));
            second.setData(SoulAttachments.SOUL, awakened);
            QuincyEvents.resetQuincy(second);
            helper.assertTrue(awakened.fullbring().born(), "an awakened Fullbringer lost the trait");
            helper.assertTrue(awakened.quincy().decided(), "an awakened Fullbringer was left undecided");
            helper.assertFalse(QuincyLogic.needsBloodlineChoice(awakened), "an awakened Fullbringer is asked again");
        } finally {
            BleachConfig.QUINCY_BLOODLINE_MODE.set(before);
        }
        helper.succeed();
    }

    /**
     * Letting fate decide can give Quincy blood and the Fullbring trait at once, and says both.
     */
    @GameTest(template = "field", batch = "fullbring_birth")
    public static void fateMayGiveBoth(GameTestHelper helper) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        player.setData(SoulAttachments.SOUL, data);

        BloodlineMode mode = BleachConfig.get(BleachConfig.QUINCY_BLOODLINE_MODE);
        double quincy = BleachConfig.get(BleachConfig.QUINCY_CHANCE);
        double born = BleachConfig.get(BleachConfig.FULLBRING_BIRTH_CHANCE);
        try {
            BleachConfig.QUINCY_BLOODLINE_MODE.set(BloodlineMode.CHOICE);
            BleachConfig.QUINCY_CHANCE.set(1.0);
            BleachConfig.FULLBRING_BIRTH_CHANCE.set(1.0);
            QuincyEvents.onRefresh(player, data);
            QuincyEvents.chooseBloodline(player, BloodlineChoice.FATE);
        } finally {
            BleachConfig.QUINCY_BLOODLINE_MODE.set(mode);
            BleachConfig.QUINCY_CHANCE.set(quincy);
            BleachConfig.FULLBRING_BIRTH_CHANCE.set(born);
        }

        helper.assertTrue(data.quincy().bloodline() != Bloodline.NONE, "a sure fate gave no Quincy blood");
        helper.assertTrue(data.fullbring().born(), "a sure fate gave no Fullbring trait beside the blood");
        boolean told = false;
        for (Component line : TestPlayers.chat(player)) {
            if (line.getContents() instanceof TranslatableContents contents
                    && "message.bleach.bloodline.survivor".equals(contents.getKey())) {
                told = true;
            }
        }
        helper.assertTrue(told, "a Quincy born a Fullbringer too was not told of the trait");
        helper.succeed();
    }

    /**
     * A soul may have Quincy blood and the Fullbring trait both, as Ichigo did, whichever command gives the
     * second.
     */
    @GameTest(template = "field")
    public static void aQuincyMayAlsoBeAFullbringer(GameTestHelper helper) {
        SoulData survivor = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        survivor.setFullbring(new FullbringProgress(true));
        ServerPlayer first = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        first.setData(SoulAttachments.SOUL, survivor);
        List<Component> said = GateTests.run(helper.getLevel(),
                "bleach quincy " + BossLedgerTests.named(first, "bleach_fullbring_survivor") + " bloodline gemischt");
        helper.assertTrue(survivor.quincy().bloodline() == Bloodline.GEMISCHT, "a Fullbringer was given "
                + survivor.quincy().bloodline() + " blood, not Gemischt: "
                + said.stream().map(Component::getString).toList());
        helper.assertTrue(survivor.fullbring().born(), "Quincy blood took the Fullbring trait away");

        SoulData quincy = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        quincy.setQuincy(quincy.quincy().withBloodline(Bloodline.ECHT).withDecided(true));
        ServerPlayer second = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 1.5));
        second.setData(SoulAttachments.SOUL, quincy);
        said = GateTests.run(helper.getLevel(),
                "bleach fullbring " + BossLedgerTests.named(second, "bleach_fullbring_echt") + " born on");
        helper.assertTrue(quincy.fullbring().born(), "an Echt Quincy was not given the Fullbring trait: "
                + said.stream().map(Component::getString).toList());
        helper.assertTrue(quincy.quincy().bloodline() == Bloodline.ECHT, "the Fullbring trait took the Quincy blood");
        helper.succeed();
    }
}
