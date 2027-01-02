package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.hide.HideView.Heat;
import io.github.masteryoga1.bleach.hide.HideView.Loud;
import io.github.masteryoga1.bleach.hide.HideView.Part;
import io.github.masteryoga1.bleach.hide.HideView.Role;
import io.github.masteryoga1.bleach.soul.HideGame;
import io.github.masteryoga1.bleach.soul.Race;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * What one who plays hide-and-seek reads on its screen: the clock and how many are still hidden; of one that hides how loud its power
 * is and how much breath it has; of one that seeks how soon it can feel for them again and how near it is. Who counts sees nothing at
 * all, and no name over a head gives anybody away. The server tells it how it stands ({@link HideView}) as that changes.
 */
public final class HideHud {
    public static final ResourceLocation ID = BleachMod.id("hide"), EYES = BleachMod.id("hide_eyes");

    private static final int WHITE = 0xFFFFFF, GREY = 0xB8C0CC, GOLD = 0xFFD27F, GREEN = 0x7FE08A, RED = 0xFF6B6B, ORANGE = 0xFFA94D, BLUE = 0x8FD3FF, VIOLET = 0xB48CFF;
    private static final int TOP = 6, BAR = 82, ABOVE = 96;
    /** How long the eyes take to open once one has counted to the end, in ticks. */
    private static final float OPENS = 12.0F;

    @Nullable
    private static HideView view;
    /** When one that counted opened its eyes, in game time. */
    private static long opensAt;

    private HideHud() {
    }

    /** How the game stands this player is in, or null. */
    @Nullable
    public static HideView view() {
        return view;
    }

    static void set(@Nullable HideView now) {
        if (view != null && view.counts() && now != null && !now.counts() && Minecraft.getInstance().level != null) {
            opensAt = Minecraft.getInstance().level.getGameTime();
            StageStart.shutPage();
        }
        if (now != null && now.part() == Part.HIDE && view != null && view.part() != Part.HIDE) {
            StageStart.shutPage();
        }
        view = now;
    }

    /** Whether nothing else on the screen may tell where anybody is now. */
    static boolean secret() {
        return view != null && (view.part() == Part.HIDE || view.part() == Part.SEEK);
    }

    static void onNameTag(RenderNameTagEvent event) {
        if (secret() && event.getEntity() instanceof Player) {
            event.setCanRender(TriState.FALSE);
        }
    }

    /** While it is held at the den it goes at no speed at all, which is no reason to look through a spyglass. */
    static void onFov(ComputeFovModifierEvent event) {
        AttributeInstance speed = event.getPlayer().getAttribute(Attributes.MOVEMENT_SPEED);
        if (view != null && speed != null && speed.hasModifier(Race.STANDS)) {
            event.setNewFovModifier(1.0F);
        }
    }

    /** The shut eyes of who counts: two lids, which open as it begins to seek. */
    public static void renderEyes(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (view == null || player == null || view.role() != Role.SEEKER || !secret()) {
            return;
        }
        float shut = view.counts() ? 1.0F : 1.0F - ((player.level().getGameTime() - opensAt) + deltaTracker.getGameTimeDeltaPartialTick(false)) / OPENS;
        if (shut <= 0.0F) {
            return;
        }
        int wide = graphics.guiWidth(), high = graphics.guiHeight(), lid = Mth.ceil(high / 2.0F * Mth.clamp(shut, 0.0F, 1.0F));
        graphics.fill(0, 0, wide, lid, 0xFF120C1C);
        graphics.fill(0, high - lid, wide, high, 0xFF120C1C);
        graphics.fillGradient(0, lid - 14, wide, lid, 0x003A2A55, 0xFF3A2A55);
        graphics.fillGradient(0, high - lid, wide, high - lid + 14, 0xFF3A2A55, 0x003A2A55);
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (view == null || player == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Font font = minecraft.font;
        int middle = graphics.guiWidth() / 2;
        double now = player.level().getGameTime() + (double) deltaTracker.getGameTimeDeltaPartialTick(false);
        int seconds = Mth.ceil(Math.max(0.0, view.ends() - now) / 20.0);
        if (view.part() != Part.OVER) {
            big(graphics, font, Component.literal(String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)), middle, TOP, 2.0F, view.part() == Part.SEEK && seconds <= 30 ? ORANGE : WHITE);
        }
        int y = TOP + 20;
        graphics.drawCenteredString(font, switch (view.part()) {
            case WAIT -> Component.translatable("hud.bleach.hide.wait", view.hidden());
            case HIDE -> Component.translatable(view.hides() ? "hud.bleach.hide.hide" : "hud.bleach.hide.count");
            case SEEK -> Component.translatable("hud.bleach.hide." + view.role().name().toLowerCase(Locale.ROOT));
            case OVER -> view.place().title();
        }, middle, y, GOLD);
        if (view.part() == Part.SEEK) {
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.hide.left", view.hidden(), view.hiders()), middle, y + 11, view.hides() ? GREEN : WHITE);
        }
        if (view.counts() && seconds > HideGame.HIDE_TICKS / 20 - 3) {
            // The title says first what it is to do.
            return;
        }
        if (view.counts()) {
            big(graphics, font, Component.literal(String.valueOf(seconds)), middle, graphics.guiHeight() / 2 - 44, 5.0F, VIOLET);
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.hide.no_peeking"), middle, graphics.guiHeight() / 2 + 8, GREY);
        } else if (view.hides()) {
            power(graphics, font, middle, graphics.guiHeight() - ABOVE);
            if (view.part() == Part.SEEK && view.pulseAt() > now) {
                warn(graphics, font, middle, now);
            }
        } else if (view.part() == Part.SEEK) {
            sense(graphics, font, middle, graphics.guiHeight() - ABOVE, now);
        }
    }

    private static void big(GuiGraphics graphics, Font font, Component words, int x, int y, float scale, int colour) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawCenteredString(font, words, 0, 0, colour);
        pose.popPose();
    }

    /** How loud its power is, as so many strokes that grow, in words, and under them how much breath it has left. */
    private static void power(GuiGraphics graphics, Font font, int x, int y) {
        Loud loud = view.loud();
        int colour = switch (loud) {
            case HELD -> GREEN;
            case STILL -> BLUE;
            case WALKS -> ORANGE;
            case LOUD -> RED;
        };
        Component words = Component.translatable("hud.bleach.hide.loud." + loud.name().toLowerCase(Locale.ROOT));
        int left = x - (font.width(words) + 20) / 2;
        for (int i = 0; i < 4; i++) {
            int high = 2 + i * 2, at = left + i * 4;
            graphics.fill(at - 1, y + 7 - high, at + 3, y + 9, 0xA0000000);
            graphics.fill(at, y + 8 - high, at + 2, y + 8, 0xFF000000 | (i <= loud.ordinal() ? colour : 0x4A505C));
        }
        graphics.drawString(font, words, left + 20, y, colour);
        float share = view.breath() / (float) HideView.BREATH;
        PageLook.bar(graphics, x - BAR / 2, y + 12, BAR, 3, share, 0xFF000000 | (share > 0.35F ? GREEN : RED));
        if (view.part() == Part.HIDE || loud == Loud.HELD) {
            graphics.drawCenteredString(font, Component.translatable(view.part() == Part.HIDE ? "hud.bleach.hide.hold" : "hud.bleach.hide.breath", Component.keybind("key.sneak")), x, y + 18, GREY);
        }
    }

    /** A seeker is about to feel for it: the edges of the screen glow, and it is told what to do. */
    private static void warn(GuiGraphics graphics, Font font, int x, double now) {
        int wide = graphics.guiWidth(), high = graphics.guiHeight(), glow = (int) (150 + 60 * Math.sin(now * 0.9)) << 24 | VIOLET, none = VIOLET;
        graphics.fillGradient(0, 0, wide, high / 7, glow, none);
        graphics.fillGradient(0, high - high / 7, wide, high, none, glow);
        big(graphics, font, Component.translatable("hud.bleach.hide.feels_for_you"), x, high / 4, 1.5F, WHITE);
        boolean held = view.loud() == Loud.HELD;
        big(graphics, font, Component.translatable(held ? "hud.bleach.hide.stay" : "hud.bleach.hide.sneak", Component.keybind("key.sneak")), x, high / 4 + 16, 1.5F, held ? GREEN : ORANGE);
    }

    /** How soon it can feel for them again, and how near the nearest was as it last did. */
    private static void sense(GuiGraphics graphics, Font font, int x, int y, double now) {
        double wait = view.role() == Role.SEEKER ? HideGame.WAIT_TICKS : HideGame.HELPER_WAIT_TICKS;
        float share = (float) Mth.clamp(1.0 - (view.readyAt() - now) / wait, 0.0, 1.0);
        PageLook.bar(graphics, x - BAR / 2, y, BAR, 3, share, 0xFF000000 | (share < 1.0F ? GREY : VIOLET));
        if (view.pulseAt() > now) {
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.hide.feeling"), x, y + 6, VIOLET);
        } else if (view.heat() != Heat.NONE) {
            big(graphics, font, Component.translatable("hud.bleach.hide.heat." + view.heat().name().toLowerCase(Locale.ROOT)), x, y + 6, 1.5F, view.heat() == Heat.HOT ? RED : view.heat() == Heat.WARM ? ORANGE : BLUE);
        } else if (share >= 1.0F) {
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.hide.sense", SenseKeys.SENSE.getTranslatedKeyMessage()), x, y + 6, WHITE);
        }
    }
}
