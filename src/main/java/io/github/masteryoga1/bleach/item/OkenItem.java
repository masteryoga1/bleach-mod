package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * An Ōken, the royal key, which the Royal Guard gives whoever comes up to them: under the open sky it calls a Tenchūren
 * down that carries its bearer up to the Soul King Palace ({@link ReiokyuTravel#call}). It is not used up.
 */
public final class OkenItem extends Item {
    private static final int REST_TICKS = 100, REFUSED_TICKS = 10;

    public OkenItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer soul) {
            player.getCooldowns().addCooldown(this, ReiokyuTravel.call(soul) ? REST_TICKS : REFUSED_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.oken").withStyle(ChatFormatting.GRAY));
    }
}
