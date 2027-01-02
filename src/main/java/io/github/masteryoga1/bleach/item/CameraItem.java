package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.camera.Album;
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

/** A camera ({@link Album}): used, its holder looks through it, and can take a picture; used as one sneaks, it opens the album. */
public final class CameraItem extends Item {
    private static final int REST = 8;

    public CameraItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer taker) {
            player.getCooldowns().addCooldown(this, REST);
            if (player.isSecondaryUseActive()) {
                Album.open(taker);
            } else {
                Album.raise(taker);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.camera").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.bleach.camera.album").withStyle(ChatFormatting.GRAY));
    }
}
