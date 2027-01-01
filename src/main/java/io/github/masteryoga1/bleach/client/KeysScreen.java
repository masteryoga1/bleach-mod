package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.guide.KeyBook;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The page of keys, opened from the guide: every key that does something for this soul, drawn as on a keyboard, with what it
 * does in plain words, and under those what is still to come and when ({@link KeyBook}). A button leads to the game's own
 * page for changing them.
 */
public final class KeysScreen extends Screen {
    private static final int MAX_PANEL = 400, TITLE_Y = 8, TOP = 24, LINE = 10, GAP = 6, CAP = 13, BAR_ROOM = 6;
    /** How wide the keys' column is, and how far above the bottom the buttons' top edge is, as the soul screen's Done. */
    private static final int KEYS = 74, BACK_TOP = 28, BUTTON = 20;
    /** How high a row of the game's own list of keys is. */
    private static final int BIND_ROW = 20;
    /** How far the wheel scrolls at a time. */
    private static final int STEP = 20;
    /** So many lines every soul has: its page, feeling for others and letting its power out. */
    private static final int FEW = 3;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, DARK = 0x8A8A94, TEXT = 0xD8D8D8, GOLD = 0xFFD27F;
    private static final int CAP_EDGE = 0xFF0C0C10, CAP_TOP = 0xFFE8E4D8, CAP_FOOT = 0xFFA8A294, CAP_INK = 0xFF202028, ASLEEP_TOP = 0xFF6A6A72, ASLEEP_FOOT = 0xFF48484E;

    @Nullable
    private final Screen parent;
    /** How far down it is scrolled, and the most there is, in pixels. */
    private int scrolled, most;

    public KeysScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.keys"));
        this.parent = parent;
    }

    /** The lines the page shows (the smoke test reads them). */
    public List<KeyBook.Line> lines() {
        return minecraft == null || minecraft.player == null || minecraft.level == null ? List.of()
                : KeyBook.page(minecraft.player.getData(SoulAttachments.SOUL), minecraft.level.getGameTime());
    }

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - BACK_TOP - 6;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("screen.bleach.keys.change"), button -> change())
                .bounds(width / 2 - 150, height - BACK_TOP, 148, BUTTON).build(PageLook.Plate::new));
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 + 2, height - BACK_TOP, 148, BUTTON).build(PageLook.Plate::new));
    }

    /** Opens the game's own page of keys, scrolled to the mod's: its list goes by kind, each with a heading. */
    private void change() {
        if (minecraft == null) {
            return;
        }
        KeyBindsScreen page = new KeyBindsScreen(this, minecraft.options);
        minecraft.setScreen(page);
        KeyMapping[] sorted = minecraft.options.keyMappings.clone();
        Arrays.sort(sorted);
        int above = 0;
        String kind = "";
        for (KeyMapping each : sorted) {
            if (each.getCategory().equals(BleachClient.KEY_CATEGORY)) {
                break;
            }
            above += each.getCategory().equals(kind) ? 1 : 2;
            kind = each.getCategory();
        }
        for (GuiEventListener part : page.children()) {
            if (part instanceof KeyBindsList list) {
                list.setScrollAmount(above * BIND_ROW);
            }
        }
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        int left = left(), wide = panelWidth() - BAR_ROOM, y = TOP - scrolled;
        graphics.enableScissor(left - 2, TOP, left + panelWidth(), bottom());
        boolean later = false;
        List<KeyBook.Line> lines = lines();
        for (KeyBook.Line line : lines) {
            if (!line.now() && !later) {
                later = true;
                PageLook.heading(graphics, font, Component.translatable("screen.bleach.keys.later"), left, y + 1, wide, GOLD);
                y += LINE + GAP;
            }
            y = line(graphics, line, left, y, wide);
        }
        // One with no power at all has next to none.
        if (lines.size() <= FEW) {
            for (FormattedCharSequence words : font.split(Component.translatable("screen.bleach.keys.more"), wide)) {
                graphics.drawString(font, words, left, y, GOLD);
                y += LINE;
            }
            y += GAP;
        }
        graphics.disableScissor();
        int whole = y + scrolled - GAP - TOP, seen = bottom() - TOP;
        most = Math.max(0, whole - seen);
        scrolled = Mth.clamp(scrolled, 0, most);
        if (most > 0) {
            PageLook.scrollBar(graphics, left + panelWidth() - 2, TOP, bottom(), seen / (float) whole, scrolled / (float) most);
        }
    }

    /** One of them, its keys at the left and its name and words beside them. Returns where the next begins. */
    private int line(GuiGraphics graphics, KeyBook.Line line, int left, int y, int wide) {
        int x = left;
        if (line.press() == KeyBook.Press.SNEAK) {
            x = cap(graphics, Component.translatable("screen.bleach.keys.sneak"), x, y, KEYS - CAP - 14, line.now());
            graphics.drawString(font, "+", x + 2, y + 3, GREY);
            x += 10;
        }
        // A key that was taken off its button says so in place of a letter.
        KeyMapping mapping = minecraft == null ? null : Arrays.stream(minecraft.options.keyMappings).filter(each -> each.getName().equals(line.key())).findFirst().orElse(null);
        cap(graphics, mapping == null || mapping.isUnbound() ? Component.literal("?") : mapping.getTranslatedKeyMessage(), x, y, left + KEYS - 6 - x, line.now());
        int from = left + KEYS, room = wide - KEYS;
        Component name = line.title();
        PageLook.fitted(graphics, font, name, from, y, room, line.now() ? WHITE : GREY);
        if (line.press() == KeyBook.Press.HOLD || line.press() == KeyBook.Press.TWICE) {
            Component how = Component.translatable("screen.bleach.keys." + (line.press() == KeyBook.Press.HOLD ? "hold" : "twice"));
            if (font.width(name) + 6 + font.width(how) <= room) {
                graphics.drawString(font, how, from + font.width(name) + 6, y, line.now() ? GOLD : DARK);
            }
        }
        y += LINE;
        for (FormattedCharSequence words : font.split(line.words(), room)) {
            graphics.drawString(font, words, from, y, line.now() ? TEXT : DARK);
            y += LINE;
        }
        return y + GAP;
    }

    /** A key as on a keyboard, as wide as its words need, and no wider than there is room for. Returns where it ends. */
    private int cap(GuiGraphics graphics, Component words, int x, int y, int room, boolean awake) {
        int wide = Mth.clamp(font.width(words) + 8, CAP + 1, room);
        graphics.fill(x, y, x + wide, y + CAP + 2, CAP_EDGE);
        graphics.fill(x + 1, y + 1, x + wide - 1, y + CAP + 1, awake ? CAP_FOOT : ASLEEP_FOOT);
        graphics.fill(x + 1, y + 1, x + wide - 1, y + CAP - 1, awake ? CAP_TOP : ASLEEP_TOP);
        float scale = Math.min(1.0F, (wide - 5) / (float) font.width(words));
        graphics.pose().pushPose();
        graphics.pose().translate(x + (wide - font.width(words) * scale) / 2.0F + 0.5F, y + 3 + font.lineHeight * (1.0F - scale) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, words, 0, 0, awake ? CAP_INK : 0xFFC8C8D0, false);
        graphics.pose().popPose();
        return x + wide;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrolled = Mth.clamp(scrolled - (int) Math.signum(scrollY) * STEP, 0, most);
        return true;
    }
}
