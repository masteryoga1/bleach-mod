package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.guide.FunBook;
import io.github.masteryoga1.bleach.guide.FunThing;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * The page of fun things, opened from the soul screen or the guide: all there is to do beside the big adventure down the left,
 * each with a picture and how far it is, and down the right the one last clicked: what it is, a button to its own page, and how
 * what it needs is crafted, drawn as it lies on the crafting table. The server says how each stands ({@link FunBook}) and is
 * asked again while the page is open.
 */
public final class FunScreen extends Screen {
    private static final int MAX_PANEL = 420, LEAST_LIST = 128, MOST_LIST = 180;
    private static final int TITLE_Y = 8, LIST_TOP = 24;
    private static final int ROW = 20, LINE = 10, GAP = 5;
    /** How far above the bottom the Back button's top edge is, as the soul screen's Done. */
    private static final int BACK_TOP = 28, BUTTON = 20;
    /** The crafting table: its slots' size, its three rows, and the room between it and what comes of it. */
    private static final int SLOT = 18, TABLE = 3 * SLOT, ARROW = 24, TURN = 14;
    /** How high the crafting table and the line over it are. */
    private static final int RECIPE = TABLE + TURN + 2;
    /** How often the page asks what has changed, in ticks, and how long one of several things a slot takes is shown, in ms. */
    private static final int ASK_TICKS = 40, CYCLE = 1000;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, NOTE = 0x8FD8FF;
    private static final int ROW_FILL = 0x38B0B0D0, HOVER_FILL = 0x40FFFFFF, CHOSEN_EDGE = 0xFFFFD27F, SLOT_EDGE = 0xFF6A6A78, SLOT_FILL = 0xFF26262E;

    @Nullable
    private final Screen parent;
    private List<FunBook.Row> rows = List.of();
    private FunThing chosen = FunThing.values()[0];
    /** The first row and the first line of the words shown, as the wheel has scrolled, and which of its recipes. */
    private int first, firstLine, recipe;
    private int ticks;
    @Nullable
    private Button open, earlier, later, more;
    /** What lies under the mouse on the crafting table, for its name to be shown last. */
    private ItemStack under = ItemStack.EMPTY;

    public FunScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.fun"));
        this.parent = parent;
    }

    /** What the server says the page holds now. */
    public void update(List<FunBook.Row> fresh) {
        boolean opens = rows.isEmpty();
        rows = fresh;
        if (!fresh.isEmpty() && (opens || row(chosen) == null)) {
            // The first one can do now: the page should not greet a new soul with what it has to wait for.
            choose(fresh.stream().filter(FunBook.Row::may).findFirst().orElse(fresh.getFirst()).thing());
        }
        buttons();
    }

    /** The rows the page shows (the smoke test reads them). */
    public List<FunBook.Row> rows() {
        return rows;
    }

    /** Shows this thing, as a click on its row does (the smoke test calls it). */
    public void choose(FunThing thing) {
        chosen = thing;
        firstLine = 0;
        recipe = 0;
        buttons();
    }

    /** The button to the chosen thing's own page, or null before the page is shown (the smoke test presses it). */
    @Nullable
    public Button openButton() {
        return open;
    }

    @Nullable
    private FunBook.Row row(FunThing thing) {
        return rows.stream().filter(row -> row.thing() == thing).findFirst().orElse(null);
    }

    /** The page of its own a thing has, or null. */
    @Nullable
    private Screen page(FunThing thing) {
        return switch (thing) {
            case STORY -> new StoryScreen(this);
            case MISSION -> new MissionScreen(this);
            case ARENA -> new ArenaScreen(this);
            case RACE -> new RaceScreen(this);
            case HIDE -> new HideScreen(this);
            case TOURNAMENT -> new TournamentScreen(this);
            case HUNT -> new HuntScreen(this);
            case PET -> new PetScreen(this);
            case RIDE -> new RideScreen(this);
            case SNOW -> new SnowScreen(this);
            case FISH -> new FishScreen(this);
            case EMOTE -> new EmoteScreen(this);
            case CAMERA -> new AlbumScreen(this);
            case HOLLOW -> new OwnHollowScreen(this);
            case BOW -> new OwnBowScreen(this);
            case FULLBRING -> new OwnFullbringScreen(this);
            case TROPHY -> new TrophyScreen(this);
            case FRIENDS -> new FriendsScreen(this);
            case SQUAD -> new SquadScreen(this);
            case SWORD, FESTIVAL, COOK, GARDEN, CLOSET, HOUSE -> null;
        };
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - BACK_TOP - 6;
    }

    /** The list's width, its scroll bar included. */
    private int listWidth() {
        return Mth.clamp(panelWidth() * 2 / 5, LEAST_LIST, MOST_LIST);
    }

    private int detailsLeft() {
        return left() + listWidth() + 10;
    }

    private int detailsWidth() {
        return left() + panelWidth() - detailsLeft();
    }

    /** How many rows are in sight. Where not all of them are, the last one's place is the button's that leads to the rest. */
    private int shownRows() {
        int fit = Math.max(2, (bottom() - LIST_TOP) / ROW);
        return rows.size() > fit ? fit - 1 : fit;
    }

    /** How many rows are still to come under those in sight. */
    private int below() {
        return Math.max(0, rows.size() - first - shownRows());
    }

    /** Scrolls the list to this row, as far as it goes, and says on the button how many more there are, or that it leads back up. */
    private void scroll(int to) {
        first = Mth.clamp(to, 0, Math.max(0, rows.size() - shownRows()));
        if (more != null) {
            more.visible = rows.size() > shownRows();
            more.setY(LIST_TOP + shownRows() * ROW);
            more.setMessage(below() > 0 ? Component.translatable("screen.bleach.fun.more", below()) : Component.translatable("screen.bleach.fun.top"));
        }
    }

    /** The thing whose row is at this point, or null. */
    @Nullable
    private FunThing at(double x, double y) {
        if (x < left() || x >= left() + listWidth() - 4 || y < LIST_TOP) {
            return null;
        }
        int index = first + (int) ((y - LIST_TOP) / ROW);
        return index < Math.min(rows.size(), first + shownRows()) ? rows.get(index).thing() : null;
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        open = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.fun.open"), button -> {
            Screen page = page(chosen);
            if (page != null) {
                minecraft.setScreen(page);
            }
        }).bounds(detailsLeft(), bottom() - BUTTON, detailsWidth(), BUTTON).build(PageLook.Plate::new));
        earlier = addRenderableWidget(Button.builder(Component.literal("◀"), button -> turn(-1))
                .bounds(detailsLeft() + detailsWidth() - 2 * TURN - 2, bottom() - RECIPE, TURN, TURN).build(PageLook.Plate::new));
        later = addRenderableWidget(Button.builder(Component.literal("▶"), button -> turn(1))
                .bounds(detailsLeft() + detailsWidth() - TURN, bottom() - RECIPE, TURN, TURN).build(PageLook.Plate::new));
        more = addRenderableWidget(Button.builder(Component.empty(), button -> scroll(below() > 0 ? first + shownRows() : 0))
                .bounds(left(), bottom() - ROW, listWidth() - 4, ROW - 1).build(PageLook.Plate::new));
        buttons();
        BleachNetwork.requestFun();
    }

    private void turn(int by) {
        recipe = Math.floorMod(recipe + by, Math.max(1, chosen.recipes().size()));
    }

    /** The button to its page stands beside what comes off the crafting table, or under the words where nothing is crafted. */
    private void buttons() {
        if (open == null || earlier == null || later == null) {
            return;
        }
        scroll(first);
        FunBook.Row row = row(chosen);
        boolean here = row != null, crafts = !chosen.recipes().isEmpty();
        open.visible = here && row.may() && chosen.hasPage();
        int from = crafts ? TABLE + ARROW + SLOT + 8 : 0;
        open.setX(detailsLeft() + from);
        open.setWidth(detailsWidth() - from);
        open.setY(crafts ? bottom() - TABLE / 2 - BUTTON / 2 : bottom() - BUTTON);
        earlier.visible = later.visible = here && chosen.recipes().size() > 1;
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            BleachNetwork.requestFun();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        under = ItemStack.EMPTY;
        list(graphics, at(mouseX, mouseY));
        FunBook.Row row = row(chosen);
        if (row != null) {
            details(graphics, row, detailsLeft(), detailsWidth(), mouseX, mouseY);
        }
        if (!under.isEmpty()) {
            graphics.renderTooltip(font, under, mouseX, mouseY);
        }
    }

    private void list(GuiGraphics graphics, @Nullable FunThing hovered) {
        int left = left(), wide = listWidth() - 4, shown = shownRows();
        for (int index = first; index < Math.min(rows.size(), first + shown); index++) {
            FunBook.Row row = rows.get(index);
            int y = LIST_TOP + (index - first) * ROW, to = left + wide - 4;
            graphics.fill(left, y, left + wide, y + ROW - 1, ROW_FILL);
            if (row.thing() == hovered) {
                graphics.fill(left, y, left + wide, y + ROW - 1, HOVER_FILL);
            }
            graphics.renderItem(row.thing().icon(), left + 2, y + 1);
            if (row.need() > 0) {
                Component count = Component.translatable("screen.bleach.guide.count", row.have(), row.need());
                to -= font.width(count);
                graphics.drawString(font, count, to, y + 6, row.have() >= row.need() ? GREEN : GREY);
            } else if (row.done()) {
                to -= font.width("✔");
                graphics.drawString(font, "✔", to, y + 6, GREEN);
            }
            PageLook.fitted(graphics, font, row.thing().title(), left + 22, y + 6, to - left - 26, row.thing() == chosen ? GOLD : WHITE);
            if (row.thing() == chosen) {
                graphics.renderOutline(left, y, wide, ROW - 1, CHOSEN_EDGE);
            }
        }
        if (rows.size() > shown) {
            PageLook.scrollBar(graphics, left + wide + 2, LIST_TOP, LIST_TOP + shown * ROW - 1, shown / (float) rows.size(), first / (float) (rows.size() - shown));
        }
    }

    /** Its name, what it is, what is good to know now and what to type for it, and under that how to craft for it. */
    private void details(GuiGraphics graphics, FunBook.Row row, int x, int wide, int mouseX, int mouseY) {
        FunThing thing = row.thing();
        PageLook.heading(graphics, font, thing.title(), x, LIST_TOP, wide, PageLook.TITLE);
        int y = LIST_TOP + LINE + GAP, end = bottom();
        if (!thing.recipes().isEmpty()) {
            end -= RECIPE + GAP;
            recipe(graphics, thing, x, bottom() - RECIPE, wide, mouseX, mouseY);
        } else if (open != null && open.visible) {
            end -= BUTTON + GAP;
        }
        // What is not for this player now says so first.
        List<FormattedCharSequence> notes = row.notes().stream().flatMap(note -> font.split(note, wide).stream()).toList();
        List<FormattedCharSequence> lines = new ArrayList<>(row.may() ? List.of() : notes);
        int from = lines.size();
        lines.addAll(font.split(thing.how(), wide));
        int to = lines.size();
        if (row.may()) {
            lines.addAll(notes);
        }
        int typed = lines.size();
        if (row.may() && !thing.command().isEmpty()) {
            lines.addAll(font.split(Component.translatable("screen.bleach.fun.command", "/" + thing.command()), wide));
        }
        int fit = Math.max(1, (end - y) / LINE);
        firstLine = Mth.clamp(firstLine, 0, Math.max(0, lines.size() - fit));
        if (lines.size() > fit) {
            PageLook.scrollBar(graphics, x + wide + 2, y, y + fit * LINE, fit / (float) lines.size(), firstLine / (float) (lines.size() - fit));
        }
        for (int index : IntStream.range(firstLine, Math.min(lines.size(), firstLine + fit)).toArray()) {
            graphics.drawString(font, lines.get(index), x, y, index >= typed ? GREY : index < from || index >= to ? NOTE : row.may() ? TEXT : GREY);
            y += LINE;
        }
    }

    /** The recipe turned to: what comes of it, its nine slots, an arrow, and that again as a picture. */
    private void recipe(GuiGraphics graphics, FunThing thing, int x, int y, int wide, int mouseX, int mouseY) {
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        // A datapack may have taken it away: then there is nothing to show.
        CraftingRecipe shown = minecraft.level.getRecipeManager().byKey(thing.recipes().get(Math.min(recipe, thing.recipes().size() - 1)))
                .map(holder -> holder.value() instanceof CraftingRecipe crafting ? crafting : null).orElse(null);
        if (shown == null) {
            return;
        }
        ItemStack made = shown.getResultItem(minecraft.level.registryAccess());
        int room = wide - (thing.recipes().size() > 1 ? 2 * TURN + 6 : 0);
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.fun.make", made.getHoverName()), x, y + 3, room, GOLD);
        int top = y + TURN + 2, across = shown instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        List<Ingredient> needs = shown.getIngredients();
        for (int slot = 0; slot < 9; slot++) {
            int column = slot % 3, index = column < across ? slot / 3 * across + column : needs.size();
            ItemStack[] may = index < needs.size() ? needs.get(index).getItems() : new ItemStack[0];
            slot(graphics, may.length == 0 ? ItemStack.EMPTY : may[(int) (Util.getMillis() / CYCLE % may.length)], x + column * SLOT, top + slot / 3 * SLOT, mouseX, mouseY);
        }
        int middle = top + TABLE / 2;
        graphics.drawString(font, "➡", x + TABLE + (ARROW - font.width("➡")) / 2, middle - 4, WHITE);
        slot(graphics, made, x + TABLE + ARROW, middle - SLOT / 2, mouseX, mouseY);
    }

    private void slot(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        graphics.fill(x, y, x + SLOT, y + SLOT, SLOT_EDGE);
        graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, SLOT_FILL);
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderItem(stack, x + 1, y + 1);
        graphics.renderItemDecorations(font, stack, x + 1, y + 1);
        if (mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT) {
            graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, HOVER_FILL);
            under = stack;
        }
    }

    /** A left click on a thing chooses it, and one more opens its page; any other click goes to the buttons. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        FunThing at = button == 0 ? at(mouseX, mouseY) : null;
        if (at == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (at == chosen && open != null && open.visible) {
            open.onPress();
        } else {
            choose(at);
        }
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
        return true;
    }

    /** The wheel scrolls the words, or over the list, that, as its button does for who has no wheel. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int by = -(int) Math.signum(scrollY);
        if (mouseX >= detailsLeft()) {
            firstLine = Math.max(0, firstLine + by);
        } else {
            scroll(first + by);
        }
        return true;
    }
}
