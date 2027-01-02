package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.squad.Squad;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** The page on which a player chooses where to wear its squad's badges, and sees itself with them. */
public final class BadgeScreen extends Screen {
    private static final int TITLE_Y = 9, TOP = 26, FOOT = 28, BUTTON = 20, GAP = 4, MAX_PANEL = 330;
    private static final int WHITE = 0xFFFFFF, GREY = 0xB0B0B0, GOLD = 0xFFD27F, FRAME = 0xFF14141A;
    /** The places, each with its word and how far the player is turned to show it. */
    private static final int[] PLACES = {Badges.CHEST, Badges.ARM, Badges.BACK, Badges.NAME};
    private static final String[] WORDS = {"chest", "arm", "back", "name"};
    private static final float[] TURNS = {20.0F, 75.0F, 180.0F, 0.0F};

    private final Screen parent;
    /** What was chosen here and may not be back from the server yet, or -1. */
    private int chosen = -1;
    private float turning = 20.0F, turned = 20.0F;

    BadgeScreen(Screen parent) {
        super(Component.translatable("screen.bleach.badges"));
        this.parent = parent;
    }

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int mirrorWidth() {
        return panelWidth() * 2 / 5;
    }

    private int bottom() {
        return Math.min(height - FOOT - 8, TOP + 220);
    }

    private int buttonsLeft() {
        return left() + mirrorWidth() + 8;
    }

    private int where() {
        return chosen >= 0 ? chosen : SquadBook.worn(minecraft.player.getUUID()).where();
    }

    @Override
    protected void init() {
        for (int each = 0; each < PLACES.length; each++) {
            int place = PLACES[each];
            float turn = TURNS[each];
            boolean on = (where() & place) != 0;
            addRenderableWidget(Button.builder(Component.translatable("screen.bleach.badges." + WORDS[each]).append(" ").append(Component.translatable(on ? "screen.bleach.badges.on" : "screen.bleach.badges.off")), button -> {
                wear(where() ^ place);
                turning = turn;
            }).bounds(buttonsLeft(), TOP + each * (BUTTON + GAP), left() + panelWidth() - buttonsLeft(), BUTTON).build(PageLook.Plate::new)).setFGColor(on ? GOLD : WHITE);
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - FOOT, 200, BUTTON).build(PageLook.Plate::new));
    }

    /** Wears them in these places from now on. (The smoke test does it too.) */
    public void wear(int where) {
        chosen = where;
        BleachNetwork.requestSquadWear(where);
        rebuildWidgets();
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double byX, double byY) {
        if (x < left() + mirrorWidth()) {
            turning += (float) byX * 2.0F;
            return true;
        }
        return super.mouseDragged(x, y, button, byX, byY);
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
        int x = left(), right = x + mirrorWidth();
        graphics.fill(x, TOP, right, bottom(), FRAME);
        graphics.fillGradient(x + 1, TOP + 1, right - 1, bottom() - 1, 0xFF3C4660, 0xFF1C2030);
        turned += (turning - turned) * Math.min(1.0F, minecraft.getTimer().getRealtimeDeltaTicks() * 0.35F);
        ClosetScreen.stand(graphics, minecraft.player, x + 1, TOP + 14, right - 1, bottom() - 1, turned, 1.2F);
        @Nullable
        Squad squad = SquadBook.flies(minecraft.player.getUUID());
        if (squad != null && (where() & Badges.NAME) != 0) {
            Component name = Component.literal(squad.look().name()).withStyle(ChatFormatting.GOLD);
            float size = Math.min(1.0F, (mirrorWidth() - 8.0F) / font.width(name));
            graphics.pose().pushPose();
            graphics.pose().translate((x + right) / 2.0F, TOP + 5.0F, 100.0F);
            graphics.pose().scale(size, size, 1.0F);
            graphics.drawCenteredString(font, name, 0, 0, WHITE);
            graphics.pose().popPose();
        }
        int y = TOP + PLACES.length * (BUTTON + GAP) + 4;
        for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.badges.how"), left() + panelWidth() - buttonsLeft())) {
            if (y + font.lineHeight > height - FOOT - 4) {
                break;
            }
            graphics.drawString(font, line, buttonsLeft(), y, GREY);
            y += Mth.ceil(font.lineHeight * 1.15F);
        }
    }
}
