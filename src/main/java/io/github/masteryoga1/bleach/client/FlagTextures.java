package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.squad.FlagStyle;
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
    /** How many dots a flag with an edge or a cut end has round it, and so how large its picture is. */
    static final int EDGE = 1, WIDE = SquadFlag.WIDE + 2 * EDGE, HIGH = SquadFlag.HIGH + 2 * EDGE;
    private static final int GOLD = 0xFF38B8F0, DARK_GOLD = 0xFF2088C8;

    /**
     * One picture.
     *
     * @param framed whether it has the dots round it
     * @param behind whether it is what is seen from behind, where the cut end is on the left
     */
    private record Seen(SquadFlag flag, FlagStyle.Cut cut, boolean gold, boolean framed, boolean behind) {
    }

    /** Those drawn longest ago come first. */
    private static final Map<Seen, ResourceLocation> READY = new LinkedHashMap<>(16, 0.75F, true);
    private static int made;

    private FlagTextures() {
    }

    /** What to draw this flag with: {@link SquadFlag#WIDE} by {@link SquadFlag#HIGH} dots. */
    static ResourceLocation of(SquadFlag flag) {
        return of(new Seen(flag, FlagStyle.Cut.STRAIGHT, false, false, false));
    }

    /** Whether a flag of this style has the dots round it that are not the flag's own. */
    static boolean isFramed(FlagStyle style) {
        return style.gold() || style.cut() != FlagStyle.Cut.STRAIGHT;
    }

    /** What to draw a flag of a style with that {@link #isFramed}, {@link #WIDE} by {@link #HIGH} dots, from before or from behind, where its picture reads as well. */
    static ResourceLocation of(SquadFlag flag, FlagStyle style, boolean behind) {
        return of(new Seen(flag, style.cut(), style.gold(), true, behind && style.cut() != FlagStyle.Cut.STRAIGHT));
    }

    private static ResourceLocation of(Seen seen) {
        ResourceLocation ready = READY.get(seen);
        if (ready != null) {
            return ready;
        }
        if (READY.size() >= KEPT) {
            Seen eldest = READY.keySet().iterator().next();
            Minecraft.getInstance().getTextureManager().release(READY.remove(eldest));
        }
        int edge = seen.framed() ? EDGE : 0;
        NativeImage image = new NativeImage(SquadFlag.WIDE + 2 * edge, SquadFlag.HIGH + 2 * edge, false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setPixelRGBA(x, y, dot(seen, x - edge, y - edge));
            }
        }
        ResourceLocation at = BleachMod.id("squad_flag/" + made++);
        Minecraft.getInstance().getTextureManager().register(at, new DynamicTexture(image));
        READY.put(seen, at);
        return at;
    }

    /** What is at this dot, as a texture has it. */
    private static int dot(Seen seen, int x, int y) {
        if (isCloth(seen, x, y)) {
            int colour = seen.flag().colour(x, y);
            return 0xFF000000 | (colour & 0xFF) << 16 | colour & 0xFF00 | colour >> 16 & 0xFF;
        }
        for (int way = 0; way < 9 && seen.gold(); way++) {
            if (isCloth(seen, x + way % 3 - 1, y + way / 3 - 1)) {
                return (x + y & 3) == 0 ? DARK_GOLD : GOLD;
            }
        }
        return 0;
    }

    private static boolean isCloth(Seen seen, int x, int y) {
        return seen.cut().has(seen.behind() ? SquadFlag.WIDE - 1 - x : x, y);
    }

    /** Draws it on a page as {@link #draw(GuiGraphics, SquadFlag, int, int, int)} does, with its edge and its cut. */
    static void draw(GuiGraphics graphics, SquadFlag flag, FlagStyle style, int x, int y, int size) {
        if (isFramed(style)) {
            graphics.blit(of(flag, style, false), x - size * EDGE, y - size * EDGE, WIDE * size, HIGH * size, 0.0F, 0.0F, WIDE, HIGH, WIDE, HIGH);
        } else {
            draw(graphics, flag, x, y, size);
        }
    }

    /** Draws it on a page, each dot so large. */
    static void draw(GuiGraphics graphics, SquadFlag flag, int x, int y, int size) {
        graphics.blit(of(flag), x, y, SquadFlag.WIDE * size, SquadFlag.HIGH * size, 0.0F, 0.0F, SquadFlag.WIDE, SquadFlag.HIGH, SquadFlag.WIDE, SquadFlag.HIGH);
    }
}
