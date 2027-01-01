package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.guide.GuideRow;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The guide's page, opened from the soul screen: every step of this soul's path and of the wide world down the left, what is
 * done ticked and the next one marked, and down the right how to do the one under the mouse, else the one last clicked, else
 * the next; and buttons to today's missions ({@link MissionScreen}) and the little spirits ({@link PetScreen}). The server works out the rows ({@link io.github.masteryoga1.bleach.guide.GuideBook}) and is asked again while
 * the page is open.
 */
public final class GuideScreen extends Screen {
    private static final int MAX_PANEL = 420;
    /** The list's width, its scroll bar included, and where the details begin, from the panel's left edge. */
    private static final int LIST_WIDTH = 160, DETAILS_OFFSET = 170;
    private static final int TITLE_Y = 8, LIST_TOP = 24;
    private static final int ROW = 12, LINE = 10, GAP = 5;
    /** How far above the bottom the Back button's top edge is, as the soul screen's Done. */
    private static final int BACK_TOP = 28;
    /** How often the page asks what has changed, in ticks. */
    private static final int ASK_TICKS = 40;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F,
            WAY = 0x8FD8FF;
    private static final int CHOSEN_FILL = 0x80305A30, HOVER_FILL = 0x40FFFFFF;
    private static final int RULE = 0xFF505050, BAR = 0xFF303030, THUMB = 0xFFA0A0A0, FILL = 0xFF6FBF4F;
    private static final Component ELLIPSIS = Component.literal("…");

    private final Screen parent;
    private List<GuideRow> rows = List.of();
    /** The first row shown, as the wheel has scrolled, and the row clicked last, or -1. */
    private int first, chosen = -1;
    /** The first line of details shown, as the wheel has scrolled, and the row they were of. */
    private int firstLine, lineOf = -1;
    private int ticks;
    @Nullable
    private Button back, missions, pets;

    public GuideScreen(Screen parent) {
        super(Component.translatable("screen.bleach.guide"));
        this.parent = parent;
    }

    /** What the server says the page holds now. The first time, the list opens at the next step. */
    public void update(List<GuideRow> fresh) {
        boolean opened = rows.isEmpty();
        // A path has changed under the page: what was clicked is no longer that row.
        if (!opened && fresh.size() != rows.size()) {
            chosen = -1;
        }
        rows = fresh;
        if (opened) {
            first = Math.max(0, next() - 3);
        }
    }

    /** The rows the page shows (the smoke test reads them). */
    public List<GuideRow> rows() {
        return rows;
    }

    /** The first step marked as the next, or the first row there is. */
    private int next() {
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).mark() == GuideRow.Mark.NOW) {
                return index;
            }
        }
        return 0;
    }

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - BACK_TOP - 4;
    }

    private int shownRows() {
        return Math.max(1, (bottom() - LIST_TOP) / ROW);
    }

    @Override
    protected void init() {
        back = addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 + 52, height - BACK_TOP, 98, 20).build(PageLook.Plate::new));
        missions = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.missions"),
                button -> minecraft.setScreen(new MissionScreen(this))).bounds(width / 2 - 150, height - BACK_TOP, 98, 20).build(PageLook.Plate::new));
        pets = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.pets"),
                button -> minecraft.setScreen(new PetScreen(this))).bounds(width / 2 - 49, height - BACK_TOP, 98, 20).build(PageLook.Plate::new));
        BleachNetwork.requestGuide();
    }

    /** The Back button, or null before the page is shown (the smoke test presses it). */
    @Nullable
    public Button backButton() {
        return back;
    }

    /** The button to the Little Friends page, or null before the page is shown (the smoke test presses it). */
    @Nullable
    public Button petsButton() {
        return pets;
    }

    /** The button to the Missions page, or null before the page is shown (the smoke test presses it). */
    @Nullable
    public Button missionsButton() {
        return missions;
    }

    /** Back to the soul screen, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            BleachNetwork.requestGuide();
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
        if (rows.isEmpty()) {
            return;
        }
        int left = left(), shown = shownRows(), hovered = rowAt(mouseX, mouseY);
        first = Mth.clamp(first, 0, Math.max(0, rows.size() - shown));
        int detailed = hovered >= 0 ? hovered : chosen >= 0 ? chosen : next();
        for (int index = first; index < Math.min(rows.size(), first + shown); index++) {
            row(graphics, rows.get(index), left, LIST_TOP + (index - first) * ROW, index == detailed, index == hovered);
        }
        if (rows.size() > shown) {
            int track = shown * ROW - 1, thumb = Math.max(8, track * shown / rows.size());
            int top = LIST_TOP + (track - thumb) * first / (rows.size() - shown);
            graphics.fill(left + LIST_WIDTH - 2, LIST_TOP, left + LIST_WIDTH, LIST_TOP + track, BAR);
            graphics.fill(left + LIST_WIDTH - 2, top, left + LIST_WIDTH, top + thumb, THUMB);
        }
        if (detailed != lineOf) {
            lineOf = detailed;
            firstLine = 0;
        }
        details(graphics, rows.get(detailed), left + DETAILS_OFFSET, panelWidth() - DETAILS_OFFSET);
    }

    /** One row of the list: a heading over a rule, or a step after its mark. */
    private void row(GuiGraphics graphics, GuideRow row, int x, int y, boolean detailed, boolean hovered) {
        int wide = LIST_WIDTH - 4;
        if (row.mark() == GuideRow.Mark.HEADING) {
            graphics.drawString(font, cut(row.title(), wide), x, y + 1, GOLD);
            graphics.hLine(x, x + wide - 1, y + ROW - 2, RULE);
            return;
        }
        if (detailed || hovered) {
            graphics.fill(x, y, x + wide, y + ROW - 1, detailed && !hovered ? CHOSEN_FILL : HOVER_FILL);
        }
        String mark = switch (row.mark()) {
            case DONE -> "✔";
            case NOW -> "➜";
            case EXTRA -> "+";
            default -> "·";
        };
        int colour = switch (row.mark()) {
            case DONE -> GREEN;
            case NOW -> GOLD;
            default -> GREY;
        };
        graphics.drawString(font, mark, x + 6 - font.width(mark) / 2, y + 2, colour);
        graphics.drawString(font, cut(row.title(), wide - 14), x + 13, y + 2,
                row.mark() == GuideRow.Mark.NOW ? WHITE : row.mark() == GuideRow.Mark.DONE ? GREEN : GREY);
    }

    /** The step's title, how far it is, how to do it, and where; more than fits is scrolled to. */
    private void details(GuiGraphics graphics, GuideRow row, int x, int wide) {
        if (row.mark() == GuideRow.Mark.HEADING) {
            return;
        }
        int y = LIST_TOP;
        for (FormattedCharSequence line : font.split(row.title(), wide)) {
            graphics.drawString(font, line, x, y, row.mark() == GuideRow.Mark.DONE ? GREEN : WHITE);
            y += LINE;
        }
        if (row.need() > 0) {
            Component count = Component.translatable("screen.bleach.guide.count", row.have(), row.need());
            int bar = wide - font.width(count) - 6;
            PageLook.bar(graphics, x + 1, y + 2, bar - 1, 4, row.have() / (float) row.need(), FILL);
            graphics.drawString(font, count, x + bar + 6, y, GREY);
            y += LINE;
        }
        y += GAP;
        List<FormattedCharSequence> how = font.split(row.how(), wide);
        int fit = Math.max(1, (bottom() - y - GAP) / LINE), notes = 0;
        for (Component note : row.notes()) {
            notes += font.split(note, wide).size();
        }
        int total = how.size() + notes;
        firstLine = Mth.clamp(firstLine, 0, Math.max(0, total - fit));
        int at = 0;
        for (FormattedCharSequence line : how) {
            y = line(graphics, line, x, y, at++, TEXT);
        }
        y += GAP;
        for (Component note : row.notes()) {
            for (FormattedCharSequence line : font.split(note, wide)) {
                y = line(graphics, line, x, y, at++, WAY);
            }
        }
    }

    /** Draws this line of the details if the wheel has not passed it and it fits; returns the y after it. */
    private int line(GuiGraphics graphics, FormattedCharSequence line, int x, int y, int index, int colour) {
        if (index < firstLine) {
            return y;
        }
        if (y + font.lineHeight <= bottom()) {
            graphics.drawString(font, line, x, y, colour);
        }
        return y + LINE;
    }

    /** The text on one line within this width, ended with "…" when cut. */
    private FormattedCharSequence cut(Component text, int wide) {
        if (font.width(text) <= wide) {
            return text.getVisualOrderText();
        }
        FormattedText kept = font.substrByWidth(text, Math.max(0, wide - font.width(ELLIPSIS)));
        return Language.getInstance().getVisualOrder(FormattedText.composite(kept, ELLIPSIS));
    }

    /** The step drawn at this point, or -1; a heading is none. */
    private int rowAt(double x, double y) {
        if (x < left() || x >= left() + LIST_WIDTH - 4 || y < LIST_TOP) {
            return -1;
        }
        int index = first + (int) ((y - LIST_TOP) / ROW);
        return index < Math.min(rows.size(), first + shownRows())
                && rows.get(index).mark() != GuideRow.Mark.HEADING ? index : -1;
    }

    /** A left click on a step keeps its details on the page; any other click goes to the Back button. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = button == 0 ? rowAt(mouseX, mouseY) : -1;
        if (index < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        chosen = index;
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
        return true;
    }

    /** The wheel scrolls the list, or over the details, those. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int by = -(int) Math.signum(scrollY);
        if (mouseX >= left() + DETAILS_OFFSET) {
            firstLine = Math.max(0, firstLine + by);
        } else {
            first = Mth.clamp(first + by * 2, 0, Math.max(0, rows.size() - shownRows()));
        }
        return true;
    }
}
