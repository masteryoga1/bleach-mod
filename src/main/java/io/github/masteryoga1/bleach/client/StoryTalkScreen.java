package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.story.StoryFace;
import io.github.masteryoga1.bleach.story.StoryLine;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Somebody of the story adventure speaks: a box at the foot of the screen with its face, its name and its words, which come letter by
 * letter with a little voice. A click anywhere, the space bar or Enter shows all of a line at once, and then the next; Escape shuts it.
 */
public final class StoryTalkScreen extends Screen {
    private static final int WIDE = 330, HIGH = 78, EDGE = 9, FACE = 48, LINE = 11, OVER_HOTBAR = 44;
    private static final int NAME = 0xFFD27F, WORDS = 0xF4F0FF, FAINT = 0xA49CC0;
    /** How many letters come in a tick, and with how many the voice is heard once. */
    private static final double LETTERS = 1.6;
    private static final int VOICE = 4;
    /** How long what is said waits for another page to be shut. */
    private static final int WAITS_TICKS = 60 * 20;

    private static int waitingId, waits;
    private static List<StoryLine> waiting = List.of();

    private final int id;
    private final List<StoryLine> lines;
    private int at, left, top, wide;
    private List<String> rows = List.of();
    private double letters;
    private int all, heard;
    private boolean told;

    private StoryTalkScreen(int id, List<StoryLine> lines) {
        super(lines.getFirst().who().title());
        this.id = id;
        this.lines = lines;
    }

    /** Somebody says this; with no lines, it has said enough. */
    static void says(int id, List<StoryLine> lines) {
        Minecraft minecraft = Minecraft.getInstance();
        if (lines.isEmpty()) {
            if (waitingId == id) {
                waiting = List.of();
            }
            if (minecraft.screen instanceof StoryTalkScreen screen && screen.id == id) {
                screen.onClose();
            }
        } else if (minecraft.screen == null || minecraft.screen instanceof StoryTalkScreen) {
            minecraft.setScreen(new StoryTalkScreen(id, lines));
        } else {
            waitingId = id;
            waiting = lines;
            waits = WAITS_TICKS;
        }
    }

    static void forget() {
        waiting = List.of();
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (waiting.isEmpty()) {
            return;
        }
        if (--waits <= 0) {
            waiting = List.of();
        } else if (minecraft.screen == null && minecraft.player != null) {
            List<StoryLine> lines = waiting;
            waiting = List.of();
            minecraft.setScreen(new StoryTalkScreen(waitingId, lines));
        }
    }

    /** What it says now. */
    @Nullable
    StoryLine line() {
        return at < lines.size() ? lines.get(at) : null;
    }

    @Override
    protected void init() {
        wide = Math.min(WIDE, width - 12);
        left = (width - wide) / 2;
        top = height - HIGH - OVER_HOTBAR;
        write(false);
    }

    private void write(boolean anew) {
        List<FormattedText> split = font.getSplitter().splitLines(lines.get(at).words(), wide - FACE - 3 * EDGE, Style.EMPTY);
        rows = split.stream().map(FormattedText::getString).toList();
        all = rows.stream().mapToInt(String::length).sum();
        if (anew) {
            letters = 0;
            heard = 0;
        }
    }

    @Override
    public void tick() {
        if (letters >= all) {
            return;
        }
        letters = Math.min(all, letters + LETTERS);
        if (letters >= heard + VOICE) {
            heard = (int) letters;
            StoryFace who = lines.get(at).who();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), who.voice() * (0.94F + 0.12F * (float) Math.random()), 0.16F));
        }
    }

    /** All of this line at once, or the next one, or none any more. */
    private void next() {
        if (letters < all) {
            letters = all;
            heard = all;
        } else if (at + 1 < lines.size()) {
            at++;
            write(true);
        } else {
            onClose();
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        next();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || minecraft.options.keyInventory.matches(key, scan)
                || minecraft.options.keyUse.matches(key, scan)) {
            next();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** However it is shut: it goes on for those who are with this one. */
    @Override
    public void removed() {
        if (!told) {
            told = true;
            if (id > 0 && minecraft.getConnection() != null) {
                BleachNetwork.requestStoryRead(id);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The world stays as it is behind it. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        PageLook.sheet(graphics, left, top, left + wide, top + HIGH);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        StoryFace who = lines.get(at).who();
        int x = left + EDGE, y = top + EDGE;
        graphics.fill(x, y, x + FACE + 2, y + FACE + 2, 0xFF2A2440);
        face(graphics, who, x + 1, y + 1, FACE);
        x += FACE + EDGE + 2;
        graphics.drawString(font, who.title(), x, y, NAME);
        PageLook.rule(graphics, x, y + 10, wide - FACE - 3 * EDGE);
        y += 15;
        int shown = (int) Math.min(all, letters + (letters < all ? partialTick * LETTERS : 0.0));
        for (String row : rows) {
            graphics.drawString(font, row.substring(0, Math.min(row.length(), Math.max(0, shown))), x, y, WORDS);
            shown -= row.length();
            y += LINE;
        }
        String page = (at + 1) + " / " + lines.size();
        int foot = top + HIGH - EDGE - 6;
        graphics.drawString(font, page, left + EDGE + (FACE + 2 - font.width(page)) / 2, foot, FAINT);
        if (letters >= all && Util.getMillis() / 400L % 2L == 0L) {
            Component go = Component.translatable("screen.bleach.story.talk." + (at + 1 < lines.size() ? "next" : "end"));
            graphics.drawString(font, go, left + wide - EDGE - font.width(go), foot, NAME);
        }
    }

    /** The face of one of them, so big. */
    static void face(GuiGraphics graphics, StoryFace who, int x, int y, int size) {
        if (who.look() != null) {
            CupFaces.draw(graphics, who.look(), x, y, size);
        } else {
            ResourceLocation picture = BleachMod.id("textures/gui/story/" + who.key() + ".png");
            RenderSystem.enableBlend();
            graphics.blit(picture, x, y, size, size, 0.0F, 0.0F, 24, 24, 24, 24);
        }
    }
}
