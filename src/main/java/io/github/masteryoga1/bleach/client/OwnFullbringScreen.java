package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.network.OwnDesignAnswerPayload;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.RandomSource;

/** The page a Fullbringer makes up its own Fullbring on ({@link OwnFullbrings}): on the left what the object it cherishes turns into. */
public final class OwnFullbringScreen extends DesignScreen<FullbringDesign> {
    private static final String FORM = "form", BOOTS = "boots", POWER = "power";
    private static final int SECOND_ROWS_Y = FIRST_Y + 11 + 2 * (BUTTON + GAP) + 2;

    public OwnFullbringScreen(Screen parent) {
        super(OwnDesignAnswerPayload.FULLBRING, parent, List.of(NAME, FORM, BOOTS, COLOUR, POWER), List.of("main", "trim", "light"));
    }

    @Override
    Optional<FullbringDesign> own(SoulData soul) {
        return soul.fullbring().design();
    }

    @Override
    boolean offered(SoulData soul) {
        return OwnFullbrings.has(soul);
    }

    @Override
    FullbringDesign any(RandomSource random) {
        return FullbringDesign.random(random);
    }

    @Override
    long rests(SoulData soul, long now) {
        return OwnFullbrings.rests(soul, now);
    }

    @Override
    FullbringDesign doingAsOwn(FullbringDesign other, SoulData soul) {
        return soul.fullbring().craft().arts().map(other::doing).orElse(other);
    }

    @Override
    String nameOf(FullbringDesign design) {
        return design.name();
    }

    @Override
    String callOf(FullbringDesign design) {
        return design.call();
    }

    @Override
    FullbringDesign called(FullbringDesign design, String name, String call) {
        return design.called(name, call);
    }

    @Override
    FullbringDesign with(FullbringDesign design, SwordDesign.Part part) {
        return design.with(part);
    }

    @Override
    boolean has(FullbringDesign design, SwordDesign.Part part) {
        return design.has(part);
    }

    @Override
    int colourOf(FullbringDesign design, int paint) {
        FullbringDesign.Look look = design.look();
        return new int[]{look.main(), look.trim(), look.light()}[paint];
    }

    @Override
    FullbringDesign painted(FullbringDesign design, int paint, int colour) {
        FullbringDesign.Look look = design.look();
        return design.in(paint == 0 ? colour : look.main(), paint == 1 ? colour : look.trim(), paint == 2 ? colour : look.light());
    }

    @Override
    void ask(Optional<FullbringDesign> design) {
        BleachNetwork.requestOwnFullbring(design);
    }

    @Override
    void place() {
        row(POWER, SwordDesign.Element.values(), 4, FIRST_Y + 11, true);
        row(POWER, FullbringDesign.Move.values(), 3, SECOND_ROWS_Y + 11, true);
    }

    @Override
    int headings(GuiGraphics graphics, String tab) {
        if (tab.equals(POWER)) {
            heading(graphics, "element", FIRST_Y);
            heading(graphics, "move", SECOND_ROWS_Y, ZanpakutoKeys.TECHNIQUE.getTranslatedKeyMessage());
            return SECOND_ROWS_Y + 11 + 2 * (BUTTON + GAP) + 2;
        }
        heading(graphics, tab.equals(BOOTS) ? "boots" : "form", FIRST_Y);
        return belowPictures() - 5;
    }

    @Override
    List<SwordDesign.Part> told(FullbringDesign design, String tab) {
        return tab.equals(POWER) ? List.of(design.arts().element(), design.arts().move()) : List.of();
    }

    @Override
    void glass(GuiGraphics graphics, FullbringDesign design, String tab, int x, int y, int right, int bottom, float turned) {
        graphics.enableScissor(x, y, right, bottom);
        if (tab.equals(BOOTS)) {
            OwnBootsLayer.show(graphics, design.look(), (x + right) / 2.0F, (y + bottom) / 2.0F, 4.1F, turned);
        } else {
            OwnFullbringArt.show(graphics, design.look(), (x + right) / 2.0F, (y + bottom) / 2.0F, 74.0F, turned);
        }
        graphics.disableScissor();
        caption(graphics, design.name(), design.look().light(), words("calls", design.call()), x, bottom);
    }

    @Override
    SwordDesign.Part[] pictures(String tab) {
        return tab.equals(FORM) ? FullbringDesign.Form.values() : tab.equals(BOOTS) ? FullbringDesign.Boots.values() : super.pictures(tab);
    }

    @Override
    void picture(GuiGraphics graphics, FullbringDesign design, SwordDesign.Part part, int x, int y) {
        float middle = x + CELL_WIDE / 2.0F, high = y + CELL_HIGH / 2.0F;
        if (part instanceof FullbringDesign.Boots) {
            OwnBootsLayer.show(graphics, design.look(), middle, high, 1.7F, -35.0F);
        } else {
            OwnFullbringArt.show(graphics, design.look(), middle, high, 26.0F, 0.0F);
        }
    }
}
