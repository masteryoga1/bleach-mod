package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.hunt.HuntPage;
import io.github.masteryoga1.bleach.hunt.Hunts;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The map of a treasure hunt ({@link Hunts}). In hand it shows the clue there is now and how warm it is; used, it takes what
 * is hidden right by, or opens the page where a hunt begins ({@link HuntPage}); used as one sneaks, it helps. What it shows is its holder's own hunt, so any map does, and a lost one is no loss.
 */
public final class TreasureMapItem extends Item {
    private static final int REST = 20;

    public TreasureMapItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer hunter) {
            if (!player.isSecondaryUseActive() && Hunts.reach(hunter)) {
                return InteractionResultHolder.sidedSuccess(held, false);
            }
            player.getCooldowns().addCooldown(this, REST);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.1F);
            if (!player.isSecondaryUseActive()) {
                HuntPage.open(hunter);
                return InteractionResultHolder.sidedSuccess(held, false);
            }
            Component not = Hunts.help(hunter);
            if (not != null) {
                hunter.sendSystemMessage(not.copy().withStyle(ChatFormatting.RED));
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.treasure_map").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.bleach.treasure_map.help").withStyle(ChatFormatting.GRAY));
    }
}
