package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.soul.Invasion;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * The Wandenreich's declaration of war, off the leader of a patrol. Whoever sees spirits and holds it to the light breaks
 * its seal, and the empire comes for them where they stand, ten seconds on ({@link Invasion}).
 */
public final class WarDeclarationItem extends Item {
    public static final int READ_TICKS = 32, WARNING_TICKS = 200;

    public WarDeclarationItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity reader) {
        if (reader instanceof ServerPlayer player) {
            Component refusal = SoulLogic.seesSpirits(player) ? Invasion.refusal(player)
                    : Component.translatable("message.bleach.invasion.unaware");
            if (refusal != null || Invasion.begin(player, WARNING_TICKS) == null) {
                if (refusal != null) {
                    player.displayClientMessage(refusal.copy().withStyle(ChatFormatting.GRAY), true);
                }
                player.getCooldowns().addCooldown(this, 20);
                return stack;
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN,
                    SoundSource.PLAYERS, 1.0F, 0.7F);
            stack.consume(1, player);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity reader) {
        return READ_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.war_declaration").withStyle(ChatFormatting.GRAY));
    }
}
