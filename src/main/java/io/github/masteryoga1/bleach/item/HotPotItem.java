package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.food.Meal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A whole hot pot, to be set down and shared. */
public final class HotPotItem extends BlockItem implements Cooked {
    private static final int STACK = 4;

    public HotPotItem(Block pot) {
        super(pot, new Properties().stacksTo(STACK));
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
        Component what = Component.translatable("tooltip.bleach.hot_pot");
        return Meal.ticks(yummy) <= 0 ? List.of(what) : List.of(what, Component.translatable("item.bleach.dish.help", Meal.COMPANY.words(), Meal.time(yummy)));
    }
}
