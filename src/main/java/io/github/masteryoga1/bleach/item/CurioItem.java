package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.hunt.Curio;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/** One of the little treasures of a treasure hunt: for a shelf, or for a friend who has none yet. */
public final class CurioItem extends Item {
    private final Curio curio;

    public CurioItem(Curio curio) {
        super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
        this.curio = curio;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.curio." + curio.getSerializedName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.bleach.curio", curio.land().title()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
