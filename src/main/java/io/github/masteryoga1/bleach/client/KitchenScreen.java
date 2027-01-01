package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.item.Cooked;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.recipe.KitchenRecipe;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * The kitchen's page, opened by a hand on a stove: all dishes on the left, those that can be cooked now lit, and on the right the one
 * last clicked, with what it does, what goes into it and how much of that there is, and a button to cook it. The server says what there
 * is ({@link Kitchen}) and is asked again while the page is open.
 */
public final class KitchenScreen extends Screen {
    private static final int MAX_PANEL = 380, TITLE_Y = 8, TOP = 26, LINE = 10;
    private static final int DONE_TOP = 28, BUTTON = 20, STEPPER = 20;
    /** The dishes: how large a square each has, and how many stand side by side. */
    private static final int CELL = 27, ACROSS = 4;
    private static final int PICTURE = 48, NEED = 17;
    private static final int ASK_TICKS = 10;
    /** How long each thing that would do is shown, where there are several. */
    private static final int TURN_TICKS = 20;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070;
    private static final int CELL_FILL = 0x38B0B0D0, CAN_FILL = 0x605FAF4F, HOVER_FILL = 0x40FFFFFF, CHOSEN_EDGE = 0xFFFFD27F, CLOTH = 0x50A05030, CLOTH_LOW = 0x90402018;

    private Kitchen.Board board;
    private ResourceLocation chosen;
    private int times = 1, ticks;
    /** The first row of dishes that is seen, where a pack has added more than there is room for. */
    private int row;
    private Button cook, fewer, more;

    public KitchenScreen(Kitchen.Board board) {
        super(Component.translatable("screen.bleach.kitchen"));
        this.board = board;
        // What can be cooked now is what one came for.
        chosen = board.cards().stream().filter(card -> card.times() > 0).findFirst().orElse(board.cards().getFirst()).recipe();
    }

    /** What the server says now; once the stove is gone or in use, there is no page. */
    public void update(Kitchen.Board fresh) {
        if (fresh.cards().isEmpty()) {
            onClose();
            return;
        }
        board = fresh;
        show();
    }

    /** What the page shows (the smoke test reads it). */
    public Kitchen.Board board() {
        return board;
    }

    private Kitchen.Card card() {
        return board.cards().stream().filter(card -> card.recipe().equals(chosen)).findFirst().orElse(board.cards().getFirst());
    }

    /** The recipe as the client knows it, or null where a pack was taken away just now. */
    @Nullable
    private KitchenRecipe recipe(Kitchen.Card card) {
        return minecraft == null || minecraft.level == null ? null : minecraft.level.getRecipeManager().byKey(card.recipe())
                .map(holder -> holder.value() instanceof KitchenRecipe recipe ? recipe : null).orElse(null);
    }

    private ItemStack dish(Kitchen.Card card) {
        KitchenRecipe recipe = recipe(card);
        return recipe == null ? ItemStack.EMPTY : recipe.result();
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - DONE_TOP - 6;
    }

    private int detailsLeft() {
        return left() + ACROSS * CELL + 8;
    }

    private int detailsWidth() {
        return left() + panelWidth() - detailsLeft();
    }

    @Nullable
    private Kitchen.Card at(double x, double y) {
        int column = Mth.floor((x - left()) / CELL), down = Mth.floor((y - TOP) / CELL), index = (row + down) * ACROSS + column;
        return column < 0 || column >= ACROSS || down < 0 || down >= rowsSeen() || index >= board.cards().size() ? null : board.cards().get(index);
    }

    private int rows() {
        return Mth.positiveCeilDiv(board.cards().size(), ACROSS);
    }

    /** As many rows as leave room for a line below them. */
    private int rowsSeen() {
        return Math.min(rows(), Math.max(1, (bottom() - TOP - LINE - 3) / CELL));
    }

    private int lastRow() {
        return rows() - rowsSeen();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        row = Mth.clamp(row - (int) Math.signum(scrollY), 0, lastRow());
        return true;
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        int y = bottom() - BUTTON, from = detailsLeft(), wide = detailsWidth();
        fewer = addRenderableWidget(Button.builder(Component.literal("-"), button -> change(-1)).bounds(from, y, STEPPER, BUTTON).build(PageLook.Plate::new));
        more = addRenderableWidget(Button.builder(Component.literal("+"), button -> change(1)).bounds(from + STEPPER + 24, y, STEPPER, BUTTON).build(PageLook.Plate::new));
        int button = from + 2 * STEPPER + 30;
        cook = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.kitchen.cook"), pressed -> cook()).bounds(button, y, from + wide - button, BUTTON).build(PageLook.Plate::new));
        show();
    }

    private void change(int by) {
        times += by;
        show();
    }

    private void show() {
        if (cook == null) {
            return;
        }
        int most = card().times();
        times = Mth.clamp(times, 1, Math.max(1, most));
        cook.active = most > 0;
        fewer.active = times > 1;
        more.active = times < most;
    }

    /** Puts the chosen dish on the fire, and goes back to the stove to stir it. */
    private void cook() {
        BleachNetwork.requestKitchenAct(board.stove(), Optional.of(card().recipe()), times);
        onClose();
    }

    /** The button that cooks (the smoke test presses it). */
    public Button cookButton() {
        return cook;
    }

    /** Chooses this dish, as a click on it does. */
    public void choose(ResourceLocation recipe) {
        chosen = recipe;
        times = 1;
        show();
    }

    @Override
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            BleachNetwork.requestKitchenAct(board.stove(), Optional.empty(), 0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Kitchen.Card at = button == 0 ? at(mouseX, mouseY) : null;
        if (at != null) {
            choose(at.recipe());
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // ---- What is drawn ----

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - DONE_TOP - 2);
        RenderSystem.enableBlend();
        graphics.fillGradient(detailsLeft(), TOP, detailsLeft() + PICTURE, TOP + PICTURE, CLOTH, CLOTH_LOW);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        Kitchen.Card hovered = at(mouseX, mouseY);
        row = Math.min(row, lastRow());
        for (int i = row * ACROSS; i < Math.min(board.cards().size(), (row + rowsSeen()) * ACROSS); i++) {
            cell(graphics, board.cards().get(i), left() + i % ACROSS * CELL, TOP + (i / ACROSS - row) * CELL, hovered);
        }
        int under = TOP + rowsSeen() * CELL + 3;
        long yummy = board.cards().stream().filter(Kitchen.Card::yummy).map(card -> dish(card).getItem()).distinct().count();
        PageLook.fitted(graphics, font, Component.translatable("screen.bleach.kitchen.stars", yummy, Kitchen.menu().size()).withColor(GOLD), left(), under, ACROSS * CELL, GOLD);
        List<FormattedCharSequence> hints = new ArrayList<>(font.split(Component.translatable("screen.bleach.kitchen.stir"), ACROSS * CELL));
        if (board.fridge()) {
            hints.addAll(0, font.split(Component.translatable("screen.bleach.kitchen.fridge").withStyle(ChatFormatting.AQUA), ACROSS * CELL));
        }
        for (FormattedCharSequence line : hints) {
            under += LINE;
            if (under + LINE > bottom()) {
                break;
            }
            graphics.drawString(font, line, left(), under, GREY);
        }
        details(graphics, card(), mouseX, mouseY);
        if (hovered != null) {
            graphics.renderTooltip(font, dish(hovered).getHoverName(), mouseX, mouseY);
        }
    }

    private void cell(GuiGraphics graphics, Kitchen.Card card, int x, int y, @Nullable Kitchen.Card hovered) {
        int side = CELL - 2;
        graphics.fill(x, y, x + side, y + side, card.times() > 0 ? CAN_FILL : CELL_FILL);
        if (card == hovered) {
            graphics.fill(x, y, x + side, y + side, HOVER_FILL);
        }
        picture(graphics, dish(card), x + 2, y + 2, 21);
        if (card.cooked()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 200.0F);
            graphics.drawString(font, card.yummy() ? "★" : "✔", x + side - 8, y + 1, card.yummy() ? GOLD : GREEN);
            graphics.pose().popPose();
        }
        if (card.recipe().equals(chosen)) {
            graphics.renderOutline(x, y, side, side, CHOSEN_EDGE);
        }
    }

    /** A thing drawn this large. */
    private static void picture(GuiGraphics graphics, ItemStack stack, int x, int y, int size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(size / 16.0F, size / 16.0F, size / 16.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    private void details(GuiGraphics graphics, Kitchen.Card card, int mouseX, int mouseY) {
        KitchenRecipe recipe = recipe(card);
        if (recipe == null) {
            return;
        }
        int x = detailsLeft(), y = TOP, wide = detailsWidth(), beside = x + PICTURE + 6;
        ItemStack dish = recipe.result();
        picture(graphics, dish, x + 2, y + 2, PICTURE - 4);
        PageLook.fitted(graphics, font, dish.getHoverName(), beside, y, x + wide - beside, PageLook.TITLE);
        y += LINE + 2;
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (dish.getItem() instanceof Cooked item) {
            lines.addAll(font.split(item.words(false).getLast(), x + wide - beside));
            if (minecraft.player != null && HollowPlayerLogic.isHollowPlayer(minecraft.player)) {
                if (HollowPlayerLogic.cannotConsume(dish, minecraft.player)) {
                    lines = new ArrayList<>(font.split(Component.translatable("screen.bleach.kitchen.ash"), x + wide - beside));
                } else if (dish.is(BleachTags.HOLLOW_EDIBLE) || dish.is(ModItems.HOT_POT)) {
                    lines.addAll(0, font.split(Component.translatable("screen.bleach.kitchen.fills_hollow"), x + wide - beside));
                }
            }
        }
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, beside, y, TEXT);
            y += LINE;
        }
        y = Math.max(y, TOP + PICTURE) + 4;
        ItemStack pointed = ItemStack.EMPTY;
        for (int i = 0; i < recipe.needs().size() && i < card.have().size(); i++) {
            SizedIngredient need = recipe.needs().get(i);
            ItemStack[] any = need.ingredient().getItems();
            ItemStack shown = any.length == 0 ? ItemStack.EMPTY : any[ticks / TURN_TICKS % any.length];
            int needed = need.count() * times, have = card.have().get(i);
            boolean enough = have >= needed || minecraft != null && minecraft.player != null && minecraft.player.hasInfiniteMaterials();
            graphics.renderItem(shown, x, y);
            Component count = Component.literal(Math.min(have, 999) + " / " + needed);
            graphics.drawString(font, count, x + wide - font.width(count), y + 4, enough ? GREEN : RED);
            PageLook.fitted(graphics, font, shown.getHoverName(), x + 20, y + 4, wide - 26 - font.width(count), enough ? WHITE : GREY);
            if (mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + NEED) {
                pointed = shown;
            }
            y += NEED;
        }
        graphics.drawCenteredString(font, String.valueOf(times * dish.getCount()), x + STEPPER + 12, bottom() - BUTTON + 6, WHITE);
        if (!pointed.isEmpty()) {
            graphics.renderTooltip(font, pointed, mouseX, mouseY);
        }
    }
}
