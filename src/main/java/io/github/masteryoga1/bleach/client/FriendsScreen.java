package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.github.masteryoga1.bleach.friends.FriendsPage.Act;
import io.github.masteryoga1.bleach.friends.FriendsPage.Bond;
import io.github.masteryoga1.bleach.friends.FriendsPage.Dare;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The Friends page, opened from the page of fun things: everybody there, and the buttons for what this
 * player may ask of each, onto its team, off it, to a duel, or a yes or no to who asks. The server says who stands on it
 * ({@link FriendsPage}) and is asked again while the page is open.
 */
public final class FriendsScreen extends Screen {
    private static final int MAX_PANEL = 320, ROW = 22, LIST_TOP = 24, FACE = 12, BUTTON = 58, GAP = 4;
    /** How far above the bottom the buttons there are, and the words over them end. */
    private static final int BACK_TOP = 28, WORDS = 24;
    private static final int ASK_TICKS = 20;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, GOLD = 0xFFD27F, GREEN = 0x7FCF6F;

    private final Screen parent;
    private List<FriendsPage.Row> rows = List.of();
    private boolean leads, come;
    /** The first row shown, as the wheel has scrolled. */
    private int first;
    private int ticks;

    public FriendsScreen(Screen parent) {
        super(Component.translatable("screen.bleach.friends"));
        this.parent = parent;
    }

    /** What the server says the page holds now. */
    void update(List<FriendsPage.Row> fresh, boolean leading) {
        if (come && fresh.equals(rows) && leading == leads) {
            return;
        }
        come = true;
        rows = fresh;
        leads = leading;
        rebuildWidgets();
    }

    /** Whether the server has answered, and with whom (the smoke test reads them). */
    boolean hasCome() {
        return come;
    }

    List<FriendsPage.Row> rows() {
        return rows;
    }

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int shownRows() {
        return Math.max(1, (height - BACK_TOP - WORDS - LIST_TOP) / ROW);
    }

    private boolean onTeam() {
        return rows.stream().anyMatch(row -> row.bond() == Bond.MATE || row.bond() == Bond.AWAY);
    }

    @Override
    protected void init() {
        first = Mth.clamp(first, 0, Math.max(0, rows.size() - shownRows()));
        for (int index = first; index < Math.min(rows.size(), first + shownRows()); index++) {
            FriendsPage.Row row = rows.get(index);
            int y = LIST_TOP + (index - first) * ROW;
            // One question at a time: the one for a duel comes second.
            if (row.dare() == Dare.ASKS && row.bond() != Bond.ASKS) {
                button("yes", ChatFormatting.GREEN, 1, y, Act.DUEL_YES, row.soul());
                button("no", ChatFormatting.RED, 0, y, Act.DUEL_NO, row.soul());
                continue;
            }
            int duelAt = row.bond() == Bond.FREE || row.bond() == Bond.MATE && leads ? 1 : 0;
            if (row.dare() == Dare.NONE && row.bond() != Bond.ASKS && row.bond() != Bond.AWAY) {
                button("duel", ChatFormatting.GOLD, duelAt, y, Act.DUEL, row.soul());
            }
            switch (row.bond()) {
                case ASKS -> {
                    button("yes", ChatFormatting.GREEN, 1, y, Act.YES, row.soul());
                    button("no", ChatFormatting.RED, 0, y, Act.NO, row.soul());
                }
                case FREE -> button("invite", ChatFormatting.WHITE, 0, y, Act.INVITE, row.soul());
                case MATE, AWAY -> {
                    if (leads) {
                        button("remove", ChatFormatting.GRAY, 0, y, Act.REMOVE, row.soul());
                    }
                }
                default -> {
                }
            }
        }
        boolean team = onTeam();
        int wide = team ? 88 : 134, x = (width - (team ? 3 : 2) * (wide + GAP) + GAP) / 2;
        if (team) {
            addRenderableWidget(Button.builder(Component.translatable("screen.bleach.friends.leave"), button -> act(Act.LEAVE, Util.NIL_UUID))
                    .bounds(x, height - BACK_TOP, wide, 20).build(PageLook.Plate::new));
            x += wide + GAP;
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.bleach.friends.squad"), button -> squad())
                .bounds(x, height - BACK_TOP, wide, 20).build(PageLook.Plate::new)).setFGColor(GOLD);
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(x + wide + GAP, height - BACK_TOP, wide, 20).build(PageLook.Plate::new));
        if (!come) {
            act(Act.LOOK, Util.NIL_UUID);
        }
    }

    /** A button of a row's, in this place from the right. */
    private void button(String word, ChatFormatting colour, int place, int y, Act act, UUID about) {
        addRenderableWidget(Button.builder(Component.translatable("screen.bleach.friends." + word).withStyle(colour), button -> act(act, about))
                .bounds(left() + panelWidth() - (place + 1) * (BUTTON + GAP), y + 1, BUTTON, ROW - 4).build(PageLook.Plate::new));
    }

    private static void act(Act act, UUID about) {
        BleachNetwork.requestFriendsAct(act, about);
    }

    @Override
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            act(Act.LOOK, Util.NIL_UUID);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int to = Mth.clamp(first - (int) Math.signum(scrollY), 0, Math.max(0, rows.size() - shownRows()));
        if (to != first) {
            first = to;
            rebuildWidgets();
        }
        return true;
    }

    /** To the page of the squad, which this one may have been opened from. */
    private void squad() {
        if (parent instanceof SquadScreen) {
            onClose();
        } else {
            minecraft.setScreen(new SquadScreen(this));
        }
    }

    /** Back to the soul screen, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, 3, left() + panelWidth() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, 9, panelWidth() / 2);
        for (int index = first; index < Math.min(rows.size(), first + shownRows()); index++) {
            row(graphics, rows.get(index), LIST_TOP + (index - first) * ROW);
        }
        if (come) {
            words(graphics, rows.isEmpty() ? "nobody" : onTeam() ? "team" : "why", rows.isEmpty() ? LIST_TOP + 8 : height - BACK_TOP - WORDS);
        }
    }

    private void row(GuiGraphics graphics, FriendsPage.Row row, int y) {
        PlayerInfo info = minecraft == null || minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(row.soul());
        int x = left();
        if (info != null) {
            PlayerFaceRenderer.draw(graphics, info.getSkin(), x, y + 3, FACE);
        }
        x += FACE + 5;
        boolean mate = row.bond() == Bond.MATE || row.bond() == Bond.AWAY;
        graphics.drawString(font, mate && row.leads() ? row.name() + " ★" : row.name(), x, y, row.asks() ? GOLD : row.bond() == Bond.MATE ? GREEN
                : row.bond() == Bond.FREE || row.bond() == Bond.ASKED ? WHITE : GREY);
        String is = row.bond() == Bond.ASKS || row.dare() == Dare.NONE ? row.bond().name() : "duel_" + row.dare().name();
        graphics.drawString(font, Component.translatable("screen.bleach.friends.is." + is.toLowerCase(Locale.ROOT)), x, y + 10, GREY);
    }

    private void words(GuiGraphics graphics, String word, int y) {
        for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.friends." + word), panelWidth())) {
            graphics.drawCenteredString(font, line, width / 2, y, GREY);
            y += 10;
        }
    }
}
