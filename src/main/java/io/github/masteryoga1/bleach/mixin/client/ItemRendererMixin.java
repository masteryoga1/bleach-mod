package io.github.masteryoga1.bleach.mixin.client;

import io.github.masteryoga1.bleach.client.OwnFullbringArt;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a Fullbringer cherishes, whatever item it is, looks as its bearer made it up while its soul is drawn out. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void bleach$ownFullbring(ItemStack stack, Level level, LivingEntity bearer, int seed, CallbackInfoReturnable<BakedModel> model) {
        BakedModel own = OwnFullbringArt.of(stack, bearer);
        if (own != null) {
            model.setReturnValue(own);
        }
    }

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private ItemStack bleach$asPlain(ItemStack stack, ItemStack same, ItemDisplayContext context, boolean left, com.mojang.blaze3d.vertex.PoseStack pose,
                                     net.minecraft.client.renderer.MultiBufferSource buffer, int light, int overlay, BakedModel model) {
        return OwnFullbringArt.plain(stack, model);
    }
}
