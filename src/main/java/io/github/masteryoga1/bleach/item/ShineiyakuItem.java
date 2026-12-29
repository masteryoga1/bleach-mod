package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.soul.Medallion;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Shin'eiyaku, Kisuke Urahara's black pill: it puts a trace of Hollow power into a soul's Bankai, which brings a stolen one
 * back and keeps it from every medallion for a day ({@link Medallion#cure}).
 */
public final class ShineiyakuItem extends Item {
    private static final int EAT_TICKS = 16, REST_TICKS = 20;

    public ShineiyakuItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    /** Swallowed, it does its work on the server; a soul with no Bankai keeps the pill, and is told why. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (eater instanceof ServerPlayer player) {
            String refusal = Medallion.refusal(SoulLogic.get(player));
            if (refusal == null) {
                Medallion.cure(player);
                stack.consume(1, player);
            } else {
                player.displayClientMessage(Component.translatable(refusal).withStyle(ChatFormatting.GRAY), true);
            }
            player.getCooldowns().addCooldown(this, REST_TICKS);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity eater) {
        return EAT_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.shineiyaku").withStyle(ChatFormatting.GRAY));
    }
}
