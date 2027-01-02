package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.ContenderArt.Move;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign.Element;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Who fights in the tournament where no player does ({@link io.github.masteryoga1.bleach.soul.Tournament}): sixteen that Yukio's
 * game has made up, four of each kind of power, and nobody from anywhere else. Each bears a sword, a bow, a mask or a cherished
 * thing made of the parts that souls make their own of, and does moves like theirs ({@link ContenderArt}).
 *
 * <p>Sent and noted down by its place, so append only.
 */
public enum Contender {
    /** A little one who is never where one looks, with a rapier that burns. */
    KAEDE(TownLook.KAEDE, 1, Element.FIRE, 0xFF8A2B, sword("Hotarubi", 0xFFE2B8, 0xFF8A2B, 0x7A1F2B, 0xD9B04A, SwordDesign.Shape.RAPIER, SwordDesign.Guard.FLOWER, Element.FIRE),
            Move.DASH, Move.BOLT, Move.RING),
    /** As broad as a door, and as quick as one: but what he strikes stays struck. */
    GORO(TownLook.GORO, 3, Element.STONE, 0xC08A4A, sword("Yamaoroshi", 0x9AA0A8, 0xC08A4A, 0x3B2A20, 0x6B5A48, SwordDesign.Shape.CLEAVER, SwordDesign.Guard.SQUARE, Element.STONE),
            Move.LEAP, Move.PILLAR, Move.WAVE),
    /** She is calm, and it is cold about her. */
    MIZUHA(TownLook.MIZUHA, 2, Element.ICE, 0x6FC4F2, sword("Shigure", 0xDDF1FA, 0x6FC4F2, 0x2B3A67, 0xC0C4CC, SwordDesign.Shape.CRESCENT, SwordDesign.Guard.ROUND, Element.ICE),
            Move.WAVE, Move.RING, Move.PILLAR),
    /** One hears him before one sees him, and then it is too late. */
    RAIKO(TownLook.RAIKO, 4, Element.THUNDER, 0xFFE04A, sword("Narukami", 0xF7E9D0, 0xFFE04A, 0x5A3B7A, 0xD9B04A, SwordDesign.Shape.SPEAR, SwordDesign.Guard.STAR, Element.THUNDER),
            Move.BOLT, Move.PILLAR, Move.DASH),
    /** He knows each star by its name, and sends them down one by one. */
    LINUS(TownLook.LINUS, 3, Element.LIGHT, 0xFFE58A, bow(0xF4EBD2, 0xFFE58A, 0x3A4A9A, BowDesign.Shape.STAR, BowDesign.Charm.GEM, BowDesign.Arrow.STAR), Move.RAIN, Move.VOLLEY, Move.GIANT),
    /** She comes from where it always blows. */
    GRETA(TownLook.GRETA, 4, Element.WIND, 0x9CF5E4, bow(0xE8EDF4, 0x9CF5E4, 0xC9D3DE, BowDesign.Shape.WING, BowDesign.Charm.FEATHER, BowDesign.Arrow.FEATHER), Move.GIANT, Move.VOLLEY, Move.RING),
    /** A boy with a cold nose and cold arrows. */
    MILO(TownLook.MILO, 1, Element.ICE, 0xBEEBFF, bow(0xBEEBFF, 0x8FD4FF, 0xFFFFFF, BowDesign.Shape.CRYSTAL, BowDesign.Charm.NONE, BowDesign.Arrow.NEEDLE), Move.RAIN, Move.CAGE, Move.VOLLEY),
    /** She grows roses, and everything they have. */
    FERN(TownLook.FERN, 2, Element.POISON, 0x9BE33A, bow(0x4B7A3A, 0x9BE33A, 0xE05A8A, BowDesign.Shape.THORN, BowDesign.Charm.FLOWER, BowDesign.Arrow.LEAF), Move.CAGE, Move.VOLLEY, Move.RAIN),
    /** It has never yet been full. */
    GRUMM(TownLook.GRUMM, 4, Element.STONE, 0xE0522D, mask(0xF0E6D0, 0xB3361E, 0x5A4636, 0xFF7A3C, HollowDesign.Mask.SKULL, HollowDesign.Horns.BULL, HollowDesign.Marks.FLAMES, HollowDesign.Hide.FUR, HollowDesign.Back.SPIKES),
            Move.CRASH, Move.ROAR, Move.CERO),
    /** It is behind one. */
    SNIK(TownLook.SNIK, 1, Element.SHADOW, 0x8A5CD6, mask(0xE6E0F0, 0x6A3FB0, 0x2E2A3E, 0xC79BFF, HollowDesign.Mask.CAT, HollowDesign.Horns.NONE, HollowDesign.Marks.STRIPES, HollowDesign.Hide.FUR, HollowDesign.Back.TAIL),
            Move.BEHIND, Move.CLAWS, Move.SPIT),
    /** It lay at the bottom of the sea for a thousand years, and grew. */
    BARNACLE(TownLook.BARNACLE, 2, Element.POISON, 0x4FC2A0, mask(0xCFE0D0, 0x2F7A6A, 0x3A5A5A, 0x7BFFD8, HollowDesign.Mask.BUG, HollowDesign.Horns.CROWN, HollowDesign.Marks.SPOTS, HollowDesign.Hide.SCALES, HollowDesign.Back.SPIKES),
            Move.SPIT, Move.SPIKES, Move.CERO),
    /** Where it lands nothing grows for a while. */
    VESPER(TownLook.VESPER, 3, Element.FIRE, 0xFF5A1F, mask(0xF6F1E4, 0x2B2B33, 0x6A2420, 0xFFB03C, HollowDesign.Mask.BEAK, HollowDesign.Horns.CREST, HollowDesign.Marks.TEARS, HollowDesign.Hide.FEATHERS, HollowDesign.Back.WINGS),
            Move.BREATH, Move.CRASH, Move.CERO),
    /** She has never played a quiet song. */
    DOT(TownLook.DOT, 2, Element.THUNDER, 0xFF4FA8, thing(0xE0304A, 0xF2D6A0, 0xFF4FA8, FullbringDesign.Form.GUITAR), Move.STOMP, Move.STARS, Move.FIST),
    /** The smallest of all, with the brightest light. */
    PIP(TownLook.PIP, 1, Element.LIGHT, 0xFFD24A, thing(0xB0682A, 0xD9B04A, 0xFFD24A, FullbringDesign.Form.LANTERN), Move.STARS, Move.MAGNET, Move.SPIN),
    /** His oven is hot, and so is he. */
    BRUNO(TownLook.BRUNO, 4, Element.FIRE, 0xFF9A2E, thing(0x8A5A32, 0xE8D9B8, 0xFF9A2E, FullbringDesign.Form.HAMMER), Move.STOMP, Move.FIST, Move.SPIN),
    /** She asks for silence once. */
    HATTIE(TownLook.HATTIE, 3, Element.WIND, 0x8FE0C0, thing(0x3A5A8A, 0xD9B04A, 0x8FE0C0, FullbringDesign.Form.BOOK), Move.MAGNET, Move.FIST, Move.STARS);

    /** What it fights with. */
    public sealed interface Gear {
        /** A zanpakutō. */
        record Sword(SwordDesign design) implements Gear {
        }

        /** A spirit bow. */
        record Bow(BowDesign.Look look) implements Gear {
        }

        /** Its own claws, and the mask of a Hollow. */
        record Mask(HollowDesign.Look look) implements Gear {
        }

        /** A thing it cherishes. */
        record Thing(FullbringDesign.Look look) implements Gear {
        }
    }

    /** The best of them. */
    public static final int BEST = 4;

    private final TownLook look;
    private final int rank;
    private final Element element;
    private final int colour;
    private final Gear gear;
    private final List<ContenderArt> arts;

    Contender(TownLook look, int rank, Element element, int colour, Gear gear, Move... moves) {
        this.look = look;
        this.rank = rank;
        this.element = element;
        this.colour = colour;
        this.gear = gear;
        this.arts = Arrays.stream(moves).map(move -> ContenderArt.of(move, element, colour)).toList();
    }

    private static Gear sword(String name, int blade, int power, int hilt, int metal, SwordDesign.Shape shape, SwordDesign.Guard guard, Element element) {
        return new Gear.Sword(new SwordDesign(name, "", "", blade, power, hilt, metal, shape, guard, element, SwordDesign.First.WAVE, SwordDesign.Second.WALL, SwordDesign.Feel.EVEN,
                SwordDesign.Might.STORM));
    }

    private static Gear bow(int bow, int light, int charm, BowDesign.Shape shape, BowDesign.Charm hangs, BowDesign.Arrow arrow) {
        return new Gear.Bow(new BowDesign.Look(bow, light, charm, shape, hangs, arrow));
    }

    private static Gear mask(int bone, int mark, int hide, int power, HollowDesign.Mask mask, HollowDesign.Horns horns, HollowDesign.Marks marks, HollowDesign.Hide skin,
                             HollowDesign.Back back) {
        return new Gear.Mask(new HollowDesign.Look(bone, mark, hide, power, mask, horns, marks, skin, back, HollowDesign.Rest.JAW, HollowDesign.Hole.CHEST));
    }

    private static Gear thing(int main, int trim, int light, FullbringDesign.Form form) {
        return new Gear.Thing(new FullbringDesign.Look(main, trim, light, form, FullbringDesign.Boots.GREAVES));
    }

    public TownLook look() {
        return look;
    }

    /** How good it is, from 1 to {@link #BEST}. */
    public int rank() {
        return rank;
    }

    public Element element() {
        return element;
    }

    /** The colour of its power. */
    public int colour() {
        return colour;
    }

    public Gear gear() {
        return gear;
    }

    /** What it does besides plain blows, what it is best at first. */
    public List<ContenderArt> arts() {
        return arts;
    }

    /** Its name in keys and files. */
    public String key() {
        return look.key();
    }

    /** All of its name, as "Kaede the Firefly". */
    public Component title() {
        return Component.translatable("entity.bleach.cup_fighter." + key());
    }

    /** What its friends call it. */
    public Component called() {
        return Component.translatable("entity.bleach.cup_fighter." + key() + ".short");
    }

    /** The one of this number, or the first for a number that is nobody's. */
    public static Contender of(int number) {
        return number >= 0 && number < values().length ? values()[number] : KAEDE;
    }
}
