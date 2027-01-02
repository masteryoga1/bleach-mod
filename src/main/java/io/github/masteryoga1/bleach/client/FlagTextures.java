package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** What squads' flags are drawn with: one small texture for each flag that has been seen of late, whoever's it is and wherever it is drawn. */
final class FlagTextures {
    private static final int KEPT = 256;
    /** Those drawn longest ago come first. */
    private static final Map<SquadFlag, ResourceLocation> READY = new LinkedHashMap<>(16, 0.75F, true);
    private static int made;

    private FlagTextures() {
    }

    /** What to draw this flag with: {@link SquadFlag#WIDE} by {@link SquadFlag#HIGH} dots. */
    static ResourceLocation of(SquadFlag flag) {
        ResourceLocation ready = READY.get(flag);
        if (ready != null) {
            return ready;
        }
        if (READY.size() >= KEPT) {
            SquadFlag eldest = READY.keySet().iterator().next();
            Minecraft.getInstance().getTextureManager().release(READY.remove(eldest));
        }
        NativeImage image = new NativeImage(SquadFlag.WIDE, SquadFlag.HIGH, false);
        for (int y = 0; y < SquadFlag.HIGH; y++) {
            for (int x = 0; x < SquadFlag.WIDE; x++) {
                int colour = flag.colour(x, y);
                image.setPixelRGBA(x, y, 0xFF000000 | (colour & 0xFF) << 16 | colour & 0xFF00 | colour >> 16 & 0xFF);
            }
        }
        ResourceLocation at = BleachMod.id("squad_flag/" + made++);
        Minecraft.getInstance().getTextureManager().register(at, new DynamicTexture(image));
        READY.put(flag, at);
        return at;
    }

    /** Draws it on a page, each dot so large. */
    static void draw(GuiGraphics graphics, SquadFlag flag, int x, int y, int size) {
        graphics.blit(of(flag), x, y, SquadFlag.WIDE * size, SquadFlag.HIGH * size, 0.0F, 0.0F, SquadFlag.WIDE, SquadFlag.HIGH, SquadFlag.WIDE, SquadFlag.HIGH);
    }
}
