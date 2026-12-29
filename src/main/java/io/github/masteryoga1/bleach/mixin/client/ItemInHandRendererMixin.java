package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.masteryoga1.bleach.client.PairedBlades;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A Bankai that empties its owner's hand empties it in his own eyes too: his bare arm is drawn, not a gap. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack bleach$emptyHand(ItemStack held) {
        return BankaiLook.of(held) == BankaiLook.SENBONZAKURA_KAGEYOSHI ? ItemStack.EMPTY : held;
    }

    /** The second of two blades released as a pair is in his other hand. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bleach$otherBlade(ItemStack inHand) {
        return PairedBlades.other(Minecraft.getInstance().player, inHand);
    }
}
