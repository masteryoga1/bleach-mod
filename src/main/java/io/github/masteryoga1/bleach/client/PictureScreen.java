package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

/** A picture just taken: in which colours it is to be, what it is called, and whether to keep it or take another. It has gone nowhere yet, and does only when it is kept. */
public final class PictureScreen extends Screen {
    private static final int TOP = 17, BUTTON = 20, LOOK = 16, GAP = 3, MOST_ROW = 330, BORDER = 4;
    private static final int WHITE = 0xFFFFFF, GOLD = 0xFFD27F, RED = 0xFF8F7F, PAPER = 0xFFF6F2E8;
    /** How long the flash takes to fade, in milliseconds. */
    private static final float FLASH = 350.0F;
    private static final ResourceLocation TEXTURE = BleachMod.id("picture/new");

    private final Picture taken;
    private final long since = Util.getMillis();
    private final Map<PictureLook, Button> looks = new EnumMap<>(PictureLook.class);
    private PictureLook look = PictureLook.PLAIN;
    /** The picture as it is now. */
    private Picture shown;
    @Nullable
    private EditBox name;
    @Nullable
    private Button keep;
    @Nullable
    private Component refused;

    /** What was sent to be kept, or null. */
    @Nullable
    private byte[] sent;
    /** Whether its player went away from it, or the picture is in the album. */
    private boolean closed;

    public PictureScreen(Picture taken) {
        super(Component.translatable("screen.bleach.picture"));
        this.taken = taken;
        shown = taken;
    }

    private int row() {
        return Math.min(width - 12, MOST_ROW);
    }

    private int looksTop() {
        return height - 2 * BUTTON - LOOK - 3 * GAP;
    }

    @Override
    protected void init() {
        // Where the window changes its size, what was typed stays.
        String typed = name == null ? "" : name.getValue();
        int from = (width - row()) / 2, each = (row() - (PictureLook.values().length - 1) * GAP) / PictureLook.values().length;
        looks.clear();
        for (PictureLook one : PictureLook.values()) {
            looks.put(one, addRenderableWidget(Button.builder(one.title(), button -> change(one)).bounds(from + one.ordinal() * (each + GAP), looksTop(), each, LOOK).build(PageLook.Plate::new)));
        }
        name = addRenderableWidget(new EditBox(font, from + 1, looksTop() + LOOK + GAP + 1, row() - 2, BUTTON - 2, Component.translatable("screen.bleach.picture.name")));
        name.setMaxLength(Photo.NAME_LENGTH);
        name.setHint(Component.translatable("screen.bleach.picture.name").withColor(0x909090));
        name.setValue(typed);
        int y = height - BUTTON - GAP, half = (row() - GAP) / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.bleach.picture.again"), button -> onClose()).bounds(from, y, half, BUTTON).build(PageLook.Plate::new));
        keep = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.picture.keep"), button -> keep()).bounds(from + half + GAP, y, row() - half - GAP, BUTTON).build(PageLook.Plate::new));
        keep.setFGColor(GOLD);
        change(look);
    }

    private void change(PictureLook to) {
        look = to;
        shown = to.on(taken);
        minecraft.getTextureManager().register(TEXTURE, new PictureTexture(shown));
        looks.forEach((one, button) -> button.setFGColor(one == to ? GOLD : WHITE));
    }

    /** Sends it to be kept; the server answers with the album, or with why it can't be. (The smoke test does it too.) */
    public void keep() {
        if (keep != null && keep.active) {
            keep.active = false;
            refused = null;
            sent = PictureCode.write(shown);
            BleachNetwork.requestPictureKept(sent, Photo.clean(name.getValue()));
        }
    }

    /** It is in the album, by this name: what it shows is here already, and need not be asked for. */
    void kept(UUID id) {
        if (sent != null) {
            PictureBook.have(id, sent);
        }
        closed = true;
    }

    void refused(Component why) {
        refused = why;
        sent = null;
        keep.active = true;
    }

    /** Back to the camera. */
    @Override
    public void onClose() {
        closed = true;
        minecraft.setScreen(new CameraScreen());
    }

    /** One that the game took away, and not its player, as its match began or it went to another world: the picture is kept as it is now, or it would be lost. */
    @Override
    public void removed() {
        minecraft.getTextureManager().release(TEXTURE);
        if (closed || minecraft.getConnection() == null) {
            return;
        }
        if (sent != null) {
            CameraView.awaitLeft(sent);
        } else {
            CameraView.keepLeft(PictureCode.write(shown), Photo.clean(name.getValue()));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            keep();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0xE0101018, 0xF0181822);
        int[] at = PictureBook.fit(shown.tall(), 0, TOP + BORDER, width, looksTop() - TOP - 2 * BORDER - GAP);
        graphics.fill(at[0] - BORDER, at[1] - BORDER, at[0] + at[2] + BORDER, at[1] + at[3] + BORDER, PAPER);
        PictureBook.draw(graphics, TEXTURE, shown.tall(), at);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (refused == null) {
            PageLook.title(graphics, font, title, width / 2, 4, row() / 2);
        } else {
            PageLook.fitted(graphics, font, refused, (width - Math.min(row(), font.width(refused))) / 2, 4, row(), RED);
        }
        float flash = 1.0F - (Util.getMillis() - since) / FLASH;
        if (flash > 0.0F) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 300.0F);
            graphics.fill(0, 0, width, height, (int) (flash * 255.0F) << 24 | 0xFFFFFF);
            graphics.pose().popPose();
        }
    }
}
