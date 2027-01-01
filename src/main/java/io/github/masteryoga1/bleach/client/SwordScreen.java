package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.zanpakuto.SwordColours;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.github.masteryoga1.bleach.zanpakuto.SwordOffer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * The page a player draws its own sword on, in the middle of a sitting in Jinzen: on the left the sword as it would be, on
 * the right its parts, a tab for each few of them. All of it is only on this page until the big button is pressed; the
 * server judges that, and answers with a page of the sitting. What is drawn is kept until the player leaves the world, should
 * the page close before that.
 */
public final class SwordScreen extends Screen {
    private static final int WIDE = 304, HIGH = 240, TITLE_Y = 8, TOP = 24, BOTTOM = 206, DONE_TOP = 212, BUTTON = 20;
    private static final int LEFT = 92, RIGHT_X = 100, RIGHT = WIDE - RIGHT_X;
    /** How wide the tabs are. */
    private static final int[] TAB_WIDE = {28, 34, 28, 34, 34, 36};
    private static final int FIRST_Y = TOP + BUTTON + 6, WORDS_Y = 168, LINE = 10;
    /** How many choices stand in a row, and the room between them. */
    private static final int GAP = 2;
    private static final int COLUMNS = 13, PITCH = 15, ROWS = 4, TALL = 21, PALETTE_Y = FIRST_Y + BUTTON + 6;
    private static final int BLADE_WIDE = 49, BLADE_HIGH = 32, GUARD_WIDE = 32, GUARD_HIGH = 24;
    /** Where the guard is on the icon of a sealed sword, in parts of the icon. */
    private static final float GUARD_X = 4.5F, GUARD_Y = 11.7F;
    private static final int WHITE = 0xFFFFFF, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, FRAME = 0xFF09090E, CELL = 0xFF3A4258, CHOSEN = 0xFFFFD27F, OVER = 0xFFFFFFFF;

    /** What was drawn in this world and not made yet. */
    @Nullable
    private static SwordDesign draft;

    private enum Tab {
        NAME, SHAPE, COLOUR, POWER, MOVES, BANKAI
    }

    /** What has a colour of its own. */
    private enum Painted {
        BLADE, POWER, HILT, METAL;

        private int of(SwordColours colours) {
            return switch (this) {
                case BLADE -> colours.blade();
                case POWER -> colours.power();
                case HILT -> colours.hilt();
                case METAL -> colours.metal();
            };
        }

        private SwordColours paint(SwordColours old, int colour) {
            return new SwordColours(this == BLADE ? colour : old.blade(), this == POWER ? colour : old.power(),
                    this == HILT ? colour : old.hilt(), this == METAL ? colour : old.metal(), old.might());
        }
    }

    private final int session;
    /** The page of the sitting this was opened from, to go back to. */
    private final Screen sitting;
    private final RandomSource random = RandomSource.create();
    private final Map<Tab, Button> tabs = new EnumMap<>(Tab.class);
    private final Map<Painted, Button> painted = new EnumMap<>(Painted.class);
    /** The button of each part that has one. */
    private final Map<SwordDesign.Part, Button> parts = new LinkedHashMap<>();
    private SwordOffer offer;
    /** The world's time from which the sword may be changed in what it does. */
    private long restedAt;
    /** Whether the player has written a name or a call itself, which chance then leaves alone. */
    private boolean written;
    private SwordDesign design;
    private Tab tab = Tab.NAME;
    private Painted paints = Painted.BLADE;
    /** The part the words below are about, when the mouse is on none. */
    @Nullable
    private SwordDesign.Part about;
    private EditBox name, call, bankai;
    private Button make;
    /** What the sword looks like released and sealed, and the cells' small ones, made anew when the design changes. */
    private ItemStack released = ItemStack.EMPTY, sealed = ItemStack.EMPTY;
    private final Map<SwordDesign.Part, ItemStack> icons = new LinkedHashMap<>();

    public SwordScreen(int session, SwordOffer offer, long restedAt, Screen sitting) {
        super(Component.translatable("screen.bleach.sword"));
        this.session = session;
        this.offer = offer;
        this.restedAt = restedAt;
        this.sitting = sitting;
        written = draft != null || offer.made();
        design = draft != null ? draft : offer.made() ? offer.design() : SwordDesign.random(random);
        drawn();
    }

    /** The player leaves this world: what it drew there is no matter of another's. */
    static void forget() {
        draft = null;
    }

    public int session() {
        return session;
    }

    /** What the sword is as it is drawn now (the smoke test looks). */
    public SwordDesign design() {
        return design;
    }

    /** What the server says now: with why not, when it refused. */
    public void update(SwordOffer fresh) {
        offer = fresh;
        restedAt = minecraft.level.getGameTime() + fresh.rests();
    }

    // ---- What is drawn on it ----

    /** Takes this for what the sword is to be (the smoke test does). */
    public void draw(SwordDesign other) {
        design = other;
        draft = other;
        offer = new SwordOffer(offer.design(), offer.made(), offer.awake(), offer.other(), offer.rests(), Optional.empty());
        drawn();
    }

    private void drawn() {
        released = OwnSwords.shown(design, true);
        sealed = OwnSwords.shown(design, false);
        icons.clear();
        for (SwordDesign.Shape shape : SwordDesign.Shape.values()) {
            icons.put(shape, OwnSwords.shown(design.with(shape), true));
        }
        for (SwordDesign.Guard guard : SwordDesign.Guard.values()) {
            icons.put(guard, OwnSwords.shown(design.with(guard), false));
        }
    }

    private void choose(SwordDesign.Part part) {
        about = part;
        draw(kept(design.with(part)));
    }

    /**
     * What may be drawn of this now: a sword that rests goes on doing what it does, and its other powers are only told of. With
     * one of them on the page, not even a new name could be had before the rest is over.
     */
    private SwordDesign kept(SwordDesign other) {
        return offer.made() && offer.awake() && rests() > 0 ? other.doing(offer.design()) : other;
    }

    /** A whole new sword by chance, but for names the player has written itself. */
    private void surprise() {
        SwordDesign any = kept(SwordDesign.random(random));
        if (written) {
            draw(any.called(design.name(), design.call(), design.bankai()));
            return;
        }
        // Each box tells of its new words as if they were written.
        name.setValue(any.name());
        call.setValue(any.call());
        bankai.setValue(any.bankai());
        written = false;
        draw(any);
    }

    /** Ticks until the sword may be changed in what it does. */
    private int rests() {
        return (int) Math.max(0L, restedAt - minecraft.level.getGameTime());
    }

    /** Whether the big button does something: not for what is there already, nor for more than a resting sword may be. */
    private boolean mayMake() {
        boolean same = offer.made() && offer.awake();
        return !(same && offer.design().equals(design)) && (!offer.made() || rests() == 0 || same && offer.design().fightsAs(design));
    }

    /** Presses the big button (the smoke test does). */
    public void make() {
        if (mayMake()) {
            BleachNetwork.requestSword(session, SwordOffer.Act.MAKE, design);
            draft = null;
        }
    }

    // ---- The buttons ----

    private int left() {
        return (width - WIDE) / 2;
    }

    private int top() {
        return Math.max(0, (height - HIGH) / 2);
    }

    @Override
    protected void init() {
        design = kept(design); // What was drawn in an earlier sitting may be of another power.
        plate(CommonComponents.GUI_BACK, 0, DONE_TOP, LEFT, this::back);
        make = plate(Component.translatable("screen.bleach.sword.make" + (!offer.made() ? "" : offer.awake() ? ".change" : ".wake")), RIGHT_X, DONE_TOP, RIGHT, this::make);
        plate(Component.translatable("screen.bleach.sword.surprise"), 0, BOTTOM - BUTTON, LEFT, this::surprise);
        int x = RIGHT_X;
        for (Tab each : Tab.values()) {
            tabs.put(each, plate(word("tab", each), x, TOP, TAB_WIDE[each.ordinal()], () -> open(each)));
            x += TAB_WIDE[each.ordinal()] + GAP;
        }
        x = RIGHT_X;
        int wide = (RIGHT - 3 * GAP) / 4;
        for (Painted each : Painted.values()) {
            painted.put(each, plate(word("paint", each), x, FIRST_Y, wide, () -> {
                paints = each;
                buttons();
            }));
            x += wide + GAP;
        }
        parts.clear();
        int second = FIRST_Y + 12 + 2 * (BUTTON + GAP) + 4;
        row(SwordDesign.Element.values(), 4, FIRST_Y + 11);
        row(SwordDesign.Feel.values(), 2, second + 11);
        row(SwordDesign.First.values(), 3, FIRST_Y + 11);
        row(SwordDesign.Second.values(), 3, second + 11);
        row(SwordDesign.Might.values(), 3, FIRST_Y + 11);
        name = box("name", FIRST_Y + 11, name, design.name());
        call = box("call", FIRST_Y + 47, call, design.call());
        bankai = box("bankai", FIRST_Y + 83, bankai, design.bankai());
        name.setResponder(words -> {
            written = true;
            SwordDesign now = design.named(words);
            if (!now.bankai().equals(design.bankai())) {
                bankai.setValue(now.bankai()); // The great name goes along with the small one.
            }
            draw(now);
        });
        bankai.setResponder(words -> {
            written = true;
            draw(design.called(design.name(), design.call(), words));
        });
        call.setResponder(words -> {
            written = true;
            draw(design.called(design.name(), words, design.bankai()));
        });
        buttons();
    }

    private static Component word(String what, Enum<?> each) {
        return Component.translatable("screen.bleach.sword." + what + "." + each.name().toLowerCase(Locale.ROOT));
    }

    private Button plate(Component text, int x, int y, int wide, Runnable press) {
        return addRenderableWidget(Button.builder(text, button -> press.run()).bounds(left() + x, top() + y, wide, BUTTON).build(PageLook.Plate::new));
    }

    /** A button for each of these, so many in a row. */
    private void row(SwordDesign.Part[] all, int columns, int y) {
        int wide = (RIGHT - (columns - 1) * GAP) / columns;
        for (int each = 0; each < all.length; each++) {
            SwordDesign.Part part = all[each];
            parts.put(part, plate(Component.translatable(part.key()), RIGHT_X + each % columns * (wide + GAP), y + each / columns * (BUTTON + GAP), wide, () -> choose(part)));
        }
    }

    /** A box to write in, with what was in it before a window of another size. */
    private EditBox box(String what, int y, @Nullable EditBox old, String first) {
        EditBox box = addRenderableWidget(new EditBox(font, left() + RIGHT_X + 1, top() + y, RIGHT - 2, 18, Component.translatable("screen.bleach.sword." + what)));
        box.setMaxLength(SwordNames.LONGEST);
        box.setFilter(words -> words.chars().allMatch(sign -> SwordNames.may((char) sign)));
        box.setValue(old == null ? first : old.getValue());
        return box;
    }

    /** Whoever is writing goes on writing in a window of another size. */
    @Override
    protected void repositionElements() {
        int writes = name == null ? -1 : Arrays.asList(name, call, bankai).indexOf(getFocused()); // Nobody writes, mostly, and that is null.
        super.repositionElements();
        if (writes >= 0) {
            setFocused(List.of(name, call, bankai).get(writes));
        }
    }

    private void open(Tab other) {
        tab = other;
        about = null;
        setFocused(null);
        buttons();
    }

    /** Opens the tab at this place (the smoke test does). */
    public void open(int which) {
        open(Tab.values()[which]);
    }

    private void buttons() {
        tabs.forEach((each, button) -> button.active = each != tab);
        painted.forEach((each, button) -> {
            button.visible = tab == Tab.COLOUR;
            button.active = each != paints;
        });
        parts.forEach((part, button) -> button.visible = tab == (part instanceof SwordDesign.Element || part instanceof SwordDesign.Feel ? Tab.POWER
                : part instanceof SwordDesign.Might ? Tab.BANKAI : Tab.MOVES));
        name.visible = call.visible = bankai.visible = tab == Tab.NAME;
        make.active = mayMake();
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null || !minecraft.player.isUsingItem()) {
            // The sitting is over, as when the soul is struck. What was drawn is kept for the next.
            super.onClose();
            return;
        }
        buttons();
    }

    /** Back to the sitting, which goes on. */
    private void back() {
        minecraft.setScreen(sitting);
    }

    @Override
    public void onClose() {
        back();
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

    private int colourAt(double x, double y) {
        int column = Mth.floor((x - left() - RIGHT_X) / PITCH), row = Mth.floor((y - top() - PALETTE_Y) / TALL);
        return tab != Tab.COLOUR || column < 0 || column >= COLUMNS || row < 0 || row >= ROWS ? -1 : row * COLUMNS + column;
    }

    /** What a cell of the colours is filled with: the first is plain white. */
    private static int colour(int cell) {
        return cell == 0 ? WHITE : ClosetScreen.COLOURS[cell];
    }

    /** The blade or guard whose picture is here, or null. */
    @Nullable
    private SwordDesign.Part pictureAt(double x, double y) {
        if (tab != Tab.SHAPE) {
            return null;
        }
        double over = x - left() - RIGHT_X, blades = y - top() - bladesY(), guards = y - top() - guardsY();
        int blade = Mth.floor(over / (BLADE_WIDE + GAP)), guard = Mth.floor(over / (GUARD_WIDE + GAP));
        if (blades >= 0 && blades < 2 * (BLADE_HIGH + GAP) && blade >= 0 && blade < 4) {
            return SwordDesign.Shape.values()[Mth.floor(blades / (BLADE_HIGH + GAP)) * 4 + blade];
        }
        return guards >= 0 && guards < GUARD_HIGH && guard >= 0 && guard < SwordDesign.Guard.values().length ? SwordDesign.Guard.values()[guard] : null;
    }

    private static int bladesY() {
        return FIRST_Y + 11;
    }

    private static int guardsY() {
        return bladesY() + 2 * (BLADE_HIGH + GAP) + 12;
    }

    /** Clicks the colour in this place (the smoke test does). */
    public void pick(int cell) {
        draw(design.in(paints.paint(design.colours(), colour(cell))));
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
            choose(part);
        } else {
            return false;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.0F));
        return true;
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
        sword(graphics);
        switch (tab) {
            case NAME -> {
                heading(graphics, "name", FIRST_Y);
                heading(graphics, "call", FIRST_Y + 36);
                heading(graphics, "bankai", FIRST_Y + 72);
            }
            case SHAPE -> pictures(graphics, mouseX, mouseY);
            case COLOUR -> colours(graphics, mouseX, mouseY);
            case POWER -> {
                heading(graphics, "element", FIRST_Y);
                heading(graphics, "feel", parts.get(SwordDesign.Feel.EVEN).getY() - top() - 11);
            }
            case MOVES -> {
                Component key = ZanpakutoKeys.TECHNIQUE.getTranslatedKeyMessage();
                heading(graphics, Component.translatable("screen.bleach.sword.first", key), FIRST_Y);
                heading(graphics, Component.translatable("screen.bleach.sword.second", minecraft.options.keyShift.getTranslatedKeyMessage(), key),
                        parts.get(SwordDesign.Second.WALL).getY() - top() - 11);
            }
            case BANKAI -> {
                heading(graphics, "might", FIRST_Y);
                int y = FIRST_Y + 11 + 2 * (BUTTON + GAP) + 4;
                heading(graphics, "great", y);
                lines(graphics, Component.translatable("screen.bleach.sword.great.desc", Component.translatable("bankai_art.bleach.dairin"),
                        Component.translatable("bankai_art.bleach.tenchu")), top() + y + 12, TEXT);
            }
        }
        for (Map.Entry<SwordDesign.Part, Button> each : parts.entrySet()) {
            Button button = each.getValue();
            if (button.visible && design.has(each.getKey())) {
                outline(graphics, button.getX() - 1, button.getY() - 1, button.getWidth() + 2, BUTTON + 2);
            }
        }
        words(graphics, mouseX, mouseY);
    }

    private void heading(GuiGraphics graphics, String what, int y) {
        heading(graphics, Component.translatable("screen.bleach.sword." + what), y);
    }

    private void heading(GuiGraphics graphics, Component words, int y) {
        PageLook.heading(graphics, font, words, left() + RIGHT_X, top() + y, RIGHT, WHITE);
    }

    /** The sword as it would be: large, once its name is called, and small, as it is carried. */
    private void sword(GuiGraphics graphics) {
        int x = left(), y = top() + TOP;
        graphics.fill(x, y, x + LEFT, y + LEFT, FRAME);
        graphics.fillGradient(x + 1, y + 1, x + LEFT - 1, y + LEFT - 1, 0xFF3C4660, 0xFF1C2030);
        item(graphics, released, x + 6, y + 6, 5.0F);
        boolean great = tab == Tab.BANKAI;
        PageLook.fitted(graphics, font, Component.literal(great ? design.bankai() : design.name()), x, y + LEFT + 4, LEFT, 0xFF000000 | bright(design.power()));
        PageLook.fitted(graphics, font, great ? Component.translatable("screen.bleach.sword.great.called")
                : Component.translatable("screen.bleach.sword.calls", design.call()), x, y + LEFT + 15, LEFT, TEXT);
        int small = y + LEFT + 29;
        graphics.fill(x, small, x + 34, small + 34, FRAME);
        graphics.fillGradient(x + 1, small + 1, x + 33, small + 33, 0xFF3C4660, 0xFF1C2030);
        item(graphics, sealed, x + 1, small + 1, 2.0F);
        int line = small + 3;
        for (FormattedCharSequence words : font.split(Component.translatable("screen.bleach.sword.before"), LEFT - 38)) {
            graphics.drawString(font, words, x + 38, line, TEXT);
            line += LINE;
        }
    }

    /** A colour that can be read on the dark page. */
    private static int bright(int colour) {
        int most = Math.max(colour >> 16 & 0xFF, Math.max(colour >> 8 & 0xFF, colour & 0xFF));
        if (most >= 0xA0) {
            return colour;
        }
        int more = 0xA0 - most;
        return (colour >> 16 & 0xFF) + more << 16 | (colour >> 8 & 0xFF) + more << 8 | (colour & 0xFF) + more;
    }

    private static void item(GuiGraphics graphics, ItemStack stack, float x, float y, float scale) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    /** The blades and the guards, each on this sword in its colours. */
    private void pictures(GuiGraphics graphics, int mouseX, int mouseY) {
        heading(graphics, "shape", FIRST_Y);
        heading(graphics, "guard", guardsY() - 11);
        SwordDesign.Part over = pictureAt(mouseX, mouseY);
        icons.forEach((part, icon) -> {
            boolean blade = part instanceof SwordDesign.Shape;
            int each = ((Enum<?>) part).ordinal(), wide = blade ? BLADE_WIDE : GUARD_WIDE, high = blade ? BLADE_HIGH : GUARD_HIGH;
            int x = left() + RIGHT_X + (blade ? each % 4 : each) * (wide + GAP), y = top() + (blade ? bladesY() + each / 4 * (BLADE_HIGH + GAP) : guardsY());
            graphics.fill(x, y, x + wide, y + high, part == over ? OVER : FRAME);
            graphics.fill(x + 1, y + 1, x + wide - 1, y + high - 1, CELL);
            graphics.enableScissor(x + 1, y + 1, x + wide - 1, y + high - 1);
            if (blade) {
                item(graphics, icon, x + wide / 2.0F - 14.4F, y + high / 2.0F - 14.4F, 1.8F);
            } else {
                item(graphics, icon, x + wide / 2.0F - GUARD_X * 2.5F, y + high / 2.0F - GUARD_Y * 2.5F, 2.5F);
            }
            graphics.disableScissor();
            if (design.has(part)) {
                outline(graphics, x - 1, y - 1, wide + 2, high + 2);
            }
        });
    }

    private void colours(GuiGraphics graphics, int mouseX, int mouseY) {
        int now = paints.of(design.colours()), over = colourAt(mouseX, mouseY);
        for (int each = 0; each < COLUMNS * ROWS; each++) {
            int x = left() + RIGHT_X + each % COLUMNS * PITCH, y = top() + PALETTE_Y + each / COLUMNS * TALL;
            boolean chosen = colour(each) == now;
            graphics.fill(x, y, x + PITCH - 1, y + TALL - 1, chosen ? CHOSEN : each == over ? OVER : FRAME);
            int edge = chosen ? 2 : 1;
            graphics.fill(x + edge, y + edge, x + PITCH - 1 - edge, y + TALL - 1 - edge, 0xFF000000 | colour(each));
        }
    }

    private static void outline(GuiGraphics graphics, int x, int y, int wide, int high) {
        graphics.fill(x, y, x + wide, y + 1, CHOSEN);
        graphics.fill(x, y + high - 1, x + wide, y + high, CHOSEN);
        graphics.fill(x, y, x + 1, y + high, CHOSEN);
        graphics.fill(x + wide - 1, y, x + wide, y + high, CHOSEN);
    }

    /** Under the choices, what the one the mouse is on does, or the last one clicked; or what the tab is for. */
    private void words(GuiGraphics graphics, int mouseX, int mouseY) {
        SwordDesign.Part part = pictureAt(mouseX, mouseY);
        for (Map.Entry<SwordDesign.Part, Button> each : parts.entrySet()) {
            if (each.getValue().visible && each.getValue().isMouseOver(mouseX, mouseY)) {
                part = each.getKey();
            }
        }
        part = part == null ? about : part;
        int y = top() + WORDS_Y;
        if (offer.told().isPresent()) {
            lines(graphics, offer.told().get(), y, GOLD);
            return;
        }
        boolean shut = rests() > 0 && (!offer.awake() || !offer.design().fightsAs(design) || tab == Tab.POWER || tab == Tab.MOVES || tab == Tab.BANKAI);
        if (shut) {
            y = lines(graphics, Component.translatable("screen.bleach.sword.rests" + (offer.awake() ? "" : ".asleep"), (rests() + 1199) / 1200), y, GOLD);
        }
        if (part == null) {
            if (!shut) {
                lines(graphics, word("help", tab), y, TEXT);
            }
            return;
        }
        y = lines(graphics, Component.translatable("screen.bleach.sword.about", Component.translatable(part.key()), Component.translatable(part.key() + ".desc")), y, TEXT);
        if (part instanceof SwordDesign.Move move && !shut) {
            lines(graphics, Component.translatable("screen.bleach.sword.costs", Math.round(move.cost() * 100.0F), seconds(move.rest())), y, 0xFF9CC8F0);
        }
    }

    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? Integer.toString(ticks / 20) : String.format(Locale.ROOT, "%.1f", ticks / 20.0F);
    }

    /** Words over as many lines as they need. Returns where they end. */
    private int lines(GuiGraphics graphics, Component words, int y, int colour) {
        for (FormattedCharSequence line : font.split(words, RIGHT)) {
            graphics.drawString(font, line, left() + RIGHT_X, y, colour);
            y += LINE;
        }
        return y;
    }
}
