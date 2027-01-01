package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.race.RaceMedal;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.soul.RacePage;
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

/**
 * The races' page, opened by {@code /race} or the page of fun things: a column for each track, with its medals, this player's best time, the world's
 * fastest and the buttons to begin; over them, one for each friend who waits at a start. The server says all of it ({@link RacePage}) and is asked again
 * while the page is open.
 */
public final class RaceScreen extends Screen {
    private static final int MAX_PANEL = 420, TITLE_Y = 8, TOP = 23, LINE = 10, ROW = 11, BETWEEN = 10;
    /** Where the columns begin: under two lines of words, or a row of buttons. */
    private static final int COLUMNS_TOP = TOP + 2 * LINE + 5;
    /** How far above the bottom the Done button's top edge is. */
    private static final int DONE_TOP = 28, BUTTON = 20, STEP = 22;
    /** So many friends who wait have a button at most. */
    private static final int JOINS = 2;
    /** How often the page asks what has changed, and how long an answer stays, in ticks. */
    private static final int ASK_TICKS = 20, ANSWER_TICKS = 100;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070;
    private static final int[] PLACES = {0xFFE35C, 0xD8DCE8, 0xE0A070};
    /** A medal: how far each of its rows reaches to both sides of its middle. */
    private static final int[] DISC = {1, 2, 3, 3, 3, 2, 1};

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private RacePage.Board board;
    /** Why what was last asked for was not done, or null. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    private Button stop;
    private final Button[] alone = new Button[RaceTrack.values().length], friends = new Button[RaceTrack.values().length], joins = new Button[JOINS];

    /** As the server opens it, with what it says. */
    public RaceScreen(RacePage.Board board) {
        this(null, board);
    }

    /** From another page; the server is asked how things stand. */
    public RaceScreen(Screen parent) {
        this(parent, RacePage.Board.EMPTY);
    }

    private RaceScreen(@Nullable Screen parent, RacePage.Board board) {
        super(Component.translatable("screen.bleach.race"));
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

    public void update(RacePage.Board fresh, @Nullable Component why) {
        board = fresh;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
        }
        buttons();
    }

    /** What the page shows (the smoke test reads it). */
    public RacePage.Board board() {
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
        return (panelWidth() - 2 * BETWEEN) / 3;
    }

    private int column(int track) {
        return left() + track * (columnWidth() + BETWEEN);
    }

    private int bottom() {
        return height - DONE_TOP - 6;
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        for (RaceTrack track : RaceTrack.values()) {
            int which = track.ordinal(), x = column(which);
            alone[which] = own(Component.translatable("screen.bleach.race.alone"), x, bottom() - BUTTON - STEP, columnWidth(), button -> ask(RacePage.Act.ALONE, track, Util.NIL_UUID));
            friends[which] = own(Component.translatable("screen.bleach.race.friends"), x, bottom() - BUTTON, columnWidth(), button -> ask(RacePage.Act.FRIENDS, track, Util.NIL_UUID));
        }
        int half = (panelWidth() - BETWEEN) / 2;
        for (int each = 0; each < JOINS; each++) {
            int which = each;
            joins[each] = own(Component.empty(), left() + each * (half + BETWEEN), TOP, half, button -> {
                if (which < board.mates().size()) {
                    ask(RacePage.Act.JOIN, board.mates().get(which).track(), board.mates().get(which).id());
                }
            });
        }
        stop = own(Component.translatable("screen.bleach.race.stop"), width / 2 - half / 2, TOP, half, button -> {
            ask(RacePage.Act.STOP, RaceTrack.ROOFS, Util.NIL_UUID);
            minecraft.setScreen(null);
        });
        buttons();
        if (parent != null) {
            ask(RacePage.Act.LOOK, RaceTrack.ROOFS, Util.NIL_UUID);
        }
    }

    private Button own(Component words, int x, int y, int wide, Button.OnPress press) {
        return addRenderableWidget(Button.builder(words, press).bounds(x, y, wide, BUTTON).build(PageLook.Plate::new));
    }

    private void ask(RacePage.Act act, RaceTrack track, UUID friend) {
        answer = null;
        BleachNetwork.requestRaceAct(act, track, friend);
    }

    private void buttons() {
        if (stop == null) {
            return;
        }
        boolean may = !board.racing() && board.not().isEmpty();
        for (RaceTrack track : RaceTrack.values()) {
            alone[track.ordinal()].active = friends[track.ordinal()].active = may;
        }
        stop.visible = board.racing();
        List<RacePage.Mate> mates = board.mates();
        for (int each = 0; each < JOINS; each++) {
            joins[each].visible = may && answer == null && each < mates.size();
            if (joins[each].visible) {
                joins[each].setMessage(Component.translatable("screen.bleach.race.join", mates.get(each).name(), mates.get(each).track().title()));
            }
        }
    }

    /** The button that begins a race alone on this track (the smoke test looks at it). */
    public Button aloneButton(RaceTrack track) {
        return alone[track.ordinal()];
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS) {
            answer = null;
        }
        if (ticks % ASK_TICKS == 0) {
            BleachNetwork.requestRaceAct(RacePage.Act.LOOK, RaceTrack.ROOFS, Util.NIL_UUID);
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
        if (!stop.visible && !joins[0].visible) {
            Component why = answer != null ? answer : board.not().filter(not -> !not.getString().isEmpty()).orElse(null);
            int y = TOP;
            for (FormattedCharSequence line : font.split(why != null ? why : Component.translatable("screen.bleach.race.what"), panelWidth())) {
                graphics.drawCenteredString(font, line, width / 2, y, why != null ? RED : TEXT);
                y += LINE;
            }
        }
        for (RaceTrack track : RaceTrack.values()) {
            track(graphics, track, column(track.ordinal()), columnWidth());
        }
    }

    private void track(GuiGraphics graphics, RaceTrack track, int x, int wide) {
        RacePage.Lane lane = board.lane(track);
        PageLook.heading(graphics, font, track.title(), x, COLUMNS_TOP, wide, GOLD);
        int y = COLUMNS_TOP + ROW + 4;
        for (int each = RaceMedal.values().length - 1; each >= 0; each--, y += ROW) {
            RaceMedal medal = RaceMedal.values()[each];
            boolean won = lane.best() > 0 && lane.best() <= track.limit(medal);
            medal(graphics, x + 4, y, won ? medal.colour() : 0x55555F);
            String limit = RaceRecord.read(track.limit(medal));
            PageLook.fitted(graphics, font, medal.title().withColor(won ? medal.colour() : GREY), x + 12, y, wide - 16 - font.width(limit), won ? medal.colour() : GREY);
            graphics.drawString(font, limit, x + wide - font.width(limit), y, won ? medal.colour() : GREY);
        }
        pair(graphics, Component.translatable("screen.bleach.race.best"), lane.best() > 0 ? RaceRecord.read(lane.best()) : "-", x, y + 2, wide, lane.best() > 0 ? GREEN : GREY);
        y += ROW + 5;
        PageLook.rule(graphics, x, y, wide);
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.race.fastest"), x, y + 4, wide, GOLD);
        y += ROW + 4;
        int last = bottom() - BUTTON - STEP - 3;
        if (lane.fastest().isEmpty()) {
            for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.race.nobody"), wide)) {
                graphics.drawString(font, line, x, y, GREY);
                y += LINE;
            }
        }
        for (int each = 0; each < lane.fastest().size() && y + LINE <= last; each++, y += ROW) {
            RacePage.Line line = lane.fastest().get(each);
            pair(graphics, Component.literal((each + 1) + ". " + line.name()), RaceRecord.read(line.time()), x, y, wide, line.own() ? GREEN : each < PLACES.length ? PLACES[each] : WHITE);
        }
    }

    /** Words on the left and a time on the right. */
    private void pair(GuiGraphics graphics, Component words, String time, int x, int y, int wide, int colour) {
        PageLook.fitted(graphics, font, words, x, y, wide - font.width(time) - 4, colour);
        graphics.drawString(font, time, x + wide - font.width(time), y, colour);
    }

    private static void medal(GuiGraphics graphics, int x, int y, int colour) {
        for (int row = 0; row < DISC.length; row++) {
            graphics.fill(x - DISC[row], y + row, x + DISC[row] + 1, y + row + 1, 0xFF000000 | (row < 2 ? colour : (colour & 0xFEFEFE) >> 1 | 0x1F1F1F & colour));
        }
    }
}
