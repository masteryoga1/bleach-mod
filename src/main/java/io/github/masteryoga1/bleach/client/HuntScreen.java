package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.hunt.Curio;
import io.github.masteryoga1.bleach.hunt.Hunt;
import io.github.masteryoga1.bleach.hunt.HuntLand;
import io.github.masteryoga1.bleach.hunt.HuntPage;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.StringUtils;

/**
 * The page of the treasure hunts, opened by the map, {@code /treasure} or the page of fun things. Above, the hunt one is in with its clue and the buttons
 * for help and for friends, or what there is to hunt for here and the buttons to begin; below, the little treasures of each land, those still to find as
 * riddles of their own. The server says all of it ({@link HuntPage}) and is asked again while the page is open.
 */
public final class HuntScreen extends Screen {
    private static final int MAX_PANEL = 340, TITLE_Y = 8, TOP = 24, LINE = 10, BETWEEN = 8;
    /** How far above the bottom the Done button's top edge is. */
    private static final int DONE_TOP = 28, BUTTON = 20, STEP = 22;
    /** How high the words over the buttons stand, and how high all the little treasures with their heading do. */
    private static final int WORDS_LEAST = 58, WORDS_MOST = 92, SLOT = 18, LAND = LINE + SLOT + 3, KEPT = 12 + 2 * LAND;
    private static final int ASK_TICKS = 20, ANSWER_TICKS = 100;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070;

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private HuntPage.Board board;
    /** Why what was last asked for was not done, or null. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    /** Whether a hunt was asked for: once it goes on the page is gone, as the way to read on is the map in hand. */
    private boolean begins;
    private Button alone, friends, help, call, map, stop;
    private final Button[] joins = new Button[2];

    /** As the server opens it, with what it says. */
    public HuntScreen(HuntPage.Board board) {
        this(null, board);
    }

    /** From another page; the server is asked how things stand. */
    public HuntScreen(Screen parent) {
        this(parent, HuntPage.Board.EMPTY);
    }

    private HuntScreen(@Nullable Screen parent, HuntPage.Board board) {
        super(Component.translatable("screen.bleach.hunt"));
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

    public void update(HuntPage.Board fresh, @Nullable Component why) {
        board = fresh;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
            begins = false;
        }
        if (begins && board.now().isPresent() && minecraft != null) {
            minecraft.setScreen(null);
            return;
        }
        buttons();
    }

    /** What the page shows (the smoke test reads it). */
    public HuntPage.Board board() {
        return board;
    }

    /** The button that begins a hunt alone (the smoke test looks at it). */
    public Button aloneButton() {
        return alone;
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int half() {
        return (panelWidth() - BETWEEN) / 2;
    }

    /** Where the upper row of buttons is; the other is under it, and the little treasures under that. */
    private int rows() {
        return TOP + Mth.clamp(height - DONE_TOP - 6 - TOP - 2 * STEP - 4 - KEPT, WORDS_LEAST, WORDS_MOST);
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        int x = left(), right = x + half() + BETWEEN, y = rows();
        alone = own("alone", x, y, button -> begin(HuntPage.Act.ALONE, Util.NIL_UUID));
        friends = own("friends", right, y, button -> begin(HuntPage.Act.FRIENDS, Util.NIL_UUID));
        help = own("help", x, y, button -> ask(HuntPage.Act.HELP));
        call = own("call", right, y, button -> ask(HuntPage.Act.FRIENDS));
        map = own("map", x, y + STEP, button -> ask(HuntPage.Act.MAP));
        stop = own("stop", right, y + STEP, button -> ask(HuntPage.Act.STOP));
        for (int each = 0; each < joins.length; each++) {
            int which = each;
            joins[each] = own("join", each == 0 ? x : right, y + STEP, button -> {
                if (which < board.mates().size()) {
                    begin(HuntPage.Act.JOIN, board.mates().get(which).id());
                }
            });
        }
        buttons();
        if (parent != null) {
            ask(HuntPage.Act.LOOK);
        }
    }

    private Button own(String words, int x, int y, Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.translatable("screen.bleach.hunt." + words), press).bounds(x, y, half(), BUTTON).build(PageLook.Plate::new));
    }

    private void begin(HuntPage.Act act, UUID friend) {
        begins = true;
        answer = null;
        BleachNetwork.requestHuntAct(act, friend);
    }

    private void ask(HuntPage.Act act) {
        answer = null;
        BleachNetwork.requestHuntAct(act, Util.NIL_UUID);
    }

    private void buttons() {
        if (alone == null) {
            return;
        }
        boolean hunts = board.now().isPresent(), waits = hunts && board.now().get().help() == HuntPage.Now.OPENED;
        alone.visible = friends.visible = !hunts;
        alone.active = friends.active = board.not().isEmpty();
        help.visible = call.visible = map.visible = stop.visible = hunts;
        help.active = hunts && board.now().get().help() < 2;
        call.active = hunts && !waits;
        map.active = !board.map();
        for (int each = 0; each < joins.length; each++) {
            joins[each].visible = !hunts && each < board.mates().size();
            if (joins[each].visible) {
                joins[each].setMessage(Component.translatable("screen.bleach.hunt.join", board.mates().get(each).name()));
                joins[each].setTooltip(Tooltip.create(Component.translatable("screen.bleach.hunt.join.where", board.mates().get(each).name(), board.mates().get(each).land().title())));
            }
        }
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS) {
            answer = null;
        }
        if (ticks % ASK_TICKS == 0) {
            BleachNetwork.requestHuntAct(HuntPage.Act.LOOK, Util.NIL_UUID);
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
        words(graphics);
        kept(graphics, mouseX, mouseY);
    }

    /** The clue there is now, or what there is to hunt for here. */
    private void words(GuiGraphics graphics) {
        int y = TOP, last = rows() - 2;
        HuntPage.Now now = board.now().orElse(null);
        if (now == null) {
            Component not = board.not().filter(why -> !why.getString().isEmpty()).orElse(null);
            y = lines(graphics, Component.translatable("screen.bleach.hunt.what"), y, last, TEXT) + 3;
            if (answer != null || not != null) {
                lines(graphics, answer != null ? answer : not, y, last, RED);
            } else {
                board.land().filter(land -> board.not().isEmpty()).ifPresent(land -> lines(graphics, Component.translatable("screen.bleach.hunt.here", land.title()), TOP + 2 * LINE + 3, last, GREEN));
            }
            return;
        }
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.hunt.clue", now.clue(), Hunt.STOPS, now.land().title()), left(), y, panelWidth(), GOLD);
        y = lines(graphics, now.read(), y + LINE + 2, last, WHITE) + 1;
        if (answer != null) {
            y = lines(graphics, answer, y, last, RED);
        } else if (now.hint().isPresent()) {
            y = lines(graphics, now.hint().get(), y, last, GREEN);
        }
        if (now.names().size() > 1 && y + LINE <= last) {
            PageLook.fitted(graphics, font, Component.translatable("screen.bleach.hunt.with", String.join(", ", now.names())), left(), y + 1, panelWidth(), GREY);
        }
    }

    /** Writes as many lines of this as there is room for; where the next may stand. */
    private int lines(GuiGraphics graphics, Component words, int y, int last, int colour) {
        for (FormattedCharSequence line : font.split(words, panelWidth())) {
            if (y + LINE > last) {
                break;
            }
            graphics.drawString(font, line, left(), y, colour);
            y += LINE;
        }
        return y;
    }

    /** The little treasures, three for each land. */
    private void kept(GuiGraphics graphics, int mouseX, int mouseY) {
        int top = rows() + 2 * STEP + 4, had = Integer.bitCount(board.had());
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.hunt.kept", had, Curio.values().length), left(), top, panelWidth(), had >= Curio.values().length ? GREEN : GOLD);
        List<Component> told = new ArrayList<>();
        for (HuntLand land : HuntLand.values()) {
            int x = left() + land.ordinal() % 2 * (half() + BETWEEN), y = top + 12 + land.ordinal() / 2 * LAND;
            boolean here = board.land().filter(land::equals).isPresent();
            PageLook.fitted(graphics, font, Component.literal(StringUtils.capitalize(land.title().getString())), x, y, half(), here ? GREEN : TEXT);
            if (within(mouseX, mouseY, x, y, half(), LINE)) {
                told.add(Component.translatable("hunt.bleach.land." + land.getSerializedName() + ".about"));
            }
            for (Curio curio : land.curios()) {
                boolean has = board.has(curio);
                graphics.fill(x, y + LINE, x + SLOT, y + LINE + SLOT, 0xFF09090E);
                graphics.fill(x + 1, y + LINE + 1, x + SLOT - 1, y + LINE + SLOT - 1, has ? 0xFF4A3C22 : 0xFF2A2A36);
                if (has) {
                    graphics.renderItem(new ItemStack(ModItems.CURIOS.get(curio).get()), x + 1, y + LINE + 1);
                } else {
                    graphics.drawCenteredString(font, "?", x + SLOT / 2, y + LINE + 5, GREY);
                }
                if (within(mouseX, mouseY, x, y + LINE, SLOT, SLOT)) {
                    told.add(has ? ModItems.CURIOS.get(curio).get().getDescription() : Component.translatable("screen.bleach.hunt.hidden", land.title()));
                }
                x += SLOT + 3;
            }
        }
        if (!told.isEmpty()) {
            graphics.renderTooltip(font, font.split(told.getFirst(), 180), mouseX, mouseY);
        }
    }

    private static boolean within(int mouseX, int mouseY, int x, int y, int wide, int high) {
        return mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + high;
    }
}
