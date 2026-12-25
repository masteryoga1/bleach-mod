package io.github.masteryoga1.bleach.mixin.client;

import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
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
}
