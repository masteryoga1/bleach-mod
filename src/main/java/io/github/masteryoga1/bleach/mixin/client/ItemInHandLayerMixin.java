package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.masteryoga1.bleach.client.CameraView;
import io.github.masteryoga1.bleach.client.HeldFlags;
import io.github.masteryoga1.bleach.client.PairedBlades;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The second of two blades released as a pair is seen in its owner's other hand, no camera is in the picture it takes of its holder, and a flag is held up however the arm is. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @ModifyExpressionValue(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bleach$otherBlade(ItemStack inHand, @Local(argsOnly = true) LivingEntity holder) {
        return CameraView.inHand(holder, PairedBlades.other(holder, inHand));
    }

    @ModifyExpressionValue(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bleach$noCamera(ItemStack inHand, @Local(argsOnly = true) LivingEntity holder) {
        HeldFlags.hold(((ItemInHandLayer<?, ?>) (Object) this).getParentModel());
        return CameraView.inHand(holder, inHand);
    }
}
