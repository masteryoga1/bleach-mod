package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.network.OwnDesignAnswerPayload;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.MenosBody;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** The page a player makes up its own Hollow on ({@link OwnHollows}): on the left that Hollow as it would stand there. */
public final class OwnHollowScreen extends DesignScreen<HollowDesign> {
    private static final String MASK = "mask", SKIN = "skin", BACK = "back", REST = "rest", POWER = "power", CERO = "cero";
    private static final int MOVES_Y = FIRST_Y + 11 + 2 * (BUTTON + GAP) + 2;
    /** A face among the pictures. */
    private static final int FACE_WIDE = 36, FACE_HIGH = 28;

    public OwnHollowScreen(Screen parent) {
        super(OwnDesignAnswerPayload.HOLLOW, parent, List.of(NAME, MASK, SKIN, BACK, REST, COLOUR, POWER, CERO), List.of("bone", "mark", "hide", "power"));
    }

    @Override
    Optional<HollowDesign> own(SoulData soul) {
        return soul.hollow().design();
    }

    @Override
    boolean offered(SoulData soul) {
        return OwnHollows.has(soul);
    }

    @Override
    HollowDesign any(RandomSource random) {
        return HollowDesign.random(random);
    }

    @Override
    long rests(SoulData soul, long now) {
        return OwnHollows.rests(soul, now);
    }

    @Override
    HollowDesign doingAsOwn(HollowDesign other, SoulData soul) {
        return soul.hollow().powers().own().arts().map(other::doing).orElse(other);
    }

    @Override
    String nameOf(HollowDesign design) {
        return design.name();
    }

    @Override
    String callOf(HollowDesign design) {
        return design.call();
    }

    @Override
    HollowDesign called(HollowDesign design, String name, String call) {
        return design.called(name, call);
    }

    @Override
    HollowDesign with(HollowDesign design, SwordDesign.Part part) {
        return design.with(part);
    }

    @Override
    boolean has(HollowDesign design, SwordDesign.Part part) {
        return design.has(part);
    }

    @Override
    int colourOf(HollowDesign design, int paint) {
        HollowDesign.Look look = design.look();
        return new int[]{look.bone(), look.mark(), look.hide(), look.power()}[paint];
    }

    @Override
    HollowDesign painted(HollowDesign design, int paint, int colour) {
        HollowDesign.Look look = design.look();
        return design.in(paint == 0 ? colour : look.bone(), paint == 1 ? colour : look.mark(), paint == 2 ? colour : look.hide(), paint == 3 ? colour : look.power());
    }

    @Override
    void ask(Optional<HollowDesign> design) {
        BleachNetwork.requestOwnHollow(design);
    }

    @Override
    void place() {
        row(MASK, HollowDesign.Horns.values(), 4, belowPictures(), false);
        row(SKIN, HollowDesign.Hide.values(), 3, belowPictures(), false);
        row(BACK, HollowDesign.Back.values(), 3, FIRST_Y + 11, false);
        row(REST, HollowDesign.Rest.values(), 3, FIRST_Y + 11, false);
        row(REST, HollowDesign.Hole.values(), 3, FIRST_Y + 11 + 2 * (BUTTON + GAP) + 15, false);
        row(POWER, SwordDesign.Element.values(), 4, FIRST_Y + 11, true);
        row(POWER, HollowDesign.Move.values(), 3, MOVES_Y + 11, true);
        row(CERO, HollowDesign.Cero.values(), 3, FIRST_Y + 11, true);
    }

    @Override
    int headings(GuiGraphics graphics, String tab) {
        return switch (tab) {
            case MASK -> {
                heading(graphics, "mask", FIRST_Y);
                heading(graphics, "horns", belowPictures() - 11);
                yield belowPictures() + 2 * (BUTTON + GAP) + 2;
            }
            case SKIN -> {
                heading(graphics, "marks", FIRST_Y);
                heading(graphics, "hide", belowPictures() - 11);
                yield belowPictures() + 2 * (BUTTON + GAP) + 2;
            }
            case BACK -> {
                heading(graphics, "back", FIRST_Y);
                yield TWO_ROWS;
            }
            case REST -> {
                heading(graphics, "rest", FIRST_Y);
                heading(graphics, "hole", FIRST_Y + 11 + 2 * (BUTTON + GAP) + 4);
                yield FIRST_Y + 11 + 3 * (BUTTON + GAP) + 21;
            }
            case POWER -> {
                heading(graphics, "element", FIRST_Y);
                Component key = BleachClient.ADVANCED_ART_KEY.getTranslatedKeyMessage();
                if (soul().filter(VisoredLogic::isVisored).isPresent()) {
                    heading(graphics, "move.masked", MOVES_Y, minecraft.options.keyShift.getTranslatedKeyMessage(), key);
                } else {
                    heading(graphics, "move", MOVES_Y, key);
                }
                yield MOVES_Y + 11 + 2 * (BUTTON + GAP) + 2;
            }
            default -> {
                heading(graphics, "cero", FIRST_Y);
                yield TWO_ROWS;
            }
        };
    }

    @Override
    List<SwordDesign.Part> told(HollowDesign design, String tab) {
        return switch (tab) {
            case POWER -> List.of(design.arts().element(), design.arts().move());
            case CERO -> List.of(design.arts().cero());
            default -> List.of();
        };
    }

    /** A Visored, whose body stays its own, is told what of it is not for its like. */
    @Override
    Component help(String tab) {
        boolean body = tab.equals(SKIN) || tab.equals(BACK) || tab.equals(REST);
        return body && soul().filter(VisoredLogic::isVisored).isPresent() ? words("help.visored") : super.help(tab);
    }

    @Override
    Component done(HollowDesign design) {
        return words("done" + (MenosBody.isGiant(minecraft.player) ? ".gillian" : ""), design.name());
    }

    /** The Hollow as it would stand there; on the tab for that, as an Arrancar that has sealed it. */
    @Override
    void glass(GuiGraphics graphics, HollowDesign design, String tab, int x, int y, int right, int bottom, float turned) {
        ClientSouls.shownAs(SoulAppearance.with(tab.equals(REST) ? SoulState.ARRANCAR : SoulState.HOLLOW, design.look()), () ->
                ClosetScreen.stand(graphics, minecraft.player, x, y, right, bottom, turned, 1.44F));
        caption(graphics, design.name(), design.look().power(), words("calls", design.call()), x, bottom);
    }

    @Override
    SwordDesign.Part[] pictures(String tab) {
        return tab.equals(MASK) ? HollowDesign.Mask.values() : tab.equals(SKIN) ? HollowDesign.Marks.values() : super.pictures(tab);
    }

    @Override
    void picture(GuiGraphics graphics, HollowDesign design, SwordDesign.Part part, int x, int y) {
        OwnHollowArt.face(graphics, design.look(), x + (CELL_WIDE - FACE_WIDE) / 2, y + (CELL_HIGH - FACE_HIGH) / 2, FACE_WIDE, FACE_HIGH);
    }
}
