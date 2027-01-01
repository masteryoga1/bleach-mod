package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.entity.SpiritFloat;
import io.github.masteryoga1.bleach.fish.Fishing;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** A fishing rod with a paper charm tied to its line, for which spirit fish bite. Its float is a {@link SpiritFloat}; else it is as vanilla's, and takes the same enchantments. */
public final class SpiritRodItem extends FishingRodItem {
    /** How long after a line is in again the next can be thrown, so that a button held down throws none. */
    private static final int AGAIN = 10;

    public SpiritRodItem() {
        super(new Properties().durability(128));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack rod = player.getItemInHand(hand);
        if (!level.isClientSide && player.fishing instanceof SpiritFloat thrown && thrown.isLost(player)) {
            thrown.discard();
        }
        if (player.fishing != null) {
            if (!level.isClientSide) {
                rod.hurtAndBreak(player.fishing.retrieve(rod), player, LivingEntity.getSlotForHand(hand));
                if (player.fishing == null) {
                    player.getCooldowns().addCooldown(this, AGAIN);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 1.0F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
                }
            }
            player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
            return InteractionResultHolder.sidedSuccess(rod, level.isClientSide);
        }
        if (player instanceof ServerPlayer fisher && level instanceof ServerLevel here) {
            Component not = Fishing.refusal(fisher);
            if (not != null) {
                Fishing.tell(fisher, not);
                return InteractionResultHolder.fail(rod);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
            SpiritFloat.cast(fisher, EnchantmentHelper.getFishingLuckBonus(here, rod, player), Math.round(EnchantmentHelper.getFishingTimeReduction(here, rod, player) / 5.0F));
            player.awardStat(Stats.ITEM_USED.get(this));
            player.gameEvent(GameEvent.ITEM_INTERACT_START);
        }
        return InteractionResultHolder.sidedSuccess(rod, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.bleach.spirit_rod.desc").withStyle(ChatFormatting.GRAY));
    }
}
