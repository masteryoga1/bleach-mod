package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.item.CameraItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * A player's album: its pictures, small and in rows, the newest first; and the one clicked, large, with what it is called, who took it, and a button to throw it
 * away, which asks once more. Opened from the page of fun things, by {@code /album}, by a camera used as one sneaks, and after each picture that was kept.
 */
public final class AlbumScreen extends Screen {
    private static final int MAX_PANEL = 420, MOST_ROW = 312, TITLE_Y = 8, TOP = 24, FOOT = 28, BUTTON = 20, GAP = 4;
    /** The least a small picture's place takes, and its name below; the white about a picture; and how high the line below all is. */
    private static final int CELL = 84, CELL_HIGH = 62, NAME = 11, BORDER = 3, LINE = 12;
    private static final int WHITE = 0xFFFFFF, GREY = 0xB0B0B0, GOLD = 0xFFD27F, RED = 0xFF8F7F, PAPER = 0xFFF6F2E8, OVER = 0xFFFFD27F;
    private static final UUID NONE = new UUID(0L, 0L);
    /** How long what the server said stays, in milliseconds. */
    private static final long SAID = 5_000L;

    @Nullable
    private final Screen parent;
    /** Null until the server has said. */
    @Nullable
    private AlbumPage.Board board;
    /** The one seen large, or null while all are seen. */
    @Nullable
    private UUID shown;
    private int page;
    /** Whether the button to throw it away has been pressed once. */
    private boolean sure;
    private long saidAt;
    @Nullable
    private Button before, after, away;

    public AlbumScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.album"));
        this.parent = parent;
    }

    AlbumScreen(@Nullable Screen parent, AlbumPage.Board board) {
        this(parent);
        take(board);
    }

    /** What the server says the album holds now. */
    public void update(AlbumPage.Board fresh) {
        take(fresh);
        rebuildWidgets();
    }

    private void take(AlbumPage.Board fresh) {
        board = fresh;
        fresh.shown().ifPresent(id -> shown = id);
        if (shown() == null) {
            shown = null;
        }
        if (fresh.said().isPresent()) {
            saidAt = Util.getMillis();
        }
        sure = false;
    }

    /** What the album holds, or null before the server has said (the smoke test reads it). */
    @Nullable
    public AlbumPage.Board board() {
        return board;
    }

    /** Shows this one large, or with null all of them. */
    public void show(@Nullable UUID id) {
        shown = id;
        sure = false;
        rebuildWidgets();
    }

    /** The one seen large, or null (the smoke test reads it). */
    @Nullable
    public Photo shown() {
        return board == null || shown == null ? null : board.photos().stream().filter(photo -> photo.id().equals(shown)).findFirst().orElse(null);
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - FOOT - 6;
    }

    private int columns() {
        return Math.max(1, panelWidth() / CELL);
    }

    private int rows() {
        return Math.max(1, (bottom() - TOP - LINE) / (CELL_HIGH + NAME));
    }

    private int pages() {
        return board == null ? 1 : Math.max(1, Mth.positiveCeilDiv(board.photos().size(), columns() * rows()));
    }

    private int cellWidth() {
        return panelWidth() / columns();
    }

    private int cellHeight() {
        return (bottom() - TOP - LINE) / rows();
    }

    /** The picture whose place this is, or null. */
    @Nullable
    private Photo at(double x, double y) {
        if (board == null || shown != null || x < left() || y < TOP) {
            return null;
        }
        int column = (int) (x - left()) / cellWidth(), row = (int) (y - TOP) / cellHeight(), which = (page * rows() + row) * columns() + column;
        return column < columns() && row < rows() && which < board.photos().size() ? board.photos().get(which) : null;
    }

    // ---- The page ----

    private boolean holdsCamera() {
        return minecraft.player != null && (minecraft.player.getMainHandItem().getItem() instanceof CameraItem || minecraft.player.getOffhandItem().getItem() instanceof CameraItem);
    }

    @Override
    protected void init() {
        page = Mth.clamp(page, 0, pages() - 1);
        int y = height - FOOT, x = width / 2 - 100;
        before = after = away = null;
        if (shown() != null) {
            int wide = (Math.min(width - 2 * GAP, MOST_ROW) - 2 * GAP) / 3, from = width / 2 - wide * 3 / 2 - GAP;
            addRenderableWidget(Button.builder(Component.translatable("screen.bleach.album.all"), button -> show(null)).bounds(from, y, wide, BUTTON).build(PageLook.Plate::new));
            addRenderableWidget(Button.builder(Component.translatable("screen.bleach.album.print"), button -> print()).bounds(from + wide + GAP, y, wide, BUTTON)
                    .tooltip(Tooltip.create(Component.translatable("screen.bleach.album.print.help"))).build(PageLook.Plate::new)).setFGColor(GOLD);
            away = addRenderableWidget(Button.builder(Component.translatable(sure ? "screen.bleach.album.sure" : "screen.bleach.album.throw_away"), button -> throwAway())
                    .bounds(from + 2 * (wide + GAP), y, wide, BUTTON).tooltip(Tooltip.create(Component.translatable("screen.bleach.album.throw_away.help"))).build(PageLook.Plate::new));
            away.setFGColor(sure ? RED : WHITE);
        } else {
            boolean camera = holdsCamera();
            int wide = camera ? (200 - GAP) / 2 : 200;
            addRenderableWidget(Button.builder(parent == null || parent instanceof CameraScreen ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> leave()).bounds(x, y, wide, BUTTON).build(PageLook.Plate::new));
            if (camera) {
                addRenderableWidget(Button.builder(Component.translatable("screen.bleach.album.take"), button -> minecraft.setScreen(new CameraScreen())).bounds(x + wide + GAP, y, wide, BUTTON).build(PageLook.Plate::new))
                        .setFGColor(GOLD);
            }
            before = addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1)).bounds(x - BUTTON - GAP, y, BUTTON, BUTTON).build(PageLook.Plate::new));
            after = addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1)).bounds(x + 200 + GAP, y, BUTTON, BUTTON).build(PageLook.Plate::new));
            turn(0);
        }
        if (board == null) {
            BleachNetwork.requestAlbumAct(AlbumPage.Act.LOOK, NONE);
        }
    }

    private void turn(int by) {
        page = Mth.clamp(page + by, 0, pages() - 1);
        before.visible = after.visible = pages() > 1;
        before.active = page > 0;
        after.active = page < pages() - 1;
    }

    /** Has the one that is large printed on a piece of paper. (The smoke test presses it.) */
    public void print() {
        if (shown != null) {
            BleachNetwork.requestAlbumAct(AlbumPage.Act.PRINT, shown);
        }
    }

    /** Asks once more, and then does it. (The smoke test presses it.) */
    public void throwAway() {
        if (sure && shown != null) {
            BleachNetwork.requestAlbumAct(AlbumPage.Act.FORGET, shown);
        } else {
            sure = true;
            rebuildWidgets();
        }
    }

    /** All the way out, or back to the page it came from; from the camera out into the world, as one who is done with the album mostly is. */
    private void leave() {
        minecraft.setScreen(parent instanceof CameraScreen ? null : parent);
    }

    /** From one picture to all, and from all to where it came from. */
    @Override
    public void onClose() {
        if (shown() != null) {
            show(null);
        } else {
            leave();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        Photo photo = at(x, y);
        if (photo == null) {
            return false;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        show(photo.id());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double notches) {
        step(notches > 0.0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            step(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** To the next page, or while one is seen large to the next picture. */
    private void step(int by) {
        if (shown() == null) {
            if (before != null) {
                turn(by);
            }
            return;
        }
        int to = board.photos().indexOf(shown()) + by;
        if (to >= 0 && to < board.photos().size()) {
            show(board.photos().get(to).id());
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - FOOT - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Photo large = shown();
        PageLook.title(graphics, font, large == null ? title : large.title(), width / 2, TITLE_Y, panelWidth() / 2);
        if (board == null) {
            return;
        }
        if (large != null) {
            int[] at = PictureBook.fit(large.tall(), left() + BORDER, TOP + BORDER, panelWidth() - 2 * BORDER, bottom() - TOP - LINE - 2 * BORDER);
            graphics.fill(at[0] - BORDER, at[1] - BORDER, at[0] + at[2] + BORDER, at[1] + at[3] + BORDER, PAPER);
            PictureBook.draw(graphics, large, at[0], at[1], at[2], at[3]);
        } else if (board.photos().isEmpty()) {
            int y = TOP + 20;
            for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.album.empty"), panelWidth() - 40)) {
                graphics.drawCenteredString(font, line, width / 2, y, WHITE);
                y += 12;
            }
        } else {
            all(graphics, mouseX, mouseY);
        }
        boolean says = board.said().isPresent() && Util.getMillis() - saidAt < SAID;
        Component line = says ? board.said().get() : large != null ? large.line() : Component.translatable("screen.bleach.album.count", board.photos().size(), board.most());
        int room = panelWidth();
        PageLook.fitted(graphics, font, line, (width - Math.min(room, font.width(line))) / 2, bottom() - 9, room, says ? GOLD : GREY);
    }

    private void all(GuiGraphics graphics, int mouseX, int mouseY) {
        Photo over = at(mouseX, mouseY);
        int first = page * rows() * columns();
        for (int which = first; which < Math.min(board.photos().size(), first + rows() * columns()); which++) {
            Photo photo = board.photos().get(which);
            int x = left() + (which - first) % columns() * cellWidth(), y = TOP + (which - first) / columns() * cellHeight();
            int[] at = PictureBook.fit(photo.tall(), x + 2 + BORDER, y + BORDER, cellWidth() - 4 - 2 * BORDER, cellHeight() - NAME - 2 * BORDER);
            graphics.fill(at[0] - BORDER, at[1] - BORDER, at[0] + at[2] + BORDER, at[1] + at[3] + BORDER, photo == over ? OVER : PAPER);
            PictureBook.draw(graphics, photo, at[0], at[1], at[2], at[3]);
            int wide = cellWidth() - 4;
            PageLook.fitted(graphics, font, photo.title(), x + 2 + (wide - Math.min(wide, font.width(photo.title()))) / 2, y + cellHeight() - NAME + 1, wide, photo == over ? GOLD : WHITE);
        }
    }
}
