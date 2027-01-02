package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.story.Chapter;
import io.github.masteryoga1.bleach.story.StoryPage;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The page of the story adventure, off the page of fun things. Above, what there is to do now in the chapter one is in, or what the story is about; below, its
 * chapters, each with the jar of dreams there is for it and a button to play it; and under those the friends. The server says all of it
 * ({@link StoryPage}) and is asked again while the page is open.
 */
public final class StoryScreen extends Screen {
    private static final int MAX_PANEL = 340, TITLE_Y = 8, TOP = 24, LINE = 10, BETWEEN = 8;
    /** How far above the bottom the Done button's top edge is, and how high a chapter's row and the one of buttons under them stand. */
    private static final int DONE_TOP = 28, BUTTON = 20, ROW = 22, STEP = 22, PRESS = 62, JAR = 20;
    private static final int WORDS_LEAST = 40, WORDS_MOST = 76;
    private static final int ASK_TICKS = 20, ANSWER_TICKS = 100;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8070;

    /** The page it was opened from, or null. */
    @Nullable
    private final Screen parent;
    private StoryPage.Board board = StoryPage.Board.EMPTY;
    /** Why what was last asked for was not done, or null. */
    @Nullable
    private Component answer;
    private int ticks, answeredAt;
    /** Whether a chapter was asked for, or the way home: once it is there the page is gone, as it is out in the world. */
    private boolean begins, homes;
    private final Button[] plays = new Button[Chapter.values().length], joins = new Button[StoryPage.MATES];
    private Button friends, stop, home;

    public StoryScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.story"));
        this.parent = parent;
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    public void update(StoryPage.Board fresh, @Nullable Component why) {
        board = fresh;
        if (why != null) {
            answer = why;
            answeredAt = ticks;
            begins = false;
        }
        if (begins && (homes || board.now().isPresent()) && minecraft != null) {
            minecraft.setScreen(null);
            return;
        }
        buttons();
    }

    /** What the page shows (the smoke test reads it). */
    public StoryPage.Board board() {
        return board;
    }

    /** The button that plays this chapter (the smoke test looks at it). */
    public Button playButton(Chapter chapter) {
        return plays[chapter.ordinal()];
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int half() {
        return (panelWidth() - BETWEEN) / 2;
    }

    /** Where the first chapter's row is. */
    private int rows() {
        return TOP + Mth.clamp(height - DONE_TOP - 4 - TOP - plays.length * ROW - STEP, WORDS_LEAST, WORDS_MOST);
    }

    private int row(Chapter chapter) {
        return rows() + chapter.ordinal() * ROW;
    }

    // ---- The buttons ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        for (Chapter chapter : Chapter.values()) {
            plays[chapter.ordinal()] = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.story.play"), button -> begin(StoryPage.Act.PLAY, chapter, Util.NIL_UUID))
                    .bounds(left() + panelWidth() - PRESS, row(chapter) + 1, PRESS, BUTTON - 1).build(PageLook.Plate::new));
        }
        int x = left(), right = x + half() + BETWEEN, y = rows() + plays.length * ROW + 1;
        friends = own("friends", x, y, button -> ask(StoryPage.Act.FRIENDS));
        stop = own("stop", right, y, button -> ask(StoryPage.Act.STOP));
        home = own("home", right, y, button -> begin(StoryPage.Act.HOME, Chapter.TOWN, Util.NIL_UUID));
        for (int each = 0; each < joins.length; each++) {
            int which = each;
            joins[each] = own("join", each == 0 ? x : right, y, button -> {
                if (which < board.mates().size()) {
                    begin(StoryPage.Act.JOIN, Chapter.TOWN, board.mates().get(which).id());
                }
            });
        }
        buttons();
        ask(StoryPage.Act.LOOK);
    }

    private Button own(String words, int x, int y, Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.translatable("screen.bleach.story." + words), press).bounds(x, y, half(), BUTTON).build(PageLook.Plate::new));
    }

    private void begin(StoryPage.Act act, Chapter chapter, UUID friend) {
        begins = true;
        homes = act == StoryPage.Act.HOME;
        answer = null;
        BleachNetwork.requestStoryAct(act, chapter.ordinal(), friend);
    }

    private void ask(StoryPage.Act act) {
        answer = null;
        BleachNetwork.requestStoryAct(act, 0, Util.NIL_UUID);
    }

    private void buttons() {
        if (friends == null) {
            return;
        }
        StoryPage.Now now = board.now().orElse(null);
        for (Chapter chapter : Chapter.values()) {
            Button play = playButton(chapter);
            boolean here = now != null && now.chapter() == chapter.ordinal();
            // Where it goes on near by the corner of the screen shows the way, and there is no button for it.
            play.visible = now == null ? board.opens(chapter) : here && now.far();
            play.active = now != null || board.not().isEmpty();
            play.setMessage(Component.translatable("screen.bleach.story." + (here ? "door" : board.has(chapter) ? "again" : "play")));
            play.setTooltip(here ? Tooltip.create(Component.translatable("screen.bleach.story.door.what")) : null);
        }
        friends.visible = stop.visible = now != null;
        home.visible = now == null && board.home();
        for (int each = 0; each < joins.length; each++) {
            joins[each].visible = now == null && each < board.mates().size() && !(each == 1 && home.visible);
            if (joins[each].visible) {
                StoryPage.Mate mate = board.mates().get(each);
                joins[each].setMessage(Component.translatable("screen.bleach.story.join", mate.name()));
                joins[each].setTooltip(Tooltip.create(Component.translatable("screen.bleach.story.join.what", mate.name(), Chapter.values()[Mth.clamp(mate.chapter(), 0, plays.length - 1)].title())));
            }
        }
    }

    @Override
    public void tick() {
        if (++ticks - answeredAt > ANSWER_TICKS) {
            answer = null;
        }
        if (ticks % ASK_TICKS == 0) {
            BleachNetwork.requestStoryAct(StoryPage.Act.LOOK, 0, Util.NIL_UUID);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- What is written ----

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - DONE_TOP - 2);
        for (Chapter chapter : Chapter.values()) {
            boolean here = board.now().filter(now -> now.chapter() == chapter.ordinal()).isPresent();
            int y = row(chapter);
            graphics.fill(left() - 2, y, left() + panelWidth() + 2, y + ROW - 1, here ? 0x50FFD27F : 0x30000000);
            graphics.fill(left(), y + 1, left() + JAR - 1, y + ROW - 2, 0xFF2A2440);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        words(graphics);
        for (Chapter chapter : Chapter.values()) {
            row(graphics, chapter);
            if (mouseX >= left() && mouseX < left() + JAR && mouseY >= row(chapter) && mouseY < row(chapter) + ROW - 1) {
                graphics.renderTooltip(font, font.split(Component.translatable("screen.bleach.story.jar", ModItems.DREAM_JARS.get(chapter.jar()).get().getDescription()), 180), mouseX, mouseY);
            }
        }
        if (board.now().isEmpty() && !home.visible && board.mates().isEmpty()) {
            PageLook.fitted(graphics, font, Component.translatable("screen.bleach.story.with_friends"), left(), rows() + plays.length * ROW + 7, panelWidth(), GREY);
        }
    }

    /** What there is to do now, or what the story is about. */
    private void words(GuiGraphics graphics) {
        int y = TOP, last = rows() - 2;
        StoryPage.Now now = board.now().orElse(null);
        if (now == null) {
            Component not = answer != null ? answer : board.not().filter(why -> !why.getString().isEmpty()).orElse(null);
            // Why not stands first: on a small screen there is not room for both.
            y = not == null ? y : lines(graphics, not, y, last, RED) + 2;
            lines(graphics, Component.translatable("screen.bleach.story." + (board.all() ? "what.all" : "what")), y, last, TEXT);
            return;
        }
        Chapter chapter = Chapter.values()[Mth.clamp(now.chapter(), 0, plays.length - 1)];
        PageLook.heading(graphics, font, Component.translatable("message.bleach.story.begun", chapter.number(), chapter.title()), left(), y, panelWidth(), GOLD);
        y = lines(graphics, now.read(), y + LINE + 3, last, WHITE) + 1;
        if (answer != null) {
            lines(graphics, answer, y, last, RED);
        } else if (!now.names().isEmpty() && y + LINE <= last) {
            PageLook.fitted(graphics, font, Component.translatable("screen.bleach.story.with", String.join(", ", now.names())), left(), y, panelWidth(), GREY);
        }
    }

    /** Writes as many lines of this as there is room for; where the next may stand. */
    private int lines(GuiGraphics graphics, Component words, int y, int last, int colour) {
        for (FormattedCharSequence line : font.split(words, panelWidth())) {
            if (y + LINE > last) {
                break;
            }
            graphics.drawString(font, line, left(), y, colour);
            y += LINE;
        }
        return y;
    }

    private void row(GuiGraphics graphics, Chapter chapter) {
        int y = row(chapter), x = left() + JAR + 4, room = panelWidth() - JAR - 4 - (playButton(chapter).visible ? PRESS + 4 : 0);
        boolean had = board.has(chapter), opens = board.opens(chapter), here = board.now().filter(now -> now.chapter() == chapter.ordinal()).isPresent();
        graphics.renderItem(new ItemStack(ModItems.DREAM_JARS.get(chapter.jar()).get()), left() + 1, y + 2);
        if (!had) {
            // Not its own yet: in the dark.
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 200.0F);
            graphics.fill(left(), y + 1, left() + JAR - 1, y + ROW - 2, 0xA0181428);
            graphics.pose().popPose();
        }
        PageLook.fitted(graphics, font, Component.translatable("message.bleach.story.begun", chapter.number(), chapter.title()), x, y + 2, room, opens ? WHITE : GREY);
        Component how = Component.translatable("screen.bleach.story.row." + (here ? playButton(chapter).visible ? "far" : "here" : had ? "done" : opens ? "next" : "before"), chapter.place());
        PageLook.fitted(graphics, font, how, x, y + 12, room, here ? GOLD : had ? GREEN : opens ? GOLD : GREY);
    }
}
