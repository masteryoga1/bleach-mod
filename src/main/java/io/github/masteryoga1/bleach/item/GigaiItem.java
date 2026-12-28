package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.soul.SoulForm;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * A gigai, folded: a body made for a soul that has none, a Shinigami or one that has passed on. Used on the top of a block
 * it is laid down there as its user's own ({@link SoulForm#setDown}), to be got into by using it, and folded up again by
 * using it while sneaking.
 */
public final class GigaiItem extends Item {
    public GigaiItem(Item.Properties properties) {
        super(properties);
    }

    /** Only a block's top takes it; a client takes the click and leaves the rest to the server. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        String refusal = SoulForm.setDown(level, player, context.getClickLocation());
        if (refusal != null) {
            SoulForm.refuse(player, refusal);
            return InteractionResult.FAIL;
        }
        context.getItemInHand().consume(1, player);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.gigai").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.bleach.gigai.out", Component.keybind("key.bleach.zanpakuto_release"))
                .withStyle(ChatFormatting.GRAY));
    }
}
