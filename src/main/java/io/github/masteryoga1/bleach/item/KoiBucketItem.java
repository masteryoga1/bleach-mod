package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.garden.KoiColour;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;

/** A koi in a bucket. It says which one it is; of one just made nobody knows before it is let out. */
public final class KoiBucketItem extends MobBucketItem {
    public KoiBucketItem() {
        super(ModEntities.KOI.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CompoundTag koi = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        lines.add((koi.contains("Colour") ? Component.translatable("koi.bleach." + KoiColour.of(koi.getString("Colour")).key()) : Component.translatable("item.bleach.koi_bucket.any")).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        if (koi.getInt("Young") > 0) {
            lines.add(Component.translatable("item.bleach.koi_bucket.young").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        }
    }
}
