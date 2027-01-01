package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The page of poses and dances, opened by its key, by {@code /emote} or from the page of fun things: the poses down the left and the dances down the right, and
 * between them the player itself, in whatever body it has, doing the one under the mouse. A click does it out in the world. The key pressed again does the last
 * one once more.
 */
public final class EmoteScreen extends Screen {
    private static final int MAX_PANEL = 420, TITLE_Y = 8, TOP = 24, HEAD = 13, BETWEEN = 8;
    /** How wide a column may be, how little the middle needs, and how high a row is, all in pixels. */
    private static final int MOST_COLUMN = 130, LEAST_MIDDLE = 84, LEAST_ROW = 12, MOST_ROW = 18;
    /** How far above the bottom the Back button's top edge is, as the soul screen's Done. */
    private static final int BACK_TOP = 28, BUTTON = 20;
    private static final int WHITE = 0xFFFFFF, GOLD = 0xFFD27F, SKY = 0xFF55628C, FLOOR = 0xFF9AA3C0, EDGE = 0xFF6A6A78;
    /** How much of the height between the two columns a standing player takes, and its own height in blocks. */
    private static final float SEEN = 0.66F, TALL = 1.8F;
    /** How much smaller a beast is shown, which is longer than it is high. */
    private static final float BEAST = 0.6F;
    /** One tick, in milliseconds. */
    private static final float TICK = 50.0F;

    /** The last one done, by the key once more. */
    @Nullable
    private static Emote last;
    /** Whether its key was struck out in the world, and the page is still to come. */
    private static boolean called;

    @Nullable
    private final Screen parent;
    private final Map<Emote, Button> buttons = new EnumMap<>(Emote.class);
    /** The one shown in the middle, and since when. */
    private Emote shown = last != null ? last : Emote.SHUFFLE;
    private long since = Util.getMillis();
    /** Whether the key that opened it has been let go, and was struck again: one held down goes on being struck. */
    private boolean letGo = !BleachClient.EMOTE_KEY.isDown(), struck;

    public EmoteScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.emote"));
        this.parent = parent;
    }

    /**
     * Opens it at its key, or joins one who poses or dances near. In creative that key held down with a number keeps the hotbar, as the game has it from the start, so there the page waits until the key
     * is let go, and stays away if a number came with it.
     */
    static void tick(Minecraft minecraft) {
        while (BleachClient.EMOTE_KEY.consumeClick()) {
            called = true;
        }
        if (minecraft.player == null || minecraft.screen != null) {
            called = false;
        } else if (called && minecraft.player.isCreative() && BleachClient.EMOTE_KEY.isDown()) {
            called = Arrays.stream(minecraft.options.keyHotbarSlots).noneMatch(KeyMapping::isDown);
        } else if (called) {
            called = false;
            if (DanceParty.host() != null) {
                BleachNetwork.requestEmoteJoin(DanceParty.host().getId());
            } else {
                minecraft.setScreen(new EmoteScreen(null));
            }
        }
    }

    /** The button of this one (the smoke test presses it). */
    public Button button(Emote emote) {
        return buttons.get(emote);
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

    private int columnWidth() {
        return Math.min(MOST_COLUMN, (panelWidth() - LEAST_MIDDLE - 2 * BETWEEN) / 2);
    }

    private int middleLeft() {
        return left() + columnWidth() + BETWEEN;
    }

    private int middleRight() {
        return left() + panelWidth() - columnWidth() - BETWEEN;
    }

    // ---- The page ----

    @Override
    protected void init() {
        buttons.clear();
        for (boolean dances : new boolean[] {false, true}) {
            List<Emote> all = Emote.all(dances);
            int row = Mth.clamp((bottom() - TOP - HEAD) / all.size(), LEAST_ROW, MOST_ROW), x = dances ? middleRight() + BETWEEN : left();
            for (int each = 0; each < all.size(); each++) {
                Emote emote = all.get(each);
                buttons.put(emote, addRenderableWidget(Button.builder(emote.title(), button -> doIt(emote)).bounds(x, TOP + HEAD + each * row, columnWidth(), row - 1).build(PageLook.Plate::new)));
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.bleach.emote.any"), button -> doIt(Util.getRandom(Emote.all(true), minecraft.level.random)))
                .bounds(middleLeft(), bottom() - BUTTON, middleRight() - middleLeft(), BUTTON).build(PageLook.Plate::new));
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        light();
    }

    /** Out into the world with it. */
    private void doIt(Emote emote) {
        last = emote;
        BleachNetwork.requestEmote(Optional.of(emote));
        minecraft.setScreen(null);
    }

    private void show(Emote emote) {
        if (emote != shown) {
            shown = emote;
            since = Util.getMillis();
            light();
        }
    }

    /** The name of the one shown is golden. */
    private void light() {
        buttons.forEach((emote, button) -> button.setFGColor(emote == shown ? GOLD : WHITE));
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (BleachClient.EMOTE_KEY.matches(key, scan)) {
            struck = letGo;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (!BleachClient.EMOTE_KEY.matches(key, scan)) {
            return super.keyReleased(key, scan, modifiers);
        }
        letGo = true;
        if (struck && last != null) {
            doIt(last);
        } else if (struck) {
            onClose();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        buttons.forEach((emote, button) -> {
            if (button.isHoveredOrFocused()) {
                show(emote);
            }
        });
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.emote.poses"), left(), TOP, columnWidth(), GOLD);
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.emote.dances"), middleRight() + BETWEEN, TOP, columnWidth(), GOLD);
        int from = middleLeft(), to = middleRight(), top = TOP, foot = bottom() - BUTTON - 4;
        // Light enough for a body all in black.
        graphics.fillGradient(from, top, to, foot, SKY, FLOOR);
        graphics.renderOutline(from, top, to - from, foot - top, EDGE);
        if (minecraft != null && minecraft.player != null) {
            int size = Math.round(Math.min((foot - top) * SEEN / TALL, (to - from) * 0.5F) * ((ClientSouls.appearance(minecraft.player).hollowLook() & HollowPlayerLogic.LOOK_ADJUCHAS) != 0 ? BEAST : 1.0F));
            EmotePose.show(shown, (Util.getMillis() - since) / TICK / Emote.BEAT,
                    () -> InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, from + 1, top + 1, to - 1, foot - 1, size, 0.0625F, mouseX, mouseY, minecraft.player));
        }
        Component stop = Component.translatable("screen.bleach.emote.stop");
        int wide = to - from - 6;
        PageLook.fitted(graphics, font, stop, (from + to - Math.min(wide, font.width(stop))) / 2, foot - 11, wide, WHITE);
    }
}
