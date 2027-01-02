package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.masteryoga1.bleach.client.ClothesTextures;
import io.github.masteryoga1.bleach.client.OwnBootsLayer;
import io.github.masteryoga1.bleach.closet.Closet;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Clothes given a look of their own at a closet are seen in it on whoever wears them, and clothes shown over armour in its place. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @Unique
    private static final String METHOD = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V";

    @WrapOperation(method = METHOD, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bleach$seen(LivingEntity wearer, EquipmentSlot slot, Operation<ItemStack> original) {
        return OwnBootsLayer.covers(wearer, slot) ? ItemStack.EMPTY : Closet.seen(original.call(wearer, slot));
    }

    @WrapOperation(method = METHOD,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;getArmorTexture(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ArmorMaterial$Layer;ZLnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation bleach$dressed(Entity wearer, ItemStack garment, ArmorMaterial.Layer layer, boolean inner, EquipmentSlot slot, Operation<ResourceLocation> original) {
        return ClothesTextures.of(garment, original.call(wearer, garment, layer, inner, slot), inner);
    }
}
