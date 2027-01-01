package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The Hollow arena's page, opened by its machine, {@code /arena} or the page of fun things: on the left how far this player has come and the buttons to
 * begin, on the right the world's best. The server says all of it ({@link ArenaPage}) and is asked again while the page is open.
 */
public final class ArenaScreen extends Screen {
    private static final int MAX_PANEL = 380, TITLE_Y = 8, WHAT_TOP = 24, LINE = 10, GAP = 5, ROW = 12;
    /** How far above the bottom the Done button's top edge is. */
    private static final int DONE_TOP = 28, BUTTON = 20, STEP = 22;
    /** Over this, on the smallest screen, is what it has done so far. */
    private static final int BUTTONS_TOP = WHAT_TOP + 2 * LINE + GAP + 4 * ROW + 3;
    /** So many ways to begin at most, and to join: as many games go on at once as the arena has stages. */
    private static final int STARTS = 3, JOINS = 3;
    /** How often the page asks what has changed, in ticks. */
    private static final int ASK_TICKS = 20;
    /** How long an answer stays. */
    private static final int ANSWER_TICKS = 100;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070, BLUE = 0x8FD8FF;
    private static final int[] PLACES = {0xFFE35C, 0xD8DCE8, 0xE0A070};

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private ArenaPage.Board board;
    /** Why what was last asked for was not done, or null; it is read in place of what this player has done. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    private Button stop;
    private final Button[] starts = new Button[STARTS], joins = new Button[JOINS];

    /** As the server opens it, with what it says. */
    public ArenaScreen(ArenaPage.Board board) {
        this(null, board);
    }

    /** From another page; the server is asked how things stand. */
    public ArenaScreen(Screen parent) {
        this(parent, ArenaPage.Board.EMPTY);
    }

    private ArenaScreen(@Nullable Screen parent, ArenaPage.Board board) {
        super(Component.translatable("screen.bleach.arena"));
        this.parent = parent;
        this.board = board;
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    public void update(ArenaPage.Board fresh, @Nullable Component why) {
        board = fresh;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
        }
        buttons();
    }

    /** What the page shows (the smoke test reads it). */
    public ArenaPage.Board board() {
        return board;
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int columnWidth() {
        return (panelWidth() - 12) / 2;
    }

    private int right() {
        return left() + panelWidth() - columnWidth();
    }

    private int bottom() {
        return height - DONE_TOP - 6;
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        for (int each = 0; each < STARTS; each++) {
            int which = each;
            starts[each] = own(button -> {
                if (which < beginnings().size()) {
                    ask(ArenaPage.Act.START, beginnings().get(which), Util.NIL_UUID);
                }
            });
        }
        stop = own(button -> {
            ask(ArenaPage.Act.STOP, 0, Util.NIL_UUID);
            minecraft.setScreen(null);
        });
        for (int each = 0; each < JOINS; each++) {
            int which = each;
            joins[each] = own(button -> {
                if (which < board.mates().size()) {
                    ask(ArenaPage.Act.JOIN, 0, board.mates().get(which).id());
                }
            });
        }
        buttons();
        if (parent != null) {
            ask(ArenaPage.Act.LOOK, 0, Util.NIL_UUID);
        }
    }

    private Button own(Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.empty(), press).bounds(left(), 0, columnWidth(), BUTTON).build(PageLook.Plate::new));
    }

    private void ask(ArenaPage.Act act, int from, UUID friend) {
        answer = null;
        BleachNetwork.requestArenaAct(act, from, friend);
    }

    /** The waves there is a button for: the first, and the last of the others it may begin with, as many as there is room for beside its friends' games. */
    private List<Integer> beginnings() {
        List<Integer> all = board.beginnings();
        int room = Mth.clamp((bottom() - BUTTON - BUTTONS_TOP) / STEP + 1 - Math.min(JOINS, board.mates().size()), 1, STARTS);
        if (all.size() <= room) {
            return all;
        }
        List<Integer> shown = new ArrayList<>(List.of(all.getFirst()));
        shown.addAll(all.subList(all.size() - room + 1, all.size()));
        return shown;
    }

    /** Those there are now, one over the other from the bottom of the left column. */
    private void buttons() {
        if (stop == null) {
            return;
        }
        boolean playing = board.own().playing(), may = board.not().isEmpty();
        List<Button> shown = new ArrayList<>(List.of(stop));
        stop.setMessage(Component.translatable("screen.bleach.arena.stop"));
        stop.visible = playing;
        for (int each = STARTS - 1; each >= 0; each--) {
            // One that may not play now sees one dead button, and why under its best.
            starts[each].visible = !playing && each < (may ? beginnings().size() : 1);
            starts[each].active = may;
            if (starts[each].visible) {
                starts[each].setMessage(each == 0 ? Component.translatable("screen.bleach.arena.start") : Component.translatable("screen.bleach.arena.start_at", beginnings().get(each)));
            }
            shown.add(starts[each]);
        }
        for (int each = 0; each < JOINS; each++) {
            joins[each].visible = may && each < board.mates().size();
            if (joins[each].visible) {
                ArenaPage.Mate mate = board.mates().get(each);
                joins[each].setMessage(Component.translatable("screen.bleach.arena.join", mate.name(), mate.wave()));
            }
            shown.add(joins[each]);
        }
        int y = bottom() - BUTTON;
        for (Button each : shown) {
            each.visible &= y >= BUTTONS_TOP;
            if (each.visible) {
                each.setY(y);
                y -= STEP;
            }
        }
    }

    /** The button that begins a game (the smoke test looks at it). */
    public Button startButton() {
        return starts[0];
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS) {
            answer = null;
        }
        if (ticks % ASK_TICKS == 0) {
            BleachNetwork.requestArenaAct(ArenaPage.Act.LOOK, 0, Util.NIL_UUID);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- What is written ----

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - DONE_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        int y = WHAT_TOP;
        for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.arena.what"), panelWidth())) {
            graphics.drawCenteredString(font, line, width / 2, y, TEXT);
            y += LINE;
        }
        y += GAP;
        own(graphics, y);
        best(graphics, y);
    }

    private void own(GuiGraphics graphics, int y) {
        ArenaPage.Own own = board.own();
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.arena.own"), left(), y, columnWidth(), GOLD);
        y += ROW + 3;
        if (answer != null && board.not().isEmpty()) {
            red(graphics, answer, y);
            return;
        }
        y = line(graphics, Component.translatable("screen.bleach.arena.alone", far(own.alone())), y, own.alone() > 0 ? WHITE : GREY);
        y = line(graphics, Component.translatable("screen.bleach.arena.helped", far(own.helped())), y, own.helped() > 0 ? WHITE : GREY);
        y = line(graphics, Component.translatable("screen.bleach.arena.treasure", own.treasure()), y, BLUE);
        if (board.not().isPresent()) {
            red(graphics, board.not().get(), y + GAP);
        }
    }

    private void red(GuiGraphics graphics, Component why, int y) {
        for (FormattedCharSequence line : font.split(why, columnWidth())) {
            graphics.drawString(font, line, left(), y, RED);
            y += LINE;
        }
    }

    private static Component far(int wave) {
        return wave > 0 ? Component.translatable("screen.bleach.arena.wave", wave) : Component.translatable("screen.bleach.arena.none");
    }

    private int line(GuiGraphics graphics, Component text, int y, int colour) {
        PageLook.fitted(graphics, font, text, left(), y, columnWidth(), colour);
        return y + ROW;
    }

    private void best(GuiGraphics graphics, int y) {
        int x = right(), wide = columnWidth();
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.arena.best"), x, y, wide, GOLD);
        y += ROW + 3;
        List<ArenaPage.Line> best = board.best();
        if (best.isEmpty()) {
            for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.arena.nobody"), wide)) {
                graphics.drawString(font, line, x, y, GREY);
                y += LINE;
            }
        }
        for (int each = 0; each < best.size() && y + LINE <= bottom(); each++, y += ROW) {
            ArenaPage.Line line = best.get(each);
            Component far = far(line.wave());
            int colour = line.own() ? GREEN : each < PLACES.length ? PLACES[each] : TEXT, room = wide - font.width(far) - 6;
            graphics.drawString(font, String.valueOf(each + 1), x, y, colour);
            PageLook.fitted(graphics, font, Component.literal(line.names()), x + 14, y, room - 14, colour);
            graphics.drawString(font, far, x + wide - font.width(far), y, colour);
        }
    }
}
