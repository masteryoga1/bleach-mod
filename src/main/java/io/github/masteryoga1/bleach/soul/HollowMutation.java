package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.HollowKind;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * A body part a Hollow player grows once it has devoured enough Hollows of one kind, and what that kind gave it. Each
 * takes a {@link Place} on the body, and only one part at a time is worn there. The rules are in
 * {@link HollowMutations}. Their order is that of their look bits (see {@link #lookBit}), so new ones go last.
 */
public enum HollowMutation implements StringRepresentable {
    /** It smells souls at twice the range, however full it is. */
    FEELERS(Place.HEAD, HollowKind.HEXAPODUS),
    /** Holding jump it glides, and no fall harms it. */
    WINGS(Place.BACK, HollowKind.BAT),
    /** A shell of armour, whose spines hurt whoever strikes it by hand. */
    CARAPACE(Place.BACK, HollowKind.SCORPION),
    /** Harder claws, and a landing on its fists that throws everyone about. */
    FISTS(Place.ARMS, HollowKind.BRUTE),
    /** It climbs any wall. */
    SPIDER_LEGS(Place.LEGS, HollowKind.SPIDER),
    /** It runs faster. */
    HOUND_LEGS(Place.LEGS, HollowKind.HOUND),
    /** Its claws poison, and no poison takes in it. */
    VENOM_TAIL(Place.TAIL, HollowKind.SERPENT),
    /** It casts its tail off to halve a blow that would leave it near death, and grows it anew. */
    CAST_TAIL(Place.TAIL, HollowKind.LIZARD);

    /** Where on the body a part grows. */
    public enum Place {
        HEAD, BACK, ARMS, LEGS, TAIL;

        public Component title() {
            return Component.translatable("mutation.bleach.place." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** The first look bit of the eight (see {@link HollowPlayerLogic#hollowLook(SoulData, long)}). */
    private static final int LOOK_SHIFT = 22;
    /** Every part's look bit. */
    public static final int LOOK_MASK = (1 << values().length) - 1 << LOOK_SHIFT;

    private final String name = name().toLowerCase(Locale.ROOT);
    public final Place place;
    /** Whom it comes from. */
    public final HollowKind source;

    HollowMutation(Place place, HollowKind source) {
        this.place = place;
        this.source = source;
    }

    /** The part that Hollows of this kind give, or null for a kind that gives none. */
    @Nullable
    public static HollowMutation from(@Nullable HollowKind kind) {
        for (HollowMutation part : values()) {
            if (part.source == kind) {
                return part;
            }
        }
        return null;
    }

    /** The bit of a soul's look that shows this part on its body. */
    public int lookBit() {
        return 1 << LOOK_SHIFT + ordinal();
    }

    public Component title() {
        return Component.translatable("mutation.bleach." + name);
    }

    /** The name of the Hollow it comes from. */
    public Component sourceTitle() {
        return Component.translatable("mutation.bleach." + name + ".source");
    }

    /** What it does, in a sentence. */
    public Component description() {
        return Component.translatable("mutation.bleach." + name + ".description");
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
