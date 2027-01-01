package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.pet.Pets;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A ball of wool wound with bright thread. Thrown, it lies there as any thing does, unless a little spirit brings it back ({@link Pets#fetch}). */
public final class TemariItem extends Item {
    private static final double SPEED = 0.9, UP = 0.12;
    /** The ticks before the next throw, and before a thrown one may be picked up. */
    private static final int REST = 10, FLIES = 20;

    public TemariItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.9F);
        player.getCooldowns().addCooldown(this, REST);
        if (player instanceof ServerPlayer thrower) {
            // In creative mode too it leaves the hand, for it comes back.
            ItemEntity ball = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), held.split(1));
            ball.setDeltaMovement(player.getLookAngle().scale(SPEED).add(0.0, UP, 0.0));
            ball.setPickUpDelay(FLIES);
            ball.setThrower(player);
            level.addFreshEntity(ball);
            player.awardStat(Stats.ITEM_USED.get(this));
            Pets.fetch(thrower, ball);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.temari").withStyle(ChatFormatting.GRAY));
    }
}
