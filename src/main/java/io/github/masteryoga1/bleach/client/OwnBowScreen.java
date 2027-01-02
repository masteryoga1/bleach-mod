package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.network.OwnDesignAnswerPayload;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;

/** The page a Quincy makes up its own spirit bow on ({@link OwnBows}): on the left that bow, drawn again and again. */
public final class OwnBowScreen extends DesignScreen<BowDesign> {
    private static final String BOW = "bow", ARROW = "arrow", POWER = "power", SHOT = "shot";
    private static final int SECOND_ROWS_Y = FIRST_Y + 11 + 2 * (BUTTON + GAP) + 2;
    /** The draw it shows over and over, in ticks: when the string goes back further, when the arrow flies, and when the next comes. */
    private static final int SECOND = 10, THIRD = 18, LOOSED = 42, AGAIN = 54;
    /** An arrow's picture on its sheet, and how many times as big a cell shows it. */
    private static final int SHAFT = 16, WIDE_SHAFT = 5, SHEET = 32, TIMES = 2;

    public OwnBowScreen(Screen parent) {
        super(OwnDesignAnswerPayload.BOW, parent, List.of(NAME, BOW, ARROW, COLOUR, POWER, SHOT), List.of("bow", "light", "charm"));
    }

    @Override
    Optional<BowDesign> own(SoulData soul) {
        return soul.quincy().bow();
    }

    @Override
    boolean offered(SoulData soul) {
        return OwnBows.has(soul);
    }

    @Override
    BowDesign any(RandomSource random) {
        return BowDesign.random(random);
    }

    @Override
    long rests(SoulData soul, long now) {
        return OwnBows.rests(soul, now);
    }

    @Override
    BowDesign doingAsOwn(BowDesign other, SoulData soul) {
        return soul.quincy().craft().arts().map(other::doing).orElse(other);
    }

    @Override
    String nameOf(BowDesign design) {
        return design.name();
    }

    @Override
    BowDesign called(BowDesign design, String name, @Nullable String call) {
        return design.called(name);
    }

    @Override
    BowDesign with(BowDesign design, SwordDesign.Part part) {
        return design.with(part);
    }

    @Override
    boolean has(BowDesign design, SwordDesign.Part part) {
        return design.has(part);
    }

    @Override
    int colourOf(BowDesign design, int paint) {
        BowDesign.Look look = design.look();
        return new int[]{look.bow(), look.light(), look.charm()}[paint];
    }

    @Override
    BowDesign painted(BowDesign design, int paint, int colour) {
        BowDesign.Look look = design.look();
        return design.in(paint == 0 ? colour : look.bow(), paint == 1 ? colour : look.light(), paint == 2 ? colour : look.charm());
    }

    @Override
    void ask(Optional<BowDesign> design) {
        BleachNetwork.requestOwnBow(design);
    }

    @Override
    void place() {
        row(BOW, BowDesign.Charm.values(), 3, belowPictures(), false);
        row(POWER, SwordDesign.Element.values(), 4, FIRST_Y + 11, true);
        row(POWER, BowDesign.Move.values(), 3, SECOND_ROWS_Y + 11, true);
        row(SHOT, BowDesign.Shot.values(), 3, FIRST_Y + 11, true);
        row(SHOT, BowDesign.Draw.values(), 4, SECOND_ROWS_Y + 11, true);
    }

    @Override
    int headings(GuiGraphics graphics, String tab) {
        return switch (tab) {
            case ARROW -> {
                heading(graphics, "arrow", FIRST_Y);
                yield belowPictures() - 5;
            }
            case POWER -> {
                heading(graphics, "element", FIRST_Y);
                heading(graphics, "move", SECOND_ROWS_Y, ZanpakutoKeys.TECHNIQUE.getTranslatedKeyMessage());
                yield SECOND_ROWS_Y + 11 + 2 * (BUTTON + GAP) + 2;
            }
            case SHOT -> {
                heading(graphics, "shot", FIRST_Y);
                heading(graphics, "draw", SECOND_ROWS_Y);
                yield SECOND_ROWS_Y + 11 + BUTTON + GAP + 2;
            }
            default -> {
                heading(graphics, "bow", FIRST_Y);
                heading(graphics, "charm", belowPictures() - 11);
                yield belowPictures() + 2 * (BUTTON + GAP) + 2;
            }
        };
    }

    @Override
    List<SwordDesign.Part> told(BowDesign design, String tab) {
        return switch (tab) {
            case POWER -> List.of(design.arts().element(), design.arts().move());
            case SHOT -> List.of(design.arts().shot(), design.arts().draw());
            default -> List.of();
        };
    }

    @Override
    void glass(GuiGraphics graphics, BowDesign design, String tab, int x, int y, int right, int bottom, float turned) {
        long at = minecraft.level.getGameTime() % AGAIN;
        graphics.enableScissor(x, y, right, bottom);
        OwnBowArt.show(graphics, design.look(), at < SECOND || at >= LOOSED ? 0 : at < THIRD ? 1 : 2, at < LOOSED, (x + right) / 2.0F, (y + bottom) / 2.0F, 82.0F, turned, 0.0F);
        graphics.disableScissor();
        caption(graphics, design.name(), design.look().light(), words("under"), x, bottom);
    }

    @Override
    SwordDesign.Part[] pictures(String tab) {
        return tab.equals(BOW) ? BowDesign.Shape.values() : tab.equals(ARROW) ? BowDesign.Arrow.values() : super.pictures(tab);
    }

    @Override
    void picture(GuiGraphics graphics, BowDesign design, SwordDesign.Part part, int x, int y) {
        BowDesign.Look look = design.look();
        if (part instanceof BowDesign.Shape) {
            OwnBowArt.show(graphics, look, 0, false, x + CELL_WIDE / 2.0F, y + CELL_HIGH / 2.0F + 1.0F, 38.0F, 0.0F, 90.0F);
            return;
        }
        int light = look.light();
        graphics.setColor(FastColor.ARGB32.red(light) / 255.0F, FastColor.ARGB32.green(light) / 255.0F, FastColor.ARGB32.blue(light) / 255.0F, 1.0F);
        graphics.blit(OwnBowArt.flight(look.arrow()), x + (CELL_WIDE - SHAFT * TIMES) / 2, y + (CELL_HIGH - WIDE_SHAFT * TIMES) / 2, SHAFT * TIMES, WIDE_SHAFT * TIMES,
                0.0F, 0.0F, SHAFT, WIDE_SHAFT, SHEET, SHEET);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
