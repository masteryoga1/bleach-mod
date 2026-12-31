package io.github.masteryoga1.bleach.closet;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What is seen of a piece of armour in place of itself: one of the mod's garments, as if worn over it, in the {@link ClothesLook} the
 * armour carries for it; or nothing at all. It is a look and no more: the armour is what is worn, and what protects.
 *
 * @param garment the name of the garment's item. A name, so that one this version does not know, from a later one, leaves the armour to
 *                be seen and is not lost with it.
 */
public record Cover(ResourceLocation garment) {
    /** The armour is hidden, with nothing over it. */
    public static final Cover HIDDEN = new Cover(BuiltInRegistries.ITEM.getDefaultKey());
    public static final Codec<Cover> CODEC = Codec.STRING.xmap(name -> {
        ResourceLocation garment = ResourceLocation.tryParse(name);
        return new Cover(garment == null ? ResourceLocation.withDefaultNamespace("unknown") : garment);
    }, cover -> cover.garment.toString());
    public static final StreamCodec<ByteBuf, Cover> STREAM_CODEC = ResourceLocation.STREAM_CODEC.map(Cover::new, Cover::garment);

    public static Cover of(Item garment) {
        return new Cover(BuiltInRegistries.ITEM.getKey(garment));
    }

    /** Whether it is one of the mod's garments that this version knows. */
    boolean isClothes() {
        return Closet.isClothes(new ItemStack(BuiltInRegistries.ITEM.get(garment)));
    }

    /** What is seen of this armour, which carries this cover. */
    ItemStack over(ItemStack armour) {
        if (equals(HIDDEN)) {
            return ItemStack.EMPTY;
        }
        ItemStack seen = new ItemStack(BuiltInRegistries.ITEM.get(garment));
        if (!Closet.isClothes(seen)) {
            return armour;
        }
        ClothesLook look = Closet.look(armour);
        if (!look.isPlain()) {
            seen.set(ModComponents.CLOTHES_LOOK, look);
        }
        return seen;
    }
}
