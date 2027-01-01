package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.quincy.BloodlineChoice;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The bloodline question, asked once of a new living Human: were they born with Quincy blood, or
 * to a mother who survived a Hollow? Four answers, each explained in its tooltip: Human, Quincy,
 * let fate decide, or a survivor's child. The server rolls the blood and the trait from the
 * answer. The game goes on behind it, and it cannot be put away with Escape, only answered;
 * another screen that takes its place only puts it off, and a player who leaves without answering
 * is asked again next time.
 */
public final class BloodlineScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PADDING = 10;
    private static final int LINE = 11;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 5;
    /** As the choices stand on the page: luck comes last. */
    private static final List<BloodlineChoice> CHOICES = List.of(BloodlineChoice.HUMAN, BloodlineChoice.QUINCY, BloodlineChoice.SURVIVOR, BloodlineChoice.FATE);

    private static final int TITLE = 0xFFD27F;
    private static final int TEXT = 0xE6E6E6;
    private static final int WHAT = 0xB8B8C0;

    private List<FormattedCharSequence> body = List.of();
    /** What each choice means, in the order of {@link #CHOICES}, and where the first line of each stands. */
    private final List<List<FormattedCharSequence>> meanings = new ArrayList<>();
    private final List<Integer> meaningTops = new ArrayList<>();
    private int panelTop;
    private int panelHeight;
    /** Set by the first answer, so a second click in the same moment sends nothing more. */
    private boolean answered;

    public BloodlineScreen() {
        super(Component.translatable("screen.bleach.bloodline"));
    }

    @Override
    protected void init() {
        int textWidth = PANEL_WIDTH - 2 * PADDING;
        body = font.split(Component.translatable("screen.bleach.bloodline.body"), textWidth);
        meanings.clear();
        meaningTops.clear();
        int below = 0;
        for (BloodlineChoice choice : CHOICES) {
            List<FormattedCharSequence> meaning = font.split(Component.translatable(key(choice) + ".what"), textWidth - 4);
            meanings.add(meaning);
            below += BUTTON_HEIGHT + 2 + meaning.size() * (LINE - 1) + BUTTON_GAP;
        }
        panelHeight = PADDING + LINE + 6 + body.size() * LINE + 3 + below - BUTTON_GAP + PADDING - 2;
        panelTop = Math.max(2, (height - panelHeight) / 2);
        int left = width / 2 - PANEL_WIDTH / 2 + PADDING;
        int y = panelTop + PADDING + LINE + 6 + body.size() * LINE + 3;
        for (int each = 0; each < CHOICES.size(); each++) {
            BloodlineChoice choice = CHOICES.get(each);
            addRenderableWidget(Button.builder(Component.translatable(key(choice)), pressed -> choose(choice))
                    .bounds(left, y, textWidth, BUTTON_HEIGHT).build(PageLook.Plate::new));
            meaningTops.add(y + BUTTON_HEIGHT + 2);
            y += BUTTON_HEIGHT + 2 + meanings.get(each).size() * (LINE - 1) + BUTTON_GAP;
        }
    }

    private static String key(BloodlineChoice choice) {
        return "screen.bleach.bloodline." + choice.name().toLowerCase(Locale.ROOT);
    }

    /** Sends the answer and closes the question. Only the first answer counts. */
    public void choose(BloodlineChoice choice) {
        if (answered) {
            return;
        }
        answered = true;
        if (minecraft != null && minecraft.getConnection() != null) {
            BleachNetwork.requestBloodline(choice);
        }
        if (minecraft != null) {
            minecraft.setScreen(null);
        }
    }

    /**
     * Put away unanswered by another screen (a death, a container the server opened): the question
     * waits to be asked again once nothing else is showing, while the soul still needs it.
     */
    @Override
    public void removed() {
        super.removed();
        if (!answered && minecraft != null && minecraft.player != null
                && QuincyLogic.needsBloodlineChoice(minecraft.player.getData(SoulAttachments.SOUL))) {
            QuincyClient.bloodlinePending = true;
        }
    }

    /**
     * Settled some other way while it was showing (by command, say), or the soul is no longer one the
     * question is for (made a Plus, or given a Shinigami's power): there is nothing to answer now. An
     * unsettled question waits to be asked again, should the soul qualify once more.
     */
    @Override
    public void tick() {
        super.tick();
        if (minecraft != null && minecraft.player != null) {
            SoulData soul = minecraft.player.getData(SoulAttachments.SOUL);
            if (!QuincyLogic.needsBloodlineChoice(soul)) {
                QuincyClient.bloodlinePending = !soul.quincy().decided();
                minecraft.setScreen(null);
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = width / 2 - PANEL_WIDTH / 2;
        PageLook.sheet(graphics, left, panelTop, left + PANEL_WIDTH, panelTop + panelHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = width / 2 - PANEL_WIDTH / 2 + PADDING;
        int y = panelTop + PADDING;
        graphics.drawString(font, title, left, y, TITLE);
        PageLook.rule(graphics, left, y + 11, PANEL_WIDTH - 2 * PADDING);
        y += LINE + 6;
        for (FormattedCharSequence line : body) {
            graphics.drawString(font, line, left, y, TEXT);
            y += LINE;
        }
        for (int each = 0; each < meaningTops.size(); each++) {
            int at = meaningTops.get(each);
            for (FormattedCharSequence line : meanings.get(each)) {
                graphics.drawString(font, line, left + 2, at, WHAT);
                at += LINE - 1;
            }
        }
    }

    /** The question must be answered: Escape does not put it away. */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
