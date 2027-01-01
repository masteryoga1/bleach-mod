package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A festival's rocket, a paper ball with a fuse, which goes up out of a {@link io.github.masteryoga1.bleach.block.FireworkTubeBlock}. What it bursts into is written on it ({@link Firework}). */
public final class FireworkShellItem extends Item {
    public FireworkShellItem() {
        super(new Properties().component(ModComponents.FIREWORK, Firework.CHRYSANTHEMUM));
    }

    /** So many that burst into this. */
    public static ItemStack of(Firework kind, int many) {
        ItemStack stack = new ItemStack(ModItems.FIREWORK_SHELL.get(), many);
        stack.set(ModComponents.FIREWORK, kind);
        return stack;
    }

    public static Firework kind(ItemStack stack) {
        return stack.getOrDefault(ModComponents.FIREWORK, Firework.CHRYSANTHEMUM);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.bleach.firework_shell.of", kind(stack).title());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.firework_shell").withStyle(ChatFormatting.GRAY));
    }
}
