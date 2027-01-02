package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/**
 * Fullbring as it happens in the world: the bond with a cherished object growing a minute at a time, the Fullbring
 * awakening when it is whole, and its release and seal. The rules are in {@link FullbringLogic}.
 */
public final class FullbringEvents {
    /** How often the bond grows: once a minute. */
    private static final int CARRY_TICKS = 1200;
    /** How often stray released objects in the inventory are sealed. */
    private static final int RECONCILE_TICKS = 10;
    /**
     * How long a drawn-out object may be set aside before its soul sleeps again: a second, as a Shikai's blade may be
     * away from the hand, the ticks in which one eats or drinks not counted. Public for tests.
     */
    public static final int AWAY_TICKS = 20;
    /** How far from its thrower a drawn-out trident is looked for: farther than one flies in a second. */
    private static final double THROW_REACH = 64.0;
    /** How often a drawn-out Fullbring is mastered a little more: once a second. */
    private static final int MASTERY_TICKS = 20;
    /** Mastery a Bringer Light step adds. */
    public static final int BRINGER_LIGHT_MASTERY = 2;
    /** How often one won back lets motes off, and what they are. */
    private static final int MOTES_TICKS = 5;
    private static final List<DustParticleOptions> MOTES = List.of(new DustParticleOptions(new Vector3f(0.05F, 0.05F, 0.08F), 1.0F),
            new DustParticleOptions(new Vector3f(0.95F, 0.97F, 1.0F), 0.8F));
    /** What a Fullbring's power looks like, black in white, and how strong as an object is drawn out before it is whole. */
    private static final PowerTint LIGHT = PowerTint.black(0xE6EEFF);
    private static final float DRAWN_OUT_LOOK = 0.7F;
    private static final int TITLE_FADE_IN = 10;
    private static final int TITLE_STAY = 50;
    private static final int TITLE_FADE_OUT = 20;
    /**
     * The bond each player drew out with the release key and has kept at hand since, or set aside less than
     * {@link #AWAY_TICKS} ago, by the player's id. A released object found at hand without its entry here, or with an
     * entry from the body the player had before a death or a new login, was let go of, set down somewhere (in a frame
     * or on a stand), or released before a restart, and is sealed rather than kept for nothing.
     */
    private static final Map<UUID, DrawnOut> DRAWN_OUT = new HashMap<>();

    /**
     * The body that drew out a bond, the bond, and how many ticks in a row its object has been set aside. The body is
     * compared by identity, so a new one never matches.
     */
    private record DrawnOut(ServerPlayer body, UUID bond, int away) {
    }

    /** One thing a released object of a kind gives its Fullbringer, while it lasts. */
    private record Gift(FullbringKind kind, ResourceLocation id, Holder<Attribute> attribute, Supplier<Double> amount,
                        AttributeModifier.Operation operation) {
    }

    /** What each released kind gives: a weapon hits harder, boots run faster and fall softer, a keepsake shields. */
    private static final List<Gift> GIFTS = List.of(
            new Gift(FullbringKind.WEAPON, BleachMod.id("fullbring_weapon"), Attributes.ATTACK_DAMAGE,
                    () -> BleachConfig.get(BleachConfig.FULLBRING_WEAPON_DAMAGE),
                    AttributeModifier.Operation.ADD_VALUE),
            new Gift(FullbringKind.FOOTWEAR, BleachMod.id("fullbring_footwear"), Attributes.MOVEMENT_SPEED,
                    () -> BleachConfig.get(BleachConfig.FULLBRING_FOOTWEAR_SPEED),
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Gift(FullbringKind.FOOTWEAR, BleachMod.id("fullbring_footwear_fall"), Attributes.SAFE_FALL_DISTANCE,
                    () -> 4.0, AttributeModifier.Operation.ADD_VALUE),
            new Gift(FullbringKind.KEEPSAKE, BleachMod.id("fullbring_keepsake"), Attributes.ARMOR,
                    () -> BleachConfig.get(BleachConfig.FULLBRING_KEEPSAKE_ARMOR),
                    AttributeModifier.Operation.ADD_VALUE),
            new Gift(FullbringKind.KEEPSAKE, BleachMod.id("fullbring_keepsake_toughness"),
                    Attributes.ARMOR_TOUGHNESS, () -> 2.0, AttributeModifier.Operation.ADD_VALUE));

    private FullbringEvents() {
    }

    /** Registers the Fullbring's listeners on the NeoForge event bus. */
    public static void register(IEventBus bus) {
        bus.addListener(FullbringEvents::onPlayerTick);
        bus.addListener(FullbringEvents::onToss);
        bus.addListener(FullbringEvents::onContainerClosed);
        bus.addListener(FullbringEvents::onDrops);
        bus.addListener(FullbringEvents::onLoggedOut);
        ShareEvents.register(bus);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || !SoulLogic.hasSoul(player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        // Every soul, so one that is no longer a Fullbringer loses what a release gave it.
        keep(player, data);
        ShareEvents.tick(player, data);
        if (player.tickCount % RECONCILE_TICKS == 0) {
            reconcile(player, data);
        }
        if (player.tickCount % CARRY_TICKS == 0) {
            carry(player, data);
        }
    }

    /**
     * One minute of a Fullbringer holding or wearing what it cherishes. The bond on the object
     * {@link FullbringLogic#pick} chooses grows by a minute, a new bond starting on an object that had none and a
     * whole bond given up for another object starting again (see {@link FullbringLogic#grown});
     * halfway the Fullbringer feels it; once whole the object is the one the soul cherishes, which awakens the
     * Fullbring the first time and otherwise only moves the soul's bond to it.
     *
     * @return the stack whose bond grew, or {@link ItemStack#EMPTY}
     */
    public static ItemStack carry(ServerPlayer player, SoulData data) {
        if (!FullbringLogic.canBond(data)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = FullbringLogic.pick(player, data);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        FullbringBond bond = FullbringLogic.bond(stack).orElse(null);
        if (bond == null) {
            bond = FullbringBond.start(player.getUUID(), UUID.randomUUID());
            // One object, one soul: a bonded object no longer stacks with others like it.
            stack.set(DataComponents.MAX_STACK_SIZE, 1);
        } else if (FullbringLogic.isAwakened(data) && FullbringLogic.isCherished(data, bond)) {
            return ItemStack.EMPTY;
        }
        int need = FullbringLogic.bondMinutes();
        int minutes = Math.min(need, FullbringLogic.grown(data, bond) + 1);
        stack.set(ModComponents.FULLBRING_BOND.get(), bond.withMinutes(minutes));
        if (minutes < need) {
            if (minutes == need / 2) {
                player.sendSystemMessage(Component.translatable("message.bleach.fullbring.stirs",
                        stack.getHoverName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            return stack;
        }
        data.setFullbring(data.fullbring().withCherished(bond.id()));
        if (FullbringLogic.isAwakened(data)) {
            player.sendSystemMessage(Component.translatable("message.bleach.fullbring.rebound",
                    stack.getHoverName()).withStyle(ChatFormatting.AQUA));
        } else {
            awaken(player, data, stack);
        }
        return stack;
    }

    /**
     * The first whole bond awakens the Fullbring: the first tier, more reiryoku, a title, a sound and a word
     * in chat.
     */
    private static void awaken(ServerPlayer player, SoulData data, ItemStack stack) {
        data.setTier(PowerPath.FULLBRING, FullbringLogic.AWAKENED);
        SoulLogic.grow(data, BleachConfig.get(BleachConfig.FULLBRING_AWAKEN_GROWTH));
        SpiritSenses.play(player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F, false);
        PowerLooks.release(player, LIGHT, PowerLooks.SHIKAI);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(TITLE_FADE_IN, TITLE_STAY, TITLE_FADE_OUT));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("title.bleach.fullbring.subtitle")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.bleach.fullbring")));
        player.sendSystemMessage(Component.translatable("message.bleach.fullbring.awakened", stack.getHoverName(),
                        Component.keybind("key.bleach.zanpakuto_release"), Component.keybind("key.bleach.flash_step"))
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * Masters the Fullbring by this much, for an awakened Fullbringer; at enough mastery it reaches Complete
     * Fullbring. Public so tests and Bringer Light can call it.
     */
    public static void train(ServerPlayer player, SoulData data, int points) {
        if (!FullbringLogic.isAwakened(data)) {
            return;
        }
        int mastery = data.fullbring().mastery() + RoyalGifts.lesson(player, points);
        data.setFullbring(data.fullbring().withMastery(mastery));
        if (!FullbringLogic.isComplete(data) && mastery >= FullbringLogic.completeMastery()) {
            complete(player, data);
        }
    }

    /**
     * Complete Fullbring: the second tier, more reiryoku, a title, a sound and a word in chat. The gifts of an object
     * drawn out now grow on the next tick it is kept.
     */
    private static void complete(ServerPlayer player, SoulData data) {
        data.setTier(PowerPath.FULLBRING, FullbringLogic.COMPLETE);
        SoulLogic.grow(data, BleachConfig.get(BleachConfig.FULLBRING_COMPLETE_GROWTH));
        SpiritSenses.play(player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.9F, false);
        PowerLooks.release(player, LIGHT, PowerLooks.BANKAI);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(TITLE_FADE_IN, TITLE_STAY, TITLE_FADE_OUT));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("title.bleach.complete_fullbring.subtitle")));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("title.bleach.complete_fullbring")));
        player.sendSystemMessage(Component.translatable("message.bleach.fullbring.complete")
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * Gives the Fullbringer this kind's gifts, each this many times its size, and takes away any other's; a null kind
     * takes them all away. A gift already given at another size (after Complete Fullbring, or a config change) is
     * given again at this one.
     */
    private static void giveGifts(ServerPlayer player, @Nullable FullbringKind kind, double factor) {
        for (Gift gift : GIFTS) {
            AttributeInstance instance = player.getAttribute(gift.attribute());
            if (instance == null) {
                continue;
            }
            boolean wanted = gift.kind() == kind;
            AttributeModifier given = instance.getModifier(gift.id());
            double amount = gift.amount().get() * factor;
            if (wanted && (given == null || given.amount() != amount)) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(gift.id(), amount, gift.operation()));
            } else if (!wanted && given != null) {
                instance.removeModifier(gift.id());
            }
        }
    }

    /** Takes away every gift of a released object. */
    private static void takeGifts(ServerPlayer player) {
        giveGifts(player, null, 1.0);
    }

    /** Draws out this object's soul: its bond released, in Complete Fullbring or not, and the object glinting. */
    private static void release(ItemStack stack, boolean complete) {
        FullbringLogic.bond(stack).ifPresent(bond ->
                stack.set(ModComponents.FULLBRING_BOND.get(), bond.withReleased(true).withComplete(complete)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    /**
     * Shows on this released object whether its soul is in Complete Fullbring now, as a tier reached or taken away while
     * it is drawn out changes it. Written only when it changes, as each write resets the block being dug.
     */
    private static void showComplete(ItemStack stack, boolean complete) {
        FullbringLogic.bond(stack).filter(bond -> bond.released() && bond.complete() != complete)
                .ifPresent(bond -> stack.set(ModComponents.FULLBRING_BOND.get(), bond.withComplete(complete)));
    }

    /** Seals this object's soul again: its bond no longer released, and its glint as the item has it by default. */
    public static void seal(ItemStack stack) {
        FullbringLogic.bond(stack)
                .ifPresent(bond -> stack.set(ModComponents.FULLBRING_BOND.get(), bond.withReleased(false)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,
                stack.getItem().components().get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
    }

    /**
     * The release and seal keys for a Fullbringer. A zanpakutō in the main hand answers the release key first, and
     * so does a Shinigami's power when no cherished object is at hand; the seal key comes here only once the zanpakutō
     * has had it and had nothing to seal (see {@link ShikaiEvents#onKey}).
     *
     * @return true if the key was the Fullbring's to answer, so the zanpakutō is not asked
     */
    public static boolean onKey(ServerPlayer player, SoulData data, ZanpakutoKey key) {
        if (key == ZanpakutoKey.SEAL) {
            ItemStack held = FullbringLogic.atHand(player, data);
            if (!held.isEmpty() && FullbringLogic.isReleased(held)) {
                seal(held);
            } else {
                // Set aside within its second, the release still goes on, and the seal key ends it too.
                DrawnOut drawn = DRAWN_OUT.get(player.getUUID());
                held = drawn != null && drawn.body() == player ? sealSetAside(player, drawn) : ItemStack.EMPTY;
                if (held.isEmpty()) {
                    return false;
                }
            }
            DRAWN_OUT.remove(player.getUUID());
            takeGifts(player);
            SpiritSenses.play(player, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F, false);
            player.displayClientMessage(
                    Component.translatable(data.fullbring().design().isPresent() ? "message.bleach.fullbring.sealed.own" : "message.bleach.fullbring.sealed", OwnFullbrings.named(data, held))
                            .withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (key != ZanpakutoKey.RELEASE) {
            return false;
        }
        if (FullbringLogic.isAwakened(data) && data.body().kind() == BodyRecord.Kind.LEFT
                && !FullbringLogic.atHand(player, data).isEmpty()
                && !(player.getMainHandItem().getItem() instanceof ZanpakutoItem)) {
            ShikaiEvents.tell(player, "message.bleach.fullbring.out_of_body");
            return true;
        }
        if (data.robbed && !FullbringLogic.atHand(player, data).isEmpty() && !(player.getMainHandItem().getItem() instanceof ZanpakutoItem)) {
            ShikaiEvents.tell(player, "message.bleach.fullbring.robbed");
            return true;
        }
        if (!FullbringLogic.canRelease(data) || player.getMainHandItem().getItem() instanceof ZanpakutoItem) {
            return false;
        }
        ItemStack held = FullbringLogic.atHand(player, data);
        if (held.isEmpty()) {
            if (ShinigamiLogic.hasShinigamiPower(data)) {
                return false;
            }
            ShikaiEvents.tell(player, "message.bleach.fullbring.no_object");
            return true;
        }
        if (FullbringLogic.isReleased(held)) {
            ShikaiEvents.tell(player, "message.bleach.fullbring.already");
            return true;
        }
        float cost = FullbringLogic.releaseCost(data);
        // Kept back as a Shikai keeps it, so a release paid for does not run dry on the next tick.
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            ShikaiEvents.tell(player, "message.bleach.fullbring.too_weak");
            return true;
        }
        data.setReiryoku(data.reiryoku() - cost);
        release(held, FullbringLogic.isComplete(data));
        Milestones.grant(player, Milestones.FULLBRING_RELEASE);
        FullbringLogic.bond(held)
                .ifPresent(bond -> DRAWN_OUT.put(player.getUUID(), new DrawnOut(player, bond.id(), 0)));
        giveGifts(player, FullbringKind.of(held).orElse(null), FullbringLogic.giftFactor(data));
        SpiritSenses.play(player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.8F, false);
        PowerLooks.release(player, OwnFullbrings.look(data).map(own -> PowerTint.of(own.light())).orElse(LIGHT),
                FullbringLogic.isComplete(data) ? PowerLooks.SHIKAI : DRAWN_OUT_LOOK);
        player.displayClientMessage(data.fullbring().design()
                .map(own -> Component.translatable("message.bleach.fullbring.released.own", own.call(), OwnFullbrings.named(data, held)))
                .orElseGet(() -> Component.translatable("message.bleach.fullbring.released", held.getHoverName()))
                .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    /**
     * Every tick: a released Fullbring is paid for, and its gifts kept, while its object stays held or worn where it
     * counts. Set aside, the gifts go at once but the drain goes on, and the release ends unless the object is back
     * within a second, or while the soul eats or drinks; one no longer the soul's, broken or put down, ends it at once; an object drawn out before and
     * found at hand again is sealed, so a release is always paid for; a soul asleep or a spectator lets go, and its
     * object is sealed; and a soul run dry has its object sealed. Each second it is kept at hand masters it a little
     * more (see {@link #train}). Public so tests can call it.
     */
    public static void keep(ServerPlayer player, SoulData data) {
        ItemStack held = FullbringLogic.canRelease(data) ? FullbringLogic.atHand(player, data) : ItemStack.EMPTY;
        DrawnOut drawn = DRAWN_OUT.get(player.getUUID());
        boolean mine = drawn != null && drawn.body() == player;
        if (held.isEmpty() || !FullbringLogic.isReleased(held)) {
            takeGifts(player);
            // Set aside a moment, as when the hotbar is scrolled past it, the object stays drawn out and is paid for,
            // as a Shikai's blade away from the hand is, but gives nothing; after a second its soul sleeps again. An
            // object that is no longer the soul's, broken or put down, ends the release at once, with no word.
            if (mine && FullbringLogic.canRelease(data) && !player.isSleeping() && !player.isSpectator()
                    && stillTheirs(player, drawn)) {
                int away = ShikaiEvents.eatsOrDrinks(player) ? drawn.away() : drawn.away() + 1;
                if (away >= AWAY_TICKS) {
                    ShikaiEvents.tell(player, "message.bleach.fullbring.away");
                } else if (!SoulLogic.drain(player, data, FullbringLogic.releaseDrainPerTick(data))) {
                    sealSetAside(player, drawn);
                    ShikaiEvents.tell(player, "message.bleach.fullbring.spent");
                } else {
                    DRAWN_OUT.put(player.getUUID(), new DrawnOut(player, drawn.bond(), away));
                    return;
                }
            }
            DRAWN_OUT.remove(player.getUUID());
            return;
        }
        boolean drawnHere = mine
                && FullbringLogic.bond(held).filter(bond -> bond.id().equals(drawn.bond())).isPresent();
        // Asleep or only watching, the soul lets go, as a Shikai is sealed then (see ShikaiEvents.upkeep).
        if (!drawnHere || player.isSleeping() || player.isSpectator()) {
            seal(held);
            DRAWN_OUT.remove(player.getUUID());
            takeGifts(player);
            return;
        }
        if (drawn.away() > 0) {
            DRAWN_OUT.put(player.getUUID(), new DrawnOut(player, drawn.bond(), 0));
        }
        if (!SoulLogic.drain(player, data, FullbringLogic.releaseDrainPerTick(data))) {
            seal(held);
            DRAWN_OUT.remove(player.getUUID());
            takeGifts(player);
            ShikaiEvents.tell(player, "message.bleach.fullbring.spent");
            return;
        }
        if (player.tickCount % MASTERY_TICKS == 0) {
            train(player, data, 1);
        }
        if (player.tickCount % MOTES_TICKS == 0 && FullbringLogic.isRegained(data)) {
            // Black and white, as Ichigo's was at the last.
            for (DustParticleOptions mote : MOTES) {
                player.serverLevel().sendParticles(mote, player.getX(), player.getY() + 0.9, player.getZ(), 1, 0.4, 0.6, 0.4, 0.0);
            }
        }
        showComplete(held, FullbringLogic.isComplete(data));
        giveGifts(player, FullbringKind.of(held).orElse(null), FullbringLogic.giftFactor(data));
    }

    /** Another has this soul's Fullbring now, or it has it again: until then it can neither draw it out nor step by it. */
    public static void rob(Player player, boolean robbed) {
        SoulLogic.get(player).robbed = robbed;
    }

    /** Ginjō is beaten, and a Complete Fullbring he took is its owner's again, stronger, if it is not that already. */
    static void winsBack(ServerPlayer player, SoulData data) {
        if (!FullbringLogic.isComplete(data) || data.fullbring().regained()) {
            return;
        }
        data.setFullbring(data.fullbring().withRegained(true));
        player.sendSystemMessage(Component.translatable("message.bleach.fullbring.regained").withStyle(ChatFormatting.AQUA));
    }

    /**
     * Seals every released object in the inventory but the ones a release may still draw on, the one at hand and the
     * one set aside within the last second, so none is left glinting where it no longer counts. Public so tests can
     * call it.
     */
    public static void reconcile(ServerPlayer player, SoulData data) {
        ItemStack held = FullbringLogic.canRelease(data) ? FullbringLogic.atHand(player, data) : ItemStack.EMPTY;
        DrawnOut drawn = DRAWN_OUT.get(player.getUUID());
        UUID setAside = drawn != null && drawn.body() == player ? drawn.bond() : null;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack != held && FullbringLogic.isReleased(stack)
                    && (setAside == null || FullbringLogic.bond(stack).filter(bond -> bond.id().equals(setAside))
                            .isEmpty())) {
                seal(stack);
            }
        }
    }

    /** Whether this stack is the released object of this entry. */
    private static boolean isDrawnObject(ItemStack stack, DrawnOut drawn) {
        return FullbringLogic.isReleased(stack)
                && FullbringLogic.bond(stack).filter(bond -> bond.id().equals(drawn.bond())).isPresent();
    }

    /**
     * The object this entry drew out, wherever it is with the player: on its cursor, anywhere in its inventory (worn
     * and in the off hand too) or in its crafting grid; or an empty stack once it has left the player, as when it
     * broke in use or was put in an item frame or a container.
     */
    private static ItemStack drawnObject(ServerPlayer player, DrawnOut drawn) {
        ItemStack carried = player.containerMenu.getCarried();
        if (isDrawnObject(carried, drawn)) {
            return carried;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (isDrawnObject(inventory.getItem(slot), drawn)) {
                return inventory.getItem(slot);
            }
        }
        CraftingContainer grid = player.inventoryMenu.getCraftSlots();
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            if (isDrawnObject(grid.getItem(slot), drawn)) {
                return grid.getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Whether the object this entry drew out is still the player's: with it (see {@link #drawnObject}), or thrown by it
     * as a trident, in flight or where it fell, which may come back. In creative mode the cursor is the client's alone,
     * so an object picked up there cannot be seen, and a creative player's object is taken to be its own still.
     */
    private static boolean stillTheirs(ServerPlayer player, DrawnOut drawn) {
        if (player.hasInfiniteMaterials() || !drawnObject(player, drawn).isEmpty()) {
            return true;
        }
        AABB reach = player.getBoundingBox().inflate(THROW_REACH);
        return !player.serverLevel().getEntitiesOfClass(ThrownTrident.class, reach,
                trident -> trident.getOwner() == player && isDrawnObject(trident.getPickupItemStackOrigin(), drawn))
                .isEmpty();
    }

    /**
     * Seals the object this entry drew out, wherever it is with the player (see {@link #drawnObject}), and ends the
     * release; returns the object, or an empty stack if it has left the player.
     */
    private static ItemStack sealSetAside(ServerPlayer player, DrawnOut drawn) {
        DRAWN_OUT.remove(player.getUUID());
        ItemStack stack = drawnObject(player, drawn);
        if (!stack.isEmpty()) {
            seal(stack);
        }
        return stack;
    }

    /**
     * Whether this player's release goes on, its object at hand or set aside within its second; from the first tick it
     * is set aside, before {@link #keep} has counted it. Its reiryoku does not refill while it does.
     */
    public static boolean hasRelease(Player player) {
        DrawnOut drawn = DRAWN_OUT.get(player.getUUID());
        return drawn != null && drawn.body() == player;
    }

    /** A released object thrown away is sealed as it leaves the hand, and its gifts go with it. */
    private static void onToss(ItemTossEvent event) {
        if (!FullbringLogic.isReleased(event.getEntity().getItem())) {
            return;
        }
        sealDropped(event.getEntity());
        if (event.getPlayer() instanceof ServerPlayer player) {
            DRAWN_OUT.remove(player.getUUID());
            takeGifts(player);
        }
    }

    /**
     * A released object put away in a chest or anything else with slots is sealed when the player closes it. The
     * player's own inventory is left to {@link #reconcile}, as the object at hand is among its slots.
     */
    private static void onContainerClosed(PlayerContainerEvent.Close event) {
        for (Slot slot : event.getContainer().slots) {
            if (slot.container != event.getEntity().getInventory() && FullbringLogic.isReleased(slot.getItem())) {
                ItemStack stack = slot.getItem();
                seal(stack);
                slot.setChanged();
                // The object drawn out and set aside, put away here: its release ends with no word of fading.
                DrawnOut drawn = DRAWN_OUT.get(event.getEntity().getUUID());
                if (drawn != null
                        && FullbringLogic.bond(stack).filter(bond -> bond.id().equals(drawn.bond())).isPresent()) {
                    DRAWN_OUT.remove(event.getEntity().getUUID());
                }
            }
        }
    }

    /** A player who leaves lets go of what it drew out; it is sealed when found at hand again. */
    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        DRAWN_OUT.remove(event.getEntity().getUUID());
    }

    /** A released object dropped at death is sealed with the rest. */
    private static void onDrops(LivingDropsEvent event) {
        for (ItemEntity drop : event.getDrops()) {
            sealDropped(drop);
        }
    }

    /** Seals a dropped object, and sets it back on its entity so those nearby see it sealed. */
    private static void sealDropped(ItemEntity entity) {
        if (FullbringLogic.isReleased(entity.getItem())) {
            ItemStack stack = entity.getItem().copy();
            seal(stack);
            entity.setItem(stack);
        }
    }
}
