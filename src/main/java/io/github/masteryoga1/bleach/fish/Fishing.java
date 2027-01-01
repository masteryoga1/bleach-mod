package io.github.masteryoga1.bleach.fish;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Fishing for {@link SpiritFish}: who may, what comes of a fish that is pulled out, and the words for it. How one bites and fights is the
 * float's ({@code SpiritFloat}). It pays in fish, a little of vanilla's experience and nothing of a soul's own growth.
 */
public final class Fishing {
    /** What else hangs on the hook now and then: an old boot and the like. */
    public static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("fishing/finds"));
    /** One bite in so many is no fish. */
    private static final int A_FIND_IN = 15;
    /** How far off others are told of a king that was caught. */
    private static final double HEARD = 64.0;

    private Fishing() {
    }

    public static MutableComponent words(String key, Object... with) {
        return Component.translatable("message.bleach.fish." + key, with);
    }

    /** What is said over the hotbar. */
    public static void tell(ServerPlayer player, Component words) {
        player.displayClientMessage(words, true);
    }

    public static FishRecord record(ServerPlayer player) {
        return player.getData(SoulAttachments.FISH);
    }

    /** Why this player can't throw its line now, or null. What is caught in a duel would be gone after it. */
    @Nullable
    public static Component refusal(ServerPlayer player) {
        return !BleachConfig.get(BleachConfig.FISHING) ? words("not.off") : player.isSpectator() || Duel.isGuest(player) ? words("not.busy") : null;
    }

    /** Whether what bites now is a fish at all. */
    public static boolean isFind(ServerPlayer player) {
        // The first one is always a fish.
        return !record(player).caught().isEmpty() && player.getRandom().nextInt(A_FIND_IN) == 0;
    }

    /** This player has pulled this fish out here: it flies to it, and is noted down. */
    public static void land(ServerPlayer player, SpiritFish fish, Vec3 from) {
        int length = fish.length(player.getRandom());
        fling(player, ModItems.SPIRIT_FISH.get(fish).toStack(), from, fish.land());
        player.awardStat(Stats.FISH_CAUGHT, 1);
        note(player, fish, length);
    }

    /** Something else comes out. */
    public static void landFind(ServerPlayer player, Vec3 from, FishLand land) {
        ServerLevel level = player.serverLevel();
        List<ItemStack> finds = player.server.reloadableRegistries().getLootTable(FINDS).getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, from).withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.GIFT));
        for (ItemStack find : finds) {
            tell(player, words("find", find.getHoverName().copy().withStyle(ChatFormatting.GOLD)));
            fling(player, find, from, land);
        }
    }

    /** It flies out to whoever pulled it; out of lava it is there at once, as it might fall back in. */
    private static void fling(ServerPlayer player, ItemStack stack, Vec3 from, FishLand land) {
        ServerLevel level = player.serverLevel();
        boolean flies = land.bed() != FishLand.Bed.LAVA;
        Vec3 at = flies ? from.add(0.0, 0.3, 0.0) : player.position();
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        if (flies) {
            Vec3 way = player.position().subtract(at);
            item.setDeltaMovement(way.x * 0.1, way.y * 0.1 + Math.sqrt(way.length()) * 0.08, way.z * 0.1);
        } else {
            item.setDeltaMovement(Vec3.ZERO);
            item.setNoPickUpDelay();
        }
        int beside = player.getInventory().getSlotWithRemainingSpace(stack);
        if (player.getInventory().getFreeSlot() >= 0 || beside >= 0 && player.getInventory().getItem(beside).getCount() + stack.getCount() <= stack.getMaxStackSize()) {
            // It is who pulled it out that gets it, not a friend it flies past, nor that one's fox.
            item.setTarget(player.getUUID());
        }
        level.addFreshEntity(item);
        level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, player.getRandom().nextInt(6) + 1));
    }

    /** Notes one of this length down for this player, and tells it how it did. */
    public static void note(ServerPlayer player, SpiritFish fish, int length) {
        FishRecord had = record(player), now = had.with(fish, length);
        player.setData(SoulAttachments.FISH, now);
        boolean first = !had.has(fish), best = !first && length > had.of(fish).best();
        Component name = fish.title().withStyle(fish.isKing() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA);
        tell(player, words(best ? "caught.best" : "caught", name, length).withStyle(best ? ChatFormatting.GOLD : ChatFormatting.WHITE));
        if (first) {
            BleachNetwork.sendNewFish(player, fish);
            XcutionGame.title(player, words(fish.isKing() ? "new.king" : "new").withStyle(ChatFormatting.GOLD), words("new.which", name, length));
            player.sendSystemMessage(words("new.chat", name, now.kinds().size(), SpiritFish.values().length).withStyle(ChatFormatting.GREEN));
        }
        player.playNotifySound(first || best ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, first ? 1.3F : 1.0F);
        if (fish.isKing()) {
            for (ServerPlayer other : player.serverLevel().players()) {
                if (other != player && other.distanceToSqr(player) < HEARD * HEARD) {
                    other.sendSystemMessage(words("king.other", player.getDisplayName(), name, length).withStyle(ChatFormatting.YELLOW));
                }
            }
            Milestones.grant(player, Milestones.FISH_KING);
        }
        Milestones.grant(player, Milestones.FISH);
        if (fish.land() == FishLand.SANDS) {
            Milestones.grant(player, Milestones.FISH_SAND);
        }
        if (now.kinds().size() == SpiritFish.values().length) {
            Milestones.grant(player, Milestones.FISH_ALL);
        }
    }

    /** Gives this player one of these, as if it had caught it. For operators. */
    public static boolean give(ServerPlayer player, SpiritFish fish) {
        land(player, fish, player.position());
        return true;
    }

    /** As if it had never fished. */
    public static boolean forget(ServerPlayer player) {
        boolean had = !record(player).caught().isEmpty();
        player.setData(SoulAttachments.FISH, FishRecord.NONE);
        return had;
    }
}
