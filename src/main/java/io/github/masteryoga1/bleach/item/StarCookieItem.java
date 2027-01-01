package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.pet.Pet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A cookie for little spirits, which each kind of them loves: its friend's own is merry of it, and does all it can ({@link Pet#isMerry}). */
public final class StarCookieItem extends Item implements Cooked {
    public StarCookieItem() {
        super(new Properties());
    }

    @Override
    public Component getName(ItemStack stack) {
        return Cooked.named(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        words(Cooked.isYummy(stack)).forEach(line -> tooltip.add(line.copy().withStyle(ChatFormatting.GRAY)));
    }

    @Override
    public List<Component> words(boolean yummy) {
        return List.of(Component.translatable("tooltip.bleach.star_cookie"), Component.translatable("tooltip.bleach.star_cookie.help", StringUtil.formatTickDuration((int) Pet.merry(yummy), 20.0F)));
    }
}
