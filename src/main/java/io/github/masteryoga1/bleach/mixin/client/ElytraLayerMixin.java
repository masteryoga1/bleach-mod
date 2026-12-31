package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.masteryoga1.bleach.closet.Closet;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An elytra hidden at a closet shows no wings. */
@Mixin(ElytraLayer.class)
public abstract class ElytraLayerMixin {
    @ModifyExpressionValue(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bleach$wings(ItemStack worn) {
        return Closet.wings(worn);
    }
}
