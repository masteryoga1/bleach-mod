package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.snow.SnowDay;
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

/** A doll of cloth such as children hang in the window for fine weather, but hung head down, for snow: used, it begins to snow on Karakura Town ({@link SnowDay#call}). */
public final class SnowDollItem extends Item {
    public SnowDollItem() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer caller) {
            Component not = SnowDay.call(caller);
            if (not != null) {
                caller.displayClientMessage(not.copy().withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(held);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
            held.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.snow_doll").withStyle(ChatFormatting.GRAY));
    }
}
