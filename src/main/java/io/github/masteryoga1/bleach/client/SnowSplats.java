package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Snow in the face of whoever a snowball has just hit: white blots that slide down the screen and are gone. */
public final class SnowSplats {
    public static final ResourceLocation ID = BleachMod.id("snow_splats");
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/gui/snow_splat.png");
    private static final int MOST = 4, STAYS = 16, GOES = 34, SHEET = 64;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final List<Splat> SPLATS = new ArrayList<>();

    /** One of them: where its middle is as shares of the screen, its size as a share of the screen's height, and when it came. */
    private record Splat(float x, float y, float size, long at) {
    }

    private SnowSplats() {
    }

    static void add() {
        if (Minecraft.getInstance().level != null) {
            if (SPLATS.size() >= MOST) {
                SPLATS.removeFirst();
            }
            SPLATS.add(new Splat(0.25F + 0.5F * RANDOM.nextFloat(), 0.22F + 0.4F * RANDOM.nextFloat(), 0.3F + 0.2F * RANDOM.nextFloat(), Minecraft.getInstance().level.getGameTime()));
        }
    }

    static void forget() {
        SPLATS.clear();
    }

    static void render(GuiGraphics graphics, DeltaTracker ticks) {
        if (SPLATS.isEmpty() || Minecraft.getInstance().level == null) {
            return;
        }
        float now = Minecraft.getInstance().level.getGameTime() + ticks.getGameTimeDeltaPartialTick(false);
        long time = Minecraft.getInstance().level.getGameTime();
        SPLATS.removeIf(splat -> time - splat.at() > STAYS + GOES || time < splat.at());
        RenderSystem.enableBlend();
        for (Splat splat : SPLATS) {
            float gone = Mth.clamp((now - splat.at() - STAYS) / GOES, 0.0F, 1.0F);
            int size = Math.round(graphics.guiHeight() * splat.size());
            int x = Math.round(graphics.guiWidth() * splat.x()) - size / 2, y = Math.round(graphics.guiHeight() * (splat.y() + gone * gone * 0.25F)) - size / 2;
            graphics.setColor(1.0F, 1.0F, 1.0F, 0.92F * (1.0F - gone));
            graphics.blit(TEXTURE, x, y, size, size, 0.0F, 0.0F, SHEET, SHEET, SHEET, SHEET);
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
