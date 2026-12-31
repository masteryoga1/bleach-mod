package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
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
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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
     * An awakened Fullbringer draws out the soul of the sword it cherishes, which earns it Drawn Out, keeps
     * the sword's gift while it holds the sword, paying for each tick, is told a second release is already done,
     * has no gift and no refill but goes on paying while the sword is put away a moment, and seals the sword again
     * with the seal key.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void releaseAndSealAWeapon(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = player.getMainHandItem();
        helper.assertTrue(!DangaiTests.earned(player, "fullbring_release"),
                "an awakened Fullbringer earned Drawn Out before drawing anything out");
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer");
        helper.assertTrue(FullbringLogic.isReleased(sword), "the cherished sword was not released");
        helper.assertTrue(DangaiTests.earned(player, "fullbring_release"),
                "drawing out the cherished sword did not earn Drawn Out");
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

        // Put away a moment, the sword gives nothing, and the release goes on: no refill, even before its first tick
        // away is counted, and the drain goes on.
        player.getInventory().setItem(9, sword);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        helper.assertFalse(SoulEvents.mayRegenerate(player, data),
                "reiryoku may refill as soon as the sword is put away");
        FullbringEvents.keep(player, data);
        assertGifts(helper, player, "with the released sword put away");
        helper.assertFalse(SoulEvents.mayRegenerate(player, data), "reiryoku may refill with the sword put away");
        helper.assertTrue(Math.abs(data.reiryoku() - 37.98F) < 0.001F,
                "a tick with the released sword put away left the soul " + data.reiryoku() + ", not 37.98");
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
            assertGifts(helper, player, "with the boots sealed by the key");
            helper.assertFalse(shown(player, ShikaiEvents.Result.NOT_RELEASED.messageKey()),
                    "the blade said it was not released when the boots were sealed");
            helper.succeed();
        });
    }

    /** A soul that falls asleep, or turns spectator, with its sword drawn out lets go: the sword is sealed. */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void sleepOrWatchingLetsGo(GameTestHelper helper) {
        ServerPlayer sleeper = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData sleeperData = SoulLogic.get(sleeper);
        helper.assertTrue(FullbringEvents.onKey(sleeper, sleeperData, ZanpakutoKey.RELEASE), "the sleeper did not release");
        sleeper.startSleeping(sleeper.blockPosition());
        FullbringEvents.keep(sleeper, sleeperData);
        helper.assertTrue(!FullbringLogic.isReleased(sleeper.getMainHandItem()), "a soul asleep kept its sword drawn out");
        assertGifts(helper, sleeper, "asleep");

        ServerPlayer watcher = awakened(helper, 3.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData watcherData = SoulLogic.get(watcher);
        helper.assertTrue(FullbringEvents.onKey(watcher, watcherData, ZanpakutoKey.RELEASE), "the watcher did not release");
        watcher.setGameMode(GameType.SPECTATOR);
        FullbringEvents.keep(watcher, watcherData);
        helper.assertTrue(!FullbringLogic.isReleased(watcher.getMainHandItem()), "a spectator kept its sword drawn out");
        assertGifts(helper, watcher, "as a spectator");
        helper.succeed();
    }

    /**
     * Set aside a moment, as when the hotbar is scrolled past it, a drawn-out sword stays drawn out and drains, but
     * gives nothing, masters nothing and lets nothing refill, and the reconcile spares it but not a released object of
     * another bond; taken back, it gives its gift again for no new cost; boots taken off and put back on stay drawn out
     * too. Set aside for a second, the sword's soul sleeps again, with a word, and the reconcile seals it. While set
     * aside the release key costs nothing and the seal key ends it; running dry seals it where it lies; sleeping or
     * watching lets go at once; a chest closed on it ends it with no word of fading, and one closed on another
     * released object leaves it be.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void aMomentSetAside(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        // A whole second, so each tick kept at hand masters the Fullbring.
        player.tickCount = 40;
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE), "the sword did not release");
        ItemStack sword = player.getMainHandItem();
        float paid = data.reiryoku();
        float drain = FullbringLogic.releaseDrainPerTick(data);
        int mastery = data.fullbring().mastery();
        ItemStack stray = new ItemStack(Items.CLOCK);
        stray.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), UUID.randomUUID(), 0, true));
        player.getInventory().setItem(9, stray);

        player.getInventory().selected = 1;
        for (int i = 0; i < FullbringEvents.AWAY_TICKS - 1; i++) {
            FullbringEvents.keep(player, data);
        }
        FullbringEvents.reconcile(player, data);
        helper.assertTrue(FullbringLogic.isReleased(sword), "the sword let go while it was set aside");
        helper.assertTrue(!FullbringLogic.isReleased(stray), "the reconcile spared a released clock of another bond");
        helper.assertTrue(Math.abs(paid - data.reiryoku() - 19 * drain) < 0.001F,
                "set aside 19 ticks, the sword cost " + (paid - data.reiryoku()) + ", not 19 ticks' drain");
        helper.assertFalse(SoulEvents.mayRegenerate(player, data), "reiryoku may refill with the sword set aside");
        helper.assertTrue(data.fullbring().mastery() == mastery, "the sword set aside mastered the Fullbring");
        assertGifts(helper, player, "set aside");

        float before = data.reiryoku();
        player.getInventory().selected = 0;
        FullbringEvents.keep(player, data);
        helper.assertTrue(FullbringLogic.isReleased(sword), "the sword let go when it was taken back");
        helper.assertTrue(Math.abs(before - data.reiryoku() - drain) < 0.001F,
                "taking the sword back cost " + (before - data.reiryoku()) + ", not one tick's drain");
        helper.assertTrue(data.fullbring().mastery() == mastery + 1,
                "the sword taken back did not master the Fullbring");
        assertGifts(helper, player, "taken back", "fullbring_weapon");

        player.getInventory().selected = 1;
        for (int i = 0; i < FullbringEvents.AWAY_TICKS - 1; i++) {
            FullbringEvents.keep(player, data);
        }
        FullbringEvents.reconcile(player, data);
        helper.assertTrue(FullbringLogic.isReleased(sword), "the sword let go before its twentieth tick away");
        helper.assertTrue(!shown(player, "message.bleach.fullbring.away"), "the away line came too early");

        // One who eats has the time for it: the sword waits, and is still paid for.
        player.getInventory().setItem(1, new ItemStack(Items.GOLDEN_APPLE));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        float eating = data.reiryoku();
        for (int i = 0; i < 3 * FullbringEvents.AWAY_TICKS; i++) {
            FullbringEvents.keep(player, data);
        }
        helper.assertTrue(!shown(player, "message.bleach.fullbring.away") && data.reiryoku() < eating, "the sword did not wait for one who ate");
        player.stopUsingItem();

        FullbringEvents.keep(player, data);
        helper.assertTrue(shown(player, "message.bleach.fullbring.away"), "the end of the release went unspoken");
        FullbringEvents.reconcile(player, data);
        helper.assertTrue(!FullbringLogic.isReleased(sword), "the reconcile left the sword drawn out");
        player.getInventory().selected = 0;
        FullbringEvents.keep(player, data);
        assertGifts(helper, player, "sealed");
        helper.assertTrue(!FullbringLogic.isReleased(sword), "the sealed sword was drawn out again");

        ServerPlayer bootsPlayer = awakened(helper, 3.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData bootsSoul = SoulLogic.get(bootsPlayer);
        boolean bootsDrew = FullbringEvents.onKey(bootsPlayer, bootsSoul, ZanpakutoKey.RELEASE);
        helper.assertTrue(bootsDrew, "the boots did not release");
        ItemStack boots = bootsPlayer.getItemBySlot(EquipmentSlot.FEET);
        bootsPlayer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        bootsPlayer.getInventory().setItem(9, boots);
        for (int i = 0; i < 5; i++) {
            FullbringEvents.keep(bootsPlayer, bootsSoul);
        }
        bootsPlayer.getInventory().setItem(9, ItemStack.EMPTY);
        bootsPlayer.setItemSlot(EquipmentSlot.FEET, boots);
        FullbringEvents.keep(bootsPlayer, bootsSoul);
        helper.assertTrue(FullbringLogic.isReleased(boots), "the boots let go when they were put back on");
        assertGifts(helper, bootsPlayer, "boots put back on", "fullbring_footwear", "fullbring_footwear_fall");

        ServerPlayer sealer = setAside(helper, 5.5);
        SoulData sealerData = SoulLogic.get(sealer);
        ItemStack sealerSword = sealer.getInventory().getItem(0);
        float left = sealerData.reiryoku();
        helper.assertTrue(FullbringEvents.onKey(sealer, sealerData, ZanpakutoKey.RELEASE)
                        && sealerData.reiryoku() == left && FullbringLogic.isReleased(sealerSword),
                "the release key with the sword set aside was not refused for nothing");
        helper.assertTrue(FullbringEvents.onKey(sealer, sealerData, ZanpakutoKey.SEAL)
                        && !FullbringLogic.isReleased(sealerSword) && shown(sealer, "message.bleach.fullbring.sealed"),
                "the seal key left the sword set aside drawn out, or said nothing");
        sealer.getInventory().selected = 0;
        FullbringEvents.keep(sealer, sealerData);
        assertGifts(helper, sealer, "with the sword sealed while set aside");

        for (int i = 0; i < 2; i++) {
            boolean asleep = i == 0;
            ServerPlayer gone = setAside(helper, 7.5 + 2 * i);
            if (asleep) {
                gone.startSleeping(gone.blockPosition());
            } else {
                gone.setGameMode(GameType.SPECTATOR);
            }
            FullbringEvents.keep(gone, SoulLogic.get(gone));
            if (asleep) {
                gone.stopSleeping();
            } else {
                gone.setGameMode(GameType.SURVIVAL);
            }
            gone.getInventory().selected = 0;
            FullbringEvents.keep(gone, SoulLogic.get(gone));
            String who = asleep ? "a soul that slept" : "a soul that watched";
            helper.assertTrue(!FullbringLogic.isReleased(gone.getMainHandItem())
                            && !shown(gone, "message.bleach.fullbring.away"),
                    who + " with its sword set aside kept it drawn out, or was told it faded");
            assertGifts(helper, gone, who);
        }

        ServerPlayer dry = setAside(helper, 13.5);
        SoulData dryData = SoulLogic.get(dry);
        dryData.setReiryoku(0.001F);
        FullbringEvents.keep(dry, dryData);
        helper.assertTrue(!FullbringLogic.isReleased(dry.getInventory().getItem(0))
                        && shown(dry, "message.bleach.fullbring.spent") && !shown(dry, "message.bleach.fullbring.away"),
                "a soul run dry with its sword set aside kept it drawn out, or was not told why it ended");
        helper.assertTrue(SoulEvents.mayRegenerate(dry, dryData), "a soul whose release ran dry may not refill");

        ServerPlayer storer = setAside(helper, 11.5);
        ItemStack stored = storer.getInventory().getItem(0);
        storer.getInventory().setItem(0, ItemStack.EMPTY);
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(0, stored);
        NeoForge.EVENT_BUS.post(
                new PlayerContainerEvent.Close(storer, ChestMenu.threeRows(1, storer.getInventory(), chest)));
        for (int i = 0; i < FullbringEvents.AWAY_TICKS; i++) {
            FullbringEvents.keep(storer, SoulLogic.get(storer));
        }
        helper.assertTrue(!FullbringLogic.isReleased(stored) && !shown(storer, "message.bleach.fullbring.away"),
                "a sword set aside and closed in a chest stayed drawn out, or its owner was told it faded");

        // A chest closed on some other released object seals it, and leaves the sword set aside drawn out.
        ServerPlayer bystander = setAside(helper, 15.5);
        ItemStack clock = new ItemStack(Items.CLOCK);
        clock.set(ModComponents.FULLBRING_BOND.get(),
                new FullbringBond(bystander.getUUID(), UUID.randomUUID(), 0, true));
        SimpleContainer box = new SimpleContainer(27);
        box.setItem(0, clock);
        NeoForge.EVENT_BUS.post(
                new PlayerContainerEvent.Close(bystander, ChestMenu.threeRows(1, bystander.getInventory(), box)));
        helper.assertTrue(!FullbringLogic.isReleased(clock) && FullbringEvents.hasRelease(bystander),
                "a chest closed on a clock of another bond left it released, or ended the sword's release");
        bystander.getInventory().selected = 0;
        FullbringEvents.keep(bystander, SoulLogic.get(bystander));
        helper.assertTrue(FullbringLogic.isReleased(bystander.getMainHandItem()),
                "the sword set aside was sealed when a chest was closed on a clock of another bond");
        helper.succeed();
    }

    /**
     * A cherished sword or pair of boots that breaks in use ends its release at once, with no word of fading and
     * nothing more drained, and so does an object put down off the soul; one carried on the cursor or set in the
     * crafting grid is still with the soul, and stays drawn out until it is back, and the seal key and running dry find
     * it there; a trident thrown is still the soul's until it is gone, though not another's trident, nor one of no
     * bond; and a creative player's object off the hand, as its cursor is the client's alone, is taken to be its own
     * still.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void aBrokenObjectEndsAtOnce(GameTestHelper helper) {
        ServerPlayer swordPlayer = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData swordData = SoulLogic.get(swordPlayer);
        helper.assertTrue(FullbringEvents.onKey(swordPlayer, swordData, ZanpakutoKey.RELEASE),
                "the sword at 1.5 did not release");
        float before = swordData.reiryoku();
        ItemStack sword = swordPlayer.getMainHandItem();
        sword.hurtAndBreak(sword.getMaxDamage(), swordPlayer, EquipmentSlot.MAINHAND);
        helper.assertTrue(sword.isEmpty(), "the sword did not break");
        FullbringEvents.keep(swordPlayer, swordData);
        helper.assertTrue(!FullbringEvents.hasRelease(swordPlayer), "the broken sword left its release going");
        helper.assertTrue(SoulEvents.mayRegenerate(swordPlayer, swordData),
                "reiryoku may not refill with the sword broken");
        helper.assertTrue(Math.abs(swordData.reiryoku() - before) < 0.001F,
                "the sword's break drained " + (before - swordData.reiryoku()) + " reiryoku");
        assertGifts(helper, swordPlayer, "with the sword broken");
        for (int i = 0; i < FullbringEvents.AWAY_TICKS; i++) {
            FullbringEvents.keep(swordPlayer, swordData);
        }
        helper.assertTrue(!shown(swordPlayer, "message.bleach.fullbring.away"),
                "the owner of a broken sword was told it faded");

        ServerPlayer bootsPlayer = awakened(helper, 3.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData bootsData = SoulLogic.get(bootsPlayer);
        helper.assertTrue(FullbringEvents.onKey(bootsPlayer, bootsData, ZanpakutoKey.RELEASE),
                "the boots at 3.5 did not release");
        float bootsBefore = bootsData.reiryoku();
        ItemStack boots = bootsPlayer.getItemBySlot(EquipmentSlot.FEET);
        boots.hurtAndBreak(boots.getMaxDamage(), bootsPlayer, EquipmentSlot.FEET);
        helper.assertTrue(boots.isEmpty(), "the boots did not break");
        FullbringEvents.keep(bootsPlayer, bootsData);
        helper.assertTrue(!FullbringEvents.hasRelease(bootsPlayer), "the broken boots left their release going");
        helper.assertTrue(SoulEvents.mayRegenerate(bootsPlayer, bootsData),
                "reiryoku may not refill with the boots broken");
        helper.assertTrue(Math.abs(bootsData.reiryoku() - bootsBefore) < 0.001F,
                "the boots' break drained " + (bootsBefore - bootsData.reiryoku()) + " reiryoku");
        assertGifts(helper, bootsPlayer, "with the boots broken");
        for (int i = 0; i < FullbringEvents.AWAY_TICKS; i++) {
            FullbringEvents.keep(bootsPlayer, bootsData);
        }
        helper.assertTrue(!shown(bootsPlayer, "message.bleach.fullbring.away"),
                "the owner of broken boots was told they faded");

        ServerPlayer putter = awakened(helper, 5.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData putterData = SoulLogic.get(putter);
        helper.assertTrue(FullbringEvents.onKey(putter, putterData, ZanpakutoKey.RELEASE),
                "the sword at 5.5 did not release");
        putter.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        FullbringEvents.keep(putter, putterData);
        helper.assertTrue(!FullbringEvents.hasRelease(putter), "a sword put down off the soul kept its release");
        for (int i = 0; i < FullbringEvents.AWAY_TICKS; i++) {
            FullbringEvents.keep(putter, putterData);
        }
        helper.assertTrue(!shown(putter, "message.bleach.fullbring.away"),
                "the owner of a sword put down off the soul was told it faded");

        ServerPlayer carrier = awakened(helper, 7.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData carrierData = SoulLogic.get(carrier);
        helper.assertTrue(FullbringEvents.onKey(carrier, carrierData, ZanpakutoKey.RELEASE),
                "the sword at 7.5 did not release");
        ItemStack carried = carrier.getMainHandItem();
        carrier.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        carrier.containerMenu.setCarried(carried);
        FullbringEvents.keep(carrier, carrierData);
        helper.assertTrue(FullbringEvents.hasRelease(carrier) && FullbringLogic.isReleased(carried),
                "a sword on the cursor ended its release");
        carrier.containerMenu.setCarried(ItemStack.EMPTY);
        carrier.setItemSlot(EquipmentSlot.MAINHAND, carried);
        FullbringEvents.keep(carrier, carrierData);
        assertGifts(helper, carrier, "with the sword back from the cursor", "fullbring_weapon");
        carrier.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        carrier.containerMenu.setCarried(carried);
        helper.assertTrue(FullbringEvents.onKey(carrier, carrierData, ZanpakutoKey.SEAL)
                        && !FullbringLogic.isReleased(carried) && !FullbringEvents.hasRelease(carrier)
                        && shown(carrier, "message.bleach.fullbring.sealed"),
                "the seal key did not seal the sword on the cursor, or said nothing");
        carrier.containerMenu.setCarried(ItemStack.EMPTY);

        ServerPlayer crafter = awakened(helper, 9.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData crafterData = SoulLogic.get(crafter);
        helper.assertTrue(FullbringEvents.onKey(crafter, crafterData, ZanpakutoKey.RELEASE),
                "the sword at 9.5 did not release");
        ItemStack crafted = crafter.getMainHandItem();
        crafter.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        crafter.inventoryMenu.getCraftSlots().setItem(0, crafted);
        FullbringEvents.keep(crafter, crafterData);
        helper.assertTrue(FullbringEvents.hasRelease(crafter) && FullbringLogic.isReleased(crafted),
                "a sword in the crafting grid ended its release");
        crafter.inventoryMenu.getCraftSlots().setItem(0, ItemStack.EMPTY);
        crafter.setItemSlot(EquipmentSlot.MAINHAND, crafted);
        FullbringEvents.keep(crafter, crafterData);
        assertGifts(helper, crafter, "with the sword back from the crafting grid", "fullbring_weapon");
        crafter.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        crafter.inventoryMenu.getCraftSlots().setItem(0, crafted);
        crafterData.setReiryoku(0.001F);
        FullbringEvents.keep(crafter, crafterData);
        helper.assertTrue(!FullbringLogic.isReleased(crafted) && !FullbringEvents.hasRelease(crafter)
                        && shown(crafter, "message.bleach.fullbring.spent"),
                "running dry did not seal the sword in the crafting grid, or did not say why");
        crafter.inventoryMenu.getCraftSlots().setItem(0, ItemStack.EMPTY);

        // A trident thrown is still the soul's while it flies or lies where it fell, and may come back in time.
        ServerPlayer thrower = awakened(helper, 11.5, new ItemStack(Items.TRIDENT), EquipmentSlot.MAINHAND);
        SoulData throwerData = SoulLogic.get(thrower);
        helper.assertTrue(FullbringEvents.onKey(thrower, throwerData, ZanpakutoKey.RELEASE),
                "the trident at 11.5 did not release");
        ThrownTrident thrown = new ThrownTrident(helper.getLevel(), thrower, thrower.getMainHandItem());
        helper.getLevel().addFreshEntity(thrown);
        thrower.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        FullbringEvents.keep(thrower, throwerData);
        helper.assertTrue(FullbringEvents.hasRelease(thrower), "a trident thrown ended its release at once");
        thrown.discard();
        FullbringEvents.keep(thrower, throwerData);
        helper.assertTrue(!FullbringEvents.hasRelease(thrower) && !shown(thrower, "message.bleach.fullbring.away"),
                "a trident gone for good kept its release, or its owner was told it faded");
        // Another's trident with the drawn trident's soul, or the soul's own trident of no bond, keeps nothing.
        ServerPlayer loser = awakened(helper, 15.5, new ItemStack(Items.TRIDENT), EquipmentSlot.MAINHAND);
        SoulData loserData = SoulLogic.get(loser);
        helper.assertTrue(FullbringEvents.onKey(loser, loserData, ZanpakutoKey.RELEASE),
                "the trident at 15.5 did not release");
        ThrownTrident taken = new ThrownTrident(helper.getLevel(), thrower, loser.getMainHandItem());
        ThrownTrident plain = new ThrownTrident(helper.getLevel(), loser, new ItemStack(Items.TRIDENT));
        helper.getLevel().addFreshEntity(taken);
        helper.getLevel().addFreshEntity(plain);
        loser.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        FullbringEvents.keep(loser, loserData);
        taken.discard();
        plain.discard();
        helper.assertTrue(!FullbringEvents.hasRelease(loser),
                "another's trident, or a trident of no bond, kept a release whose own trident was gone");

        // In creative mode the cursor is the client's alone, so an object off the hand may still be on it.
        ServerPlayer builder = awakened(helper, 13.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        builder.setGameMode(GameType.CREATIVE);
        SoulData builderData = SoulLogic.get(builder);
        helper.assertTrue(FullbringEvents.onKey(builder, builderData, ZanpakutoKey.RELEASE),
                "the creative player's sword did not release");
        ItemStack built = builder.getMainHandItem();
        builder.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        FullbringEvents.keep(builder, builderData);
        helper.assertTrue(FullbringEvents.hasRelease(builder) && FullbringLogic.isReleased(built),
                "a creative player's sword off the hand ended its release at once");
        builder.setItemSlot(EquipmentSlot.MAINHAND, built);
        FullbringEvents.keep(builder, builderData);
        assertGifts(helper, builder, "with the creative player's sword back", "fullbring_weapon");
        helper.succeed();
    }

    /** An awakened Fullbringer here, its sword drawn out and then set aside for one tick by scrolling the hotbar. */
    private static ServerPlayer setAside(GameTestHelper helper, double x) {
        ServerPlayer player = awakened(helper, x, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the sword at " + x + " did not release");
        player.getInventory().selected = 1;
        FullbringEvents.keep(player, data);
        return player;
    }

    /** Gives this Fullbringer a Shinigami's power and a Hollow rooted in it a day ago, and lets the Hollow seize it. */
    static void seize(GameTestHelper helper, ServerPlayer player, SoulData data, long now) {
        data.setTier(PowerPath.SHINIGAMI, 1);
        VisoredLogic.setRecord(data, VisoredLogic.record(data).withRootedAt(now - 24_000L));
        helper.assertTrue(VisoredEvents.startTakeover(player, data, false, now) && VisoredLogic.takenOver(data),
                "the rooted Hollow did not seize its host");
    }

    /**
     * A soul whose inner Hollow seizes its body loses what its release gave it and cannot release while seized; once
     * the body is its own again, the object it drew out before is sealed.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void aSeizedBodyLetsGo(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE), "the sword was not released");
        seize(helper, player, data, now);
        FullbringEvents.keep(player, data);
        assertGifts(helper, player, "with the body seized");
        helper.assertTrue(!FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "a soul whose Hollow holds its body answered the release key");
        VisoredEvents.endTakeover(player, data, VisoredEvents.TakeoverEnd.REMOVED, now);
        FullbringEvents.keep(player, data);
        helper.assertTrue(!FullbringLogic.isReleased(player.getMainHandItem()),
                "the sword drawn out before the seizure was not sealed after it");

        ServerPlayer seized = awakened(helper, 3.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData seizedData = SoulLogic.get(seized);
        seize(helper, seized, seizedData, now);
        helper.assertTrue(!FullbringEvents.onKey(seized, seizedData, ZanpakutoKey.RELEASE),
                "a seized soul's release key went to the Fullbring");
        helper.assertTrue(!FullbringLogic.isReleased(seized.getMainHandItem()) && seizedData.reiryoku() == 40.0F,
                "a seized soul released its sword, and has " + seizedData.reiryoku() + " reiryoku");
        helper.succeed();
    }

    /**
     * A Substitute Fullbringer in its own body, with its boots drawn out and its blade in Shikai, seals the blade with
     * the first press of the seal key and keeps the boots drawn out; the second press, with nothing left in the blade
     * to seal, seals the boots without a word from the blade. With Zangetsu, a constant release that cannot seal, the
     * first press seals the boots.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void aBladeInShikaiIsSealedFirst(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData data = SoulLogic.get(player);
        data.setTier(PowerPath.SHINIGAMI, 1);
        data.setMaxReiryoku(500.0F);
        data.setReiryoku(500.0F);
        player.tickCount = 1000;
        player.setItemSlot(EquipmentSlot.MAINHAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(player, data, ZanpakutoSpirits.ZABIMARU.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZABIMARU), player.getMainHandItem());
        ItemStack blade = player.getMainHandItem();
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ShikaiEvents.onKey(player, ZanpakutoKey.RELEASE);
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        helper.assertTrue(FullbringLogic.isReleased(boots), "the release key did not draw out the Substitute's boots");
        player.setItemSlot(EquipmentSlot.MAINHAND, blade);
        ShikaiEvents.onKey(player, ZanpakutoKey.RELEASE);
        helper.assertTrue(data.isShikaiActive(), "the release key with the blade in hand did not release Shikai");

        ShikaiEvents.onKey(player, ZanpakutoKey.SEAL);
        helper.assertFalse(data.isShikaiActive(), "the first seal did not seal the blade");
        helper.assertTrue(FullbringLogic.isReleased(boots), "the first seal sealed the boots before the blade");
        ShikaiEvents.onKey(player, ZanpakutoKey.SEAL);
        helper.assertFalse(FullbringLogic.isReleased(boots), "the second seal did not seal the boots");
        helper.assertFalse(shown(player, ShikaiEvents.Result.NOT_RELEASED.messageKey()),
                "the blade said it was not released when the boots were sealed");

        // A constant release cannot seal, so the first press of the seal key goes to the boots.
        ServerPlayer ichigo = awakened(helper, 3.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData ichigoData = SoulLogic.get(ichigo);
        ichigoData.setTier(PowerPath.SHINIGAMI, 1);
        ichigoData.setMaxReiryoku(500.0F);
        ichigoData.setReiryoku(500.0F);
        ichigo.tickCount = 1000;
        ichigo.setItemSlot(EquipmentSlot.MAINHAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(ichigo, ichigoData, ZanpakutoSpirits.ZANGETSU.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZANGETSU), ichigo.getMainHandItem());
        ItemStack zangetsu = ichigo.getMainHandItem();
        ichigo.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ShikaiEvents.onKey(ichigo, ZanpakutoKey.RELEASE);
        ItemStack ichigoBoots = ichigo.getItemBySlot(EquipmentSlot.FEET);
        ichigo.setItemSlot(EquipmentSlot.MAINHAND, zangetsu);
        ShikaiEvents.onKey(ichigo, ZanpakutoKey.RELEASE);
        helper.assertTrue(FullbringLogic.isReleased(ichigoBoots) && ZanpakutoItem.blade(ichigo.getMainHandItem()).released(),
                "Zangetsu and the boots were not both released");
        ShikaiEvents.onKey(ichigo, ZanpakutoKey.SEAL);
        helper.assertFalse(FullbringLogic.isReleased(ichigoBoots), "the seal key did not seal the boots behind Zangetsu");
        helper.assertTrue(ZanpakutoItem.blade(ichigo.getMainHandItem()).released(),
                "the seal key sealed Zangetsu, a constant release");
        helper.assertFalse(shown(ichigo, ShikaiEvents.Result.CANNOT_SEAL.messageKey()),
                "Zangetsu said it cannot be sealed when the boots were sealed");
        helper.succeed();
    }

    /**
     * A release ends: let go of, the gifts go, and after a second the release fades with a word and the object taken
     * back up is sealed; a stray released object in the inventory past its second is sealed by the reconcile; an
     * object thrown away leaves the hand sealed, though throwing anything else away changes nothing; and one dropped
     * at death lies sealed with the rest.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void aReleaseEnds(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = player.getMainHandItem();

        // Set aside for a second: the gifts go at once, the release ends with a word, and taken back up after it the
        // sword is sealed rather than kept for nothing.
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.getInventory().setItem(9, sword);
        FullbringEvents.keep(player, data);
        assertGifts(helper, player, "with the released sword let go of");
        for (int tick = 1; tick < FullbringEvents.AWAY_TICKS; tick++) {
            FullbringEvents.keep(player, data);
        }
        helper.assertTrue(shown(player, "message.bleach.fullbring.away"),
                "the Fullbringer was not told its Fullbring faded after a second set aside");
        player.getInventory().setItem(9, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        float before = data.reiryoku();
        FullbringEvents.keep(player, data);
        helper.assertTrue(!FullbringLogic.isReleased(sword) && data.reiryoku() == before,
                "a sword let go of and taken back up was kept released without a release");
        assertGifts(helper, player, "with the sword taken back up");

        // Left in the inventory past its second: the gifts go, and the sword lies sealed only once the reconcile comes
        // for it.
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer the second time");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.getInventory().setItem(9, sword);
        for (int tick = 0; tick < FullbringEvents.AWAY_TICKS; tick++) {
            FullbringEvents.keep(player, data);
        }
        helper.assertTrue(FullbringLogic.isReleased(sword),
                "the stray sword was sealed before the reconcile came for it");
        FullbringEvents.reconcile(player, data);
        helper.assertTrue(!FullbringLogic.isReleased(sword), "the reconcile left the stray sword released");
        helper.assertTrue(sword.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) == null,
                "the stray sword still glints after the reconcile");

        // Thrown away: the object leaves the hand sealed, as it is sealed on the way out.
        player.getInventory().setItem(9, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        helper.assertTrue(FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE),
                "the release key was not the Fullbring's to answer for the sword thrown away");
        // Throwing something else away leaves the release as it was.
        player.drop(new ItemStack(Items.DIRT), true);
        FullbringEvents.keep(player, data);
        helper.assertTrue(FullbringLogic.isReleased(sword), "throwing dirt away sealed the sword in hand");
        assertGifts(helper, player, "with dirt thrown away", "fullbring_weapon");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ItemEntity dropped = player.drop(sword, true);
        if (dropped == null) {
            helper.fail("the thrown sword did not leave the hand as an item in the world");
            return;
        }
        helper.assertTrue(!FullbringLogic.isReleased(dropped.getItem()),
                "the sword left the hand still released");
        assertGifts(helper, player, "with the sword thrown away");

        // Dropped at death: a released object among the drops lies sealed.
        ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
        FullbringLogic.bond(sword).ifPresent(bond -> boots.set(ModComponents.FULLBRING_BOND.get(), bond.withReleased(true)));
        ItemEntity fallen = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), boots);
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(player, player.damageSources().generic(),
                new ArrayList<>(List.of(fallen)), false));
        helper.assertTrue(FullbringLogic.bond(fallen.getItem()).isPresent() && !FullbringLogic.isReleased(fallen.getItem()),
                "an object dropped at death lies released");
        helper.succeed();
    }

    /**
     * Who the release key does not answer for: a Fullbringer whose power has not awakened, one with no cherished
     * object at hand, one with a zanpakutō in the hand, one too weak to pay and keep a little back, and a soul out of
     * its body, which loses what a release gave it; and a Substitute's own power answers when nothing is at hand.
     * None of the refused earns Drawn Out.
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
        // Only the object it cherishes answers: not a sword like it, nor one whose bond with the soul is not whole.
        ItemStack stranger = new ItemStack(Items.IRON_SWORD);
        ItemStack halfBonded = new ItemStack(Items.IRON_SWORD);
        halfBonded.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(emptyHanded.getUUID(), UUID.randomUUID(), 3));
        for (ItemStack other : List.of(stranger, halfBonded)) {
            emptyHanded.setItemSlot(EquipmentSlot.MAINHAND, other);
            helper.assertTrue(FullbringEvents.onKey(emptyHanded, emptyData, ZanpakutoKey.RELEASE),
                    "the release key was not the Fullbring's to answer with a sword it does not cherish");
            helper.assertTrue(!FullbringLogic.isReleased(other), "a sword the soul does not cherish was released");
        }
        helper.assertTrue(emptyData.reiryoku() == 40.0F, "releasing swords it does not cherish cost " + emptyData.reiryoku());
        assertGifts(helper, emptyHanded, "with swords it does not cherish at hand");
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
        // Only a release that happens earns Drawn Out.
        List<ServerPlayer> refused = List.of(asleep, emptyHanded, withZanpakuto, weak, substitute);
        List<String> who = List.of("unawakened", "empty-handed", "zanpakutō-holding", "too weak", "Substitute");
        for (int i = 0; i < refused.size(); i++) {
            helper.assertTrue(!DangaiTests.earned(refused.get(i), "fullbring_release"),
                    "the " + who.get(i) + " Fullbringer earned Drawn Out without drawing anything out");
        }
        helper.assertTrue(DangaiTests.earned(ghost, "fullbring_release"),
                "the release before the soul left its body did not earn Drawn Out");
        helper.succeed();
    }

    /**
     * The reconcile spares the object at hand: a sword drawn out and held, and boots drawn out and worn, stay released
     * with their gifts. Left to the ticks, a stray released sword in the inventory is sealed within its second set
     * aside and one interval of the reconcile, and the held sword is kept.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void theReconcileSparesWhatIsAtHand(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = player.getMainHandItem();
        FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE);
        FullbringEvents.reconcile(player, data);
        helper.assertTrue(FullbringLogic.isReleased(sword), "the reconcile sealed the sword in hand");
        assertGifts(helper, player, "with the held sword reconciled", "fullbring_weapon");

        ServerPlayer worn = awakened(helper, 3.5, new ItemStack(Items.LEATHER_BOOTS), EquipmentSlot.FEET);
        SoulData wornData = SoulLogic.get(worn);
        FullbringEvents.onKey(worn, wornData, ZanpakutoKey.RELEASE);
        FullbringEvents.reconcile(worn, wornData);
        helper.assertTrue(FullbringLogic.isReleased(worn.getItemBySlot(EquipmentSlot.FEET)),
                "the reconcile sealed the boots worn");
        assertGifts(helper, worn, "with the worn boots reconciled", "fullbring_footwear", "fullbring_footwear_fall");

        ServerPlayer stray = awakened(helper, 5.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        ItemStack straySword = stray.getMainHandItem();
        FullbringEvents.onKey(stray, SoulLogic.get(stray), ZanpakutoKey.RELEASE);
        stray.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        stray.getInventory().setItem(9, straySword);
        // Its second set aside, then one reconcile interval.
        helper.runAfterDelay(FullbringEvents.AWAY_TICKS + 12, () -> {
            helper.assertTrue(!FullbringLogic.isReleased(straySword), "the ticks left the stray sword released");
            helper.assertTrue(FullbringLogic.isReleased(sword), "the ticks sealed the sword still in hand");
            helper.succeed();
        });
    }

    /**
     * A release does not outlive the body that drew it out: the sword found in the hand of a new body with the same
     * inventory, as after a death that keeps it, is sealed for nothing and gives nothing; and so is a sword at hand
     * after its Fullbringer logged out. A released object put away in a chest is sealed when the chest is closed,
     * while the one in hand stays drawn out.
     */
    @GameTest(template = "field", batch = "fullbring_release")
    public static void aReleaseStaysWithItsBody(GameTestHelper helper) {
        ServerPlayer player = awakened(helper, 1.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = player.getMainHandItem();
        FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE);
        ServerPlayer body = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), player.getGameProfile(),
                ClientInformation.createDefault());
        body.getInventory().replaceWith(player.getInventory());
        body.setData(SoulAttachments.SOUL, data);
        float before = data.reiryoku();
        FullbringEvents.keep(body, data);
        helper.assertTrue(!FullbringLogic.isReleased(sword) && data.reiryoku() == before,
                "a new body kept the old body's release, the soul has " + data.reiryoku() + " of " + before);
        assertGifts(helper, body, "in a new body");

        ServerPlayer leaver = awakened(helper, 3.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData leaverData = SoulLogic.get(leaver);
        ItemStack leaverSword = leaver.getMainHandItem();
        FullbringEvents.onKey(leaver, leaverData, ZanpakutoKey.RELEASE);
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(leaver));
        FullbringEvents.keep(leaver, leaverData);
        helper.assertTrue(!FullbringLogic.isReleased(leaverSword), "a sword drawn out before logging out was kept");
        assertGifts(helper, leaver, "after logging out");

        ServerPlayer storer = awakened(helper, 5.5, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND);
        SoulData storerData = SoulLogic.get(storer);
        ItemStack held = storer.getMainHandItem();
        FullbringEvents.onKey(storer, storerData, ZanpakutoKey.RELEASE);
        ItemStack clock = new ItemStack(Items.CLOCK);
        FullbringLogic.bond(held).ifPresent(bond -> clock.set(ModComponents.FULLBRING_BOND.get(), bond.withReleased(true)));
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(0, clock);
        NeoForge.EVENT_BUS.post(new PlayerContainerEvent.Close(storer, ChestMenu.threeRows(1, storer.getInventory(), chest)));
        helper.assertTrue(!FullbringLogic.isReleased(chest.getItem(0)), "the released clock in the chest was not sealed");
        helper.assertTrue(FullbringLogic.isReleased(held), "closing the chest sealed the sword in hand");
        helper.succeed();
    }
}
