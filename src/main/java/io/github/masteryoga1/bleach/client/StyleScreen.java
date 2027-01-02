package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadPrize;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The page of a squad's stars, and of the pretty things they open for its flag: each is put on and taken off by a click, and the flag waves beside them as it is then. */
public final class StyleScreen extends Screen {
    private static final int TITLE_Y = 9, TOP = 26, FOOT = 28, BUTTON = 20, MAX_PANEL = 340, BAR = 5;
    private static final int WHITE = 0xFFFFFF, GREY = 0xB0B0B0, GOLD = 0xFFD27F, FRAME = 0xFF14141A, FILLED = 0xFFFFC94A;

    private final Screen parent;
    /** What was chosen here and may not be back from the server yet. */
    @Nullable
    private FlagStyle chosen;
    private int chosenBadges = -1;
    /** The squad as the buttons show it. */
    @Nullable
    private Squad shown;

    StyleScreen(Screen parent) {
        super(Component.translatable("screen.bleach.style"));
        this.parent = parent;
    }

    @Nullable
    private Squad squad() {
        return SquadBook.flies(minecraft.player.getUUID());
    }

    /** Whether the flag is the player's own to do up. */
    private boolean mine() {
        return squad() != null && squad().owner().equals(minecraft.player.getUUID());
    }

    private int stars() {
        return squad() == null ? 0 : squad().stars();
    }

    private FlagStyle style() {
        return chosen != null ? chosen : squad() == null ? FlagStyle.PLAIN : squad().style();
    }

    private int badges() {
        return chosenBadges >= 0 ? chosenBadges : SquadBook.worn(minecraft.player.getUUID()).where();
    }

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int pictureWidth() {
        return panelWidth() * 2 / 5;
    }

    /** How far it is from one button to the next: a low window needs the room for the words. */
    private int row() {
        return height >= 260 ? 18 : 16;
    }

    private int pictureBottom() {
        return TOP + SquadPrize.values().length * row() - 1;
    }

    private int buttonsLeft() {
        return left() + pictureWidth() + 8;
    }

    private boolean on(SquadPrize prize) {
        return prize == SquadPrize.CAPE ? (badges() & Badges.CAPE) != 0 : style().has(prize);
    }

    @Override
    protected void init() {
        shown = squad();
        int y = TOP;
        for (SquadPrize prize : SquadPrize.values()) {
            boolean open = prize.isOpen(stars());
            Component word = open ? prize.title().append(": ").append(Component.translatable(on(prize) ? "screen.bleach.badges.on" : "screen.bleach.badges.off"))
                    : Component.literal("\u2605 " + prize.stars() + "  ").append(prize.title());
            Button button = addRenderableWidget(Button.builder(word, pressed -> take(prize)).bounds(buttonsLeft(), y, left() + panelWidth() - buttonsLeft(), row() - 1).build(PageLook.Plate::new));
            button.setFGColor(!open ? GREY : on(prize) ? GOLD : WHITE);
            button.active = open && (prize == SquadPrize.CAPE || mine());
            y += row();
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - FOOT, 200, BUTTON).build(PageLook.Plate::new));
    }

    /** Puts this on the flag, or takes it off. (The smoke test does it too.) */
    public void take(SquadPrize prize) {
        if (prize == SquadPrize.CAPE) {
            chosenBadges = badges() ^ Badges.CAPE;
            BleachNetwork.requestSquadWear(chosenBadges);
        } else {
            chosen = style().with(prize);
            BleachNetwork.requestSquadStyle(chosen);
        }
        rebuildWidgets();
    }

    @Override
    public void tick() {
        // A friend may win a star or do up the flag meanwhile.
        if (!Objects.equals(squad(), shown)) {
            if (squad() != null && squad().style().equals(chosen)) {
                chosen = null;
            }
            rebuildWidgets();
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, 3, left() + panelWidth() + 7, height - FOOT - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        picture(graphics);
        int y = pictureBottom() + 5, stars = stars();
        SquadPrize next = SquadPrize.next(stars);
        Component how = next == null ? Component.translatable("screen.bleach.style.all", stars) : Component.translatable("screen.bleach.style.next", stars, next.title(), next.stars());
        graphics.drawString(font, font.plainSubstrByWidth(how.getString(), panelWidth()), left(), y, GOLD);
        y += 11;
        int from = 0;
        for (SquadPrize prize : SquadPrize.values()) {
            from = prize.isOpen(stars) ? prize.stars() : from;
        }
        PageLook.bar(graphics, left() + 1, y, panelWidth() - 2, BAR, next == null ? 1.0F : (stars - from) / (float) (next.stars() - from), FILLED);
        y += BAR + 5;
        Component words = squad() == null || mine() ? Component.translatable("screen.bleach.style.how") : Component.translatable("screen.bleach.style.theirs", squad().by());
        for (FormattedCharSequence line : font.split(words, panelWidth())) {
            if (y + font.lineHeight > height - FOOT - 3) {
                break;
            }
            graphics.drawString(font, line, left(), y, GREY);
            y += 10;
        }
    }

    /** The flag on its pole in the wind, by night if it shines. */
    private void picture(GuiGraphics graphics) {
        int x = left(), right = x + pictureWidth(), bottom = pictureBottom();
        FlagStyle style = style();
        graphics.fill(x, TOP, right, bottom, FRAME);
        graphics.fillGradient(x + 1, TOP + 1, right - 1, bottom - 1, style.glows() ? 0xFF0A0E22 : 0xFF6FA8DC, style.glows() ? 0xFF1A1830 : 0xFFBFD9EE);
        graphics.enableScissor(x + 1, TOP + 1, right - 1, bottom - 1);
        // A pole of two and a half blocks, what is on top of it, and a flag of one and a half.
        float size = Math.min((pictureWidth() - 16) / 1.85F, (bottom - TOP - 12) / 1.9F);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + 9.0F, TOP + 2.75F * size + 4.0F, 150.0F);
        pose.scale(size, -size, size);
        pose.mulPose(Axis.YP.rotationDegrees(14.0F));
        Lighting.setupForEntityInInventory();
        float time = (net.minecraft.Util.getMillis() % 1_200_000L) / 50.0F;
        new FlagCloth(pose.last(), graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).standing(squad() == null ? null : squad().styled(style), 2.5F, 0.1F, 1.6F, time, false);
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        if (on(SquadPrize.CAPE) && SquadPrize.CAPE.isOpen(stars())) {
            // Somebody in the cape, from behind.
            ClosetScreen.stand(graphics, minecraft.player, right - pictureWidth() / 2, TOP + (bottom - TOP) * 9 / 20, right - 2, bottom - 2, 200.0F, 1.2F);
        }
        graphics.disableScissor();
    }
}
