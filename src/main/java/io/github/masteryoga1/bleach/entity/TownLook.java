package io.github.masteryoga1.bleach.entity;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * How somebody of Karakura Town looks: how big they are next to a player, which of their model's own parts are drawn, and how
 * they stand at rest. The skin of each is {@code textures/entity/town/<key>.png}. Sent by its place, so append only.
 */
public enum TownLook {
    ISSHIN(1.05, Stance.PLAIN, Part.HAIR, Part.COAT),
    YUZU(0.72, Stance.PLAIN, Part.HAIR, Part.LONG, Part.SKIRT),
    KARIN(0.72, Stance.PLAIN, Part.HAIR, Part.TAIL),
    TATSUKI(0.93, Stance.PLAIN, Part.HAIR, Part.SPIKES),
    KEIGO(0.97, Stance.PLAIN, Part.HAIR, Part.SPIKES),
    MIZUIRO(0.91, Stance.PLAIN, Part.HAIR),
    OCHI(0.96, Stance.FOLDED, Part.HAIR, Part.LONG, Part.SKIRT, Part.GLASSES),
    IKUMI(1.0, Stance.FOLDED, Part.HAIR, Part.LONG),
    RYUKEN(1.02, Stance.POCKETS, Part.HAIR, Part.COAT, Part.GLASSES),
    KANONJI(1.08, Stance.CROSSED, Part.HAIR, Part.BRIM, Part.LONG, Part.COAT, Part.GLASSES),
    ZENNOSUKE(0.95, Stance.FOLDED, Part.AFRO),
    MAN(1.0, Stance.PLAIN, Part.HAIR),
    NEIGHBOUR(0.98, Stance.PLAIN, Part.HAIR),
    WORKMAN(1.02, Stance.PLAIN, Part.HAIR),
    GRANDFATHER(0.9, Stance.PLAIN, Part.HAIR),
    WOMAN(0.94, Stance.PLAIN, Part.HAIR, Part.LONG, Part.SKIRT),
    SHOPPER(0.93, Stance.PLAIN, Part.HAIR),
    GRANDMOTHER(0.85, Stance.PLAIN, Part.HAIR, Part.SKIRT),
    BOY(0.95, Stance.PLAIN, Part.HAIR),
    LAD(0.97, Stance.PLAIN, Part.HAIR, Part.SPIKES),
    GIRL(0.91, Stance.PLAIN, Part.HAIR, Part.LONG, Part.SKIRT),
    LASS(0.91, Stance.PLAIN, Part.HAIR, Part.TAIL, Part.SKIRT),
    CHILD_BLUE(0.65, Stance.PLAIN, Part.HAIR),
    CHILD_PINK(0.65, Stance.PLAIN, Part.HAIR, Part.LONG, Part.SKIRT),
    YUKATA_MAN(1.0, Stance.PLAIN, Part.HAIR, Part.COAT),
    YUKATA_LAD(0.97, Stance.FOLDED, Part.HAIR, Part.SPIKES, Part.COAT),
    YUKATA_WOMAN(0.94, Stance.PLAIN, Part.HAIR, Part.COAT),
    YUKATA_GIRL(0.91, Stance.PLAIN, Part.HAIR, Part.TAIL, Part.COAT),
    YUKATA_CHILD(0.65, Stance.PLAIN, Part.HAIR, Part.COAT),
    HAPPI_MAN(1.02, Stance.PLAIN, Part.HAIR),
    HAPPI_WOMAN(0.95, Stance.PLAIN, Part.HAIR, Part.TAIL),
    HAPPI_GRANDFATHER(0.9, Stance.PLAIN, Part.HAIR),
    NAGI(0.92, Stance.FISHES, Part.HAIR, Part.BRIM),
    KAEDE(0.88, Stance.PLAIN, Part.HAIR, Part.TAIL, Part.COAT),
    GORO(1.16, Stance.PLAIN, Part.HAIR),
    MIZUHA(0.96, Stance.PLAIN, Part.HAIR, Part.LONG, Part.COAT),
    RAIKO(1.06, Stance.PLAIN, Part.HAIR, Part.SPIKES, Part.COAT),
    LINUS(1.0, Stance.PLAIN, Part.HAIR, Part.GLASSES, Part.COAT),
    GRETA(0.98, Stance.PLAIN, Part.HAIR, Part.LONG, Part.COAT),
    MILO(0.78, Stance.PLAIN, Part.HAIR, Part.SPIKES),
    FERN(0.92, Stance.PLAIN, Part.HAIR, Part.TAIL, Part.SKIRT),
    GRUMM(1.22, Stance.PLAIN, Part.COAT),
    SNIK(0.82, Stance.PLAIN, Part.SPIKES),
    BARNACLE(1.1, Stance.PLAIN, Part.COAT),
    VESPER(1.02, Stance.PLAIN, Part.COAT),
    DOT(0.93, Stance.PLAIN, Part.HAIR, Part.SPIKES, Part.SKIRT),
    PIP(0.68, Stance.PLAIN, Part.HAIR),
    BRUNO(1.14, Stance.PLAIN, Part.HAIR, Part.COAT),
    HATTIE(0.94, Stance.PLAIN, Part.HAIR, Part.LONG, Part.SKIRT, Part.GLASSES),
    NAO(0.68, Stance.PLAIN, Part.HAIR, Part.TAIL, Part.SKIRT),
    ITO(0.82, Stance.FOLDED, Part.HAIR, Part.SKIRT, Part.GLASSES),
    TOMA(1.0, Stance.PLAIN, Part.HAIR, Part.SPIKES, Part.COAT),
    GREY_BOY(0.66, Stance.PLAIN, Part.HAIR, Part.SPIKES);

    /** The parts the model has beyond a player's body, each a child of the head or the body by this name. */
    public enum Part {
        HAIR, LONG, TAIL, SPIKES, AFRO, BRIM, GLASSES, SKIRT, COAT;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What the arms do while they have nothing to do. */
    public enum Stance {
        PLAIN, FOLDED, CROSSED, POCKETS, FISHES
    }

    /** Those who have no name of their own, and walk the streets. */
    public static final List<TownLook> PASSERS_BY = Arrays.stream(values()).filter(look -> look.ordinal() >= MAN.ordinal() && look.ordinal() <= CHILD_PINK.ordinal()).toList();
    /** Those of them who have dressed for the festival. */
    public static final List<TownLook> FESTIVE = List.of(YUKATA_MAN, YUKATA_LAD, YUKATA_WOMAN, YUKATA_GIRL, YUKATA_CHILD);

    /** Those who are of no town, but fight in the tournament ({@link Contender}). */
    public static final List<TownLook> CONTENDERS = Arrays.stream(values()).filter(look -> look.ordinal() >= KAEDE.ordinal() && look.ordinal() <= HATTIE.ordinal()).toList();

    private final double size;
    private final Stance stance;
    private final Set<Part> parts;

    TownLook(double size, Stance stance, Part first, Part... rest) {
        this.size = size;
        this.stance = stance;
        this.parts = EnumSet.of(first, rest);
    }

    public double size() {
        return size;
    }

    public Stance stance() {
        return stance;
    }

    public boolean has(Part part) {
        return parts.contains(part);
    }

    /** Whether it goes to the high school, and whether to the primary school. */
    public boolean pupil() {
        return ordinal() >= BOY.ordinal() && ordinal() <= LASS.ordinal();
    }

    public boolean child() {
        return this == CHILD_BLUE || this == CHILD_PINK || this == YUKATA_CHILD;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The one of this number, or the first for a number that is nobody's. */
    public static TownLook of(int number) {
        return number >= 0 && number < values().length ? values()[number] : ISSHIN;
    }

    /** Whoever is drawn as one of the town's people. */
    public interface Wearer {
        TownLook look();
    }
}
