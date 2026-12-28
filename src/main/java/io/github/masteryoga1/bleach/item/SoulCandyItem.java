package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.soul.SoulForm;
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
 * Soul Candy, or a Gikongan: a pill with an artificial soul, a Gikon, inside. Eaten, it knocks the soul out of its body
 * and has the body to itself, walking it about until its soul is back ({@link SoulForm}). A body left empty can be fed one
 * too, by using the candy on it.
 */
public final class SoulCandyItem extends Item {
    /** Half as long as a meal: it is one pill. */
    private static final int EAT_TICKS = 16;
    /** How long after one, or a refusal, before a hand still held to the mouth takes another. */
    private static final int REST_TICKS = 20;

    public SoulCandyItem(Item.Properties properties) {
        super(properties);
    }

    /** The pill goes to the mouth, unless the soul could not leave its body: then it is told why, and keeps the pill. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            String refusal = SoulForm.refusal(player, SoulLogic.get(player));
            if (refusal != null) {
                SoulForm.refuse(player, refusal);
                stopEating(player, hand);
                return InteractionResultHolder.fail(stack);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** Tells the player's own client, which has it chewing already, to stop, and not to begin again at once. */
    private void stopEating(Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        player.stopUsingItem();
        player.getCooldowns().addCooldown(this, REST_TICKS);
    }

    /** Swallowed, it does its work on the server, which also takes the pill; asked again, as a soul may have lost its footing. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (eater instanceof ServerPlayer player) {
            String refusal = SoulForm.leave(player, true);
            if (refusal == null) {
                stack.consume(1, player);
                player.getCooldowns().addCooldown(this, REST_TICKS);
            } else {
                SoulForm.refuse(player, refusal);
            }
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
        tooltip.add(Component.translatable("tooltip.bleach.soul_candy").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.bleach.soul_candy.back").withStyle(ChatFormatting.GRAY));
    }
}
