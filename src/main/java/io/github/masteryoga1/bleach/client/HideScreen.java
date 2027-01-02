package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideRecord;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.HidePage;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * The page of hide-and-seek, opened by {@code /hide} or the page of fun things: a column for each playground, with what it is like, this player's stars
 * there and the buttons to hide, to seek or to leave that to luck; over them, one for each friend who waits for others, and under them whether friends are
 * called. The server says all of it ({@link HidePage}) and is asked again while the page is open.
 */
public final class HideScreen extends Screen {
    private static final int MAX_PANEL = 420, TITLE_Y = 8, TOP = 23, LINE = 10, ROW = 11, BETWEEN = 10;
    /** Where the columns begin: under two lines of words, or a row of buttons. */
    private static final int COLUMNS_TOP = TOP + 2 * LINE + 5;
    /** How far above the bottom the Done button's top edge is. */
    private static final int DONE_TOP = 28, BUTTON = 20, STEP = 22, ICON = 20;
    /** So many friends who wait have a button at most. */
    private static final int JOINS = 2;
    /** How often the page asks what has changed, and how long an answer stays, in ticks. */
    private static final int ASK_TICKS = 20, ANSWER_TICKS = 100;
    private static final int GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, RED = 0xFF8070, LIT = 0xFFFFD84A, UNLIT = 0xFF4A4A54;
    /** A star: from where to where each of its rows goes, of nine. */
    private static final int[][] STAR = {{4, 4}, {3, 5}, {0, 8}, {1, 7}, {2, 6}, {1, 7}, {1, 2, 6, 7}};
    private static final int STAR_WIDE = 11;
    /** Whether friends are called, as it was chosen last. */
    private static boolean friends;

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private HidePage.Board board;
    /** Why what was last asked for was not done, or null. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    private Button stop, with;
    private final Button[][] plays = new Button[HidePlace.values().length][HideWish.values().length];
    private final Button[] joins = new Button[JOINS];

    /** As the server opens it, with what it says. */
    public HideScreen(HidePage.Board board) {
        this(null, board);
    }

    /** From another page; the server is asked how things stand. */
    public HideScreen(Screen parent) {
        this(parent, HidePage.Board.EMPTY);
    }

    private HideScreen(@Nullable Screen parent, HidePage.Board board) {
        super(Component.translatable("screen.bleach.hide"));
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

    public void update(HidePage.Board fresh, @Nullable Component why) {
        board = fresh;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
        }
        buttons();
    }

    /** What the page shows (the smoke test reads it). */
    public HidePage.Board board() {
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

    private int column(int place) {
        return left() + place * (columnWidth() + BETWEEN);
    }

    private int buttonsTop() {
        return height - DONE_TOP - 6 - HideWish.values().length * STEP + STEP - BUTTON;
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        int half = (panelWidth() - BETWEEN) / 2;
        with = own(Component.empty(), left(), height - DONE_TOP, half, button -> {
            friends = !friends;
            buttons();
        });
        own(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, left() + half + BETWEEN, height - DONE_TOP, half, button -> onClose());
        for (HidePlace place : HidePlace.values()) {
            for (HideWish wish : HideWish.values()) {
                plays[place.ordinal()][wish.ordinal()] = own(Component.translatable("screen.bleach.hide.play." + wish.key()), column(place.ordinal()), buttonsTop() + wish.ordinal() * STEP, columnWidth(),
                        button -> ask(friends ? HidePage.Act.FRIENDS : HidePage.Act.ALONE, place, wish, Util.NIL_UUID));
            }
        }
        for (int each = 0; each < JOINS; each++) {
            int which = each;
            joins[each] = own(Component.empty(), left() + each * (half + BETWEEN), TOP, half, button -> {
                if (which < board.mates().size()) {
                    ask(HidePage.Act.JOIN, board.mates().get(which).place(), HideWish.LOTS, board.mates().get(which).id());
                }
            });
        }
        stop = own(Component.translatable("screen.bleach.hide.stop"), width / 2 - half / 2, TOP, half, button -> {
            ask(HidePage.Act.STOP, HidePlace.STREET, HideWish.LOTS, Util.NIL_UUID);
            minecraft.setScreen(null);
        });
        buttons();
        if (parent != null) {
            look();
        }
    }

    private Button own(Component words, int x, int y, int wide, Button.OnPress press) {
        return addRenderableWidget(Button.builder(words, press).bounds(x, y, wide, BUTTON).build(PageLook.Plate::new));
    }

    private void ask(HidePage.Act act, HidePlace place, HideWish wish, UUID friend) {
        answer = null;
        BleachNetwork.requestHideAct(act, place, wish, friend);
    }

    private static void look() {
        BleachNetwork.requestHideAct(HidePage.Act.LOOK, HidePlace.STREET, HideWish.LOTS, Util.NIL_UUID);
    }

    private void buttons() {
        if (stop == null) {
            return;
        }
        with.setMessage(Component.translatable(friends ? "screen.bleach.hide.with.friends" : "screen.bleach.hide.with.computer"));
        boolean may = !board.playing() && board.not().isEmpty();
        for (HidePlace place : HidePlace.values()) {
            for (Button each : plays[place.ordinal()]) {
                each.active = may && !board.ground(place).taken();
            }
        }
        stop.visible = board.playing();
        List<HidePage.Mate> mates = board.mates();
        for (int each = 0; each < JOINS; each++) {
            joins[each].visible = may && answer == null && each < mates.size();
            if (joins[each].visible) {
                joins[each].setMessage(Component.translatable("screen.bleach.hide.join", mates.get(each).name(), mates.get(each).place().title()));
            }
        }
    }

    /** The button that begins a game on this playground (the smoke test looks at it). */
    public Button playButton(HidePlace place, HideWish wish) {
        return plays[place.ordinal()][wish.ordinal()];
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS && answer != null) {
            answer = null;
            buttons();
        }
        if (ticks % ASK_TICKS == 0) {
            look();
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
            for (FormattedCharSequence line : font.split(why != null ? why : Component.translatable("screen.bleach.hide.what"), panelWidth())) {
                graphics.drawCenteredString(font, line, width / 2, y, why != null ? RED : TEXT);
                y += LINE;
            }
        }
        for (HidePlace place : HidePlace.values()) {
            place(graphics, place, column(place.ordinal()), columnWidth());
        }
    }

    private static List<ItemLike> pictures(HidePlace place) {
        return switch (place) {
            case STREET -> List.of(ModItems.PAPER_LANTERN, ModItems.ROOF_TILES, ModItems.RED_FESTIVAL_LANTERN);
            case STORE -> List.of(Items.BARREL, Items.HAY_BLOCK, Items.LADDER);
            case GARDEN -> List.of(ModItems.PINK_LOTUS, ModItems.STONE_LANTERN, Items.CHERRY_LEAVES);
        };
    }

    private void place(GuiGraphics graphics, HidePlace place, int x, int wide) {
        HidePage.Ground ground = board.ground(place);
        PageLook.heading(graphics, font, place.title(), x, COLUMNS_TOP, wide, GOLD);
        int y = COLUMNS_TOP + ROW + 4;
        List<ItemLike> pictures = pictures(place);
        for (int each = 0; each < pictures.size(); each++) {
            graphics.renderItem(new ItemStack(pictures.get(each)), x + wide / 2 - 8 + (each - 1) * ICON, y);
        }
        y += ICON;
        stars(graphics, Component.translatable("screen.bleach.hide.hide"), ground.hides(), x, y, wide);
        y += ROW + 1;
        stars(graphics, Component.translatable("screen.bleach.hide.seek"), ground.seeks(), x, y, wide);
        y += ROW + 2;
        PageLook.rule(graphics, x, y, wide);
        y += 5;
        FormattedText words = ground.taken() ? Component.translatable("screen.bleach.hide.taken") : Component.translatable("screen.bleach.hide.about." + place.key());
        for (FormattedCharSequence line : font.split(words, wide)) {
            if (y + LINE > buttonsTop()) {
                break;
            }
            graphics.drawString(font, line, x, y, ground.taken() ? RED : GREY);
            y += LINE;
        }
    }

    /** Words on the left, and on the right so many stars of those there are. */
    private void stars(GuiGraphics graphics, Component words, int stars, int x, int y, int wide) {
        int from = x + wide - HideRecord.MOST * STAR_WIDE + 2;
        PageLook.fitted(graphics, font, words, x, y, from - x - 4, stars > 0 ? TEXT : GREY);
        for (int each = 0; each < HideRecord.MOST; each++) {
            for (int row = 0; row < STAR.length; row++) {
                for (int part = 0; part < STAR[row].length; part += 2) {
                    graphics.fill(from + each * STAR_WIDE + STAR[row][part], y + row, from + each * STAR_WIDE + STAR[row][part + 1] + 1, y + row + 1, each < stars ? LIT : UNLIT);
                }
            }
        }
    }
}
