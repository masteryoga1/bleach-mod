package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.story.Chapter;
import io.github.masteryoga1.bleach.story.StoryEnd;
import io.github.masteryoga1.bleach.story.StoryFace;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** A chapter of the story adventure is over: who was in it, what one has for it, and three big buttons for what to do now. It comes once the big words are gone. */
public final class StoryEndScreen extends Screen {
    private static final int WIDE = 250, EDGE = 12, LINE = 11, FACE = 28, GAP = 6, BUTTON = 20;
    private static final int NAME = 0xFFD27F, WORDS = 0xF4F0FF, GIFT = 0x9CF08C;
    /** How long it waits for the big words, and how long for another page to be shut, in ticks. */
    private static final int AFTER_TICKS = 95, WAITS_TICKS = 30 * 20;

    @Nullable
    private static StoryEnd waiting;
    private static int waits;

    private final StoryEnd end;
    private final Chapter chapter;
    private List<FormattedCharSequence> rows = List.of();
    private int left, top, wide, high;

    private StoryEndScreen(StoryEnd end) {
        super(Component.translatable("message.bleach.story.done", end.which().number()));
        this.end = end;
        chapter = end.which();
    }

    static void comes(@Nullable StoryEnd end) {
        waiting = end;
        waits = 0;
    }

    static void onClientTick(ClientTickEvent.Post event) {
        if (waiting == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (++waits > WAITS_TICKS || StoryHud.view() != null) {
            // It went on by itself meanwhile.
            waiting = null;
        } else if (waits > AFTER_TICKS && minecraft.screen == null && minecraft.player != null && minecraft.player.isAlive()) {
            StoryEnd end = waiting;
            waiting = null;
            minecraft.setScreen(new StoryEndScreen(end));
        }
    }

    public StoryEnd end() {
        return end;
    }

    @Override
    protected void init() {
        wide = Math.min(WIDE, width - 12);
        rows = font.split(Component.translatable("story.bleach." + chapter.key() + ".done"), wide - 2 * EDGE);
        List<Button> buttons = new ArrayList<>();
        if (end.next()) {
            buttons.add(button("next", "story"));
        }
        if (end.home()) {
            buttons.add(button("home", "story home"));
        }
        buttons.add(button("stay", null));
        high = EDGE + 2 * LINE + 4 + FACE + GAP + rows.size() * LINE + GAP + end.gifts().size() * LINE + GAP + buttons.size() * (BUTTON + 3) + EDGE - 3;
        left = (width - wide) / 2;
        top = Math.max(2, (height - high) / 2);
        int y = top + high - EDGE - buttons.size() * (BUTTON + 3) + 3;
        for (Button each : buttons) {
            each.setRectangle(wide - 2 * EDGE, BUTTON, left + EDGE, y);
            addRenderableWidget(each);
            y += BUTTON + 3;
        }
    }

    private Button button(String words, @Nullable String command) {
        return Button.builder(Component.translatable("screen.bleach.story.end." + words), pressed -> {
            onClose();
            if (command != null && minecraft.player != null) {
                minecraft.player.connection.sendCommand(command);
            }
        }).build(PageLook.Plate::new);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The world stays as it is behind it. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        PageLook.sheet(graphics, left, top, left + wide, top + high);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int middle = left + wide / 2, y = top + EDGE;
        PageLook.title(graphics, font, title, middle, y, wide / 2 - EDGE);
        y += LINE;
        graphics.drawCenteredString(font, chapter.title(), middle, y, NAME);
        y += LINE + 4;
        List<StoryFace> faces = chapter.faces();
        int x = middle - ((faces.size() + 1) * (FACE + GAP) - GAP) / 2;
        for (StoryFace who : faces) {
            graphics.fill(x - 1, y - 1, x + FACE + 1, y + FACE + 1, 0xFF2A2440);
            StoryTalkScreen.face(graphics, who, x, y, FACE);
            x += FACE + GAP;
        }
        // And what Mugi gives for it.
        graphics.fill(x - 1, y - 1, x + FACE + 1, y + FACE + 1, 0xFF2A2440);
        graphics.pose().pushPose();
        graphics.pose().translate(x + 2.0F, y + 2.0F, 0.0F);
        graphics.pose().scale((FACE - 4) / 16.0F, (FACE - 4) / 16.0F, 1.0F);
        graphics.renderItem(new ItemStack(ModItems.DREAM_JARS.get(chapter.jar()).get()), 0, 0);
        graphics.pose().popPose();
        y += FACE + GAP;
        for (FormattedCharSequence row : rows) {
            graphics.drawCenteredString(font, row, middle, y, WORDS);
            y += LINE;
        }
        y += GAP;
        for (Component gift : end.gifts()) {
            graphics.drawCenteredString(font, gift, middle, y, GIFT);
            y += LINE;
        }
    }
}
