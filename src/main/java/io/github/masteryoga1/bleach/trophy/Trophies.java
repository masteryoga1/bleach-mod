package io.github.masteryoga1.bleach.trophy;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import java.time.Instant;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Hands out the trophies. A player has won one when it has the advancement of the same name, so all who had a part in a deed
 * win it, and whoever made it in an older build has it too. The first is put into its bag as it is won, where there is room;
 * the rest wait on the {@link TrophyPage}.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Trophies {
    private Trophies() {
    }

    // ---- What is won ----

    public static boolean isWon(ServerPlayer player, Trophy trophy) {
        return Milestones.has(player, trophy.id());
    }

    /** This trophy with its winner's name on it and the day it won it. */
    public static ItemStack stack(ServerPlayer winner, Trophy trophy) {
        ItemStack stack = new ItemStack(trophy.item());
        stack.set(ModComponents.WON_BY, new WonBy(winner.getGameProfile().getName(), wonAt(winner, trophy)));
        return stack;
    }

    /** When its last part was made, in seconds; now for one not won. */
    private static long wonAt(ServerPlayer player, Trophy trophy) {
        AdvancementHolder deed = player.server.getAdvancements().get(BleachMod.id(trophy.id()));
        Instant last = null;
        if (deed != null) {
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(deed);
            for (String part : progress.getCompletedCriteria()) {
                Instant at = progress.getCriterion(part).getObtained();
                last = last == null || at != null && at.isAfter(last) ? at : last;
            }
        }
        return (last == null ? Instant.now() : last).getEpochSecond();
    }

    // ---- Handing out ----

    @SubscribeEvent
    static void onEarned(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && event.getAdvancement().id().getNamespace().equals(BleachMod.MODID)) {
            Trophy trophy = Trophy.of(event.getAdvancement().id().getPath());
            if (trophy != null && !player.getData(SoulAttachments.TROPHIES).has(trophy)) {
                boolean had = hand(player, trophy);
                Component name = new ItemStack(trophy.item()).getDisplayName();
                player.sendSystemMessage((had ? words("won", name) : words("won.waits", name, soulScreen(), fun(), page())).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /** Puts this trophy into the player's bag and notes it down; false, and nothing done, where it can't have it now. */
    static boolean hand(ServerPlayer player, Trophy trophy) {
        // What a player has in a duel does not come home with it, and what a dead one is given is lost.
        if (!player.isAlive() || player.isSpectator() || Duel.isGuest(player) || !stow(player.getInventory(), stack(player, trophy))) {
            return false;
        }
        player.setData(SoulAttachments.TROPHIES, player.getData(SoulAttachments.TROPHIES).with(trophy, player.level().getGameTime()));
        return true;
    }

    /** Puts it where the hands are not: a Hollow's claws and bare fists need theirs empty, and a fight may still go on. */
    private static boolean stow(Inventory bag, ItemStack stack) {
        NonNullList<ItemStack> items = bag.items;
        for (int i = 0; i < items.size(); i++) {
            int slot = (i + Inventory.getSelectionSize()) % items.size();
            if (slot != bag.selected && items.get(slot).isEmpty()) {
                return bag.add(slot, stack);
            }
        }
        return false;
    }

    /** Tells a player who comes into the game of those that wait for it, such as all it won in an older build; again only of more. */
    @SubscribeEvent
    static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            tell(player);
        }
    }

    /** Public for the tests. */
    public static void tell(ServerPlayer player) {
        TrophyRecord record = player.getData(SoulAttachments.TROPHIES);
        int waiting = TrophyPage.waiting(player);
        if (waiting > record.told()) {
            player.sendSystemMessage(words("waiting", waiting, soulScreen(), fun(), page()).withStyle(ChatFormatting.GOLD));
        }
        if (waiting != record.told()) {
            player.setData(SoulAttachments.TROPHIES, record.withTold(waiting));
        }
    }

    private static Component soulScreen() {
        return Component.keybind("key.bleach.soul_screen").withStyle(ChatFormatting.YELLOW);
    }

    private static Component fun() {
        return Component.translatable("screen.bleach.fun").withStyle(ChatFormatting.YELLOW);
    }

    private static Component page() {
        return Component.translatable("screen.bleach.trophies").withStyle(ChatFormatting.YELLOW);
    }

    static MutableComponent words(String key, Object... with) {
        return Component.translatable("message.bleach.trophy." + key, with);
    }
}
