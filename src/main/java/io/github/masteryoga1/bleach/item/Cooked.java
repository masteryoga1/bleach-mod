package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.registry.ModComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** An item that comes off a stove. Stirred well it is extra yummy, which a star on its name says, and does its good for longer. */
public interface Cooked {
    /** What it is, and last what it does, in words. */
    List<Component> words(boolean yummy);

    static boolean isYummy(ItemStack stack) {
        return stack.getOrDefault(ModComponents.YUMMY, false);
    }

    /** This name, with its star if it has earned one. */
    static Component named(ItemStack stack, Component name) {
        return isYummy(stack) ? Component.translatable("item.bleach.yummy", name) : name;
    }
}
