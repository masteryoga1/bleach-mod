package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.MissionPage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The Missions page, opened from the guide's: today's down the left, with how far each is, and down the right the one last
 * clicked: how it is done, what it gives, and a button to start it or to let it rest. The server says how each stands ({@link
 * MissionPage}) and is asked again while the page is open.
 */
public final class MissionScreen extends Screen {
    private static final int MAX_PANEL = 420, LEAST_LIST = 132, MOST_LIST = 180;
    private static final int TITLE_Y = 8, COUNT_TOP = 24, LIST_TOP = 38;
    private static final int ROW = 28, LINE = 10, GAP = 5;
    /** How far above the bottom the Back button's top edge is, as the soul screen's Done. */
    private static final int BACK_TOP = 28, BUTTON = 20;
    /** How often the page asks what has changed, in ticks. */
    private static final int ASK_TICKS = 20;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, STARS = 0xFFE35C, PAY = 0x8FD8FF;
    private static final int ROW_FILL = 0x38B0B0D0, RUNNING_FILL = 0x70806020, HOVER_FILL = 0x40FFFFFF, CHOSEN_EDGE = 0xFFFFD27F;
    private static final int BAR = 0xFF303030, THUMB = 0xFFA0A0A0, FILL = 0xFFC9A45C, DONE_FILL = 0xFF6FBF4F;

    @Nullable
    private final Screen parent;
    /** What the server said last, or null until it has. */
    @Nullable
    private MissionPage.Board board;
    @Nullable
    private Mission chosen;
    /** The first row and the first line of the details shown, as the wheel has scrolled. */
    private int first, firstLine;
    private int ticks;
    @Nullable
    private Button press;

    public MissionScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.missions"));
        this.parent = parent;
    }

    /** What the server says. Where what was chosen is there no more, the one under way is, else the first still to do. */
    public void update(MissionPage.Board fresh) {
        board = fresh;
        if (card(chosen) == null) {
            chosen = fresh.cards().stream().filter(card -> card.stand() == MissionPage.Stand.RUNNING).findFirst()
                    .or(() -> fresh.cards().stream().filter(card -> card.stand() == MissionPage.Stand.OPEN).findFirst())
                    .or(() -> fresh.cards().stream().findFirst()).map(MissionPage.Card::mission).orElse(null);
            firstLine = 0;
        }
        button();
    }

    /** What the page shows, or null before the server has said (the smoke test reads it). */
    @Nullable
    public MissionPage.Board board() {
        return board;
    }

    @Nullable
    private MissionPage.Card card(@Nullable Mission mission) {
        return board == null ? null : board.cards().stream().filter(card -> card.mission() == mission).findFirst().orElse(null);
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - BACK_TOP - 6;
    }

    /** The list's width, its scroll bar included. */
    private int listWidth() {
        return Mth.clamp(panelWidth() * 2 / 5, LEAST_LIST, MOST_LIST);
    }

    private int detailsLeft() {
        return left() + listWidth() + 10;
    }

    private int detailsWidth() {
        return left() + panelWidth() - detailsLeft();
    }

    private int shownRows() {
        return Math.max(1, (bottom() - LIST_TOP) / ROW);
    }

    /** The mission whose row is at this point, or null. */
    @Nullable
    private Mission at(double x, double y) {
        if (board == null || x < left() || x >= left() + listWidth() - 4 || y < LIST_TOP) {
            return null;
        }
        int index = first + (int) ((y - LIST_TOP) / ROW);
        return index < Math.min(board.cards().size(), first + shownRows()) ? board.cards().get(index).mission() : null;
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        press = addRenderableWidget(Button.builder(Component.empty(), button -> press())
                .bounds(detailsLeft(), bottom() - BUTTON, detailsWidth(), BUTTON).build(PageLook.Plate::new));
        button();
        BleachNetwork.requestMissionAct(MissionPage.Act.LOOK, Mission.values()[0]);
    }

    private void press() {
        MissionPage.Card card = card(chosen);
        if (card != null) {
            BleachNetwork.requestMissionAct(card.stand() == MissionPage.Stand.RUNNING ? MissionPage.Act.STOP : MissionPage.Act.START, card.mission());
        }
    }

    /** The button to start the chosen one, or to let it rest (the smoke test presses it). */
    @Nullable
    public Button startButton() {
        return press;
    }

    private void button() {
        if (press != null) {
            MissionPage.Card card = card(chosen);
            press.visible = card != null;
            press.active = card != null && card.stand() != MissionPage.Stand.FINISHED;
            press.setMessage(card == null ? Component.empty() : Component.translatable("screen.bleach.missions." + switch (card.stand()) {
                case OPEN -> card.done() > 0 ? "on" : "start";
                case RUNNING -> "stop";
                case FINISHED -> "finished";
            }));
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
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            BleachNetwork.requestMissionAct(MissionPage.Act.LOOK, Mission.values()[0]);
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
        if (board == null) {
            return;
        }
        List<MissionPage.Card> cards = board.cards();
        if (cards.isEmpty()) {
            int y = height / 2 - 20;
            for (FormattedCharSequence line : font.split(Component.translatable("message.bleach.mission.none." + board.none()), Math.min(panelWidth(), 260))) {
                graphics.drawCenteredString(font, line, width / 2, y, TEXT);
                y += LINE;
            }
            return;
        }
        int finished = (int) cards.stream().filter(card -> card.stand() == MissionPage.Stand.FINISHED).count();
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.missions." + (finished == cards.size() ? "all_done" : "today"), finished, cards.size()),
                left(), COUNT_TOP, listWidth() - 4, finished == cards.size() ? GREEN : GOLD);
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.missions.total", board.total()), detailsLeft(), COUNT_TOP, detailsWidth(), GREY);
        list(graphics, cards, at(mouseX, mouseY));
        MissionPage.Card card = card(chosen);
        if (card != null) {
            details(graphics, card, detailsLeft(), detailsWidth());
        }
    }

    private void list(GuiGraphics graphics, List<MissionPage.Card> cards, @Nullable Mission hovered) {
        int left = left(), wide = listWidth() - 4, shown = shownRows();
        first = Mth.clamp(first, 0, Math.max(0, cards.size() - shown));
        for (int index = first; index < Math.min(cards.size(), first + shown); index++) {
            MissionPage.Card card = cards.get(index);
            Mission mission = card.mission();
            boolean finished = card.stand() == MissionPage.Stand.FINISHED, running = card.stand() == MissionPage.Stand.RUNNING;
            int y = LIST_TOP + (index - first) * ROW;
            graphics.fill(left, y, left + wide, y + ROW - 2, running ? RUNNING_FILL : ROW_FILL);
            if (mission == hovered) {
                graphics.fill(left, y, left + wide, y + ROW - 2, HOVER_FILL);
            }
            PageLook.fitted(graphics, font, mission.title(), left + 4, y + 4, wide - 8, finished ? GREEN : running ? GOLD : WHITE);
            String stars = "★".repeat(mission.worth());
            graphics.drawString(font, stars, left + 4, y + 15, finished ? GREY : STARS);
            Component count = finished ? Component.literal("✔") : Component.translatable("screen.bleach.guide.count", card.done(), mission.need());
            int from = left + 4 + font.width("★★★") + 6, to = left + wide - 4 - font.width(count);
            PageLook.bar(graphics, from, y + 17, to - from - 6, 4, finished ? 1.0F : card.done() / (float) mission.need(), finished ? DONE_FILL : FILL);
            graphics.drawString(font, count, to, y + 15, finished ? GREEN : GREY);
            if (mission == chosen) {
                graphics.renderOutline(left, y, wide, ROW - 2, CHOSEN_EDGE);
            }
        }
        if (cards.size() > shown) {
            scrollBar(graphics, left + wide + 2, LIST_TOP, LIST_TOP + shown * ROW - 2, shown / (float) cards.size(), first / (float) (cards.size() - shown));
        }
    }

    /** A bar two pixels wide: how much of the whole is seen, and how far down that is. */
    private static void scrollBar(GuiGraphics graphics, int x, int top, int bottom, float seen, float down) {
        int track = bottom - top, thumb = Math.max(8, Math.round(track * seen)), at = top + Math.round((track - thumb) * down);
        graphics.fill(x, top, x + 2, bottom, BAR);
        graphics.fill(x, at, x + 2, at + thumb, THUMB);
    }

    /** The chosen one's name, how to do it, the way there and what it gives; more than fits is scrolled to. */
    private void details(GuiGraphics graphics, MissionPage.Card card, int x, int wide) {
        int y = LIST_TOP;
        for (FormattedCharSequence line : font.split(card.mission().title(), wide)) {
            graphics.drawString(font, line, x, y, PageLook.TITLE);
            y += LINE;
        }
        y += GAP;
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(card.mission().how(), wide));
        int how = lines.size();
        card.way().ifPresent(way -> lines.addAll(font.split(way, wide)));
        int way = lines.size();
        lines.add(FormattedCharSequence.EMPTY);
        lines.addAll(font.split(Component.translatable("screen.bleach.missions.pays"), wide));
        card.pays().forEach(pay -> lines.addAll(font.split(Component.literal("• ").append(pay), wide)));
        int fit = Math.max(1, (bottom() - BUTTON - GAP - y) / LINE);
        firstLine = Mth.clamp(firstLine, 0, Math.max(0, lines.size() - fit));
        if (lines.size() > fit) {
            scrollBar(graphics, x + wide + 2, y, y + fit * LINE, fit / (float) lines.size(), firstLine / (float) (lines.size() - fit));
        }
        for (int index : IntStream.range(firstLine, Math.min(lines.size(), firstLine + fit)).toArray()) {
            graphics.drawString(font, lines.get(index), x, y, index < how ? TEXT : index < way ? GOLD : PAY);
            y += LINE;
        }
    }

    /** A left click on a mission chooses it; any other click goes to the buttons. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Mission at = button == 0 ? at(mouseX, mouseY) : null;
        if (at == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        chosen = at;
        firstLine = 0;
        button();
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
        return true;
    }

    /** The wheel scrolls the details, or over the list, that. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int by = -(int) Math.signum(scrollY);
        if (mouseX >= detailsLeft()) {
            firstLine = Math.max(0, firstLine + by);
        } else {
            first = Math.max(0, first + by);
        }
        return true;
    }
}
