package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.hunt.Hunt;
import io.github.masteryoga1.bleach.hunt.HuntStop;
import io.github.masteryoga1.bleach.hunt.HuntView;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

/**
 * What the map of a treasure hunt says while it is in hand, on a sheet of old paper at the top of the screen: the clue, how warm it is
 * here and whether it gets warmer, which way one looks where the clue tells of steps, and the help that was asked for.
 */
public final class HuntHud {
    public static final ResourceLocation ID = BleachMod.id("hunt");
    private static final ResourceLocation PAPER = BleachMod.id("page/parchment");
    private static final int INK = 0x4A3018, FAINT = 0x8A6A44, RED = 0xB02818, GREEN = 0x2F7A2A, GOLD = 0xFFD23C;
    /** How wide it is at most, and how much is left free beside it: on the left stands how the friends are. */
    private static final int WIDE = 212, LEFT = 108, RIGHT = 4, TOP = 4, EDGE = 7, LINE = 10;
    /** The colours from ice cold to burning hot. */
    private static final int[] WARMTH = {0xFFE8341C, 0xFFF07818, 0xFFF0B428, 0xFF88B850, 0xFF50A0D0, 0xFF4470D8};

    @Nullable
    private static HuntView view;

    private HuntHud() {
    }

    /** How the hunt stands this player is in, as far as its map has told; or null. */
    @Nullable
    public static HuntView view() {
        return view;
    }

    static void set(@Nullable HuntView now) {
        view = now;
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (view == null || player == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()
                || !player.getMainHandItem().is(ModItems.TREASURE_MAP) && !player.getOffhandItem().is(ModItems.TREASURE_MAP)) {
            return;
        }
        Font font = minecraft.font;
        int wide = Math.min(WIDE, graphics.guiWidth() - LEFT - RIGHT), x = Math.max(LEFT, (graphics.guiWidth() - wide) / 2), room = wide - 2 * EDGE;
        List<FormattedCharSequence> clue = font.split(view.read(), room);
        List<FormattedCharSequence> hint = new ArrayList<>();
        view.hint().ifPresent(said -> hint.addAll(font.split(said, room)));
        boolean steps = view.way() >= 0;
        int high = 2 * EDGE + LINE + 2 + clue.size() * LINE + (steps ? LINE + 1 : 0) + (view.elsewhere() ? 0 : 20) + (hint.isEmpty() ? 0 : hint.size() * LINE + 2) - 2;
        RenderSystem.enableBlend();
        graphics.blitSprite(PAPER, x, TOP, wide, high);
        int left = x + EDGE, y = TOP + EDGE;
        graphics.drawString(font, view.clue() < Hunt.STOPS ? Component.translatable("hud.bleach.hunt.clue", view.clue(), Hunt.STOPS) : Component.translatable(view.clue() == Hunt.STOPS ? "hud.bleach.hunt.last" : "hud.bleach.hunt.open"), left, y, view.clue() < Hunt.STOPS ? FAINT : RED, false);
        if (view.clue() < Hunt.STOPS) {
            Component land = view.land().title();
            graphics.drawString(font, land, left + room - font.width(land), y, FAINT, false);
        }
        y += LINE + 2;
        for (FormattedCharSequence line : clue) {
            graphics.drawString(font, line, left, y, INK, false);
            y += LINE;
        }
        if (steps) {
            // Turn until it says so: no compass has to be read.
            int looks = HuntStop.looking(player.getViewYRot(deltaTracker.getGameTimeDeltaPartialTick(false)));
            graphics.drawString(font, Component.translatable("hud.bleach.hunt.look" + (looks == view.way() ? ".right" : ""), HuntStop.way(looks)), left, y, looks == view.way() ? GREEN : FAINT, false);
            y += LINE + 1;
        }
        if (!view.elsewhere()) {
            int warmth = HuntView.warmth(view.heat());
            PageLook.bar(graphics, left + 1, y + 2, room - 2, 5, (float) view.heat() / HuntView.HOTTEST, WARMTH[warmth]);
            y += 10;
            Component words = Component.translatable("hud.bleach.hunt.warmth." + warmth), trend = Component.translatable("hud.bleach.hunt." + (view.trend() > 0 ? "warmer" : "colder"));
            graphics.drawString(font, words, left, y, warmth < 2 ? RED : INK, false);
            if (view.trend() != 0 && font.width(words) + font.width(trend) + 4 <= room) {
                graphics.drawString(font, trend, left + room - font.width(trend), y, view.trend() > 0 ? GREEN : FAINT, false);
            }
            y += LINE;
        }
        if (!hint.isEmpty()) {
            y += 2;
            for (FormattedCharSequence line : hint) {
                graphics.drawString(font, line, left, y, GREEN, false);
                y += LINE;
            }
        }
        if (view.target().isPresent() && !view.elsewhere()) {
            RaceHud.arrow(graphics, font, player, Vec3.atCenterOf(view.target().get()), x + wide / 2, TOP + high + 3, GOLD, deltaTracker.getGameTimeDeltaPartialTick(false));
        }
    }
}
