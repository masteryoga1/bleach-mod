package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Sled;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowPage;
import java.util.List;
import java.util.function.IntFunction;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * The page of snow days, opened by {@code /snow} or the page of fun things: when it snows in Karakura Town and a button for a Snow Doll,
 * the fastest down the hill, and who has won most snowball fights. The server says all of it ({@link SnowPage}) and is asked again while
 * the page is open. Snow falls over it, thicker while it snows.
 */
public final class SnowScreen extends Screen {
    private static final int MAX_PANEL = 420, TITLE_Y = 8, TOP = 23, LINE = 10, ROW = 11, BETWEEN = 10, ICON = 18;
    /** Where the columns begin: under two lines of words. */
    private static final int COLUMNS_TOP = TOP + 2 * LINE + 5;
    /** How far above the bottom the Done button's top edge is. */
    private static final int DONE_TOP = 28, BUTTON = 20;
    /** How often the page asks what has changed, and how long an answer stays, in ticks. */
    private static final int ASK_TICKS = 20, ANSWER_TICKS = 100;
    /** How many flakes fall over the page, while it snows and else. */
    private static final int MANY = 60, FEW = 14;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070, ICE = 0x9FE0FF;
    private static final int[] PLACES = {0xFFE35C, 0xD8DCE8, 0xE0A070};

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private SnowPage.Board board;
    private boolean told;
    /** Why what was last asked for was not done, or null. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    private Button doll;

    /** As the server opens it, with what it says. */
    public SnowScreen(SnowPage.Board board) {
        this(null, board);
        told = true;
    }

    /** From another page; the server is asked how things stand. */
    public SnowScreen(Screen parent) {
        this(parent, SnowPage.Board.EMPTY);
    }

    private SnowScreen(@Nullable Screen parent, SnowPage.Board board) {
        super(Component.translatable("screen.bleach.snow"));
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

    public void update(SnowPage.Board fresh, @Nullable Component why) {
        board = fresh;
        told = true;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
        }
        buttons();
    }

    /** What the page shows, or null before the server has said anything (the smoke test reads it). */
    @Nullable
    public SnowPage.Board board() {
        return told ? board : null;
    }

    /** The button that has it snow (the smoke test looks at it). */
    public Button dollButton() {
        return doll;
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

    private int column(int which) {
        return left() + which * (columnWidth() + BETWEEN);
    }

    private int bottom() {
        return height - DONE_TOP - 6;
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        doll = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.snow.doll"), button -> ask(SnowPage.Act.DOLL)).bounds(column(0), bottom() - BUTTON, columnWidth(), BUTTON).build(PageLook.Plate::new));
        buttons();
        if (!told) {
            ask(SnowPage.Act.LOOK);
        }
    }

    private void ask(SnowPage.Act act) {
        BleachNetwork.requestSnowAct(act);
    }

    private boolean snows() {
        return board.when().age() >= 0;
    }

    private void buttons() {
        if (doll != null) {
            doll.visible = !snows() && board.when().town().isPresent();
            doll.active = board.when().doll() && !board.when().had();
        }
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS) {
            answer = null;
        }
        if (ticks % ASK_TICKS == 0) {
            ask(SnowPage.Act.LOOK);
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
        int from = left() - 7, to = left() + panelWidth() + 7, top = TITLE_Y - 6, foot = height - DONE_TOP - 2;
        PageLook.sheet(graphics, from, top, to, foot);
        // Each flake has its own pace and its own way to the side, and begins anew at the top.
        float time = ticks + partialTick;
        for (int flake = 0, many = snows() ? MANY : FEW; flake < many; flake++) {
            int seed = flake * 7919 + 13, size = 1 + flake % 3;
            float falls = 0.25F + seed % 11 * 0.05F;
            float y = (seed % 997 + time * falls) % (foot - top - 8), x = seed * 31 % (to - from - 12) + Mth.sin(time * 0.03F + flake) * 4.0F;
            int at = Mth.clamp(from + 6 + (int) x, from + 4, to - 5 - size);
            graphics.fill(at, top + 4 + (int) y, at + size, top + 4 + (int) y + size, 0x90E8F4FF);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        int y = TOP;
        for (FormattedCharSequence line : font.split(answer != null ? answer : Component.translatable("screen.bleach.snow.what"), panelWidth())) {
            graphics.drawCenteredString(font, line, width / 2, y, answer != null ? RED : TEXT);
            y += LINE;
        }
        when(graphics, column(0), columnWidth());
        best(graphics, column(1), ModItems.SLED.get(), "sled", board.best() > 0 ? Component.translatable("screen.bleach.snow.seconds", Sled.seconds(board.best())) : null, board.rides(), much -> Sled.seconds(much));
        best(graphics, column(2), Items.SNOWBALL, "fight", board.won() > 0 ? Component.literal(Integer.toString(board.won())) : null, board.winners(), Integer::toString);
    }

    private int heading(GuiGraphics graphics, ItemLike icon, String words, int x, int wide) {
        graphics.renderItem(new ItemStack(icon), x, COLUMNS_TOP);
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.snow." + words), x + ICON + 2, COLUMNS_TOP + 4, wide - ICON - 2, GOLD);
        return COLUMNS_TOP + ICON + 3;
    }

    private int lines(GuiGraphics graphics, Component words, int x, int y, int wide, int last, int colour) {
        for (FormattedCharSequence line : font.split(words, wide)) {
            if (y + LINE <= last) {
                graphics.drawString(font, line, x, y, colour);
                y += LINE;
            }
        }
        return y;
    }

    private void when(GuiGraphics graphics, int x, int wide) {
        int y = heading(graphics, ModItems.SNOW_DOLL.get(), "when", x, wide), last = doll.visible ? bottom() - BUTTON - 3 : bottom();
        if (!told) {
            return;
        }
        SnowPage.When when = board.when();
        int left = when.age() < 0 ? 0 : Math.max(1, (SnowCourse.FALLS - when.age() + 1199) / 1200);
        Component now = when.town().isEmpty() ? Component.translatable("screen.bleach.snow.no_town") : when.age() >= SnowCourse.FALLS ? Component.translatable("screen.bleach.snow.melts")
                : when.age() >= 0 ? Component.translatable(left == 1 ? "screen.bleach.snow.on.one" : "screen.bleach.snow.on", left) : when.next() < 0 ? Component.translatable("screen.bleach.snow.none") : when.next() == 0 ? Component.translatable("screen.bleach.snow.today")
                : when.next() == 1 ? Component.translatable("screen.bleach.snow.tomorrow") : Component.translatable("screen.bleach.snow.days", when.next());
        y = lines(graphics, now, x, y, wide, last, snows() ? GREEN : ICE) + 3;
        if (when.town().isPresent()) {
            y = lines(graphics, Component.translatable("screen.bleach.snow.where", when.town().get().getX(), when.town().get().getZ()), x, y, wide, last, WHITE) + 3;
        }
        if (doll.visible) {
            lines(graphics, Component.translatable(when.had() ? "message.bleach.snow.today" : when.doll() ? "screen.bleach.snow.have_doll" : "screen.bleach.snow.make_doll"), x, y, wide, last, GREY);
        }
    }

    private void best(GuiGraphics graphics, int x, ItemLike icon, String words, @Nullable Component own, List<SnowPage.Line> best, IntFunction<String> read) {
        int wide = columnWidth(), y = heading(graphics, icon, words, x, wide);
        pair(graphics, Component.translatable("screen.bleach.snow." + words + ".own"), own == null ? "-" : own.getString(), x, y, wide, own == null ? GREY : GREEN);
        y += ROW + 2;
        List<FormattedCharSequence> how = font.split(Component.translatable("screen.bleach.snow." + words + ".how"), wide);
        int last = bottom() - how.size() * LINE - 3;
        PageLook.rule(graphics, x, y, wide);
        y += 4;
        if (told && best.isEmpty()) {
            lines(graphics, Component.translatable("screen.bleach.race.nobody"), x, y, wide, last, GREY);
        }
        for (int each = 0; each < best.size() && y + LINE <= last; each++, y += ROW) {
            SnowPage.Line line = best.get(each);
            pair(graphics, Component.literal(each + 1 + ". " + line.name()), read.apply(line.much()), x, y, wide, line.own() ? GREEN : each < PLACES.length ? PLACES[each] : WHITE);
        }
        y = last + 3;
        for (FormattedCharSequence line : how) {
            graphics.drawString(font, line, x, y, GREY);
            y += LINE;
        }
    }

    /** Words on the left and a number on the right. */
    private void pair(GuiGraphics graphics, Component words, String much, int x, int y, int wide, int colour) {
        PageLook.fitted(graphics, font, words, x, y, wide - font.width(much) - 4, colour);
        graphics.drawString(font, much, x + wide - font.width(much), y, colour);
    }
}
