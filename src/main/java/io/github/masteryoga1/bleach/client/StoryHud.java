package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.StoryView;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What there is to do now in the story adventure, on a small sheet in the corner: in words, how much of it is done, and an arrow that leads there. */
public final class StoryHud {
    public static final ResourceLocation ID = BleachMod.id("story");
    private static final int WIDE = 138, EDGE = 6, LINE = 10, RIGHT = 3, TOP = 3, ARROW = 18;
    /** How far down it goes while the signs of effects are in that corner. */
    private static final int UNDER_EFFECTS = 52;
    private static final int TITLE = 0xFFD27F, WORDS = 0xF0ECFF, DONE = 0xFFE27A, OPEN = 0x6A6480, LEADS = 0xD8A8FF;

    @Nullable
    private static StoryView view;

    private StoryHud() {
    }

    @Nullable
    public static StoryView view() {
        return view;
    }

    static void set(@Nullable StoryView now) {
        view = now;
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (view == null || player == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Font font = minecraft.font;
        int room = WIDE - 2 * EDGE;
        List<FormattedCharSequence> read = font.split(view.read(), room);
        boolean counts = view.of() > 0;
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        Vec3 to = target(player, partialTick);
        int high = 2 * EDGE + LINE + 2 + read.size() * LINE + (counts || to != null ? ARROW : 0) - 1;
        int x = graphics.guiWidth() - WIDE - RIGHT, y = TOP + (player.getActiveEffects().stream().anyMatch(effect -> effect.showIcon()) ? UNDER_EFFECTS : 0);
        PageLook.sheet(graphics, x, y, x + WIDE, y + high);
        int left = x + EDGE;
        y += EDGE;
        PageLook.fitted(graphics, font, view.title(), left, y, room, TITLE);
        y += LINE + 2;
        for (FormattedCharSequence line : read) {
            graphics.drawString(font, line, left, y, WORDS);
            y += LINE;
        }
        y += 2;
        if (to != null) {
            RaceHud.arrow(graphics, font, player, to, left + 7, y, LEADS, partialTick);
        }
        if (counts) {
            count(graphics, font, left + room, y + 3);
        }
        RenderSystem.disableBlend();
    }

    /** A dot for each, filled as it is done; or numbers where there are many. */
    private static void count(GuiGraphics graphics, Font font, int right, int y) {
        if (view.of() > 8) {
            String words = view.done() + " / " + view.of();
            graphics.drawString(font, words, right - font.width(words), y, DONE);
            return;
        }
        for (int i = 0; i < view.of(); i++) {
            int x = right - (view.of() - i) * 8 + 1, colour = 0xFF000000 | (i < view.done() ? DONE : OPEN);
            graphics.fill(x + 1, y, x + 5, y + 6, colour);
            graphics.fill(x, y + 1, x + 6, y + 5, colour);
        }
    }

    /** Where the arrow points: to whom it is about, as long as that one is to be seen, or else to the place. */
    @Nullable
    private static Vec3 target(LocalPlayer player, float partialTick) {
        Entity one = view.who() < 0 ? null : player.level().getEntity(view.who());
        return one != null ? one.getEyePosition(partialTick) : view.at().equals(StoryView.NOWHERE) ? null : Vec3.atCenterOf(view.at());
    }
}
