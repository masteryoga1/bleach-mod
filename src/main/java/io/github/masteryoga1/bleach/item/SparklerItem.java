package io.github.masteryoga1.bleach.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A sparkler: it throws sparks for as long as it is held up, {@link #BURNS} ticks at most, and is gone then. All who are near see them ({@code client.FireworkSky}). */
public final class SparklerItem extends Item {
    public static final int BURNS = 400;
    /** One let go of sooner than this was never lit. */
    public static final int LIT = 10;

    public SparklerItem() {
        super(new Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity holder) {
        return BURNS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity holder, ItemStack stack, int left) {
        if (!level.isClientSide && left % 7 == 0 && BURNS - left >= LIT) {
            level.playSound(null, holder.getX(), holder.getEyeY(), holder.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.035F, 2.0F);
        }
    }

    /** However it stops, let go of, burnt down or with another thing in the hand, one that was lit is gone. */
    @Override
    public void onStopUsing(ItemStack stack, LivingEntity holder, int left) {
        if (BURNS - left >= LIT) {
            stack.consume(1, holder);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.sparkler").withStyle(ChatFormatting.GRAY));
    }
}
