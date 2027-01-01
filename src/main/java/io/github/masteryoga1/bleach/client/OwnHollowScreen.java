package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.MenosBody;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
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
 * The page a player makes up its own Hollow on: on the left that Hollow as it would stand there, turning, on the right its parts,
 * a tab for each few of them. All of it is only on this page until the big button is pressed; the server judges that
 * ({@link OwnHollows}) and answers. What was made up is kept until the player leaves the world, should the page close before that.
 */
public final class OwnHollowScreen extends Screen {
    private static final int WIDE = 304, HIGH = 240, TITLE_Y = 8, TOP = 24, BOTTOM = 206, DONE_TOP = 212, BUTTON = 20, GAP = 2, OLD = 50;
    private static final int LEFT = 92, RIGHT_X = 100, RIGHT = WIDE - RIGHT_X, FIRST_Y = TOP + BUTTON + 6, GLASS_BOTTOM = FIRST_Y + 110, LINE = 10;
    private static final int COLUMNS = 13, PITCH = 15, ROWS = 4, TALL = 21, PALETTE_Y = FIRST_Y + BUTTON + 6, MOVES_Y = FIRST_Y + 11 + 2 * (BUTTON + GAP) + 2;
    /** A face among the pictures, and the cell it stands in. */
    private static final int FACE_WIDE = 36, FACE_HIGH = 28, CELL_WIDE = 49, CELL_HIGH = 30;
    private static final int WHITE = 0xFFFFFF, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0xA0E090, FRAME = 0xFF09090E, CELL = 0xFF3A4258, CHOSEN = 0xFFFFD27F,
            OVER = 0xFFFFFFFF;
    /** How fast what is made up turns, in degrees a tick. */
    private static final float TURN = 1.6F;

    /** What was made up in this world and is not the soul's yet. */
    @Nullable
    private static HollowDesign draft;

    private enum Tab {
        NAME, MASK, SKIN, BACK, REST, COLOUR, POWER, CERO
    }

    /** What has a colour of its own. */
    private enum Painted {
        BONE, MARK, HIDE, POWER;

        private int of(HollowDesign.Look look) {
            return switch (this) {
                case BONE -> look.bone();
                case MARK -> look.mark();
                case HIDE -> look.hide();
                case POWER -> look.power();
            };
        }

        private HollowDesign paint(HollowDesign old, int colour) {
            HollowDesign.Look look = old.look();
            return old.in(this == BONE ? colour : look.bone(), this == MARK ? colour : look.mark(), this == HIDE ? colour : look.hide(),
                    this == POWER ? colour : look.power());
        }
    }

    private final Screen parent;
    private final RandomSource random = RandomSource.create();
    private final Map<Tab, Button> tabs = new EnumMap<>(Tab.class);
    private final Map<Painted, Button> painted = new EnumMap<>(Painted.class);
    /** The button of each part that has one; the masks and what is painted on them are pictures. */
    private final Map<SwordDesign.Part, Button> parts = new LinkedHashMap<>();
    /** Whether the player has written a name or a call itself, which chance then leaves alone. */
    private boolean written;
    private HollowDesign design;
    private Tab tab = Tab.NAME;
    private Painted paints = Painted.BONE;
    /** What the server said last, until something else is chosen, and whether it was no. */
    @Nullable
    private Component told;
    private boolean refused;
    private EditBox name, call;
    private Button make;
    private float turned = -25.0F;
    private boolean dragging;

    public OwnHollowScreen(Screen parent) {
        super(Component.translatable("screen.bleach.own_hollow"));
        this.parent = parent;
        Optional<HollowDesign> own = soul().flatMap(soul -> soul.hollow().design());
        written = draft != null || own.isPresent();
        design = kept(draft != null ? draft : own.orElseGet(() -> HollowDesign.random(random)));
    }

    /** Whether this soul has a Hollow to make up. */
    public static boolean offered(SoulData data) {
        return OwnHollows.has(data);
    }

    /** The player leaves this world: what it made up there is no matter of another's. */
    static void forget() {
        draft = null;
    }

    private static Optional<SoulData> soul() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? Optional.empty() : Optional.of(player.getData(SoulAttachments.SOUL));
    }

    /** What the Hollow is as it is made up now (the smoke test looks). */
    public HollowDesign design() {
        return design;
    }

    /** What the server says to it: why not, or nothing when it is done, whether the Hollow is made or looks as it did at first. */
    public void answer(Optional<Component> no, boolean made) {
        draft = no.isPresent() || !made ? design : null;
        rebuildWidgets(); // There is an old look to go back to now, or none.
        refused = no.isPresent();
        told = no.orElseGet(() -> made ? Component.translatable("screen.bleach.own_hollow.done" + (MenosBody.isGiant(minecraft.player) ? ".gillian" : ""), design.name()) : Component.translatable("screen.bleach.own_hollow.undone"));
    }

    /** Takes this for what the Hollow is to be (the smoke test does). */
    public void draw(HollowDesign other) {
        design = kept(other);
        draft = design;
        told = null;
    }

    /** Whole minutes until what it does may be another, or 0. */
    private static long rests() {
        return soul().map(soul -> (OwnHollows.rests(soul, Minecraft.getInstance().level.getGameTime()) + 1199L) / 1200L).orElse(0L);
    }

    /** This one, but for what it does while that may not change yet. */
    private static HollowDesign kept(HollowDesign other) {
        return rests() <= 0L ? other : soul().flatMap(soul -> soul.hollow().powers().own().arts()).map(other::doing).orElse(other);
    }

    /** A whole new Hollow by chance, but for names the player has written itself. */
    private void surprise() {
        HollowDesign any = HollowDesign.random(random);
        if (written) {
            draw(any.called(design.name(), design.call()));
            return;
        }
        // Each box tells of its new words as if they were written.
        name.setValue(any.name());
        call.setValue(any.call());
        written = false;
        draw(any);
    }

    private boolean mayMake() {
        return soul().filter(OwnHollows::has).map(soul -> !soul.hollow().design().equals(Optional.of(design))).orElse(false);
    }

    /** Presses the big button (the smoke test does). */
    public void make() {
        if (mayMake()) {
            BleachNetwork.requestOwnHollow(Optional.of(design));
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
        boolean made = soul().flatMap(soul -> soul.hollow().design()).isPresent();
        plate(CommonComponents.GUI_BACK, 0, DONE_TOP, made ? LEFT - OLD - GAP : LEFT, this::onClose);
        if (made) {
            plate(Component.translatable("screen.bleach.own_hollow.old"), LEFT - OLD, DONE_TOP, OLD, () -> BleachNetwork.requestOwnHollow(Optional.empty()));
        }
        make = plate(Component.translatable("screen.bleach.own_hollow.make" + (made ? ".change" : "")), RIGHT_X, DONE_TOP, RIGHT, this::make);
        plate(Component.translatable("screen.bleach.own_hollow.surprise"), 0, BOTTOM - BUTTON, LEFT, this::surprise);
        int wide = (WIDE - (Tab.values().length - 1) * GAP) / Tab.values().length;
        for (Tab each : Tab.values()) {
            tabs.put(each, plate(word("tab", each), each.ordinal() * (wide + GAP), TOP, wide, () -> open(each)));
        }
        wide = (RIGHT - 3 * GAP) / 4;
        for (Painted each : Painted.values()) {
            painted.put(each, plate(word("paint", each), RIGHT_X + each.ordinal() * (wide + GAP), FIRST_Y, wide, () -> {
                paints = each;
                buttons();
            }));
        }
        parts.clear();
        row(HollowDesign.Horns.values(), 4, belowPictures());
        row(HollowDesign.Hide.values(), 3, belowPictures());
        row(HollowDesign.Back.values(), 3, FIRST_Y + 11);
        row(HollowDesign.Rest.values(), 3, FIRST_Y + 11);
        row(HollowDesign.Hole.values(), 3, FIRST_Y + 11 + 2 * (BUTTON + GAP) + 15);
        row(SwordDesign.Element.values(), 4, FIRST_Y + 11);
        row(HollowDesign.Move.values(), 3, MOVES_Y + 11);
        row(HollowDesign.Cero.values(), 3, FIRST_Y + 11);
        name = box("name", FIRST_Y + 11, name, design.name());
        call = box("call", FIRST_Y + 47, call, design.call());
        name.setResponder(words -> {
            written = true;
            draw(design.called(words, design.call()));
        });
        call.setResponder(words -> {
            written = true;
            draw(design.called(design.name(), words));
        });
        buttons();
    }

    private static Component word(String what, Enum<?> each) {
        return Component.translatable("screen.bleach.own_hollow." + what + "." + each.name().toLowerCase(Locale.ROOT));
    }

    private Button plate(Component text, int x, int y, int wide, Runnable press) {
        return addRenderableWidget(Button.builder(text, button -> press.run()).bounds(left() + x, top() + y, wide, BUTTON).build(PageLook.Plate::new));
    }

    /** A button for each of these, so many in a row. */
    private void row(SwordDesign.Part[] all, int columns, int y) {
        int wide = (RIGHT - (columns - 1) * GAP) / columns;
        for (int each = 0; each < all.length; each++) {
            SwordDesign.Part part = all[each];
            parts.put(part, plate(Component.translatable(part.key()), RIGHT_X + each % columns * (wide + GAP), y + each / columns * (BUTTON + GAP), wide,
                    () -> draw(design.with(part))));
        }
    }

    /** A box to write in, with what was in it before a window of another size. */
    private EditBox box(String what, int y, @Nullable EditBox old, String first) {
        EditBox box = addRenderableWidget(new EditBox(font, left() + RIGHT_X + 1, top() + y, RIGHT - 2, 18, Component.translatable("screen.bleach.own_hollow." + what)));
        box.setMaxLength(SwordNames.LONGEST);
        box.setFilter(words -> words.chars().allMatch(sign -> SwordNames.may((char) sign)));
        box.setValue(old == null ? first : old.getValue());
        return box;
    }

    /** Whoever is writing goes on writing in a window of another size. */
    @Override
    protected void repositionElements() {
        int writes = name == null ? -1 : Arrays.asList(name, call).indexOf(getFocused()); // Nobody writes, mostly, and that is null.
        super.repositionElements();
        if (writes >= 0) {
            setFocused(List.of(name, call).get(writes));
        }
    }

    private void open(Tab other) {
        tab = other;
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
        boolean rests = rests() > 0L;
        parts.forEach((part, button) -> {
            Tab on = switch (part) {
                case HollowDesign.Horns horns -> Tab.MASK;
                case HollowDesign.Hide hide -> Tab.SKIN;
                case HollowDesign.Back back -> Tab.BACK;
                case SwordDesign.Element element -> Tab.POWER;
                case HollowDesign.Move move -> Tab.POWER;
                case HollowDesign.Cero cero -> Tab.CERO;
                default -> Tab.REST;
            };
            button.visible = tab == on;
            button.active = !rests || on != Tab.POWER && on != Tab.CERO || design.has(part);
        });
        name.visible = call.visible = tab == Tab.NAME;
        make.active = mayMake();
    }

    @Override
    public void tick() {
        if (soul().filter(OwnHollows::has).isEmpty()) {
            onClose(); // It has no Hollow any more.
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

    private static int belowPictures() {
        return FIRST_Y + 11 + 2 * (CELL_HIGH + GAP) + 11;
    }

    private int colourAt(double x, double y) {
        int column = Mth.floor((x - left() - RIGHT_X) / PITCH), row = Mth.floor((y - top() - PALETTE_Y) / TALL);
        return tab != Tab.COLOUR || column < 0 || column >= COLUMNS || row < 0 || row >= ROWS ? -1 : row * COLUMNS + column;
    }

    /** What a cell of the colours is filled with: the first is plain white. */
    private static int colour(int cell) {
        return cell == 0 ? WHITE : ClosetScreen.COLOURS[cell];
    }

    /** What the pictures of this tab are of: none, for most. */
    private HollowDesign.Part[] pictures() {
        return tab == Tab.MASK ? HollowDesign.Mask.values() : tab == Tab.SKIN ? HollowDesign.Marks.values() : new HollowDesign.Part[0];
    }

    /** The part whose picture is here, or null. */
    @Nullable
    private HollowDesign.Part pictureAt(double x, double y) {
        int column = Mth.floor((x - left() - RIGHT_X) / (CELL_WIDE + GAP)), row = Mth.floor((y - top() - FIRST_Y - 11) / (CELL_HIGH + GAP));
        HollowDesign.Part[] all = pictures();
        return column >= 0 && column < 4 && row >= 0 && row * 4 + column < all.length ? all[row * 4 + column] : null;
    }

    private boolean overGlass(double x, double y) {
        return x >= left() && x < left() + LEFT && y >= top() + FIRST_Y && y < top() + GLASS_BOTTOM;
    }

    /** Clicks the colour in this place (the smoke test does). */
    public void pick(int cell) {
        draw(paints.paint(design, colour(cell)));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        setFocused(null);
        int colour = colourAt(x, y);
        HollowDesign.Part part = pictureAt(x, y);
        if (colour >= 0) {
            pick(colour);
        } else if (part != null) {
            draw(design.with(part));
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
        glass(graphics, overGlass(mouseX, mouseY));
        int words = switch (tab) {
            case NAME -> {
                heading(graphics, "name", FIRST_Y);
                heading(graphics, "call", FIRST_Y + 36);
                yield FIRST_Y + 72;
            }
            case MASK -> {
                heading(graphics, "mask", FIRST_Y);
                heading(graphics, "horns", belowPictures() - 11);
                yield belowPictures() + 2 * (BUTTON + GAP) + 2;
            }
            case SKIN -> {
                heading(graphics, "marks", FIRST_Y);
                heading(graphics, "hide", belowPictures() - 11);
                yield belowPictures() + 2 * (BUTTON + GAP) + 2;
            }
            case BACK -> {
                heading(graphics, "back", FIRST_Y);
                yield FIRST_Y + 11 + 2 * (BUTTON + GAP) + 6;
            }
            case REST -> {
                heading(graphics, "rest", FIRST_Y);
                heading(graphics, "hole", FIRST_Y + 11 + 2 * (BUTTON + GAP) + 4);
                yield FIRST_Y + 11 + 3 * (BUTTON + GAP) + 21;
            }
            case COLOUR -> {
                colours(graphics, mouseX, mouseY);
                yield PALETTE_Y + ROWS * TALL + 4;
            }
            case POWER -> {
                heading(graphics, "element", FIRST_Y);
                heading(graphics, "move", MOVES_Y);
                yield MOVES_Y + 11 + 2 * (BUTTON + GAP) + 2;
            }
            case CERO -> {
                heading(graphics, "cero", FIRST_Y);
                yield FIRST_Y + 11 + 2 * (BUTTON + GAP) + 6;
            }
        };
        faces(graphics, mouseX, mouseY);
        for (Map.Entry<SwordDesign.Part, Button> each : parts.entrySet()) {
            Button button = each.getValue();
            if (button.visible && design.has(each.getKey())) {
                graphics.renderOutline(button.getX() - 1, button.getY() - 1, button.getWidth() + 2, BUTTON + 2, CHOSEN);
            }
        }
        int y = top() + words;
        SwordDesign.Part pointed = parts.entrySet().stream().filter(each -> each.getValue().visible && each.getValue().isHovered()).map(Map.Entry::getKey)
                .findFirst().orElse(null);
        Component rests = Component.translatable("screen.bleach.own_hollow.rests", rests());
        if (told != null) {
            lines(graphics, told, y, refused ? GOLD : GREEN);
        } else if (tab != Tab.POWER && tab != Tab.CERO) {
            lines(graphics, help(), y, TEXT);
        } else if (pointed != null) {
            lines(graphics, about(pointed), y, WHITE);
        } else if (tab == Tab.POWER && rests() > 0L) {
            lines(graphics, rests, y, GOLD);
        } else if (tab == Tab.POWER) {
            lines(graphics, about(design.arts().move()), lines(graphics, about(design.arts().element()), y, TEXT), TEXT);
        } else {
            y = lines(graphics, about(design.arts().cero()), y, TEXT) + 6;
            lines(graphics, rests() > 0L ? rests : help(), y, rests() > 0L ? GOLD : TEXT);
        }
    }

    /** What this tab is for; a Visored, whose body stays its own, is told what of it is not for its like. */
    private Component help() {
        boolean body = tab == Tab.SKIN || tab == Tab.BACK || tab == Tab.REST;
        return body && soul().filter(VisoredLogic::isVisored).isPresent() ? Component.translatable("screen.bleach.own_hollow.help.visored") : word("help", tab);
    }

    private void heading(GuiGraphics graphics, String what, int y) {
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.own_hollow." + what), left() + RIGHT_X, top() + y, RIGHT, WHITE);
    }

    /** The Hollow as it would stand there; on the tab for that, as an Arrancar that has sealed it. It turns until the mouse is on it. */
    private void glass(GuiGraphics graphics, boolean held) {
        int x = left(), y = top() + FIRST_Y, bottom = top() + GLASS_BOTTOM;
        if (!held && !dragging) {
            turned += TURN * minecraft.getTimer().getRealtimeDeltaTicks();
        }
        graphics.fill(x, y, x + LEFT, bottom, FRAME);
        graphics.fillGradient(x + 1, y + 1, x + LEFT - 1, bottom - 1, 0xFF3C4660, 0xFF1C2030);
        ClientSouls.shownAs(SoulAppearance.with(tab == Tab.REST ? SoulState.ARRANCAR : SoulState.HOLLOW, design.look()), () ->
                ClosetScreen.stand(graphics, minecraft.player, x + 1, y + 1, x + LEFT - 1, bottom - 1, turned, 1.44F));
        PageLook.fitted(graphics, font, Component.literal(design.name()), x, bottom + 4, LEFT, 0xFF000000 | SwordScreen.bright(design.look().power()));
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.own_hollow.calls", design.call()), x, bottom + 15, LEFT, TEXT);
    }

    /** The masks, or this Hollow's own with each thing that may be painted on it. */
    private void faces(GuiGraphics graphics, int mouseX, int mouseY) {
        HollowDesign.Part over = pictureAt(mouseX, mouseY);
        HollowDesign.Part[] all = pictures();
        for (int each = 0; each < all.length; each++) {
            int x = left() + RIGHT_X + each % 4 * (CELL_WIDE + GAP), y = top() + FIRST_Y + 11 + each / 4 * (CELL_HIGH + GAP);
            graphics.fill(x, y, x + CELL_WIDE, y + CELL_HIGH, all[each] == over ? OVER : FRAME);
            graphics.fill(x + 1, y + 1, x + CELL_WIDE - 1, y + CELL_HIGH - 1, CELL);
            OwnHollowArt.face(graphics, design.with(all[each]).look(), x + (CELL_WIDE - FACE_WIDE) / 2, y + (CELL_HIGH - FACE_HIGH) / 2, FACE_WIDE, FACE_HIGH);
            if (design.has(all[each])) {
                graphics.renderOutline(x - 1, y - 1, CELL_WIDE + 2, CELL_HIGH + 2, CHOSEN);
            }
        }
    }

    private void colours(GuiGraphics graphics, int mouseX, int mouseY) {
        int now = paints.of(design.look()), over = colourAt(mouseX, mouseY);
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
