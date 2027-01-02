package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Bracket;
import io.github.masteryoga1.bleach.soul.TournamentView;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The bracket of the tournament this player is in, in the corner of its screen: the eight one under the other, and to the right of them
 * the faces of those who go on, until one is left. It is away while the player fights. The server tells it how it stands ({@link TournamentView}).
 */
public final class TournamentHud {
    public static final ResourceLocation ID = BleachMod.id("tournament");
    private static final int LEFT = 5, PAD = 4, HEAD = 12, ROW = 10, APART = 3, FACE = 8, NAME = 52, GAP = 14;
    /** From its edge to where the names end, and how wide and high all of it is. */
    private static final int NAMES = PAD + FACE + 3 + NAME, WIDE = NAMES + Bracket.ROUNDS * (GAP + FACE) + PAD + 1, HIGH = HEAD + Bracket.SIZE * ROW + 3 * APART + PAD;
    private static final int SHEET = 0xA0101018, EDGE = 0xFF6E5A34, LINE = 0xFF5A5A66, OWN = 0xFF7FE08A, NOW = 0x70FFD24A, DARK = 0xB0101018;
    private static final int WHITE = 0xFFFFFF, GREY = 0x77777F, GREEN = 0x7FE08A, GOLD = 0xFFD27F;

    /** Half of how wide the bars of the two who fight are, and how far down the second one ends. */
    private static final int BARS = 91, UNDER_BARS = 40;

    /** Half of how wide the longest big words of a tournament are. */
    private static final int WORDS = 190;

    @Nullable
    private static TournamentView view;
    @Nullable
    private static Bracket bracket;
    private static int drawn;
    /** How far down it begins. */
    private static int top;

    private TournamentHud() {
    }

    /** How the tournament stands this player is in, or null. */
    @Nullable
    public static TournamentView view() {
        return view;
    }

    /** In how many frames it has been drawn since the game started, for the client smoke test. */
    static int drawnFrames() {
        return drawn;
    }

    static void set(@Nullable TournamentView now) {
        view = now;
        bracket = now == null || now.entries().size() != Bracket.SIZE ? null : now.bracket();
    }

    /** Whether it is to be seen now: what else has this corner waits for it. */
    static boolean shows() {
        return view != null && bracket != null && !view.fights();
    }

    private static boolean isDrawn(Minecraft minecraft) {
        return shows() && minecraft.player != null && !minecraft.options.hideGui && !minecraft.getDebugOverlay().showDebugScreen();
    }

    /** How much of the left of a screen this wide the big words have to leave free, so that who meets whom can be read beside them: nothing where there is room for both. */
    public static int taken(int wide) {
        return isDrawn(Minecraft.getInstance()) && wide / 2 - WORDS < LEFT + WIDE ? LEFT + WIDE : 0;
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!isDrawn(minecraft)) {
            return;
        }
        drawn++;
        // Where the window is too narrow for both it stands under the bars of those who fight.
        top = graphics.guiWidth() / 2 - BARS < LEFT + WIDE + 3 ? UNDER_BARS : LEFT;
        Font font = minecraft.font;
        graphics.fill(LEFT - 1, top - 1, LEFT + WIDE + 1, top + HIGH + 1, EDGE);
        graphics.fill(LEFT, top, LEFT + WIDE, top + HIGH, SHEET);
        PageLook.fitted(graphics, font, view.cup().title(), LEFT + PAD, top + 3, WIDE - 2 * PAD, GOLD);
        for (int match = 0; match < Bracket.MATCHES; match++) {
            lines(graphics, match);
        }
        for (int place = 0; place < Bracket.SIZE; place++) {
            int y = middle(place) - FACE / 2;
            boolean out = bracket.out(place);
            face(graphics, place, LEFT + PAD, y, out);
            PageLook.fitted(graphics, font, bracket.entry(place).called(), LEFT + PAD + FACE + 3, y, NAME, out ? GREY : place == view.own() ? GREEN : WHITE);
        }
        for (int match = 0; match < Bracket.MATCHES; match++) {
            int x = right(Bracket.SIZE + match) - FACE, y = middle(Bracket.SIZE + match) - FACE / 2, winner = bracket.winner(match);
            if (match == Bracket.MATCHES - 1) {
                graphics.fill(x - 2, y - 2, x + FACE + 2, y + FACE + 2, 0xFF000000 | GOLD);
            }
            graphics.fill(x - 1, y - 1, x + FACE + 1, y + FACE + 1, 0xFF101018);
            if (winner >= 0) {
                face(graphics, winner, x, y, match < Bracket.MATCHES - 1 && bracket.out(winner));
            }
        }
    }

    private static void face(GuiGraphics graphics, int place, int x, int y, boolean out) {
        CupFaces.draw(graphics, bracket.entry(place), x, y, FACE);
        if (out) {
            graphics.fill(x, y, x + FACE, y + FACE, DARK);
        }
    }

    /** The two ways that lead to a match, each in the colour of who has come along it. */
    private static void lines(GuiGraphics graphics, int match) {
        int to = Bracket.SIZE + match, x = right(to) - FACE, half = x - GAP / 2, y = middle(to);
        for (int each = 0; each < 2; each++) {
            int from = 2 * match + each, place = bracket.side(match, each == 0), at = middle(from);
            if (match == view.match()) {
                graphics.fill(from < Bracket.SIZE ? LEFT + PAD - 1 : right(from) - FACE - 2, at - ROW / 2, right(from) + 2, at + ROW / 2, NOW);
            }
            boolean goes = place >= 0 && bracket.winner(match) == place;
            int colour = !goes ? LINE : place == view.own() ? OWN : 0xFF000000 | GOLD;
            // What one came along lies over what one did not.
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, goes ? 1.0F : 0.0F);
            graphics.fill(right(from) + 2, at, half + 1, at + 1, colour);
            graphics.fill(half, Math.min(at, y), half + 1, Math.max(at, y) + 1, colour);
            graphics.fill(half, y, x - 1, y + 1, colour);
            graphics.pose().popPose();
        }
    }

    /** Where what stands for one ends: one of the eight by its place, or the winner of a match by its number after those. */
    private static int right(int node) {
        return LEFT + NAMES + (node < Bracket.SIZE ? 0 : (Bracket.round(node - Bracket.SIZE) + 1) * (GAP + FACE));
    }

    /** How far down its middle is. */
    private static int middle(int node) {
        return node < Bracket.SIZE ? top + HEAD + node * ROW + node / 2 * APART + ROW / 2 : (middle(2 * (node - Bracket.SIZE)) + middle(2 * (node - Bracket.SIZE) + 1)) / 2;
    }
}
