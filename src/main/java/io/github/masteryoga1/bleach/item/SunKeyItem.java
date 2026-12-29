package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.soul.SchattenTravel;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The Sun Key, off one of the Wandenreich: used where it is dark, it opens a pool of shadow before its bearer that leads
 * into the Schatten Bereich, or in the city out of it ({@link SchattenTravel#open}). It is not used up.
 */
public final class SunKeyItem extends Item {
    private static final int REST_TICKS = 100, REFUSED_TICKS = 10;

    public SunKeyItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            boolean opened = SchattenTravel.open(player, server) == null;
            player.getCooldowns().addCooldown(this, opened ? REST_TICKS : REFUSED_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.sun_key").withStyle(ChatFormatting.GRAY));
    }
}
