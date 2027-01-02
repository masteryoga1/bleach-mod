package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.camera.Prints;
import io.github.masteryoga1.bleach.entity.WallPicture;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The page of one printed picture: large, if its player holds it; and if it hangs on a wall, only buttons under it, so that one sees there how another frame or size looks. */
public final class PrintScreen extends Screen {
    private static final int TITLE_Y = 8, TOP = 24, BUTTON = 20, GAP = 4, SIDE = 8, MOST_WIDE = 330;
    private static final int GREY = 0xB0B0B0, GOLD = 0xFFD27F, SHADE = 0xA0101018;
    private static final long SAID = 5_000L;

    private PrintPage.Board board;
    private long saidAt;
    private int rowsTop;

    public PrintScreen(PrintPage.Board board) {
        super(board.print().photo().title());
        this.board = board;
        this.saidAt = Util.getMillis();
    }

    /** How it stands now, or another picture altogether. */
    public void update(PrintPage.Board fresh) {
        board = fresh;
        saidAt = Util.getMillis();
        rebuildWidgets();
    }

    /** What it shows, for the smoke test too. */
    public PrintPage.Board board() {
        return board;
    }

    /** Asks for this. (The smoke test does it too.) */
    public void ask(PrintPage.Act act) {
        BleachNetwork.requestPrintAct(board.where(), act);
    }

    private Button button(String name, PrintPage.Act act, Object... more) {
        return Button.builder(Component.translatable("screen.bleach.print." + name, more), button -> ask(act))
                .tooltip(Tooltip.create(Component.translatable("screen.bleach.print." + name + ".help"))).build(PageLook.Plate::new);
    }

    @Override
    protected void init() {
        Button frame = button("frame", PrintPage.Act.FRAME, board.print().frame().title());
        List<Button> last = new ArrayList<>();
        if (!board.kept()) {
            last.add(button("keep", PrintPage.Act.KEEP));
        }
        last.add(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).build(PageLook.Plate::new));
        List<List<Button>> rows = new ArrayList<>(List.of(last));
        if (board.held()) {
            last.addFirst(frame);
        } else {
            rows.addFirst(List.of(frame, button("smaller", PrintPage.Act.SMALLER), button("bigger", PrintPage.Act.BIGGER)));
        }
        int room = Math.min(width - 2 * SIDE, MOST_WIDE);
        rowsTop = height - 7 - rows.size() * (BUTTON + GAP);
        for (int row = 0; row < rows.size(); row++) {
            int inRow = rows.get(row).size(), wide = (room - (inRow - 1) * GAP) / inRow;
            for (int i = 0; i < inRow; i++) {
                Button each = rows.get(row).get(i);
                each.setWidth(wide);
                each.setPosition((width - room) / 2 + i * (wide + GAP), rowsTop + GAP + row * (BUTTON + GAP));
                addRenderableWidget(each);
            }
        }
    }

    @Override
    public void tick() {
        // It was taken down, or is not in the hand any more.
        if (board.held() ? Print.of(minecraft.player.getMainHandItem()) == null && Print.of(minecraft.player.getOffhandItem()) == null
                : !(minecraft.level.getEntity(board.where()) instanceof WallPicture)) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (board.held()) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
            PageLook.sheet(graphics, (width - MOST_WIDE) / 2 - 7, TITLE_Y - 6, (width + MOST_WIDE) / 2 + 7, rowsTop);
        } else {
            graphics.fill(0, rowsTop - 24, width, height, SHADE);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int foot = rowsTop - 11;
        if (board.held()) {
            int high = foot - 3 - TOP, room = Math.min(width, MOST_WIDE) - 2 * SIDE;
            // As wide as high: a lying one leaves a quarter of that free, which the next larger one may take.
            float size = board.print().photo().tall() ? Math.min(high, room / 0.75F) : Math.min(high / 0.75F, room);
            graphics.pose().pushPose();
            graphics.pose().translate(width / 2.0F - size / 2.0F, TOP + high / 2.0F - size / 2.0F, 0.0F);
            graphics.pose().scale(size / 16.0F, size / 16.0F, 1.0F);
            graphics.renderFakeItem(Prints.stack(board.print().photo(), board.print().frame()), 0, 0);
            graphics.pose().popPose();
        }
        int titleY = board.held() ? TITLE_Y : rowsTop - 21;
        PageLook.title(graphics, font, board.print().photo().title(), width / 2, titleY, Math.min(width, MOST_WIDE) / 2);
        boolean says = board.said().isPresent() && Util.getMillis() - saidAt < SAID;
        Component line = says ? board.said().get() : board.print().photo().line();
        int room = Math.min(width - 2 * SIDE, MOST_WIDE);
        PageLook.fitted(graphics, font, line, (width - Math.min(room, font.width(line))) / 2, foot, room, says ? GOLD : GREY);
    }
}
