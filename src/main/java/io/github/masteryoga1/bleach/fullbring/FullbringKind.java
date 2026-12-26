package io.github.masteryoga1.bleach.fullbring;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.BleachTags;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The kinds of object a Fullbringer can cherish, and where each must be for the bond to grow. Worked out from the
 * stack each time, never saved.
 */
public enum FullbringKind implements StringRepresentable {
    /** A blade, an axe, a trident or a mace, held in the main hand, like Ginjō's cross that becomes a sword. */
    WEAPON("weapon"),
    /** Boots, worn, like Jackie's boots. */
    FOOTWEAR("footwear"),
    /**
     * A small thing kept close and held in either hand: a watch, a compass, a book, a horn, from the
     * {@code bleach:fullbring_keepsakes} tag, like Giriko's pocket watch or Ichigo's badge.
     */
    KEEPSAKE("keepsake");

    private final String name;

    FullbringKind(String name) {
        this.name = name;
    }

    /** The name this kind goes by in text keys. */
    @Override
    public String getSerializedName() {
        return name;
    }

    /**
     * The kind of object this stack is, or empty if it can never be cherished. A keepsake counts first, so a pack
     * may put any item in the tag; an item of this mod never counts, since a zanpakutō or a Quincy Cross already
     * holds a power of its own.
     */
    public static Optional<FullbringKind> of(ItemStack stack) {
        return of(stack, BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    /**
     * The kind this stack would be if its item came from this mod namespace. Public so tests can try an item of this
     * mod that the game's own tags count as a weapon, which none is today.
     */
    public static Optional<FullbringKind> of(ItemStack stack, String namespace) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        if (stack.is(BleachTags.FULLBRING_KEEPSAKES)) {
            return Optional.of(KEEPSAKE);
        }
        if (namespace.equals(BleachMod.MODID)) {
            return Optional.empty();
        }
        if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.TRIDENT) || stack.is(Items.MACE)) {
            return Optional.of(WEAPON);
        }
        if (stack.is(ItemTags.FOOT_ARMOR)) {
            return Optional.of(FOOTWEAR);
        }
        return Optional.empty();
    }

    /** Whether the kind still grows its bond while it sits in this slot. */
    public boolean countsIn(EquipmentSlot slot) {
        return switch (this) {
            case WEAPON -> slot == EquipmentSlot.MAINHAND;
            case FOOTWEAR -> slot == EquipmentSlot.FEET;
            case KEEPSAKE -> slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
        };
    }
}
