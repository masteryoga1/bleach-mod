package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.garden.GardenPlant;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** What a garden's plant gives, and what it is planted from. It says how. */
public final class GardenCropItem extends ItemNameBlockItem {
    public GardenCropItem(GardenPlant plant, Block block) {
        super(block, properties(plant.food()));
    }

    private static Item.Properties properties(@Nullable FoodProperties food) {
        return food == null ? new Item.Properties() : new Item.Properties().food(food);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
