package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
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
 * Tests for the Fullbring's release and seal: what a released cherished object gives the one who drew out its
 * soul, what a release costs and drains, and who the release key does not answer for.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullbringReleaseTests {
    private FullbringReleaseTests() {
    }

    /** An awakened Fullbringer of 40 reiryoku, joined to the test, cherishing this object in this slot. */
    private static ServerPlayer awakened(GameTestHelper helper, double x, ItemStack object, EquipmentSlot slot) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(x, 2.0, 1.5));
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        UUID id = UUID.randomUUID();
        data.setFullbring(new FullbringProgress(true, Optional.of(id)));
        data.setTier(PowerPath.FULLBRING, 1);
        player.setData(SoulAttachments.SOUL, data);
        object.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), id, 20));
        player.setItemSlot(slot, object);
        return player;
    }

    /** A gift a released object can give: its modifier's name, what it changes, by how much and how. */
    private record Gift(String name, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
    }

    /** Every gift a released object can give, at the sizes the config gives them now. */
    private static List<Gift> gifts() {
        return List.of(
                new Gift("fullbring_weapon", Attributes.ATTACK_DAMAGE,
                        BleachConfig.get(BleachConfig.FULLBRING_WEAPON_DAMAGE), AttributeModifier.Operation.ADD_VALUE),
                new Gift("fullbring_footwear", Attributes.MOVEMENT_SPEED,
                        BleachConfig.get(BleachConfig.FULLBRING_FOOTWEAR_SPEED),
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new Gift("fullbring_footwear_fall", Attributes.SAFE_FALL_DISTANCE, 4.0,
                        AttributeModifier.Operation.ADD_VALUE),
                new Gift("fullbring_keepsake", Attributes.ARMOR, BleachConfig.get(BleachConfig.FULLBRING_KEEPSAKE_ARMOR),
                        AttributeModifier.Operation.ADD_VALUE),
                new Gift("fullbring_keepsake_toughness", Attributes.ARMOR_TOUGHNESS, 2.0,
                        AttributeModifier.Operation.ADD_VALUE));
    }

    /** Asserts this player has these gifts, each of its size and kind, and no other gift of a released object. */
    private static void assertGifts(GameTestHelper helper, ServerPlayer player, String when, String... names) {
        List<String> wanted = List.of(names);
        for (Gift gift : gifts()) {
            AttributeInstance instance = player.getAttribute(gift.attribute());
            AttributeModifier modifier = instance == null ? null : instance.getModifier(BleachMod.id(gift.name()));
            boolean right = wanted.contains(gift.name())
                    ? modifier != null && Math.abs(modifier.amount() - gift.amount()) < 1.0E-6
                    && modifier.operation() == gift.operation()
                    : modifier == null;
            helper.assertTrue(right, when + ", the gift " + gift.name() + " is " + modifier);
        }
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
     * An awakened Fullbringer draws out the soul of the sword it cherishes, keeps the sword's gift while it holds
     * the sword, paying for each tick, is told a second release is already done, has neither gift nor cost while the
     * sword is put away, and seals the sword again with the seal key.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void releaseAndSealAWeapon(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = player.getMainHandItem();
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer");
        helper.assertTrue(FullbringLogic.isReleased(sword), "the cherished sword was not released");
        helper.assertTrue(Boolean.TRUE.equals(sword.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)),
                "the released sword does not glint");
        assertGifts(helper, player, "with the sword released", "fullbring_weapon");
        helper.assertTrue(Math.abs(data.reiryoku() - 38.0F) < 0.01F,
                "the release did not cost its share of the soul's reiryoku, the soul has " + data.reiryoku());
        helper.assertTrue(shown(player, "message.bleach.fullbring.released"),
                "the Fullbringer was not told its Fullbring is released");
        helper.assertFalse(SoulEvents.mayRegenerate(player, data), "reiryoku may refill with the sword drawn out");
        FullbringEvents.keep(player, data);
        helper.assertTrue(Math.abs(data.reiryoku() - 37.99F) < 0.001F,
                "a tick of the released Fullbring left the soul " + data.reiryoku() + ", not 37.99");
        assertGifts(helper, player, "with the sword kept", "fullbring_weapon");
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE)
                        && shown(player, "message.bleach.fullbring.already") && Math.abs(data.reiryoku() - 37.99F) < 0.001F,
                "releasing the released sword again was not refused for nothing, the soul has " + data.reiryoku());

        // Put away, the sword gives nothing and costs nothing.
        player.getInventory().setItem(9, sword);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        FullbringEvents.keep(player, data);
        assertGifts(helper, player, "with the released sword put away");
        helper.assertTrue(SoulEvents.mayRegenerate(player, data), "reiryoku may not refill with the sword put away");
        helper.assertTrue(Math.abs(data.reiryoku() - 37.99F) < 0.001F,
                "the released sword put away drained the soul to " + data.reiryoku());
        player.getInventory().setItem(9, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.SEAL),
                "the seal key was not the Fullbring's to answer");
        helper.assertTrue(!FullbringLogic.isReleased(sword), "the sword is still released after the seal");
        helper.assertTrue(sword.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) == null,
                "the sealed sword still glints");
        assertGifts(helper, player, "with the sword sealed");
        helper.assertTrue(SoulEvents.mayRegenerate(player, data), "reiryoku may not refill with the sword sealed");
        helper.assertTrue(shown(player, "message.bleach.fullbring.sealed"),
                "the Fullbringer was not told its Fullbring is sealed");
        helper.assertTrue(!FullbringEvents.onKey(player, data, ZanpakutoKey.SEAL),
                "a second seal was answered when nothing was left to seal");
        helper.succeed();
    }

    /**
     * Each kind of cherished object gives only its own gifts: a sword hits harder (see above), boots worn on the feet
     * quicken the step and soften the fall, a keepsake held in the off hand shields its bearer.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void eachKindItsOwnGift(GameTestHelper helper) {
        ServerPlayer boots = awakened(helper, 1.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData bootsData = SoulLogic.get(boots);
        helper.assertTrue(FullbringEvents.onKey(boots, bootsData, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer for the boots");
        assertGifts(helper, boots, "with the boots released", "fullbring_footwear", "fullbring_footwear_fall");

        ServerPlayer keepsake = awakened(helper, 3.5, new ItemStack(Items.CLOCK), EquipmentSlot.OFFHAND);
        SoulData keepsakeData = SoulLogic.get(keepsake);
        helper.assertTrue(FullbringEvents.onKey(keepsake, keepsakeData, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer for the keepsake");
        assertGifts(helper, keepsake, "with the keepsake released", "fullbring_keepsake", "fullbring_keepsake_toughness");
        helper.succeed();
    }

    /**
     * A soul run dry cannot pay to keep its Fullbring: its object is sealed with a word, and its gift goes.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void runningDryEndsIt(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = player.getMainHandItem();
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer");
        data.setReiryoku(0.01F);
        FullbringEvents.keep(player, data);
        helper.assertTrue(!FullbringLogic.isReleased(sword), "a dry soul's released sword was not sealed");
        assertGifts(helper, player, "with the soul run dry");
        helper.assertTrue(shown(player, "message.bleach.fullbring.spent"),
                "the Fullbringer was not told its Fullbring is spent");
        helper.succeed();
    }

    /**
     * Pressed as players press them, the keys reach the Fullbring: the release key draws out the cherished boots, and
     * each tick after pays for them with no refill; the seal key, with a zanpakutō in hand that has nothing to seal,
     * seals the boots. A soul that stops being a Fullbringer with its boots drawn out loses their gifts.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void keptEveryTick(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData data = SoulLogic.get(player);
        data.setReiryoku(20.0F);
        ShikaiEvents.onKey(player, ZanpakutoKey.RELEASE);
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        helper.assertTrue(FullbringLogic.isReleased(boots) && Math.abs(data.reiryoku() - 18.0F) < 0.01F,
                "the release key did not draw out the boots for 2, the soul has " + data.reiryoku());

        ServerPlayer reset = awakened(helper, 3.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        ShikaiEvents.onKey(reset, ZanpakutoKey.RELEASE);
        reset.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        helper.runAfterDelay(40, () -> {
            // 40 ticks at 0.01 each, and nothing refilled.
            helper.assertTrue(data.reiryoku() < 17.7F && data.reiryoku() > 17.5F,
                    "40 ticks of the boots drawn out left the soul " + data.reiryoku() + ", not about 17.6");
            assertGifts(helper, reset, "with a soul no longer a Fullbringer");
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASAUCHI.get()));
            ShikaiEvents.onKey(player, ZanpakutoKey.SEAL);
            helper.assertTrue(!FullbringLogic.isReleased(boots), "the seal key did not seal the boots behind a blade");
            helper.assertFalse(shown(player, ShikaiEvents.Result.NOT_RELEASED.messageKey()),
                    "the blade said it was not released when the boots were sealed");
            helper.succeed();
        });
    }

    /**
     * Who the release key does not answer for: a Fullbringer whose power has not awakened, one with no cherished
     * object at hand, one with a zanpakutō in the hand, one too weak to pay and keep a little back, and a soul out of
     * its body, which loses what a release gave it; and a Substitute's own power answers when nothing is at hand.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void whoCannotRelease(GameTestHelper helper) {
        ServerPlayer asleep = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData asleepData = SoulLogic.get(asleep);
        asleepData.setTier(PowerPath.FULLBRING, 0);
        helper.assertTrue(!FullbringEvents.onKey(asleep, asleepData, ZanpakutoKey.RELEASE),
                "a Fullbringer whose power has not awakened answered the release key");
        helper.assertTrue(!FullbringLogic.isReleased(asleep.getMainHandItem()),
                "the unawakened Fullbringer's sword was released");

        ServerPlayer emptyHanded = awakened(helper, 3.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData emptyData = SoulLogic.get(emptyHanded);
        emptyHanded.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        helper.assertTrue(FullbringEvents.onKey(emptyHanded, emptyData, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer with nothing at hand");
        helper.assertTrue(shown(emptyHanded, "message.bleach.fullbring.no_object"),
                "the Fullbringer was not told it has no cherished object at hand");

        ServerPlayer withZanpakuto = awakened(helper, 5.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData zanpakutoData = SoulLogic.get(withZanpakuto);
        withZanpakuto.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASAUCHI.get()));
        helper.assertTrue(!FullbringEvents.onKey(withZanpakuto, zanpakutoData, ZanpakutoKey.RELEASE),
                "the Fullbring answered the release key with a zanpakutō in the hand");
        helper.assertTrue(!FullbringLogic.isReleased(withZanpakuto.getItemBySlot(EquipmentSlot.FEET)),
                "the cherished boots were released behind a zanpakutō");

        ServerPlayer weak = awakened(helper, 7.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData weakData = SoulLogic.get(weak);
        // Just above the cost of 2, but not enough to keep a little back.
        weakData.setReiryoku(2.2F);
        helper.assertTrue(FullbringEvents.onKey(weak, weakData, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer for a soul too weak");
        helper.assertTrue(!FullbringLogic.isReleased(weak.getItemBySlot(EquipmentSlot.FEET)),
                "a soul too weak to pay released its cherished boots");
        helper.assertTrue(shown(weak, "message.bleach.fullbring.too_weak"),
                "the Fullbringer was not told it is too weak");
        helper.assertTrue(Math.abs(weakData.reiryoku() - 2.2F) < 0.0001F,
                "a failed release took reiryoku, the soul has " + weakData.reiryoku());

        ServerPlayer substitute = awakened(helper, 9.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData substituteData = SoulLogic.get(substitute);
        substitute.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        substituteData.setTier(PowerPath.SHINIGAMI, 1);
        helper.assertTrue(!FullbringEvents.onKey(substitute, substituteData, ZanpakutoKey.RELEASE),
                "the Fullbring answered the release key when a Substitute's own power should have");

        // Out of its body, a soul has no Fullbring to draw out, and one drawn out goes when the soul leaves its body.
        ServerPlayer ghost = awakened(helper, 11.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData ghostData = SoulLogic.get(ghost);
        helper.assertTrue(FullbringEvents.onKey(ghost, ghostData, ZanpakutoKey.RELEASE), "the ghost-to-be did not release");
        ghostData.setState(SoulState.PLUS);
        FullbringEvents.keep(ghost, ghostData);
        assertGifts(helper, ghost, "out of its body");
        helper.assertTrue(!FullbringEvents.onKey(ghost, ghostData, ZanpakutoKey.RELEASE),
                "a soul out of its body answered the release key");
        helper.succeed();
    }
}
