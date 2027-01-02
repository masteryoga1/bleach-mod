package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.race.RaceMedal;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.race.RaceView;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.RaceStep;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

import javax.annotation.Nullable;

/**
 * What one who races reads on its screen: the clock over the middle, which ring it is at and which place it has, an arrow to the next
 * ring, and under the crosshair how soon it can step again. The server tells it how it stands ({@link RaceView}) as that changes.
 */
public final class RaceHud {
    public static final ResourceLocation ID = BleachMod.id("race");

    private static final int WHITE = 0xFFFFFF, GREY = 0xB8C0CC, GOLD = 0xFFD27F, GREEN = 0x7FE08A;
    private static final int TOP = 6, BAR = 46, UNDER_CROSSHAIR = 20, BURST = 28;
    /** The arrow as it points ahead: how far each of its rows reaches to both sides, from its tip down. */
    private static final int[] ARROW = {0, 1, 2, 3, 4, 5, 2, 2, 2, 2};

    /** How long before the start the numbers come up, in ticks. */
    private static final int COUNTED = 60;

    @Nullable
    private static RaceView view;
    /** Whether the last seconds before this start are counted already. The start itself may be put off while the track is laid. */
    private static boolean counted;

    private RaceHud() {
    }

    /** How the race stands this player is in, or null. */
    @Nullable
    public static RaceView view() {
        return view;
    }

    static void set(@Nullable RaceView now) {
        RaceView before = view;
        view = now;
        ClientLevel level = Minecraft.getInstance().level;
        if (now != null && before != null && level != null && now.goesAt() == before.goesAt() && now.passed() == before.passed() + 1) {
            burst(level, now.track().next(before.passed()));
        }
    }

    /** A page opened while it waited is shut as the last seconds are counted. */
    static void tick(Minecraft minecraft) {
        if (view == null || view.going()) {
            counted = false;
        } else if (!counted && minecraft.level != null && view.goesAt() - minecraft.level.getGameTime() <= COUNTED) {
            counted = true;
            StageStart.shutPage();
        }
    }

    /** The ring it has just been through goes up in sparks. */
    private static void burst(ClientLevel level, RaceTrack.Ring ring) {
        Vec3 right = new Vec3(-ring.way().z, 0.0, ring.way().x).normalize(), up = ring.way().cross(right);
        PowerTint tint = PowerTint.of(RaceRings.NEXT);
        for (int i = 0; i < BURST; i++) {
            double turn = Math.PI * 2.0 * i / BURST;
            Vec3 out = right.scale(Math.cos(turn)).add(up.scale(Math.sin(turn))), at = ring.middle().add(out.scale(ring.wide())), way = out.scale(0.12).add(ring.way().scale(0.12));
            level.addParticle(tint.spark(0.9F, 14), true, at.x, at.y, at.z, way.x, way.y, way.z);
        }
    }

    /** While it is held at the start it goes at no speed at all, which is no reason to look through a spyglass. */
    static void onFov(ComputeFovModifierEvent event) {
        AttributeInstance speed = event.getPlayer().getAttribute(Attributes.MOVEMENT_SPEED);
        // It is let go a moment after it is told so.
        if (view != null && (!view.going() || speed != null && speed.hasModifier(Race.STANDS))) {
            event.setNewFovModifier(1.0F);
        }
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (view == null || player == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Font font = minecraft.font;
        int middle = graphics.guiWidth() / 2, rings = view.track().rings().size();
        float now = (float) (player.level().getGameTime() - view.goesAt()) + deltaTracker.getGameTimeDeltaPartialTick(false);
        int time = view.done() ? view.time() : view.going() ? Math.max(0, (int) (now * 50.0F)) : 0;
        PoseStack pose = graphics.pose();
        if (time > 0 || !view.done()) {
            pose.pushPose();
            pose.translate(middle, TOP, 0.0F);
            pose.scale(2.0F, 2.0F, 1.0F);
            graphics.drawCenteredString(font, RaceRecord.read(time), 0, 0, view.done() ? GREEN : view.best() > 0 && time > view.best() ? GREY : WHITE);
            pose.popPose();
        }
        int y = TOP + 20;
        Component line = Component.translatable("hud.bleach.race.ring", Math.min(view.passed() % rings + 1, rings), rings, Math.min(view.passed() / rings + 1, RaceTrack.LAPS), RaceTrack.LAPS);
        graphics.drawCenteredString(font, view.done() ? view.track().title() : line, middle, y, GOLD);
        y += 11;
        if (view.racers() > 1) {
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.race.place", view.place(), view.racers()), middle, y, view.place() == 1 ? GREEN : WHITE);
            y += 11;
        }
        if (view.best() > 0) {
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.race.best", RaceRecord.read(view.best())), middle, y, GREY);
            y += 11;
        }
        RaceMedal medal = RaceMedal.after(view.track(), view.best());
        if (!view.done() && medal != null) {
            graphics.drawCenteredString(font, Component.translatable("hud.bleach.race.medal", medal.title(), RaceRecord.read(view.track().limit(medal))), middle, y, GREY);
            y += 11;
        }
        if (!view.done()) {
            arrow(graphics, font, player, view.track().next(view.passed()).middle(), middle, y + 2, RaceRings.NEXT, deltaTracker.getGameTimeDeltaPartialTick(false));
        }
        // Before and after it, the words in the middle of the screen stand there.
        if (view.going() && !view.done()) {
            step(graphics, font, middle, graphics.guiHeight() / 2 + UNDER_CROSSHAIR, player.level().getGameTime() + (double) deltaTracker.getGameTimeDeltaPartialTick(false));
        }
    }

    /** An arrow the way this place is from where this player looks, and how far off that is and whether over it or under it. */
    static void arrow(GuiGraphics graphics, Font font, LocalPlayer player, Vec3 place, int x, int y, int colour, float partialTick) {
        Vec3 to = place.subtract(player.getEyePosition(partialTick));
        float turned = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - player.getViewYRot(partialTick));
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y + 7.0F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(turned));
        pose.translate(-0.5F, -5.0F, 0.0F);
        for (int row = 0; row < ARROW.length; row++) {
            graphics.fill(-ARROW[row] - 1, row, ARROW[row] + 2, row + 1, 0xC0000000);
        }
        for (int row = 0; row < ARROW.length; row++) {
            graphics.fill(-ARROW[row], row, ARROW[row] + 1, row + 1, 0xFF000000 | colour);
        }
        pose.popPose();
        String far = Math.round(to.length()) + (to.y > 4.0 ? " ▲" : to.y < -4.0 ? " ▼" : "");
        graphics.drawString(font, far, x + 12, y + 3, WHITE);
    }

    /** How soon it can step again, in the colour of its step, whose name and key are there once it can. */
    private static void step(GuiGraphics graphics, Font font, int x, int y, double now) {
        float share = (float) Mth.clamp(1.0 - (view.readyAt() - now) / RaceStep.WAIT, 0.0, 1.0);
        PageLook.bar(graphics, x - BAR / 2, y, BAR, 3, share, 0xFF000000 | (share < 1.0F ? GREY : view.step().colour()));
        if (share >= 1.0F) {
            Component name = Component.translatable("hud.bleach.race.step", view.step().title(), BleachClient.FLASH_STEP_KEY.getTranslatedKeyMessage());
            graphics.drawCenteredString(font, name, x, y + 6, WHITE);
        }
    }
}
