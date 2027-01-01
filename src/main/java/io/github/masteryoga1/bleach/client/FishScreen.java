package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.fish.FishLand;
import io.github.masteryoga1.bleach.fish.FishPage;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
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

/**
 * The fish book, opened from the page of fun things or by {@code /fish}: a row of four for each place where spirit fish live, black as
 * shadows until they are caught, and beside them, of the one last clicked, its picture, how many were caught and how long the longest
 * was, and where and when it bites. The server says what was caught ({@link FishPage}) and is asked again while the page is open.
 */
public final class FishScreen extends Screen {
    private static final int MAX_PANEL = 400, TITLE_Y = 8, TOP = 24, LINE = 10, GAP = 8;
    /** How far above the bottom the Back button's top edge is, as the other pages'. */
    private static final int BACK_TOP = 28, BUTTON = 20;
    /** How large a fish's picture is drawn, and its file. */
    private static final int SMALL = 24, LARGE = 32, FILE = 32;
    /** A row's name, over its fish. */
    private static final int NAME = 10;
    private static final int ASK_TICKS = 20;
    private static final int TEXT = 0xD8D8D8, GREY = 0xB0B0B0, GOLD = 0xFFD27F, GREEN = 0x8CF08C, WHITE = 0xFFFFFF;
    private static final int EDGE = 0xFF3A3A48, CHOSEN_EDGE = 0xFFFFD27F, HOVER_FILL = 0x30FFFFFF;

    @Nullable
    private final Screen parent;
    /** What the server said last, or null until it has. */
    @Nullable
    private FishPage.Board board;
    private SpiritFish chosen = SpiritFish.LAMP_MINNOW;
    private boolean picked;
    private int ticks;

    public FishScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.fish"));
        this.parent = parent;
    }

    /** What the server says. Until something is clicked, the first is shown that could be caught here and was not yet. */
    public void update(FishPage.Board fresh) {
        boolean first = board == null;
        board = fresh;
        if (first && !picked) {
            List<SpiritFish> near = fresh.here().map(FishLand::fish).orElse(List.of());
            chosen = near.stream().filter(fish -> fresh.of(fish).count() == 0).findFirst().orElse(near.isEmpty() ? chosen : near.getFirst());
        }
    }

    /** What the page shows, or null before the server has said (the smoke test reads it). */
    @Nullable
    public FishPage.Board board() {
        return board;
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

    private int rowHeight() {
        return Math.min(NAME + LARGE + 8, (bottom() - TOP) / FishLand.values().length);
    }

    /** As large as the window lets them be. */
    private int pictureSize() {
        return rowHeight() >= NAME + LARGE + 2 ? LARGE : SMALL;
    }

    private int cell() {
        return pictureSize() + 6;
    }

    private int gridWidth() {
        return cell() * 4;
    }

    private int rowTop(FishLand land) {
        return TOP + land.ordinal() * rowHeight();
    }

    /** Where what is said of the chosen one begins. */
    private int sideLeft() {
        return left() + gridWidth() + GAP;
    }

    private int sideWidth() {
        return left() + panelWidth() - sideLeft();
    }

    @Nullable
    private SpiritFish at(double x, double y) {
        for (FishLand land : FishLand.values()) {
            int top = rowTop(land) + NAME;
            if (x >= left() && x < left() + gridWidth() && y >= top && y < top + pictureSize()) {
                return land.fish().get(Mth.clamp((int) (x - left()) / cell(), 0, 3));
            }
        }
        return null;
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        BleachNetwork.requestFish();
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
            BleachNetwork.requestFish();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** What is behind the fish of a place, above and below. */
    private static int[] bed(FishLand land) {
        return switch (land) {
            case TOWN -> new int[]{0xE03A78B8, 0xE01E3C6C};
            case WILD -> new int[]{0xE02E96A0, 0xE0134A58};
            case SOCIETY -> new int[]{0xE0C88AB0, 0xE0505088};
            case SANDS -> new int[]{0xE0343450, 0xE0B8B0A0};
            case HELL -> new int[]{0xE0501818, 0xE0E07020};
        };
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2 - 40);
        if (board == null) {
            return;
        }
        Component all = Component.literal(board.kinds() + "/" + SpiritFish.values().length);
        graphics.drawString(font, all, left() + panelWidth() - font.width(all), TITLE_Y, board.kinds() == SpiritFish.values().length ? GREEN : GOLD);
        SpiritFish hovered = at(mouseX, mouseY);
        for (FishLand land : FishLand.values()) {
            row(graphics, land, hovered);
        }
        side(graphics);
    }

    private void row(GuiGraphics graphics, FishLand land, @Nullable SpiritFish hovered) {
        int x = left(), y = rowTop(land), size = pictureSize();
        boolean here = board.here().filter(land::equals).isPresent();
        PageLook.fitted(graphics, font, here ? Component.translatable("screen.bleach.fish.here", land.brief()) : land.brief(), x, y + 1, gridWidth(), here ? GREEN : TEXT);
        int top = y + NAME;
        int[] bed = bed(land);
        graphics.fillGradient(x, top, x + gridWidth(), top + size, bed[0], bed[1]);
        for (SpiritFish fish : land.fish()) {
            int at = x + land.fish().indexOf(fish) * cell();
            picture(graphics, fish, at + 3, top, size);
            if (fish == hovered) {
                graphics.fill(at, top, at + cell(), top + size, HOVER_FILL);
            }
        }
        graphics.renderOutline(x, top, gridWidth(), size, EDGE);
        if (chosen.land() == land) {
            graphics.renderOutline(x + land.fish().indexOf(chosen) * cell(), top, cell(), size, CHOSEN_EDGE);
        }
    }

    /** One's picture, or its shadow where it was never caught. */
    private void picture(GuiGraphics graphics, SpiritFish fish, int x, int y, int size) {
        ResourceLocation file = BleachMod.id("textures/item/" + fish.getSerializedName() + ".png");
        boolean caught = board.of(fish).count() > 0;
        RenderSystem.enableBlend();
        if (!caught) {
            graphics.setColor(0.0F, 0.0F, 0.0F, 0.75F);
        }
        graphics.blit(file, x, y, size, size, 0.0F, 0.0F, FILE, FILE, FILE, FILE);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** All there is to say of the chosen one. */
    private void side(GuiGraphics graphics) {
        FishPage.Seen seen = board.of(chosen);
        boolean here = board.here().filter(chosen.land()::equals).isPresent();
        int x = sideLeft(), wide = sideWidth(), y = TOP + 1;
        int high = height < 260 ? 52 : 76, size = height < 260 ? 48 : 64;
        int[] bed = bed(chosen.land());
        graphics.fillGradient(x, y, x + wide, y + high, bed[0], bed[1]);
        // It swims on the spot.
        picture(graphics, chosen, x + (wide - size) / 2 + Math.round(3.0F * Mth.sin(ticks * 0.06F)), y + (high - size) / 2 + Math.round(2.0F * Mth.sin(ticks * 0.11F)), size);
        graphics.renderOutline(x, y, wide, high, EDGE);
        y += high + 4;
        PageLook.fitted(graphics, font, chosen.title(), x, y, wide, seen.count() == 0 ? GREY : chosen.isKing() ? 0xF0A0F8 : WHITE);
        y += LINE + 1;
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (seen.count() > 0) {
            lines.addAll(font.split(Component.translatable("screen.bleach.fish.caught", seen.count(), seen.best()).withColor(GOLD), wide));
        } else {
            lines.addAll(font.split(Component.translatable("screen.bleach.fish.not").withColor(GREY), wide));
        }
        lines.addAll(font.split(Component.translatable("screen.bleach.fish.where", chosen.land().title()), wide));
        lines.addAll(font.split(Component.translatable("screen.bleach.fish.when", chosen.when().title()), wide));
        if (here && seen.now()) {
            lines.addAll(font.split(Component.translatable("screen.bleach.fish.now").withColor(GREEN), wide));
        }
        if (chosen.rank() != SpiritFish.Rank.COMMON) {
            lines.addAll(font.split(Component.translatable(chosen.isKing() ? "screen.bleach.fish.king" : "screen.bleach.fish.choosy"), wide));
        }
        if (board.kinds() == 0) {
            lines.addAll(font.split(Component.translatable("screen.bleach.fish.start").withColor(GOLD), wide));
        } else if (seen.count() > 0) {
            lines.addAll(font.split(Component.translatable("item.bleach." + chosen.getSerializedName() + ".desc").withColor(GREY), wide));
        }
        for (FormattedCharSequence line : lines) {
            if (y + LINE > bottom() + 2) {
                break;
            }
            graphics.drawString(font, line, x, y, TEXT);
            y += LINE;
        }
    }

    // ---- Mouse ----

    /** A left click on a fish chooses it. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        SpiritFish at = button == 0 && board != null ? at(mouseX, mouseY) : null;
        if (at == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        chosen = at;
        picked = true;
        boolean had = board.of(at).count() > 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(had ? SoundEvents.FISHING_BOBBER_SPLASH : SoundEvents.UI_BUTTON_CLICK.value(), had ? 1.5F : 1.0F, 0.3F));
        return true;
    }
}
