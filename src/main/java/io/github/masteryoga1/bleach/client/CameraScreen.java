package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * What one sees looking through a camera: the world, a frame about what will be in the picture, and a row of buttons below. The round one takes it, at once or
 * after a count; the others have the player itself in the picture, strike a pose, or turn the picture on its side. Drawing with the mouse turns
 * the player, or with its other button goes round it, and the wheel brings all nearer. {@link CameraView} does the looking, and {@link PictureScreen} shows what it took.
 */
public final class CameraScreen extends Screen {
    private static final int TOP = 15, FOOT = 27, BUTTON = 20, GAP = 2, MOST_BUTTON = 74, SHUTTER = 24, SIDE = 4;
    /** The poses and dances to choose from: how wide and how high each is. */
    private static final int POSE_WIDE = 84, POSE_HIGH = 13;
    private static final int WHITE = 0xFFFFFF, GOLD = 0xFFD27F, SHADE = 0x78000000, LINE = 0xE0FFFFFF, CORNER = 0xFFFFD27F, THIRDS = 0x30FFFFFF;
    private static final ResourceLocation SHUTTER_UP = BleachMod.id("page/shutter"), SHUTTER_OVER = BleachMod.id("page/shutter_over");
    /** What it may count down from, in seconds; at first it takes the picture at once. */
    private static final int[] COUNTS = {0, 3, 5, 10};
    private static final int SECOND = 20;

    /** Which of the counts is set. It stays for the next time. */
    private static int count;

    private final List<Button> poses = new ArrayList<>();
    private boolean choosing;
    /** Ticks until it takes the picture, or below 0 while it does not count; and whether the next frame is the picture. */
    private int left = -1;
    private boolean snapping;
    @Nullable
    private Button self, pose, timer, tall, album;

    public CameraScreen() {
        super(Component.translatable("screen.bleach.camera"));
    }

    // ---- Where things are ----

    /** What will be in the picture: left, top, width and height. */
    private int[] frame() {
        return PictureBook.fit(CameraView.isTall(), SIDE, TOP, width - 2 * SIDE, height - TOP - FOOT);
    }

    @Override
    protected void init() {
        CameraView.raise();
        int wide = Math.min(MOST_BUTTON, (width - 2 * SIDE - SHUTTER - 6 * GAP) / 6), all = 6 * wide + SHUTTER + 6 * GAP, x = (width - all) / 2, y = height - BUTTON - 3;
        self = button("self", x, y, wide, () -> {
            CameraView.setSelf(!CameraView.isSelf());
            choose(false);
        });
        pose = button("pose", x += wide + GAP, y, wide, () -> {
            // One strikes a pose to be seen.
            if (!choosing && !CameraView.isSelf()) {
                CameraView.setSelf(true);
            }
            choose(!choosing);
        });
        timer = button("timer", x += wide + GAP, y, wide, () -> {
            count = (count + 1) % COUNTS.length;
            left = -1;
        });
        addRenderableWidget(new Shutter(x += wide + GAP, height - SHUTTER - 1));
        tall = button("tall", x += SHUTTER + GAP, y, wide, () -> CameraView.setTall(!CameraView.isTall()));
        album = button("album", x += wide + GAP, y, wide, () -> minecraft.setScreen(new AlbumScreen(this)));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(x + wide + GAP, y, wide, BUTTON).build(PageLook.Plate::new));
        poses.clear();
        List<Emote> first = Emote.all(false), second = Emote.all(true);
        int row = Math.min(POSE_HIGH, (height - TOP - FOOT - 4) / (first.size() + 1));
        for (boolean dances : new boolean[] {false, true}) {
            List<Emote> these = dances ? second : first;
            for (int each = 0; each < these.size(); each++) {
                Emote emote = these.get(each);
                poses.add(addRenderableWidget(Button.builder(emote.title(), button -> strike(Optional.of(emote)))
                        .bounds(SIDE + (dances ? POSE_WIDE + GAP : 0), TOP + 2 + each * row, POSE_WIDE, row - 1).build(PageLook.Plate::new)));
            }
        }
        poses.add(addRenderableWidget(Button.builder(Component.translatable("screen.bleach.camera.no_pose"), button -> strike(Optional.empty()))
                .bounds(SIDE, TOP + 2 + first.size() * row, 2 * POSE_WIDE + GAP, row - 1).build(PageLook.Plate::new)));
        choose(false);
        light();
    }

    private Button button(String name, int x, int y, int wide, Runnable press) {
        return addRenderableWidget(Button.builder(Component.translatable("screen.bleach.camera." + name), button -> {
            press.run();
            light();
        }).bounds(x, y, wide, BUTTON).tooltip(Tooltip.create(Component.translatable("screen.bleach.camera." + name + ".help"))).build(PageLook.Plate::new));
    }

    /** What is switched on is golden. */
    private void light() {
        self.setFGColor(CameraView.isSelf() ? GOLD : WHITE);
        pose.setFGColor(choosing || ClientEmotes.of(minecraft.player) != null ? GOLD : WHITE);
        timer.setFGColor(COUNTS[count] > 0 ? GOLD : WHITE);
        timer.setMessage(COUNTS[count] > 0 ? Component.translatable("screen.bleach.camera.timer.on", COUNTS[count]) : Component.translatable("screen.bleach.camera.timer"));
        tall.setFGColor(CameraView.isTall() ? GOLD : WHITE);
        album.setFGColor(CameraView.isFull() ? GOLD : WHITE);
    }

    private void choose(boolean now) {
        choosing = now;
        poses.forEach(each -> each.visible = now);
    }

    /** Strikes this pose, or stands again. (The smoke test does it too.) */
    public void strike(Optional<Emote> emote) {
        BleachNetwork.requestEmote(emote);
        choose(false);
    }

    /** Takes a picture, at once or after the count; pressed again as it counts, it does not. (The smoke test presses it.) */
    public void press() {
        if (snapping) {
            return;
        }
        if (CameraView.isFull()) {
            // There is no room for it; the album says so.
            minecraft.setScreen(new AlbumScreen(this));
        } else if (left >= 0) {
            left = -1;
        } else {
            choose(false);
            left = COUNTS[count] * SECOND;
            if (left == 0) {
                snap();
            }
        }
    }

    private void snap() {
        left = -1;
        snapping = true;
        int[] frame = frame();
        CameraView.snap(frame[0] / (float) width, frame[1] / (float) height, frame[2] / (float) width, frame[3] / (float) height, this::took);
    }

    private void took(Picture picture) {
        if (minecraft.screen != this) {
            return;
        }
        play(ModSounds.CAMERA_CLICK.get(), 1.0F);
        BleachNetwork.tellCamera(0);
        minecraft.setScreen(new PictureScreen(picture));
    }

    private void play(SoundEvent sound, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 1.0F));
    }

    @Override
    public void tick() {
        light();
        if (left < 0) {
            return;
        }
        if (left == 0) {
            snap();
            return;
        }
        if (left % SECOND == 0) {
            int seconds = left / SECOND;
            play(ModSounds.CAMERA_COUNT.get(), seconds == 1 ? 1.5F : 1.0F);
            BleachNetwork.tellCamera(seconds);
        }
        left--;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- Mouse and keys ----

    @Override
    public boolean mouseDragged(double x, double y, int button, double across, double down) {
        if (super.mouseDragged(x, y, button, across, down)) {
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || !CameraView.isSelf()) {
            CameraView.turn(across, down);
        } else {
            CameraView.goRound(across, down);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double notches) {
        CameraView.nearer(notches);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            press();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---- What is drawn ----

    /** Nothing: what is behind it is what it is about. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int[] frame = frame();
        int from = frame[0], top = frame[1], to = from + frame[2], foot = top + frame[3];
        graphics.fill(0, 0, width, top, SHADE);
        graphics.fill(0, foot, width, height, SHADE);
        graphics.fill(0, top, from, foot, SHADE);
        graphics.fill(to, top, width, foot, SHADE);
        graphics.renderOutline(from - 1, top - 1, frame[2] + 2, frame[3] + 2, LINE);
        for (int third = 1; third < 3; third++) {
            graphics.fill(from + frame[2] * third / 3, top, from + frame[2] * third / 3 + 1, foot, THIRDS);
            graphics.fill(from, top + frame[3] * third / 3, to, top + frame[3] * third / 3 + 1, THIRDS);
        }
        for (int corner = 0; corner < 4; corner++) {
            int x = corner % 2 == 0 ? from - 2 : to + 2, y = corner < 2 ? top - 2 : foot + 2, inX = corner % 2 == 0 ? 12 : -12, inY = corner < 2 ? 12 : -12;
            graphics.fill(Math.min(x, x + inX), Math.min(y, y + Mth.sign(inY) * 2), Math.max(x, x + inX), Math.max(y, y + Mth.sign(inY) * 2), CORNER);
            graphics.fill(Math.min(x, x + Mth.sign(inX) * 2), Math.min(y, y + inY), Math.max(x, x + Mth.sign(inX) * 2), Math.max(y, y + inY), CORNER);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Component line = CameraView.said() != null ? CameraView.said() : CameraView.isFull() ? Component.translatable("screen.bleach.camera.full", CameraView.most())
                : Component.translatable(CameraView.isSelf() ? "screen.bleach.camera.hint.self" : "screen.bleach.camera.hint");
        int room = width - 2 * SIDE;
        PageLook.fitted(graphics, font, line, (width - Math.min(room, font.width(line))) / 2, 3, room, CameraView.said() != null || CameraView.isFull() ? GOLD : WHITE);
        if (left > 0) {
            int[] frame = frame();
            String number = String.valueOf((left + SECOND - 1) / SECOND);
            float size = 4.0F + left % SECOND / (float) SECOND;
            graphics.pose().pushPose();
            graphics.pose().translate(frame[0] + frame[2] / 2.0F, frame[1] + frame[3] / 2.0F, 100.0F);
            graphics.pose().scale(size, size, 1.0F);
            graphics.drawString(font, number, -font.width(number) / 2, -font.lineHeight / 2, GOLD);
            graphics.pose().popPose();
        }
    }

    /** The round red one. */
    private final class Shutter extends Button {
        private Shutter(int x, int y) {
            super(Button.builder(Component.translatable("screen.bleach.camera.take"), button -> press()).bounds(x, y, SHUTTER, SHUTTER)
                    .tooltip(Tooltip.create(Component.translatable("screen.bleach.camera.take.help"))));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            RenderSystem.enableBlend();
            graphics.blitSprite(isHoveredOrFocused() ? SHUTTER_OVER : SHUTTER_UP, getX(), getY(), getWidth(), getHeight());
        }
    }
}
