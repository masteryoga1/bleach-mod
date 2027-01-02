package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/**
 * A page a player makes up something of its own on, such as its Hollow or its bow: on the left that thing as it would look, turning,
 * on the right its parts, a tab for each few of them. All of it is only on this page until the big button is pressed; the server
 * judges that and answers. What was made up is kept until the player leaves the world, should the page close before that.
 *
 * @param <D> what is made up
 */
abstract class DesignScreen<D> extends Screen {
    static final int WIDE = 304, HIGH = 240, TITLE_Y = 8, TOP = 24, BOTTOM = 206, DONE_TOP = 212, BUTTON = 20, GAP = 2, OLD = 50;
    static final int LEFT = 92, RIGHT_X = 100, RIGHT = WIDE - RIGHT_X, FIRST_Y = TOP + BUTTON + 6, GLASS_BOTTOM = FIRST_Y + 110, LINE = 10;
    private static final int COLUMNS = 13, PITCH = 15, ROWS = 4, TALL = 21, PALETTE_Y = FIRST_Y + BUTTON + 6;
    /** Under how many rows of buttons below a heading its words begin. */
    static final int ONE_ROW = FIRST_Y + 11 + BUTTON + GAP + 6, TWO_ROWS = ONE_ROW + BUTTON + GAP;
    /** The cell a picture stands in, four in a row. */
    static final int CELL_WIDE = 49, CELL_HIGH = 30;
    private static final int TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0xA0E090, CELL = 0xFF3A4258, CHOSEN = 0xFFFFD27F, OVER = 0xFFFFFFFF;
    static final int WHITE = 0xFFFFFF, FRAME = 0xFF09090E;
    /** How fast what is made up turns, in degrees a tick. */
    private static final float TURN = 1.6F;
    /** The tab of the names and that of the colours, which every page has. */
    static final String NAME = "name", COLOUR = "colour";

    /** What was made up on each page in this world and is not the soul's yet. */
    private static final Map<String, Object> DRAFTS = new HashMap<>();

    /** The button of a part: on which tab it is, and whether it may be pressed only once what this thing does may change again. */
    private record Placed(Button button, String tab, boolean rests) {
    }

    /** What the page's words are called after, and the server's answers to it. */
    final String page;
    private final Screen parent;
    private final List<String> tabNames, paintNames;
    private final RandomSource random = RandomSource.create();
    private final Map<String, Button> tabs = new HashMap<>();
    private final Map<Integer, Button> painted = new HashMap<>();
    /** The button of each part that has one; some are pictures. */
    private final Map<SwordDesign.Part, Placed> parts = new LinkedHashMap<>();
    /** Whether the player has written a name or a call itself, which chance then leaves alone. */
    private boolean written;
    private D design;
    private String tab = NAME;
    private int paints;
    /** What the server said last, until something else is chosen, and whether it was no. */
    @Nullable
    private Component told;
    private boolean refused;
    private EditBox name;
    /** What it is called out with, for what has such a word. */
    @Nullable
    private EditBox call;
    private Button make;
    private float turned = -25.0F;
    private boolean dragging;

    DesignScreen(String page, Screen parent, List<String> tabs, List<String> paints) {
        super(Component.translatable("screen.bleach." + page));
        this.page = page;
        this.parent = parent;
        tabNames = tabs;
        paintNames = paints;
        Optional<D> own = soul().flatMap(this::own);
        @SuppressWarnings("unchecked") D draft = (D) DRAFTS.get(page); // Put there by this same kind of page.
        written = draft != null || own.isPresent();
        design = kept(draft != null ? draft : own.orElseGet(() -> any(random)));
    }

    /** The player leaves this world: what it made up there is no matter of another's. */
    static void forget() {
        DRAFTS.clear();
    }

    // ---- What each page has of its own. The first of these are asked while it is being made. ----

    /** What this soul has made up already. */
    abstract Optional<D> own(SoulData soul);

    /** Whether this soul may have one at all; the page shuts when it no longer may. */
    abstract boolean offered(SoulData soul);

    /** A whole new one by chance. */
    abstract D any(RandomSource random);

    /** Ticks until what it does may be another, or 0. */
    long rests(SoulData soul, long now) {
        return 0L;
    }

    /** This one, but it does what the soul's own does. */
    D doingAsOwn(D other, SoulData soul) {
        return other;
    }

    abstract String nameOf(D design);

    /** What it is called out with, or null if it has no such word. */
    @Nullable
    String callOf(D design) {
        return null;
    }

    abstract D called(D design, String name, @Nullable String call);

    abstract D with(D design, SwordDesign.Part part);

    abstract boolean has(D design, SwordDesign.Part part);

    /** Its colour of this number, in the order of the page's buttons for them. */
    abstract int colourOf(D design, int paint);

    abstract D painted(D design, int paint, int colour);

    /** Asks the server for it, or to have back what the soul had at first. */
    abstract void ask(Optional<D> design);

    /** Puts the page's parts in their places ({@link #row}). */
    abstract void place();

    /** What the pictures of this tab are of: none, for most. */
    SwordDesign.Part[] pictures(String tab) {
        return new SwordDesign.Part[0];
    }

    /** Draws it in this cell as it is with this part, which it has. */
    void picture(GuiGraphics graphics, D design, SwordDesign.Part part, int x, int y) {
    }

    /** Draws the tab's headings. Returns where its words begin. */
    abstract int headings(GuiGraphics graphics, String tab);

    /** Draws what is made up in its frame on the left, turned this far, and its names below it. */
    abstract void glass(GuiGraphics graphics, D design, String tab, int x, int y, int right, int bottom, float turned);

    /** What this tab is for. */
    Component help(String tab) {
        return word("help", tab);
    }

    /** The parts a tab tells of while the mouse is on none of its buttons: none, and it tells what it is for. */
    List<SwordDesign.Part> told(D design, String tab) {
        return List.of();
    }

    /** What the server's yes comes to, in words. */
    Component done(D design) {
        return words("done", nameOf(design));
    }

    // ---- What it is as it is made up now ----

    static Optional<SoulData> soul() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? Optional.empty() : Optional.of(player.getData(SoulAttachments.SOUL));
    }

    private Optional<D> own() {
        return soul().flatMap(this::own);
    }

    /** What is made up now (the smoke test looks). */
    public D design() {
        return design;
    }

    /** What the server says to it: why not, or nothing when it is done, whether the soul has this one or what it had at first. */
    public void answer(Optional<Component> no, boolean made) {
        if (no.isPresent() || !made) {
            DRAFTS.put(page, design);
        } else {
            DRAFTS.remove(page);
        }
        rebuildWidgets(); // There is an old look to go back to now, or none.
        refused = no.isPresent();
        told = no.orElseGet(() -> made ? done(design) : words("undone"));
    }

    /** Takes this for what it is to be (the smoke test does). */
    public void draw(D other) {
        design = kept(other);
        DRAFTS.put(page, design);
        told = null;
    }

    /** Whole minutes until what it does may be another, or 0. */
    private long rests() {
        return soul().map(soul -> (rests(soul, Minecraft.getInstance().level.getGameTime()) + 1199L) / 1200L).orElse(0L);
    }

    /** This one, but for what it does while that may not change yet. */
    private D kept(D other) {
        return rests() <= 0L ? other : soul().map(soul -> doingAsOwn(other, soul)).orElse(other);
    }

    /** A whole new one by chance, but for names the player has written itself. */
    private void surprise() {
        D any = any(random);
        if (written) {
            draw(called(any, nameOf(design), callOf(design)));
            return;
        }
        // Each box tells of its new words as if they were written.
        name.setValue(nameOf(any));
        if (call != null) {
            call.setValue(callOf(any));
        }
        written = false;
        draw(any);
    }

    private boolean mayMake() {
        return soul().filter(this::offered).map(soul -> !own(soul).equals(Optional.of(design))).orElse(false);
    }

    /** Presses the big button (the smoke test does). */
    public void make() {
        if (mayMake()) {
            ask(Optional.of(design));
        }
    }

    // ---- The buttons ----

    final int left() {
        return (width - WIDE) / 2;
    }

    final int top() {
        return Math.max(0, (height - HIGH) / 2);
    }

    @Override
    protected void init() {
        boolean made = own().isPresent();
        plate(CommonComponents.GUI_BACK, 0, DONE_TOP, made ? LEFT - OLD - GAP : LEFT, this::onClose);
        if (made) {
            plate(words("old"), LEFT - OLD, DONE_TOP, OLD, () -> ask(Optional.empty()));
        }
        make = plate(words("make" + (made ? ".change" : "")), RIGHT_X, DONE_TOP, RIGHT, this::make);
        plate(words("surprise"), 0, BOTTOM - BUTTON, LEFT, this::surprise);
        int wide = (WIDE - (tabNames.size() - 1) * GAP) / tabNames.size();
        for (int each = 0; each < tabNames.size(); each++) {
            String to = tabNames.get(each);
            tabs.put(to, plate(word("tab", to), each * (wide + GAP), TOP, wide, () -> open(to)));
        }
        wide = (RIGHT - (paintNames.size() - 1) * GAP) / paintNames.size();
        for (int each = 0; each < paintNames.size(); each++) {
            int paint = each;
            painted.put(each, plate(word("paint", paintNames.get(each)), RIGHT_X + each * (wide + GAP), FIRST_Y, wide, () -> {
                paints = paint;
                buttons();
            }));
        }
        parts.clear();
        place();
        name = box("name", FIRST_Y + 11, name, nameOf(design));
        call = callOf(design) == null ? null : box("call", FIRST_Y + 47, call, callOf(design));
        name.setResponder(words -> write(words, callOf(design)));
        if (call != null) {
            call.setResponder(words -> write(nameOf(design), words));
        }
        buttons();
    }

    private void write(String name, @Nullable String call) {
        written = true;
        draw(called(design, name, call));
    }

    final Component words(String what, Object... with) {
        return Component.translatable("screen.bleach." + page + "." + what, with);
    }

    private Component word(String what, String each) {
        return words(what + "." + each);
    }

    private Button plate(Component text, int x, int y, int wide, Runnable press) {
        return addRenderableWidget(Button.builder(text, button -> press.run()).bounds(left() + x, top() + y, wide, BUTTON).build(PageLook.Plate::new));
    }

    /**
     * A button on this tab for each of these, so many in a row.
     *
     * @param rests whether it is something it does, which may change only some minutes after the last change
     */
    final void row(String tab, SwordDesign.Part[] all, int columns, int y, boolean rests) {
        int wide = (RIGHT - (columns - 1) * GAP) / columns;
        for (int each = 0; each < all.length; each++) {
            SwordDesign.Part part = all[each];
            parts.put(part, new Placed(plate(Component.translatable(part.key()), RIGHT_X + each % columns * (wide + GAP), y + each / columns * (BUTTON + GAP), wide,
                    () -> draw(with(design, part))), tab, rests));
        }
    }

    /** A box to write in, with what was in it before a window of another size. */
    private EditBox box(String what, int y, @Nullable EditBox old, String first) {
        EditBox box = addRenderableWidget(new EditBox(font, left() + RIGHT_X + 1, top() + y, RIGHT - 2, 18, words(what)));
        box.setMaxLength(SwordNames.LONGEST);
        box.setFilter(words -> words.chars().allMatch(sign -> SwordNames.may((char) sign)));
        box.setValue(old == null ? first : old.getValue());
        return box;
    }

    /** Whoever is writing goes on writing in a window of another size. */
    @Override
    protected void repositionElements() {
        int writes = name == null ? -1 : Arrays.asList(name, call).indexOf(getFocused()); // Nobody writes, mostly, and that is null.
        boolean writing = getFocused() != null && writes >= 0;
        super.repositionElements();
        if (writing) {
            setFocused(Arrays.asList(name, call).get(writes));
        }
    }

    private void open(String other) {
        tab = other;
        setFocused(null);
        buttons();
    }

    /** Opens the tab at this place (the smoke test does). */
    public void open(int which) {
        open(tabNames.get(which));
    }

    private void buttons() {
        tabs.forEach((each, button) -> button.active = !each.equals(tab));
        painted.forEach((each, button) -> {
            button.visible = tab.equals(COLOUR);
            button.active = each != paints;
        });
        boolean rests = rests() > 0L;
        parts.forEach((part, placed) -> {
            placed.button.visible = placed.tab.equals(tab);
            placed.button.active = !rests || !placed.rests || has(design, part);
        });
        Stream.of(name, call).filter(box -> box != null).forEach(box -> box.visible = tab.equals(NAME));
        make.active = mayMake();
    }

    @Override
    public void tick() {
        if (soul().filter(this::offered).isEmpty()) {
            onClose(); // It may have none any more.
            return;
        }
        buttons();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // Enter ends the writing; it presses no button.
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && getFocused() instanceof EditBox) {
            setFocused(null);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---- The cells, by where they are ----

    /** Where the buttons under two rows of pictures begin, below their own heading. */
    static int belowPictures() {
        return FIRST_Y + 11 + 2 * (CELL_HIGH + GAP) + 11;
    }

    private int colourAt(double x, double y) {
        int column = Mth.floor((x - left() - RIGHT_X) / PITCH), row = Mth.floor((y - top() - PALETTE_Y) / TALL);
        return !tab.equals(COLOUR) || column < 0 || column >= COLUMNS || row < 0 || row >= ROWS ? -1 : row * COLUMNS + column;
    }

    /** What a cell of the colours is filled with: the first is plain white. */
    private static int colour(int cell) {
        return cell == 0 ? WHITE : ClosetScreen.COLOURS[cell];
    }

    /** The part whose picture is here, or null. */
    @Nullable
    private SwordDesign.Part pictureAt(double x, double y) {
        int column = Mth.floor((x - left() - RIGHT_X) / (CELL_WIDE + GAP)), row = Mth.floor((y - top() - FIRST_Y - 11) / (CELL_HIGH + GAP));
        SwordDesign.Part[] all = pictures(tab);
        return column >= 0 && column < 4 && row >= 0 && row * 4 + column < all.length ? all[row * 4 + column] : null;
    }

    private boolean overGlass(double x, double y) {
        return x >= left() && x < left() + LEFT && y >= top() + FIRST_Y && y < top() + GLASS_BOTTOM;
    }

    /** Clicks the colour in this place (the smoke test does). */
    public void pick(int cell) {
        draw(painted(design, paints, colour(cell)));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        setFocused(null);
        int colour = colourAt(x, y);
        SwordDesign.Part part = pictureAt(x, y);
        if (colour >= 0) {
            pick(colour);
        } else if (part != null) {
            draw(with(design, part));
        } else {
            dragging = overGlass(x, y);
            return dragging;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.0F));
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double byX, double byY) {
        if (dragging) {
            turned += (float) byX * 2.5F;
            return true;
        }
        return super.mouseDragged(x, y, button, byX, byY);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    // ---- What is drawn ----

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, top() + TITLE_Y - 6, left() + WIDE + 7, top() + DONE_TOP + BUTTON + 4);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, top() + TITLE_Y, WIDE / 2);
        // It turns until the mouse is on it.
        if (!overGlass(mouseX, mouseY) && !dragging) {
            turned += TURN * minecraft.getTimer().getRealtimeDeltaTicks();
        }
        int x = left(), high = top() + FIRST_Y, bottom = top() + GLASS_BOTTOM;
        graphics.fill(x, high, x + LEFT, bottom, FRAME);
        graphics.fillGradient(x + 1, high + 1, x + LEFT - 1, bottom - 1, 0xFF3C4660, 0xFF1C2030);
        glass(graphics, design, tab, x + 1, high + 1, x + LEFT - 1, bottom - 1, turned);
        int y = top() + (tab.equals(COLOUR) ? PALETTE_Y + ROWS * TALL + 4 : tab.equals(NAME) ? names(graphics) : headings(graphics, tab));
        if (tab.equals(COLOUR)) {
            colours(graphics, mouseX, mouseY);
        }
        pictures(graphics, mouseX, mouseY);
        SwordDesign.Part pointed = null;
        for (Map.Entry<SwordDesign.Part, Placed> each : parts.entrySet()) {
            Button button = each.getValue().button;
            if (button.visible && has(design, each.getKey())) {
                graphics.renderOutline(button.getX() - 1, button.getY() - 1, button.getWidth() + 2, BUTTON + 2, CHOSEN);
            }
            if (button.visible && each.getValue().rests && button.isHovered()) {
                pointed = each.getKey();
            }
        }
        List<SwordDesign.Part> tells = told(design, tab);
        boolean rests = !tells.isEmpty() && rests() > 0L;
        if (told != null) {
            lines(graphics, told, y, refused ? GOLD : GREEN);
        } else if (pointed != null) {
            lines(graphics, about(pointed), y, WHITE);
        } else if (rests && tells.size() > 1) {
            lines(graphics, words("rests", rests()), y, GOLD);
        } else {
            for (SwordDesign.Part each : tells) {
                y = lines(graphics, about(each), y, TEXT);
            }
            if (tells.size() < 2) {
                lines(graphics, rests ? words("rests", rests()) : help(tab), tells.isEmpty() ? y : y + 6, rests ? GOLD : TEXT);
            }
        }
    }

    private int names(GuiGraphics graphics) {
        heading(graphics, "name", FIRST_Y);
        if (call == null) {
            return FIRST_Y + 36;
        }
        heading(graphics, "call", FIRST_Y + 36);
        return FIRST_Y + 72;
    }

    final void heading(GuiGraphics graphics, String what, int y, Object... with) {
        PageLook.heading(graphics, font, words(what, with), left() + RIGHT_X, top() + y, RIGHT, WHITE);
    }

    /** Its name below the frame, in this colour, and a line of words under that. */
    final void caption(GuiGraphics graphics, String name, int colour, Component under, int x, int bottom) {
        PageLook.fitted(graphics, font, Component.literal(name), x - 1, bottom + 5, LEFT, 0xFF000000 | SwordScreen.bright(colour));
        PageLook.fitted(graphics, font, under, x - 1, bottom + 16, LEFT, TEXT);
    }

    /** What is made up, with each of the parts of this tab that are pictures. */
    private void pictures(GuiGraphics graphics, int mouseX, int mouseY) {
        SwordDesign.Part over = pictureAt(mouseX, mouseY);
        SwordDesign.Part[] all = pictures(tab);
        for (int each = 0; each < all.length; each++) {
            int x = left() + RIGHT_X + each % 4 * (CELL_WIDE + GAP), y = top() + FIRST_Y + 11 + each / 4 * (CELL_HIGH + GAP);
            graphics.fill(x, y, x + CELL_WIDE, y + CELL_HIGH, all[each] == over ? OVER : FRAME);
            graphics.fill(x + 1, y + 1, x + CELL_WIDE - 1, y + CELL_HIGH - 1, CELL);
            picture(graphics, with(design, all[each]), all[each], x, y);
            if (has(design, all[each])) {
                graphics.renderOutline(x - 1, y - 1, CELL_WIDE + 2, CELL_HIGH + 2, CHOSEN);
            }
        }
    }

    private void colours(GuiGraphics graphics, int mouseX, int mouseY) {
        int now = colourOf(design, paints), over = colourAt(mouseX, mouseY);
        for (int each = 0; each < COLUMNS * ROWS; each++) {
            int x = left() + RIGHT_X + each % COLUMNS * PITCH, y = top() + PALETTE_Y + each / COLUMNS * TALL;
            boolean chosen = colour(each) == now;
            graphics.fill(x, y, x + PITCH - 1, y + TALL - 1, chosen ? CHOSEN : each == over ? OVER : FRAME);
            int edge = chosen ? 2 : 1;
            graphics.fill(x + edge, y + edge, x + PITCH - 1 - edge, y + TALL - 1 - edge, 0xFF000000 | colour(each));
        }
    }

    /** What a part of its power does. */
    private static Component about(SwordDesign.Part part) {
        return Component.translatable("screen.bleach.sword.about", Component.translatable(part.key()).withStyle(ChatFormatting.GOLD), Component.translatable(part.key() + ".desc"));
    }

    /** Words over as many lines as they need. Returns where the next would begin. */
    private int lines(GuiGraphics graphics, Component words, int y, int colour) {
        for (FormattedCharSequence line : font.split(words, RIGHT)) {
            graphics.drawString(font, line, left() + RIGHT_X, y, colour);
            y += LINE;
        }
        return y;
    }
}
