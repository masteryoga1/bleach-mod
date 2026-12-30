package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.entity.Yhwach;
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
 * An arrowhead of still silver, left in the heart of one whom Yhwach's Auswählen took everything from. Thrown, it shuts the
 * eyes of The Almighty for a while ({@link Yhwach#pierce}); where it does not, it falls to the ground.
 */
public final class StillSilverItem extends Item {
    private static final int REST_TICKS = 30;

    public StillSilverItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer soul && Yhwach.loose(soul)) {
            stack.consume(1, player);
        }
        player.getCooldowns().addCooldown(this, REST_TICKS);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.still_silver").withStyle(ChatFormatting.GRAY));
    }
}
