package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.client.TournamentHud;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The big words in the middle of the screen, and the line over the hotbar, are drawn smaller where they would not fit: else both their ends are cut off. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    /** How much of the screen stays free, both sides together. */
    @Unique
    private static final int BLEACH$FREE = 8;

    @WrapOperation(
            method = "renderTitle(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawStringWithBackdrop("
                    + "Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)I"))
    private int bleach$titleFits(GuiGraphics graphics, Font font, Component words, int x, int y, int width, int colour, Operation<Integer> original) {
        return bleach$fitted(graphics, font, words, x, y, width, colour, original, TournamentHud.taken(graphics.guiWidth()));
    }

    @WrapOperation(
            method = "renderOverlayMessage(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawStringWithBackdrop("
                    + "Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)I"))
    private int bleach$lineFits(GuiGraphics graphics, Font font, Component words, int x, int y, int width, int colour, Operation<Integer> original) {
        return bleach$fitted(graphics, font, words, x, y, width, colour, original, 0);
    }

    /** As it is where it fits; else smaller, and about the middle of what is left of the screen where so much of its left is taken. */
    @Unique
    private static int bleach$fitted(GuiGraphics graphics, Font font, Component words, int x, int y, int width, int colour, Operation<Integer> original, int taken) {
        PoseStack pose = graphics.pose();
        float scale = pose.last().pose().m00(), wide = width * scale, most = graphics.guiWidth() - taken - BLEACH$FREE;
        if (taken == 0 && wide <= most) {
            return original.call(graphics, font, words, x, y, width, colour);
        }
        // All three are drawn about the middle of the screen, which is where this draws them together.
        float smaller = Math.min(1.0F, most / wide);
        pose.pushPose();
        pose.translate(taken / 2.0F / scale, 0.0F, 0.0F);
        pose.scale(smaller, smaller, 1.0F);
        int end = original.call(graphics, font, words, x, y, width, colour);
        pose.popPose();
        return end;
    }
}
