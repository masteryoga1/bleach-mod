package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.festival.Festival;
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

/** A poster that calls the town to a festival: used, there is one on the evening to come, whatever day it is ({@link Festival#call}). */
public final class FestivalPosterItem extends Item {
    public FestivalPosterItem() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer caller) {
            Component not = Festival.call(caller);
            if (not != null) {
                caller.displayClientMessage(not.copy().withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(held);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
            held.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.festival_poster").withStyle(ChatFormatting.GRAY));
    }
}
