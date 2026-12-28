package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Complete Fullbring, the second tier a Fullbringer reaches by mastering the Fullbring it was born with:
 * how much use it takes, that only an awakened soul masters anything, the stronger gifts of an object drawn out, the
 * look it gives, and how the mastery is saved with the soul.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullbringCompleteTests {
    private FullbringCompleteTests() {
    }

    /** An awakened Fullbringer of 40 reiryoku in its own body, joined at this x and cherishing an iron sword. */
    private static ServerPlayer awakened(GameTestHelper helper, double x) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(x, 2.0, 1.5));
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        UUID id = UUID.randomUUID();
        data.setFullbring(new FullbringProgress(true, Optional.of(id)));
        data.setTier(PowerPath.FULLBRING, 1);
        player.setData(SoulAttachments.SOUL, data);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), id, 20));
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        player.setOnGround(true);
        return player;
    }

    /** The amount the released weapon's gift adds to this soul's attack damage, or 0 if it has none. */
    private static double weaponGift(ServerPlayer player) {
        AttributeInstance instance = player.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeModifier modifier = instance == null ? null : instance.getModifier(BleachMod.id("fullbring_weapon"));
        return modifier == null ? 0.0 : modifier.amount();
    }

    /** How many chat lines this soul was shown that say its Fullbring is complete. */
    private static int completeLines(ServerPlayer player) {
        int lines = 0;
        for (Component line : TestPlayers.chat(player)) {
            if (line.getContents() instanceof TranslatableContents contents
                    && "message.bleach.fullbring.complete".equals(contents.getKey())) {
                lines++;
            }
        }
        return lines;
    }

    /**
     * An awakened Fullbringer masters its Fullbring by using it, and the point that carries it past the mastery the
     * config asks for makes it Complete Fullbring: the second tier, 20 more reiryoku, one word in chat, and the
     * Complete Fullbring advancement at the next milestone check, which before gave only the Fullbring one. Mastery
     * past that point grows nothing more and says nothing more.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void masteryBringsCompleteFullbring(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        int almost = FullbringLogic.completeMastery() - 1;
        FullbringEvents.train(player, data, almost);
        helper.assertTrue(!FullbringLogic.isComplete(data),
                "the soul reached Complete Fullbring at " + data.fullbring().mastery() + " mastery, not " + almost);
        helper.assertTrue(data.fullbring().mastery() == almost,
                "the soul has " + data.fullbring().mastery() + " mastery, not " + almost);
        helper.assertTrue(FullbringLogic.tier(data) == 1,
                "the soul is at Fullbring tier " + FullbringLogic.tier(data) + ", not 1");
        helper.assertTrue(completeLines(player) == 0,
                "the soul was told its Fullbring is complete " + completeLines(player) + " times too early");
        Milestones.check(player, data);
        helper.assertTrue(DangaiTests.earned(player, "fullbring") && !DangaiTests.earned(player, "complete_fullbring"),
                "the milestone check did not give the awakened soul only the Fullbring advancement");
        FullbringEvents.train(player, data, 1);
        helper.assertTrue(FullbringLogic.isComplete(data),
                "the soul is not at Complete Fullbring with " + data.fullbring().mastery() + " mastery");
        helper.assertTrue(FullbringLogic.tier(data) == FullbringLogic.COMPLETE,
                "the soul is at Fullbring tier " + FullbringLogic.tier(data) + ", not " + FullbringLogic.COMPLETE);
        helper.assertTrue(Math.abs(data.maxReiryoku() - 60.0) < 0.01,
                "Complete Fullbring left the soul's maximum reiryoku at " + data.maxReiryoku() + ", not 60");
        helper.assertTrue(completeLines(player) == 1,
                "the soul was told its Fullbring is complete " + completeLines(player) + " times, not once");
        Milestones.check(player, data);
        helper.assertTrue(DangaiTests.earned(player, "fullbring") && DangaiTests.earned(player, "complete_fullbring"),
                "the milestone check gave the complete soul no Fullbring or Complete Fullbring advancement");
        FullbringEvents.train(player, data, 5);
        helper.assertTrue(data.fullbring().mastery() == FullbringLogic.completeMastery() + 5,
                "the soul has " + data.fullbring().mastery() + " mastery after 5 more points, not "
                        + (FullbringLogic.completeMastery() + 5));
        helper.assertTrue(FullbringLogic.tier(data) == FullbringLogic.COMPLETE,
                "more mastery put the soul back to Fullbring tier " + FullbringLogic.tier(data));
        helper.assertTrue(completeLines(player) == 1,
                "the soul was told its Fullbring is complete " + completeLines(player) + " times, not once");
        helper.assertTrue(Math.abs(data.maxReiryoku() - 60.0) < 0.01,
                "5 more points of mastery grew the soul's maximum reiryoku to " + data.maxReiryoku() + ", not 60");
        helper.succeed();
    }

    /**
     * A soul born with the Fullbring but not yet awakened masters nothing: points spent on it leave its mastery at 0
     * and its tier at 0, and it is never told its Fullbring is complete.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void onlyAnAwakenedSoulMasters(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        data.setTier(PowerPath.FULLBRING, 0);
        FullbringEvents.train(player, data, FullbringLogic.completeMastery());
        helper.assertTrue(data.fullbring().mastery() == 0,
                "the unawakened soul has " + data.fullbring().mastery() + " mastery, not 0");
        helper.assertTrue(FullbringLogic.tier(data) == 0,
                "the unawakened soul is at Fullbring tier " + FullbringLogic.tier(data) + ", not 0");
        helper.assertTrue(completeLines(player) == 0,
                "the unawakened soul was told its Fullbring is complete " + completeLines(player) + " times");
        helper.succeed();
    }

    /**
     * The object a Fullbringer cherishes gives its weapon gift at 5.0 while the Fullbring is only awakened, and at
     * 7.5 once the soul is at Complete Fullbring and the object is kept again; sealing the object takes the gift away.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void completeGiftsAreStronger(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE);
        helper.assertTrue(Math.abs(weaponGift(player) - 5.0) < 1.0E-6,
                "the released sword gives " + weaponGift(player) + " attack damage, not 5");
        FullbringEvents.train(player, data, FullbringLogic.completeMastery());
        FullbringEvents.keep(player, data);
        helper.assertTrue(Math.abs(weaponGift(player) - 7.5) < 1.0E-6,
                "the released sword gives " + weaponGift(player) + " attack damage when complete, not 7.5");
        FullbringEvents.onKey(player, data, ZanpakutoKey.SEAL);
        helper.assertTrue(Math.abs(weaponGift(player)) < 1.0E-6,
                "the sealed sword still gives " + weaponGift(player) + " attack damage");
        helper.succeed();
    }

    /**
     * Using the Fullbring masters it: a Bringer Light step off the ground gives its mastery and the Bringer Light
     * advancement, though one refused in the air gives neither, and the real ticks keep a released sword for the soul
     * and master it once a second, while a sword only held masters nothing.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void stepsAndReleasesMaster(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        player.setOnGround(false);
        FlashStep.perform(player, 1.0F, 0.0F);
        helper.assertTrue(data.fullbring().mastery() == 0 && !DangaiTests.earned(player, "bringer_light"),
                "a step refused in the air gave " + data.fullbring().mastery() + " mastery or the advancement");
        player.setOnGround(true);
        FlashStep.perform(player, 1.0F, 0.0F);
        helper.assertTrue(data.fullbring().mastery() == FullbringEvents.BRINGER_LIGHT_MASTERY,
                "the step gave " + data.fullbring().mastery() + " mastery, not "
                        + FullbringEvents.BRINGER_LIGHT_MASTERY);
        helper.assertTrue(DangaiTests.earned(player, "bringer_light"),
                "the step earned no Bringer Light advancement");
        ServerPlayer other = awakened(helper, 5.5);
        SoulData otherData = SoulLogic.get(other);
        FullbringEvents.onKey(other, otherData, ZanpakutoKey.RELEASE);
        ServerPlayer holder = awakened(helper, 9.5);
        SoulData holderData = SoulLogic.get(holder);
        helper.runAfterDelay(41, () -> {
            int mastery = otherData.fullbring().mastery();
            helper.assertTrue(mastery >= 2 && mastery <= 3,
                    "the kept sword gave the soul " + mastery + " mastery, not 2 or 3");
            helper.assertTrue(holderData.fullbring().mastery() == 0,
                    "a sword only held, never drawn out, gave the soul " + holderData.fullbring().mastery() + " mastery");
            helper.succeed();
        });
    }

    /**
     * An operator who sets a Complete Fullbringer back to tier 1 clears its mastery, so its next point does not make
     * it Complete again nor grow it a second time, and so does setting it to tier 0; setting a tier on a soul not yet
     * Complete, keeping it Complete or setting another path's tier leaves its mastery as it was.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void settingBackClearsMastery(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        String target = BossLedgerTests.named(player, "bleach_fullbring_back");
        FullbringEvents.train(player, data, FullbringLogic.completeMastery());
        helper.assertTrue(FullbringLogic.isComplete(data),
                "the soul is not at Complete Fullbring with " + data.fullbring().mastery() + " mastery");
        helper.assertTrue(Math.abs(data.maxReiryoku() - 60.0) < 0.01,
                "Complete Fullbring left the soul's maximum reiryoku at " + data.maxReiryoku() + ", not 60");
        GateTests.run(helper.getLevel(), "bleach tier " + target + " fullbring 2");
        helper.assertTrue(data.fullbring().mastery() == FullbringLogic.completeMastery(),
                "keeping a Complete Fullbringer Complete cleared its mastery to " + data.fullbring().mastery());
        GateTests.run(helper.getLevel(), "bleach tier " + target + " shinigami 0");
        helper.assertTrue(FullbringLogic.isComplete(data)
                        && data.fullbring().mastery() == FullbringLogic.completeMastery(),
                "setting another path's tier on a Complete Fullbringer left it Complete "
                        + FullbringLogic.isComplete(data) + " with " + data.fullbring().mastery() + " mastery");
        GateTests.run(helper.getLevel(), "bleach tier " + target + " fullbring 1");
        helper.assertTrue(FullbringLogic.tier(data) == 1 && data.fullbring().mastery() == 0,
                "the soul is at Fullbring tier " + FullbringLogic.tier(data) + " with "
                        + data.fullbring().mastery() + " mastery, not tier 1 with 0 mastery");
        FullbringEvents.train(player, data, 1);
        helper.assertTrue(!FullbringLogic.isComplete(data) && data.fullbring().mastery() == 1
                        && Math.abs(data.maxReiryoku() - 60.0) < 0.01,
                "one more point left the soul Complete " + FullbringLogic.isComplete(data) + " with "
                        + data.fullbring().mastery() + " mastery and " + data.maxReiryoku()
                        + " maximum reiryoku, where it should be not Complete, at 1 mastery and 60 reiryoku");
        FullbringEvents.train(player, data, 399);
        helper.assertTrue(FullbringLogic.tier(data) == 1 && data.fullbring().mastery() == 400,
                "the soul is at Fullbring tier " + FullbringLogic.tier(data) + " with "
                        + data.fullbring().mastery() + " mastery, not tier 1 with 400 mastery");
        GateTests.run(helper.getLevel(), "bleach tier " + target + " fullbring 1");
        helper.assertTrue(data.fullbring().mastery() == 400,
                "setting a soul not yet Complete to tier 1 cleared its mastery to " + data.fullbring().mastery());
        FullbringEvents.train(player, data, 500);
        helper.assertTrue(FullbringLogic.isComplete(data), "the soul mastered again is not Complete");
        GateTests.run(helper.getLevel(), "bleach tier " + target + " fullbring 0");
        helper.assertTrue(FullbringLogic.tier(data) == 0 && data.fullbring().mastery() == 0,
                "setting a Complete Fullbringer to tier 0 left it at tier " + FullbringLogic.tier(data) + " with "
                        + data.fullbring().mastery() + " mastery");
        helper.succeed();
    }

    /**
     * The look of Complete Fullbring is told by the object alone, as every client is sent it: none for an awakened
     * soul's release, the sword's from the tick its soul completes its Fullbring, none while the sword is set aside or
     * once the soul is set back, and none once sealed. A soul already Complete has it from the release.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void completeLookFollowsTheObject(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        Optional<FullbringKind> none = Optional.empty();
        Optional<FullbringKind> weapon = Optional.of(FullbringKind.WEAPON);
        assertLook(helper, player, none, "before any release");
        FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE);
        FullbringEvents.keep(player, data);
        helper.assertTrue(FullbringLogic.isReleased(player.getMainHandItem()), "the awakened soul's sword was not drawn out");
        assertLook(helper, player, none, "drawn out by a soul only awakened");
        FullbringEvents.train(player, data, FullbringLogic.completeMastery());
        FullbringEvents.keep(player, data);
        assertLook(helper, player, weapon, "completed while drawn out");
        ItemStack sword = player.getMainHandItem();
        player.getInventory().selected = 1;
        assertLook(helper, player, none, "with the sword set aside");
        player.getInventory().selected = 0;
        assertLook(helper, player, weapon, "with the sword back in hand");
        // As the command sets it back, its mastery gone too, so the next second drawn out does not complete it again.
        data.setFullbring(data.fullbring().withMastery(0));
        data.setTier(PowerPath.FULLBRING, FullbringLogic.AWAKENED);
        FullbringEvents.keep(player, data);
        helper.assertTrue(FullbringLogic.isReleased(sword), "setting the soul back sealed its sword");
        assertLook(helper, player, none, "set back to tier 1");
        data.setTier(PowerPath.FULLBRING, FullbringLogic.COMPLETE);
        FullbringEvents.onKey(player, data, ZanpakutoKey.SEAL);
        assertLook(helper, player, none, "sealed");
        data.setReiryoku((float) data.maxReiryoku());
        FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE);
        assertLook(helper, player, weapon, "drawn out by a Complete soul");
        helper.succeed();
    }

    /**
     * The look goes by the kind of object, where that kind counts and for its own Fullbringer alone: boots on the feet
     * but not in the hand, a clock in the off hand, and nothing for someone else who holds the object.
     */
    @GameTest(template = "field", batch = "fullbring_complete")
    public static void completeLookGoesByKindAndOwner(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        ServerPlayer other = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(5.5, 2.0, 1.5));
        ItemStack boots = new ItemStack(Items.IRON_BOOTS), clock = new ItemStack(Items.CLOCK);
        for (ItemStack object : new ItemStack[] {boots, clock}) {
            object.set(ModComponents.FULLBRING_BOND.get(),
                    new FullbringBond(player.getUUID(), UUID.randomUUID(), 20, true, true));
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, boots.copy());
        assertLook(helper, player, Optional.empty(), "with the boots in hand");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        assertLook(helper, player, Optional.of(FullbringKind.FOOTWEAR), "with the boots on");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.OFFHAND, clock);
        assertLook(helper, player, Optional.of(FullbringKind.KEEPSAKE), "with the clock in the off hand");
        other.setItemSlot(EquipmentSlot.OFFHAND, clock.copy());
        assertLook(helper, other, Optional.empty(), "holding someone else's clock");
        helper.succeed();
    }

    /** Asserts this player shows the look of this kind of object, or none. */
    private static void assertLook(GameTestHelper helper, ServerPlayer player, Optional<FullbringKind> wanted, String when) {
        Optional<FullbringKind> look = FullbringLogic.completeLook(player);
        helper.assertTrue(look.equals(wanted), when + ", the look of Complete Fullbring is " + look + ", not " + wanted);
    }

    /**
     * The mastery a soul earns is saved with its soul: it reads back whole, a missing, a bad or a negative mastery
     * reads as 0 without losing the birth trait, and changing the trait or the cherished object keeps the mastery.
     */
    @GameTest(template = "empty", batch = "fullbring_complete")
    public static void masteryIsSaved(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        FullbringProgress progress = new FullbringProgress(true, Optional.of(id), 345);
        Tag saved = FullbringProgress.CODEC.encodeStart(NbtOps.INSTANCE, progress).getOrThrow();
        FullbringProgress read = FullbringProgress.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.equals(progress), "the saved progress read back as " + read + ", not " + progress);
        CompoundTag without = (CompoundTag) saved.copy();
        without.remove("mastery");
        int missing = FullbringProgress.CODEC.parse(NbtOps.INSTANCE, without).getOrThrow().mastery();
        helper.assertTrue(missing == 0, "a save with no mastery read as " + missing + ", not 0");
        CompoundTag negative = (CompoundTag) saved.copy();
        negative.putInt("mastery", -7);
        int low = FullbringProgress.CODEC.parse(NbtOps.INSTANCE, negative).getOrThrow().mastery();
        helper.assertTrue(low == 0, "a mastery of -7 read as " + low + ", not 0");
        CompoundTag wrong = (CompoundTag) saved.copy();
        wrong.putString("mastery", "x");
        FullbringProgress bad = FullbringProgress.CODEC.parse(NbtOps.INSTANCE, wrong).getOrThrow();
        helper.assertTrue(bad.mastery() == 0 && bad.born(),
                "a mastery of \"x\" read as " + bad.mastery() + " mastery and born " + bad.born() + ", not 0 and true");
        helper.assertTrue(progress.withBorn(false).mastery() == 345,
                "dropping the birth trait left " + progress.withBorn(false).mastery() + " mastery, not 345");
        helper.assertTrue(progress.withCherished(id).mastery() == 345,
                "cherishing the object again left " + progress.withCherished(id).mastery() + " mastery, not 345");
        helper.assertTrue(new FullbringProgress(true, Optional.empty(), -3).mastery() == 0,
                "a mastery of -3 was kept as " + new FullbringProgress(true, Optional.empty(), -3).mastery()
                        + ", not 0");
        helper.assertTrue(FullbringProgress.NONE.mastery() == 0,
                "no Fullbring at all has " + FullbringProgress.NONE.mastery() + " mastery, not 0");
        helper.succeed();
    }
}
