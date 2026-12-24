package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/** Baraggan's years on the player: a still grey at the edge of its view, stronger with each, five fainter than a mask's. */
final class YearsOverlay {
    static final ResourceLocation ID = BleachMod.id("years");
    /** How strong it is at the very edge for each year, from 0 to 1, and how far in it reaches, as a share of the view. */
    private static final float EACH = 0.12F, DEPTH = 0.12F;

    private YearsOverlay() {
    }

    static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !player.isSpectator() && !Minecraft.getInstance().options.hideGui) {
            JinzenOverlay.frames(graphics, DEPTH, EACH * YearsEffect.of(player), 0xC9C2B5);
        }
    }
}
