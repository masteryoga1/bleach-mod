package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.TrophyPage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The Trophies page, opened from the page of fun things: every trophy there is down the left, those still to win as dark shapes, and
 * down the right the one last clicked: how it is won, and buttons to take it, or all that wait. The server says how each
 * stands ({@link TrophyPage}) and is asked again while the page is open.
 */
public final class TrophyScreen extends Screen {
    private static final int MAX_PANEL = 420;
    private static final int COLUMNS = 9, SLOT = 18, HEADING = 12;
    /** The list's width, its scroll bar included, and where the details begin, from the panel's left edge. */
    private static final int LIST_WIDTH = COLUMNS * SLOT + 5, DETAILS_OFFSET = LIST_WIDTH + 9;
    private static final int TITLE_Y = 8, COUNT_TOP = 24, LIST_TOP = 36;
    private static final int LINE = 10, GAP = 5;
    /** How large the trophy itself is shown, and how large where the page is narrow. */
    private static final int BIG = 48, LESS_BIG = 32;
    /** How far above the bottom the Back button's top edge is, as the soul screen's Done. */
    private static final int BACK_TOP = 28;
    private static final int BUTTON = 20, BUTTON_GAP = 4;
    /** How wide the details must be for both buttons side by side. */
    private static final int BESIDE = 180;
    /** How often the page asks what has changed, in ticks. */
    private static final int ASK_TICKS = 40;
    private static final int GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, RED = 0xFF8F7F;
    private static final int SLOT_FILL = 0x38B0B0D0, WAITS_FILL = 0x70806020, HOVER_FILL = 0x40FFFFFF, CHOSEN_EDGE = 0xFFFFD27F;
    private static final int BAR = 0xFF303030, THUMB = 0xFFA0A0A0, FILL = 0xFFC9A45C;
    /** How much light falls on one still to win. */
    private static final float DARK = 0.16F;

    @Nullable
    private final Screen parent;
    /** How each stands, in their order; empty until the server has said. */
    private List<TrophyPage.Stand> stands = List.of();
    private TrophyPage.Answer answer = TrophyPage.Answer.NONE;
    private Trophy chosen = Trophy.values()[0];
    /** How far the wheel has scrolled the list, in pixels, and the details, in lines. */
    private int scrolled, firstLine;
    private int ticks;
    @Nullable
    private Button take, takeAll;

    public TrophyScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.trophies"));
        this.parent = parent;
    }

    /** What the server says. The first time, the page opens at one that waits, else at the first one won. */
    public void update(List<TrophyPage.Stand> fresh, TrophyPage.Answer said) {
        if (fresh.size() != Trophy.values().length) {
            return;
        }
        if (stands.isEmpty()) {
            chosen = Trophy.values()[Math.max(0, fresh.contains(TrophyPage.Stand.WAITS) ? fresh.indexOf(TrophyPage.Stand.WAITS)
                    : fresh.indexOf(fresh.stream().filter(TrophyPage.Stand::isWon).findFirst().orElse(TrophyPage.Stand.LEFT)))];
            PLACES.stream().filter(place -> place.trophy == chosen && place.y + SLOT > bottom() - LIST_TOP).forEach(place -> scrolled = place.y);
        }
        stands = fresh;
        if (said != TrophyPage.Answer.NONE) {
            answer = said;
        }
        buttons();
    }

    /** How each trophy stands, or nothing before the server has said (the smoke test reads it). */
    public List<TrophyPage.Stand> stands() {
        return stands;
    }

    private TrophyPage.Stand stand(Trophy trophy) {
        return stands.isEmpty() ? TrophyPage.Stand.LEFT : stands.get(trophy.ordinal());
    }

    private int count(TrophyPage.Stand stand) {
        return (int) stands.stream().filter(stand::equals).count();
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - BACK_TOP - 6;
    }

    private int detailsWidth() {
        return panelWidth() - DETAILS_OFFSET;
    }

    private boolean beside() {
        return detailsWidth() >= BESIDE;
    }

    /** A trophy's place in the list, from its top left corner when nothing is scrolled. */
    private record Place(Trophy trophy, int x, int y) {
    }

    /** Each group begins a row below its heading. */
    private static final List<Place> PLACES = new ArrayList<>();
    private static final int[] HEADINGS = new int[Trophy.Group.values().length];
    private static final int LIST_HEIGHT;

    static {
        int y = 0;
        for (Trophy.Group group : Trophy.Group.values()) {
            HEADINGS[group.ordinal()] = y;
            y += HEADING;
            List<Trophy> members = Arrays.stream(Trophy.values()).filter(trophy -> trophy.group() == group).toList();
            for (int i = 0; i < members.size(); i++) {
                PLACES.add(new Place(members.get(i), i % COLUMNS * SLOT, y + i / COLUMNS * SLOT));
            }
            y += Mth.positiveCeilDiv(members.size(), COLUMNS) * SLOT + 2;
        }
        LIST_HEIGHT = y;
    }

    private int maxScroll() {
        return Math.max(0, LIST_HEIGHT - (bottom() - LIST_TOP));
    }

    /** The trophy drawn at this point, or null. */
    @Nullable
    private Trophy at(double x, double y) {
        if (y < LIST_TOP || y >= bottom()) {
            return null;
        }
        double inX = x - left(), inY = y - LIST_TOP + scrolled;
        for (Place place : PLACES) {
            if (inX >= place.x && inX < place.x + SLOT && inY >= place.y && inY < place.y + SLOT) {
                return place.trophy;
            }
        }
        return null;
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        int x = left() + DETAILS_OFFSET, wide = detailsWidth(), y = bottom() - BUTTON;
        boolean beside = beside();
        int each = beside ? (wide - BUTTON_GAP) / 2 : wide;
        take = addRenderableWidget(Button.builder(Component.empty(), button -> BleachNetwork.requestTrophyAct(TrophyPage.Act.TAKE, chosen))
                .bounds(x, y, each, BUTTON).build(PageLook.Plate::new));
        takeAll = addRenderableWidget(Button.builder(Component.empty(), button -> BleachNetwork.requestTrophyAct(TrophyPage.Act.TAKE_ALL, chosen))
                .bounds(beside ? x + each + BUTTON_GAP : x, y, each, BUTTON).build(PageLook.Plate::new));
        buttons();
        BleachNetwork.requestTrophyAct(TrophyPage.Act.LOOK, chosen);
    }

    /** The two buttons as the chosen trophy and those that wait have them. */
    private void buttons() {
        if (take == null || takeAll == null) {
            return;
        }
        TrophyPage.Stand stand = stand(chosen);
        int waiting = count(TrophyPage.Stand.WAITS);
        take.visible = stand.isWon();
        take.active = stand.canBeTaken();
        take.setMessage(Component.translatable("screen.bleach.trophies." + (stand == TrophyPage.Stand.WAITS ? "take" : "again")));
        takeAll.visible = waiting > 1;
        // One above the other, the only one takes the lower place.
        take.setY(bottom() - BUTTON - (beside() || !takeAll.visible ? 0 : BUTTON + BUTTON_GAP));
        takeAll.setMessage(Component.translatable("screen.bleach.trophies.take_all", waiting));
    }

    /** Back to the soul screen, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            BleachNetwork.requestTrophyAct(TrophyPage.Act.LOOK, chosen);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        if (stands.isEmpty()) {
            return;
        }
        int left = left(), won = stands.size() - count(TrophyPage.Stand.LEFT);
        Component count = Component.translatable("screen.bleach.trophies.count", won, stands.size());
        int bar = LIST_WIDTH - 5 - font.width(count) - 6;
        PageLook.bar(graphics, left + 1, COUNT_TOP + 2, bar - 1, 4, won / (float) stands.size(), FILL);
        graphics.drawString(font, count, left + bar + 6, COUNT_TOP, GOLD);
        Trophy hovered = at(mouseX, mouseY);
        list(graphics, left, hovered);
        details(graphics, left + DETAILS_OFFSET, detailsWidth());
        if (hovered != null) {
            graphics.renderTooltip(font, hovered.item().getDescription(), mouseX, mouseY);
        }
    }

    private void list(GuiGraphics graphics, int left, @Nullable Trophy hovered) {
        scrolled = Mth.clamp(scrolled, 0, maxScroll());
        int top = LIST_TOP - scrolled, bottom = bottom();
        graphics.enableScissor(left, LIST_TOP, left + LIST_WIDTH, bottom);
        for (Trophy.Group group : Trophy.Group.values()) {
            PageLook.heading(graphics, font, group.title(), left, top + HEADINGS[group.ordinal()] + 1, COLUMNS * SLOT, GOLD);
        }
        for (Place place : PLACES) {
            int x = left + place.x, y = top + place.y;
            if (y + SLOT <= LIST_TOP || y >= bottom) {
                continue;
            }
            TrophyPage.Stand stand = stand(place.trophy);
            graphics.fill(x, y, x + SLOT - 1, y + SLOT - 1, stand == TrophyPage.Stand.WAITS ? WAITS_FILL : SLOT_FILL);
            if (place.trophy == hovered) {
                graphics.fill(x, y, x + SLOT - 1, y + SLOT - 1, HOVER_FILL);
            }
            item(graphics, place.trophy, x, y, stand.isWon());
            if (place.trophy == chosen) {
                graphics.renderOutline(x, y, SLOT - 1, SLOT - 1, CHOSEN_EDGE);
            }
        }
        graphics.disableScissor();
        if (maxScroll() > 0) {
            scrollBar(graphics, left + LIST_WIDTH - 2, LIST_TOP, bottom, (bottom - LIST_TOP) / (float) LIST_HEIGHT, scrolled / (float) maxScroll());
        }
    }

    /** A bar two pixels wide: how much of the whole is seen, and how far down that is. */
    private static void scrollBar(GuiGraphics graphics, int x, int top, int bottom, float seen, float down) {
        int track = bottom - top, thumb = Math.max(8, Math.round(track * seen)), at = top + Math.round((track - thumb) * down);
        graphics.fill(x, top, x + 2, bottom, BAR);
        graphics.fill(x, at, x + 2, at + thumb, THUMB);
    }

    /** The trophy, or for one still to win its dark shape. */
    private static void item(GuiGraphics graphics, Trophy trophy, int x, int y, boolean won) {
        if (!won) {
            graphics.setColor(DARK, DARK, DARK, 1.0F);
        }
        graphics.renderFakeItem(new ItemStack(trophy.item()), x, y);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The chosen one, large, its name, how it stands and how it is won; more than fits is scrolled to. */
    private void details(GuiGraphics graphics, int x, int wide) {
        TrophyPage.Stand stand = stand(chosen);
        int y = COUNT_TOP, big = beside() ? BIG : LESS_BIG;
        graphics.pose().pushPose();
        graphics.pose().translate(x + (wide - big) / 2.0F, y, 0.0F);
        graphics.pose().scale(big / 16.0F, big / 16.0F, 1.0F);
        item(graphics, chosen, 0, 0, stand.isWon());
        graphics.pose().popPose();
        y += big + GAP;
        for (FormattedCharSequence line : font.split(chosen.item().getDescription(), wide)) {
            graphics.drawString(font, line, x + (wide - font.width(line)) / 2, y, stand.isWon() ? PageLook.TITLE : GREY);
            y += LINE;
        }
        y += GAP;
        int foot = bottom() - GAP;
        for (Button button : new Button[] {take, takeAll}) {
            foot = button != null && button.visible ? Math.min(foot, button.getY() - GAP) : foot;
        }
        if (answer != TrophyPage.Answer.NONE) {
            List<FormattedCharSequence> said = font.split(Component.translatable("screen.bleach.trophies." + answer.name().toLowerCase(Locale.ROOT)), wide);
            foot -= said.size() * LINE;
            for (int i = 0; i < said.size(); i++) {
                graphics.drawString(font, said.get(i), x, foot + i * LINE, answer == TrophyPage.Answer.TAKEN ? GREEN : RED);
            }
            foot -= GAP;
        }
        List<FormattedCharSequence> how = new ArrayList<>(font.split(Component.translatable("screen.bleach.trophies.is." + stand.name().toLowerCase(Locale.ROOT)), wide));
        int words = how.size();
        how.addAll(font.split(chosen.how(), wide));
        int fit = Math.max(1, (foot - y) / LINE);
        firstLine = Mth.clamp(firstLine, 0, Math.max(0, how.size() - fit));
        if (how.size() > fit) {
            scrollBar(graphics, x + wide + 1, y, y + fit * LINE, fit / (float) how.size(), firstLine / (float) (how.size() - fit));
        }
        for (int i = firstLine; i < Math.min(how.size(), firstLine + fit); i++) {
            graphics.drawString(font, how.get(i), x, y, i >= words ? TEXT : stand.isWon() ? GREEN : GREY);
            y += LINE;
        }
    }

    /** A left click on a trophy chooses it; any other click goes to the buttons. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Trophy at = button == 0 && !stands.isEmpty() ? at(mouseX, mouseY) : null;
        if (at == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        chosen = at;
        setFocused(null);
        answer = TrophyPage.Answer.NONE;
        firstLine = 0;
        buttons();
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
        return true;
    }

    /** The wheel scrolls the list, or over the details, those. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int by = -(int) Math.signum(scrollY);
        if (mouseX >= left() + DETAILS_OFFSET) {
            firstLine = Math.max(0, firstLine + by);
        } else {
            scrolled = Mth.clamp(scrolled + by * SLOT, 0, maxScroll());
        }
        return true;
    }
}
