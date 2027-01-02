package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.squad.FlagCanvas;
import io.github.masteryoga1.bleach.squad.FlagPattern;
import io.github.masteryoga1.bleach.squad.FlagStamp;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadLook;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import org.lwjgl.glfw.GLFW;

/**
 * The page a squad's flag is painted on, dot by dot: a brush, a pot of paint to pour, small pictures and letters to put on, and patterns to begin with. Nothing painted is
 * lost: however the page is left, the flag is kept as it is then, and each step can be taken back.
 */
public final class FlagScreen extends Screen {
    /** What the mouse does on the flag. */
    public enum Tool {
        PEN, POUR, PICTURE, PATTERN
    }

    private static final int TITLE_Y = 6, TOP = 20, GAP = 4, FOOT = 24, BUTTON = 20, TOOL = 15, TOOLS = 72, EDGE = 8, STRIP = 48;
    private static final int DYES = 16, DYE_COLUMNS = 2, BACKS = 60, BRUSHES = 4, CELL = 20;
    private static final int WHITE = 0xFFFFFF, GREY = 0xB0B0B0, GOLD = 0xFFD27F, LINES = 0x20000000, MIDDLE = 0x60FFFFFF, FRAME = 0xFF14141A, CHOSEN = 0xFFFFD27F, HOLLOW = 0xC0101018;

    private final SquadScreen parent;
    private final Component called;
    private final SquadFlag first;
    private final FlagCanvas canvas;
    private final RandomSource random = RandomSource.create();
    /** What it was before each step, the last one first. */
    private final Deque<byte[]> backs = new ArrayDeque<>();
    private final Map<Tool, Button> tools = new EnumMap<>(Tool.class);

    private Tool tool = Tool.PEN;
    private int dye = DyeColor.BLACK.getId(), before = DyeColor.WHITE.getId(), brush = 1;
    private FlagStamp.Shape stamp = FlagStamp.STAR.shape();
    private boolean mirror;
    /** Where the brush was last while the mouse is held, or -1. */
    private int lastX = -1, lastY;
    private boolean closed;
    @Nullable
    private Button mirrors, back;

    public FlagScreen(SquadScreen parent, SquadLook look) {
        super(Component.translatable("screen.bleach.flag"));
        this.parent = parent;
        called = Component.literal(look.name());
        first = look.flag();
        canvas = new FlagCanvas(first);
    }

    // ---- Where things are ----

    /** How large a dot is on the page. */
    private int dot() {
        return Mth.clamp(Math.min((width - 2 * EDGE - TOOLS - dyesWidth() - 2 * GAP) / SquadFlag.WIDE, (height - TOP - FOOT - STRIP - 3 * GAP) / SquadFlag.HIGH), 4, 14);
    }

    private int flagWidth() {
        return SquadFlag.WIDE * dot();
    }

    private int flagHeight() {
        return SquadFlag.HIGH * dot();
    }

    /** Each colour's place is as high as makes all of them as high as the flag. */
    private int dyeSize() {
        return Math.max(12, (height - TOP - FOOT - STRIP - 3 * GAP) / (DYES / DYE_COLUMNS));
    }

    private int dyesWidth() {
        return DYE_COLUMNS * Math.min(16, dyeSize());
    }

    private int dyeHeight() {
        return flagHeight() / (DYES / DYE_COLUMNS);
    }

    private int left() {
        return (width - flagWidth() - dyesWidth() - TOOLS - 2 * GAP) / 2;
    }

    private int dyesLeft() {
        return left() + flagWidth() + GAP;
    }

    private int toolsLeft() {
        return dyesLeft() + dyesWidth() + GAP;
    }

    private int stripTop() {
        return TOP + flagHeight() + GAP + 2;
    }

    private int stripWidth() {
        return toolsLeft() + TOOLS - left();
    }

    // ---- The page ----

    @Override
    protected void init() {
        tools.clear();
        int y = TOP, each = Math.max(TOOL, Math.min(BUTTON + 2, flagHeight() / 7));
        for (Tool one : Tool.values()) {
            tools.put(one, tool(one.name().toLowerCase(Locale.ROOT), y, each - 1, () -> take(one)));
            y += each;
        }
        mirrors = tool("mirror", y, each - 1, () -> {
            mirror = !mirror;
            colours();
        });
        back = tool("back", y + each, each - 1, this::back);
        tool("surprise", y + 2 * each, each - 1, () -> {
            step();
            canvas.surprise(random);
        });
        addRenderableWidget(Button.builder(Component.translatable("screen.bleach.flag.done"), button -> onClose()).bounds(width / 2 - 100, height - FOOT, 200, BUTTON).build(PageLook.Plate::new))
                .setFGColor(GOLD);
        colours();
    }

    private Button tool(String word, int y, int high, Runnable does) {
        return addRenderableWidget(Button.builder(Component.translatable("screen.bleach.flag." + word), button -> does.run()).bounds(toolsLeft(), y, TOOLS, high)
                .tooltip(Tooltip.create(Component.translatable("screen.bleach.flag." + word + ".help"))).build(PageLook.Plate::new));
    }

    /** Takes this tool in hand. (The smoke test does it too.) */
    public void take(Tool one) {
        tool = one;
        colours();
    }

    private void colours() {
        tools.forEach((one, button) -> button.setFGColor(one == tool ? GOLD : WHITE));
        mirrors.setMessage(Component.translatable(mirror ? "screen.bleach.flag.mirror.on" : "screen.bleach.flag.mirror"));
        mirrors.setFGColor(mirror ? GOLD : WHITE);
        back.active = !backs.isEmpty();
    }

    /** Notes down how it is now, before something is done to it. */
    private void step() {
        byte[] now = canvas.copy();
        if (backs.isEmpty() || !Arrays.equals(backs.peek(), now)) {
            backs.push(now);
            if (backs.size() > BACKS) {
                backs.removeLast();
            }
        }
        colours();
    }

    private void back() {
        byte[] now = canvas.copy();
        while (!backs.isEmpty()) {
            byte[] then = backs.pop();
            if (!Arrays.equals(then, now)) {
                canvas.back(then);
                break;
            }
        }
        colours();
    }

    private void dye(int to) {
        if (to != dye) {
            before = dye;
            dye = to;
        }
    }

    /** Lays the pattern on, in the colour taken last over the one before it. */
    private void pattern(FlagPattern pattern) {
        step();
        canvas.pattern(pattern, before, dye);
    }

    /** What is painted so far (the smoke test reads it). */
    public SquadFlag flag() {
        return canvas.flag();
    }

    // ---- The mouse and the keys ----

    private int across(double x) {
        return Mth.floor((x - left()) / dot());
    }

    private int down(double y) {
        return Mth.floor((y - TOP) / dot());
    }

    private boolean onFlag(double x, double y) {
        return x >= left() && x < left() + flagWidth() && y >= TOP && y < TOP + flagHeight();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        lastX = -1;
        if (onFlag(x, y)) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                dye(canvas.dye(across(x), down(y)));
                click();
            } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                use(across(x), down(y));
            }
            return true;
        }
        int place = button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? dyeAt(x, y) : -1;
        if (place >= 0) {
            dye(place);
            click();
            return true;
        }
        int cell = button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? cellAt(x, y) : -1;
        if (cell >= 0) {
            switch (tool) {
                case PEN -> brush = cell + 1;
                case PICTURE -> stamp = FlagStamp.values()[cell].shape();
                case PATTERN -> pattern(FlagPattern.values()[cell]);
                case POUR -> {
                }
            }
            click();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    /** What the tool in hand does on this dot. (The smoke test does it too.) */
    public void use(int x, int y) {
        step();
        switch (tool) {
            case PEN, PATTERN -> {
                canvas.line(x, y, x, y, brush, dye, mirror);
                lastX = x;
                lastY = y;
            }
            case POUR -> canvas.fill(x, y, dye, mirror);
            case PICTURE -> canvas.stamp(stamp, x, y, dye);
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(tool == Tool.PICTURE ? SoundEvents.INK_SAC_USE : SoundEvents.DYE_USE, 1.2F, 0.5F));
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double byX, double byY) {
        if (lastX < 0 || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseDragged(x, y, button, byX, byY);
        }
        // Past the edge it goes on a little, so that a stroke may leave the flag and come back.
        int toX = Mth.clamp(across(x), 0, SquadFlag.WIDE - 1), toY = Mth.clamp(down(y), 0, SquadFlag.HIGH - 1);
        canvas.line(lastX, lastY, toX, toY, brush, dye, mirror);
        lastX = toX;
        lastY = toY;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        lastX = -1;
        return super.mouseReleased(x, y, button);
    }

    /** A letter or a digit is a picture as well. */
    @Override
    public boolean charTyped(char sign, int modifiers) {
        FlagStamp.Shape letter = FlagStamp.letter(sign);
        if (letter == null) {
            return super.charTyped(sign, modifiers);
        }
        stamp = letter;
        take(Tool.PICTURE);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_Z && hasControlDown()) {
            back();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Back to the squad's page, with the flag as it is now. */
    @Override
    public void onClose() {
        closed = true;
        if (!canvas.flag().equals(first)) {
            parent.painted(canvas.flag());
        }
        minecraft.setScreen(parent);
    }

    /** One that the game took away, and not its player, as a match began or it went to another world: what was painted is kept all the same. */
    @Override
    public void removed() {
        if (!closed && minecraft.getConnection() != null && !canvas.flag().equals(first)) {
            parent.painted(canvas.flag());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- What is seen ----

    private int dyeAt(double x, double y) {
        int column = Mth.floor((x - dyesLeft()) / (dyesWidth() / DYE_COLUMNS)), row = Mth.floor((y - TOP) / dyeHeight());
        return column >= 0 && column < DYE_COLUMNS && row >= 0 && row < DYES / DYE_COLUMNS ? row * DYE_COLUMNS + column : -1;
    }

    /** How many things there are to choose from for the tool in hand, in how many columns, and how large the place of each is. */
    private int cells() {
        return switch (tool) {
            case PEN -> BRUSHES;
            case POUR -> 0;
            case PICTURE -> FlagStamp.values().length;
            case PATTERN -> FlagPattern.values().length;
        };
    }

    private int cellWide() {
        return tool == Tool.PATTERN ? SquadFlag.WIDE + 3 : CELL;
    }

    private int cellHigh() {
        return tool == Tool.PATTERN ? SquadFlag.HIGH + 3 : CELL;
    }

    /** All in one row if they fit, or else two. */
    private int cellColumns() {
        return cells() * cellWide() <= stripWidth() ? cells() : Mth.positiveCeilDiv(cells(), 2);
    }

    private int cellAt(double x, double y) {
        if (cells() == 0) {
            return -1;
        }
        int column = Mth.floor((x - left()) / cellWide()), row = Mth.floor((y - stripTop()) / cellHigh()), cell = row * cellColumns() + column;
        return column >= 0 && column < cellColumns() && row >= 0 && cell < cells() ? cell : -1;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 8, 1, left() + stripWidth() + 8, height - FOOT - 1);
        int x = left(), dot = dot();
        graphics.fill(x - 1, TOP - 1, x + flagWidth() + 1, TOP + flagHeight() + 1, FRAME);
        FlagTextures.draw(graphics, canvas.flag(), x, TOP, dot);
        for (int line = 1; line < SquadFlag.WIDE; line++) {
            graphics.fill(x + line * dot, TOP, x + line * dot + 1, TOP + flagHeight(), mirror && line == SquadFlag.WIDE / 2 ? MIDDLE : LINES);
        }
        for (int line = 1; line < SquadFlag.HIGH; line++) {
            graphics.fill(x, TOP + line * dot, x + flagWidth(), TOP + line * dot + 1, LINES);
        }
        if (onFlag(mouseX, mouseY) && lastX < 0) {
            shade(graphics, across(mouseX), down(mouseY));
        }
        int wide = dyesWidth() / DYE_COLUMNS, high = dyeHeight();
        for (int each = 0; each < DYES; each++) {
            int left = dyesLeft() + each % DYE_COLUMNS * wide, top = TOP + each / DYE_COLUMNS * high;
            graphics.fill(left, top, left + wide - 1, top + high - 1, each == dye ? CHOSEN : FRAME);
            int edge = each == dye ? 2 : 1;
            graphics.fill(left + edge, top + edge, left + wide - 1 - edge, top + high - 1 - edge, 0xFF000000 | SquadFlag.colour(each));
        }
        strip(graphics, mouseX, mouseY);
    }

    /** What a click would do here: where the brush would paint, or the picture would be. */
    private void shade(GuiGraphics graphics, int x, int y) {
        int colour = 0xB0000000 | SquadFlag.colour(dye), dot = dot();
        graphics.enableScissor(left(), TOP, left() + flagWidth(), TOP + flagHeight());
        switch (tool) {
            case PEN, PATTERN -> {
                int from = left() + (x - (brush - 1) / 2) * dot, top = TOP + (y - (brush - 1) / 2) * dot;
                graphics.fill(from, top, from + brush * dot, top + brush * dot, colour);
                graphics.renderOutline(from, top, brush * dot, brush * dot, 0xC0FFFFFF);
            }
            case POUR -> graphics.renderOutline(left() + x * dot, TOP + y * dot, dot, dot, 0xC0FFFFFF);
            case PICTURE -> shape(graphics, stamp, left() + (x - stamp.wide() / 2) * dot, TOP + (y - stamp.high() / 2) * dot, dot, colour);
        }
        graphics.disableScissor();
    }

    /** Under the flag: what there is to choose from for the tool in hand, and a word on how to use it. */
    private void strip(GuiGraphics graphics, int mouseX, int mouseY) {
        int over = cellAt(mouseX, mouseY), columns = cells() == 0 ? 1 : cellColumns();
        for (int cell = 0; cell < cells(); cell++) {
            int x = left() + cell % columns * cellWide(), y = stripTop() + cell / columns * cellHigh(), wide = cellWide() - 1, high = cellHigh() - 1;
            boolean chosen = tool == Tool.PEN ? cell + 1 == brush : tool == Tool.PICTURE && FlagStamp.values()[cell].shape() == stamp;
            graphics.fill(x, y, x + wide, y + high, HOLLOW);
            switch (tool) {
                case PEN -> graphics.fill(x + wide / 2 - cell, y + high / 2 - cell, x + wide / 2 + cell + 2, y + high / 2 + cell + 2, 0xFF000000 | WHITE);
                case PICTURE -> picture(graphics, FlagStamp.values()[cell].shape(), x, y);
                default -> FlagTextures.draw(graphics, patterned(FlagPattern.values()[cell]), x + 1, y + 1, 1);
            }
            if (chosen || cell == over) {
                graphics.renderOutline(x, y, wide, high, chosen ? CHOSEN : 0xFFFFFFFF);
            }
        }
        // Beside the few brushes; under the many pictures there is no room for it on a small page, and they need none.
        int x = tool == Tool.PEN ? left() + BRUSHES * CELL + 6 : left(), y = stripTop() + (cells() > BRUSHES ? Mth.positiveCeilDiv(cells(), columns) * cellHigh() + 1 : 0);
        for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.flag." + tool.name().toLowerCase(Locale.ROOT) + ".how"), left() + stripWidth() - x)) {
            if (y + font.lineHeight > height - FOOT - 2) {
                break;
            }
            graphics.drawString(font, line, x, y, GREY);
            y += 10;
        }
    }

    private SquadFlag patterned(FlagPattern pattern) {
        FlagCanvas shown = new FlagCanvas(SquadFlag.PLAIN);
        shown.pattern(pattern, before, dye);
        return shown.flag();
    }

    private static void picture(GuiGraphics graphics, FlagStamp.Shape shape, int x, int y) {
        shape(graphics, shape, x + (CELL - 1 - shape.wide()) / 2, y + (CELL - 1 - shape.high()) / 2, 1, 0xFFF0F0F0);
    }

    /** A picture in one colour, each row in as few strokes as it has gaps. */
    private static void shape(GuiGraphics graphics, FlagStamp.Shape shape, int x, int y, int dot, int colour) {
        for (int down = 0; down < shape.high(); down++) {
            for (int across = 0, from = -1; across <= shape.wide(); across++) {
                boolean inked = across < shape.wide() && shape.inked(across, down);
                if (inked && from < 0) {
                    from = across;
                } else if (!inked && from >= 0) {
                    graphics.fill(x + from * dot, y + down * dot, x + across * dot, y + (down + 1) * dot, colour);
                    from = -1;
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, called, width / 2, TITLE_Y, stripWidth() / 2);
    }
}
