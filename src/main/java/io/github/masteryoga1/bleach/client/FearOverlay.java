package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.FearEffect;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Äs Nödt's fear on the player: a dark violet closing in from the edge of its view with each step, beating as a heart does. */
final class FearOverlay {
    static final ResourceLocation ID = BleachMod.id("fear");
    /** How strong it is at the very edge for each step, from 0 to 1, and how far in it reaches at the first and for each. */
    private static final float EACH = 0.16F, DEPTH = 0.10F, DEPTH_EACH = 0.05F;

    private FearOverlay() {
    }

    static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = Minecraft.getInstance().player;
        int fear = player == null || player.isSpectator() || Minecraft.getInstance().options.hideGui ? 0 : FearEffect.of(player);
        if (fear > 0) {
            float time = player.tickCount + deltaTracker.getGameTimeDeltaPartialTick(false);
            float beat = Math.max(0.0F, Mth.sin(time * (0.18F + 0.05F * fear)));
            JinzenOverlay.frames(graphics, DEPTH + DEPTH_EACH * fear, EACH * fear * (0.8F + 0.2F * beat), 0x24083A);
        }
    }
}
