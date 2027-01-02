package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import io.github.masteryoga1.bleach.trophy.Trophy;
import java.util.List;
import java.util.Optional;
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
 * The tournaments' page, opened by {@code /tournament} or the page of fun things: a column for each cup, with how often this player has won it, the faces
 * of who may come to it, its champions in this world and the buttons to begin; over them, one for each friend whose tournament goes on. The server says all
 * of it ({@link TournamentPage}) and is asked again while the page is open.
 */
public final class TournamentScreen extends Screen {
    private static final int MAX_PANEL = 420, TITLE_Y = 8, TOP = 23, LINE = 10, ROW = 11, BETWEEN = 10;
    /** Where the columns begin: under two lines of words, or a row of buttons. */
    private static final int COLUMNS_TOP = TOP + 2 * LINE + 5;
    /** How far above the bottom the Done button's top edge is. */
    private static final int DONE_TOP = 28, BUTTON = 20, STEP = 22;
    /** So many friends whose tournaments go on have a button at most. */
    private static final int JOINS = 2;
    /** A face, and how far it is to the next. */
    private static final int FACE = 12, FACES = 14;
    /** How often the page asks what has changed, and how long an answer stays, in ticks. */
    private static final int ASK_TICKS = 20, ANSWER_TICKS = 100;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070;
    private static final Trophy[] TROPHIES = {Trophy.TOURNAMENT_BRONZE, Trophy.TOURNAMENT_SILVER, Trophy.TOURNAMENT_GOLD};

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private TournamentPage.Board board;
    /** Why what was last asked for was not done, or null. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    private Button stop;
    private final Button[] alone = new Button[Cup.values().length], friends = new Button[Cup.values().length], joins = new Button[JOINS];

    /** As the server opens it, with what it says. */
    public TournamentScreen(TournamentPage.Board board) {
        this(null, board);
    }

    /** From another page; the server is asked how things stand. */
    public TournamentScreen(Screen parent) {
        this(parent, TournamentPage.Board.EMPTY);
    }

    private TournamentScreen(@Nullable Screen parent, TournamentPage.Board board) {
        super(Component.translatable("screen.bleach.tournament"));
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

    public void update(TournamentPage.Board fresh, @Nullable Component why) {
        board = fresh;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
        }
        buttons();
    }

    /** What the page shows (the smoke test reads it). */
    public TournamentPage.Board board() {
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

    private int column(Cup cup) {
        return left() + cup.ordinal() * (columnWidth() + BETWEEN);
    }

    private int bottom() {
        return height - DONE_TOP - 6;
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        for (Cup cup : Cup.values()) {
            alone[cup.ordinal()] = own(Component.translatable("screen.bleach.tournament.alone"), column(cup), bottom() - BUTTON - STEP, columnWidth(), button -> ask(TournamentPage.Act.ALONE, cup, Util.NIL_UUID));
            friends[cup.ordinal()] = own(Component.translatable("screen.bleach.tournament.friends"), column(cup), bottom() - BUTTON, columnWidth(), button -> ask(TournamentPage.Act.FRIENDS, cup, Util.NIL_UUID));
        }
        int half = (panelWidth() - BETWEEN) / 2;
        for (int each = 0; each < JOINS; each++) {
            int which = each;
            joins[each] = own(Component.empty(), left() + each * (half + BETWEEN), TOP, half, button -> {
                if (which < board.mates().size()) {
                    ask(TournamentPage.Act.JOIN, board.mates().get(which).cup(), board.mates().get(which).id());
                }
            });
        }
        stop = own(Component.translatable("screen.bleach.tournament.stop"), width / 2 - half / 2, TOP, half, button -> {
            ask(TournamentPage.Act.STOP, Cup.BRONZE, Util.NIL_UUID);
            minecraft.setScreen(null);
        });
        buttons();
        if (parent != null) {
            ask(TournamentPage.Act.LOOK, Cup.BRONZE, Util.NIL_UUID);
        }
    }

    private Button own(Component words, int x, int y, int wide, Button.OnPress press) {
        return addRenderableWidget(Button.builder(words, press).bounds(x, y, wide, BUTTON).build(PageLook.Plate::new));
    }

    private void ask(TournamentPage.Act act, Cup cup, UUID friend) {
        answer = null;
        BleachNetwork.requestTournamentAct(act, cup, friend);
    }

    private void buttons() {
        if (stop == null) {
            return;
        }
        boolean may = !board.playing() && board.not().isEmpty();
        for (Cup cup : Cup.values()) {
            alone[cup.ordinal()].active = friends[cup.ordinal()].active = may && board.lane(cup).open();
        }
        stop.visible = board.playing();
        List<TournamentPage.Mate> mates = board.mates();
        for (int each = 0; each < JOINS; each++) {
            joins[each].visible = may && answer == null && each < mates.size();
            if (joins[each].visible) {
                TournamentPage.Mate mate = mates.get(each);
                joins[each].setMessage(Component.translatable(mate.fights() ? "screen.bleach.tournament.join" : "screen.bleach.tournament.watch", mate.name(), mate.cup().title()));
            }
        }
    }

    /** The button that begins one alone for this cup (the smoke test looks at it). */
    public Button aloneButton(Cup cup) {
        return alone[cup.ordinal()];
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS) {
            answer = null;
        }
        if (ticks % ASK_TICKS == 0) {
            BleachNetwork.requestTournamentAct(TournamentPage.Act.LOOK, Cup.BRONZE, Util.NIL_UUID);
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
            for (FormattedCharSequence line : font.split(why != null ? why : Component.translatable("screen.bleach.tournament.what"), panelWidth())) {
                graphics.drawCenteredString(font, line, width / 2, y, why != null ? RED : TEXT);
                y += LINE;
            }
        }
        Contender over = null;
        for (Cup cup : Cup.values()) {
            Contender here = cup(graphics, cup, column(cup), columnWidth(), mouseX, mouseY);
            over = here != null ? here : over;
        }
        if (over != null) {
            graphics.renderTooltip(font, List.of(over.title().copy().withColor(GOLD), Component.translatable("screen.bleach.tournament.kind." + kind(over)).withColor(TEXT)), Optional.empty(), mouseX, mouseY);
        }
    }

    private static String kind(Contender who) {
        return switch (who.gear()) {
            case Contender.Gear.Sword sword -> "sword";
            case Contender.Gear.Bow bow -> "bow";
            case Contender.Gear.Mask mask -> "mask";
            case Contender.Gear.Thing thing -> "thing";
        };
    }

    /** One cup's column; whose face the mouse is over in it, or null. */
    @Nullable
    private Contender cup(GuiGraphics graphics, Cup cup, int x, int wide, int mouseX, int mouseY) {
        TournamentPage.Lane lane = board.lane(cup);
        PageLook.heading(graphics, font, cup.title(), x, COLUMNS_TOP, wide, 0xFFFFFF);
        int y = COLUMNS_TOP + ROW + 2;
        graphics.renderItem(ModItems.TROPHIES.get(TROPHIES[cup.ordinal()]).toStack(), x, y);
        Component stands = lane.won() > 0 ? Component.translatable("screen.bleach.tournament.won", lane.won()) : lane.open() || cup.before() == null ? Component.translatable("screen.bleach.tournament.not_won")
                : Component.translatable("message.bleach.tournament.not.closed", cup.before().title());
        List<FormattedCharSequence> lines = font.split(stands, wide - 20);
        for (int each = 0; each < Math.min(2, lines.size()); each++) {
            graphics.drawString(font, lines.get(each), x + 20, y + (lines.size() > 1 ? 0 : 4) + each * 9, lane.won() > 0 ? GREEN : lane.open() ? WHITE : GREY);
        }
        y += 20;
        Contender over = null;
        int inRow = Math.max(1, (wide + FACES - FACE) / FACES), number = 0;
        for (Contender who : cup.contenders()) {
            int atX = x + number % inRow * FACES, atY = y + number / inRow * FACES;
            CupFaces.draw(graphics, who, atX, atY, FACE);
            if (mouseX >= atX - 1 && mouseX <= atX + FACE && mouseY >= atY - 1 && mouseY <= atY + FACE) {
                graphics.renderOutline(atX - 1, atY - 1, FACE + 2, FACE + 2, 0xFF000000 | GOLD);
                over = who;
            }
            number++;
        }
        y += (number + inRow - 1) / inRow * FACES + 2;
        PageLook.rule(graphics, x, y, wide);
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.tournament.champions"), x, y + 4, wide, GOLD);
        y += ROW + 4;
        int last = bottom() - BUTTON - STEP - 2;
        if (lane.champions().isEmpty()) {
            PageLook.fitted(graphics, font, Component.translatable("screen.bleach.tournament.nobody"), x, y, wide, GREY);
        }
        for (int each = 0; each < lane.champions().size() && y + LINE <= last; each++, y += ROW) {
            TournamentPage.Line line = lane.champions().get(each);
            String wins = "x" + line.wins();
            PageLook.fitted(graphics, font, Component.literal(line.name()), x, y, wide - font.width(wins) - 4, line.own() ? GREEN : WHITE);
            graphics.drawString(font, wins, x + wide - font.width(wins), y, line.own() ? GREEN : WHITE);
        }
        return over;
    }
}
