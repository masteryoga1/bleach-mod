package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.HollowKey;
import io.github.masteryoga1.bleach.soul.HollowGift;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowMutations;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * The Body page of a Hollow or an Arrancar, opened from the soul screen: the parts its body can grow by place, how many
 * Hollows of each kind it has devoured, and which it wears. A click on a part it has grown puts it on, or away. The server
 * decides ({@link HollowMutations#pick}); the page only asks.
 */
public final class HollowBodyScreen extends Screen {
    private static final int MAX_PANEL = 360, LIST_WIDTH = 150, DETAILS_OFFSET = 160;
    private static final int TITLE_Y = 8, STATUS_Y = 20, LIST_TOP = 34, ROW = 11, LINE = 10, BACK_TOP = 28;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, FAINT = 0x868690, WARNING = 0xFFC890, WORN_TEXT = 0xA0E090, HEADING = 0xFFD27F;
    private static final int WORN = 0xFF6FBF4F, WORN_FILL = 0x80305A30, HOVER_FILL = 0x40FFFFFF;

    private final Screen parent;
    /** Where the last frame drew each part's row, which clicks read. */
    private final Map<HollowMutation, Integer> rows = new EnumMap<>(HollowMutation.class);
    /** The part whose details stay up when the mouse is on none: the last one it was on. */
    private HollowMutation shown = HollowMutation.values()[0];
    @Nullable
    private Button back;

    public HollowBodyScreen(Screen parent) {
        super(Component.translatable("screen.bleach.body"));
        this.parent = parent;
    }

    /** Whether this soul has a body to look at: a Hollow's or an Arrancar's, where the server lets them change. */
    public static boolean offered(SoulData data) {
        return HollowPlayerLogic.isHollowOrArrancar(data) && BleachConfig.get(BleachConfig.MUTATIONS);
    }

    private int left() {
        return (width - Math.min(width - 16, MAX_PANEL)) / 2;
    }

    @Override
    protected void init() {
        boolean own = BleachConfig.get(BleachConfig.OWN_HOLLOWS);
        back = addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 - 100, height - BACK_TOP, own ? 98 : 200, 20).build(PageLook.Plate::new));
        if (own) {
            addRenderableWidget(Button.builder(Component.translatable("screen.bleach.own_hollow"), button -> minecraft.setScreen(new OwnHollowScreen(this)))
                    .bounds(width / 2 + 2, height - BACK_TOP, 98, 20).build(PageLook.Plate::new));
        }
    }

    /** The Back button, or null before the page is shown (the smoke test presses it). */
    @Nullable
    public Button backButton() {
        return back;
    }

    /** Back to the soul screen, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    /** Closes the page once the soul is no Hollow any more. */
    @Override
    public void tick() {
        if (minecraft != null && (minecraft.player == null || !offered(minecraft.player.getData(SoulAttachments.SOUL)))) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, width - left() + 7, height - BACK_TOP - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        rows.clear();
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        SoulData data = minecraft.player.getData(SoulAttachments.SOUL);
        HollowProgress.Mutations own = data.hollow().mutations();
        int left = left(), right = left + LIST_WIDTH, needed = HollowMutations.needed(), y = LIST_TOP;
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, width / 2 - left);
        Component status = status(data);
        if (status != null) {
            graphics.drawCenteredString(font, status, width / 2, STATUS_Y, WARNING);
        }
        HollowMutation.Place place = null;
        for (HollowMutation part : HollowMutation.values()) {
            if (part.place != place) {
                place = part.place;
                PageLook.heading(graphics, font, place.title(), left, y + 1, LIST_WIDTH, HEADING);
                y += ROW;
            }
            rows.put(part, y);
            boolean over = partAt(mouseX, mouseY) == part;
            if (over) {
                shown = part;
            }
            if (own.wears(part)) {
                graphics.fill(left + 6, y, right, y + ROW - 1, WORN_FILL);
                graphics.renderOutline(left + 6, y, LIST_WIDTH - 6, ROW - 1, WORN);
            } else if (over && own.has(part)) {
                graphics.fill(left + 6, y, right, y + ROW - 1, HOVER_FILL);
            }
            graphics.drawString(font, part.title(), left + 9, y + 1, own.has(part) ? WHITE : FAINT);
            // How far it is from the part, and after that from the kind's power.
            boolean grown = own.has(part);
            int next = grown ? HollowGifts.needed() : needed;
            if (!grown || own.fed(part.source) < next && HollowGift.from(part.source) != null && HollowPlayerLogic.isHollow(data)) {
                String count = Math.min(own.fed(part.source), next) + " / " + next;
                graphics.drawString(font, count, right - 4 - font.width(count), y + 1, GREY);
            }
            y += ROW;
        }
        details(graphics, data, needed, left + DETAILS_OFFSET, Math.min(width - 16, MAX_PANEL) - DETAILS_OFFSET);
    }

    /** The shown part down the right: its name, whom it comes from, what it does and how it stands, and the kind's power. */
    private void details(GuiGraphics graphics, SoulData data, int needed, int x, int width) {
        HollowProgress.Mutations own = data.hollow().mutations();
        int y = draw(graphics, shown.title(), x, LIST_TOP + 1, width, WHITE);
        y = draw(graphics, Component.translatable("screen.bleach.body.from", shown.sourceTitle()), x, y, width, GREY);
        y = draw(graphics, shown.description(), x, y + 4, width, WHITE);
        Component stands = own.wears(shown) ? Component.translatable("screen.bleach.body.worn")
                : own.has(shown) ? Component.translatable("screen.bleach.body.grown")
                : Component.translatable("screen.bleach.body.needs", Math.max(1, needed - own.fed(shown.source)), shown.sourceTitle());
        y = draw(graphics, stands, x, y + 4, width, own.wears(shown) ? WORN_TEXT : GREY);
        HollowGift gift = HollowGift.from(shown.source);
        if (gift != null && HollowPlayerLogic.isHollow(data)) {
            int left = HollowGifts.needed() - own.fed(shown.source);
            y = draw(graphics, Component.translatable("screen.bleach.body.gift", gift.displayName(), gift.does()), x, y + 6, width,
                    left > 0 ? GREY : WHITE);
            draw(graphics, left > 0 ? Component.translatable("screen.bleach.body.needs", left, shown.sourceTitle())
                    : Component.translatable("screen.bleach.body.gift.has", BleachClient.ADVANCED_ART_KEY.getTranslatedKeyMessage(),
                            own.fed(shown.source)), x, y + 2, width, left > 0 ? GREY : WORN_TEXT);
        }
    }

    /** Draws the text wrapped to the width; returns the y below it. */
    private int draw(GuiGraphics graphics, Component text, int x, int y, int width, int colour) {
        for (FormattedCharSequence line : font.split(text, width)) {
            graphics.drawString(font, line, x, y, colour);
            y += LINE;
        }
        return y;
    }

    /** Why its parts sleep, or null while they are awake: it is a Gillian, or an Arrancar whose power is sealed. */
    @Nullable
    private Component status(SoulData data) {
        if (HollowTier.of(data) == HollowTier.GILLIAN) {
            return Component.translatable("screen.bleach.body.asleep.gillian");
        }
        boolean sealed = ArrancarLogic.isArrancar(data)
                && (ClientSouls.appearance(minecraft.player).hollowLook() & HollowPlayerLogic.LOOK_RESURRECCION) == 0;
        return sealed ? Component.translatable("screen.bleach.body.asleep.sealed") : null;
    }

    /** The part whose row, as last drawn, is under this point, or null. */
    @Nullable
    private HollowMutation partAt(double x, double y) {
        if (x < left() || x >= left() + LIST_WIDTH) {
            return null;
        }
        for (Map.Entry<HollowMutation, Integer> row : rows.entrySet()) {
            if (y >= row.getValue() && y < row.getValue() + ROW) {
                return row.getKey();
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        HollowMutation part = button == 0 ? partAt(mouseX, mouseY) : null;
        if (part == null || minecraft == null || minecraft.player == null
                || !minecraft.player.getData(SoulAttachments.SOUL).hollow().mutations().has(part)) {
            return false;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        BleachNetwork.requestHollowKey(HollowKey.PART, part.ordinal());
        return true;
    }

    /** A click on this part's row as last drawn, through the page's own hit test (the smoke test's). */
    boolean clickRow(HollowMutation part) {
        Integer y = rows.get(part);
        return y != null && mouseClicked(left() + LIST_WIDTH / 2.0, y + ROW / 2.0, 0);
    }
}
