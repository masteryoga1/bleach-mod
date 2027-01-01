package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** How the mod's own pages look: the framed sheet they lie on, their title, headings, bars and buttons. */
final class PageLook {
    private static final ResourceLocation SHEET = BleachMod.id("page/sheet");
    private static final WidgetSprites BUTTON = new WidgetSprites(BleachMod.id("page/button"), BleachMod.id("page/button_off"),
            BleachMod.id("page/button_over"), BleachMod.id("page/button_off"));
    static final int TITLE = 0xFFE9C0;
    private static final int BRASS = 0xC9A45C, EDGE = 0xFF09090E, HOLLOW = 0xC0101018;
    /** How high the top of a key is, and its colours, for one that does something now and one that does not. */
    static final int CAP = 13;
    private static final int CAP_EDGE = 0xFF0C0C10, CAP_TOP = 0xFFE8E4D8, CAP_FOOT = 0xFFA8A294, CAP_INK = 0xFF202028, ASLEEP_TOP = 0xFF6A6A72, ASLEEP_FOOT = 0xFF48484E, ASLEEP_INK = 0xFFC8C8D0;
    /** How many steps a rule fades away in. */
    private static final int STEPS = 12;
    /** A small diamond: how far each of its rows reaches to both sides. */
    private static final int[] DIAMOND = {0, 1, 2, 1, 0};

    private PageLook() {
    }

    /** The sheet, which keeps grey words readable over snow or sky; its frame is 3 pixels of it, all round. */
    static void sheet(GuiGraphics graphics, int left, int top, int right, int bottom) {
        RenderSystem.enableBlend();
        graphics.blitSprite(SHEET, left, top, right - left, bottom - top);
    }

    /** The page's title in the middle, with a diamond and a fading rule to both sides that go no further than {@code reach}. */
    static void title(GuiGraphics graphics, Font font, Component title, int middle, int y, int reach) {
        int half = font.width(title) / 2, wide = Math.min(reach - half - 14, 90);
        graphics.drawCenteredString(font, title, middle, y, TITLE);
        if (wide > 0) {
            diamond(graphics, middle - half - 10, y + 4);
            diamond(graphics, middle + half + 9, y + 4);
            rule(graphics, middle - half - 14, y + 4, -wide);
            rule(graphics, middle + half + 14, y + 4, wide);
        }
    }

    /** A heading, and a rule from it to the end of its row. */
    static void heading(GuiGraphics graphics, Font font, Component heading, int x, int y, int wide, int colour) {
        graphics.drawString(font, heading, x, y, colour);
        int from = font.width(heading) + 5;
        if (from < wide) {
            rule(graphics, x + from, y + 4, wide - from);
        }
    }

    /** A brass line that fades as it goes, to the right or, with a width below 0, to the left. */
    static void rule(GuiGraphics graphics, int x, int y, int wide) {
        for (int step = 0; step < STEPS; step++) {
            int from = x + wide * step / STEPS, to = x + wide * (step + 1) / STEPS;
            graphics.fill(Math.min(from, to), y, Math.max(from, to), y + 1, (0xD0 * (STEPS - step) / STEPS) << 24 | BRASS);
        }
    }

    private static void diamond(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < DIAMOND.length; row++) {
            graphics.fill(x - DIAMOND[row], y - 2 + row, x + DIAMOND[row] + 1, y - 1 + row, 0xFF000000 | BRASS);
        }
    }

    /** Words on one line, drawn smaller where they would be wider than there is room for. */
    static void fitted(GuiGraphics graphics, Font font, Component text, int x, int y, int room, int colour) {
        int wide = font.width(text);
        if (wide <= room) {
            graphics.drawString(font, text, x, y, colour);
            return;
        }
        float scale = room / (float) wide;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + font.lineHeight * (1.0F - scale) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, colour);
        graphics.pose().popPose();
    }

    /** A bar lying down, filled from the left, lit along its top; the frame is a pixel more on every side. */
    static void bar(GuiGraphics graphics, int x, int y, int wide, int high, float share, int colour) {
        graphics.fill(x - 1, y - 1, x + wide + 1, y + high + 1, EDGE);
        graphics.fill(x, y, x + wide, y + high, HOLLOW);
        int filled = share <= 0.0F ? 0 : Mth.clamp(Math.round(wide * share), 1, wide);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + high, colour);
            graphics.fill(x, y, x + filled, y + 1, lit(colour, 0.4F));
            graphics.fill(x, y + high - 1, x + filled, y + high, lit(colour, -0.3F));
        }
    }

    /** A bar two pixels wide beside what is scrolled: how much of the whole is seen, and how far down that is. */
    static void scrollBar(GuiGraphics graphics, int x, int top, int bottom, float seen, float down) {
        int track = bottom - top, thumb = Math.max(8, Math.round(track * seen)), at = top + Math.round((track - thumb) * down);
        graphics.fill(x, top, x + 2, bottom, 0xFF303030);
        graphics.fill(x, at, x + 2, at + thumb, 0xFFA0A0A0);
    }

    /** A gauge standing up in its frame, filled from the foot, lit along its left side and at the top of what is in it. */
    static void gauge(GuiGraphics graphics, int x, int y, int wide, int high, float share, int colour) {
        graphics.fill(x, y, x + wide, y + high, EDGE);
        graphics.fill(x + 1, y + 1, x + wide - 1, y + high - 1, HOLLOW);
        int filled = Mth.clamp(Mth.ceil((high - 2) * share), 0, high - 2);
        if (filled > 0) {
            int foot = y + high - 1, top = foot - filled;
            graphics.fill(x + 1, top, x + wide - 1, foot, colour);
            graphics.fill(x + wide - 2, top, x + wide - 1, foot, lit(colour, -0.3F));
            graphics.fill(x + 1, top, x + 2, foot, lit(colour, 0.35F));
            graphics.fill(x + 1, top, x + wide - 1, top + 1, lit(colour, 0.55F));
        }
    }

    /** A key as on a keyboard, as wide as its words need, and no wider than there is room for. Returns where it ends. */
    static int key(GuiGraphics graphics, Font font, Component words, int x, int y, int room, boolean awake) {
        int wide = Mth.clamp(font.width(words) + 8, CAP + 1, room);
        graphics.fill(x, y, x + wide, y + CAP + 2, CAP_EDGE);
        graphics.fill(x + 1, y + 1, x + wide - 1, y + CAP + 1, awake ? CAP_FOOT : ASLEEP_FOOT);
        graphics.fill(x + 1, y + 1, x + wide - 1, y + CAP - 1, awake ? CAP_TOP : ASLEEP_TOP);
        float scale = Math.min(1.0F, (wide - 5) / (float) font.width(words));
        graphics.pose().pushPose();
        graphics.pose().translate(x + (wide - font.width(words) * scale) / 2.0F + 0.5F, y + 3 + font.lineHeight * (1.0F - scale) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, words, 0, 0, awake ? CAP_INK : ASLEEP_INK, false);
        graphics.pose().popPose();
        return x + wide;
    }

    /** A colour this much nearer white, or, below 0, nearer black. */
    private static int lit(int colour, float share) {
        int to = share < 0.0F ? 0 : 255, out = colour >>> 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int part = colour >> shift & 0xFF;
            out = out << 8 | Math.round(part + (to - part) * Math.abs(share));
        }
        return out;
    }

    /** A button in the pages' look: {@code Button.builder(...).build(PageLook.Plate::new)}. */
    static final class Plate extends Button {
        Plate(Builder builder) {
            super(builder);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            RenderSystem.enableBlend();
            graphics.blitSprite(BUTTON.get(active, isHoveredOrFocused()), getX(), getY(), getWidth(), getHeight());
            renderString(graphics, Minecraft.getInstance().font, getFGColor() | 0xFF000000);
        }
    }
}
