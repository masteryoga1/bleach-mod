package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HollowKind;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * The power of a kind of Hollow, that a soul which has devoured enough of that kind and stays a Hollow may call on
 * ({@link HollowGifts}), as Aaroniero had those of the Hollows he ate. One for each part a body grows
 * ({@link HollowMutation}), and won by eating on.
 */
public enum HollowGift implements StringRepresentable {
    /** A web that holds a foe and those about it. */
    WEB(HollowMutation.SPIDER_LEGS, "W", 0xDCE4F2, BleachConfig.GIFT_WEB),
    /** A cry that hurts, blinds and throws back whoever is before it. */
    SCREECH(HollowMutation.WINGS, "S", 0xA98AE8, BleachConfig.GIFT_SCREECH),
    /** A tail that strikes one foe through, with its venom. */
    STING(HollowMutation.CARAPACE, "T", 0xF08A3C, BleachConfig.GIFT_STING),
    /** Both fists into the ground, which breaks open before them. */
    QUAKE(HollowMutation.FISTS, "Q", 0xC49A62, BleachConfig.GIFT_QUAKE),
    /** A cloud of venom, breathed out for a while. */
    BREATH(HollowMutation.VENOM_TAIL, "V", 0x8FD14A, BleachConfig.GIFT_BREATH),
    /** For a while it runs faster, and its claws strike harder and feed it. */
    HUNT(HollowMutation.HOUND_LEGS, "H", 0xE0443A, BleachConfig.GIFT_HUNT),
    /** A pulse that finds every creature about it, and where each is soft. */
    PULSE(HollowMutation.FEELERS, "P", 0x5AC8D8, BleachConfig.GIFT_PULSE),
    /** It slips out of its skin, and out of whatever holds or ails it, and is not seen for a moment. */
    SKIN(HollowMutation.CAST_TAIL, "L", 0xE4CE86, BleachConfig.GIFT_SKIN);

    public static final Codec<HollowGift> CODEC = StringRepresentable.fromEnum(HollowGift::values);

    private final String name = name().toLowerCase(Locale.ROOT);
    /** The body part of the same kind of Hollow. */
    public final HollowMutation part;
    private final String mark;
    private final int colour;
    private final BleachConfig.GiftNumbers numbers;

    HollowGift(HollowMutation part, String mark, int colour, BleachConfig.GiftNumbers numbers) {
        this.part = part;
        this.mark = mark;
        this.colour = colour;
        this.numbers = numbers;
    }

    /** The gift of Hollows of this kind, or null for a kind that has none. */
    @Nullable
    public static HollowGift from(@Nullable HollowKind kind) {
        for (HollowGift gift : values()) {
            if (gift.part.source == kind) {
                return gift;
            }
        }
        return null;
    }

    /** Its letter beside the gauges. */
    public String mark() {
        return mark;
    }

    /** The colour of its light. */
    public int colour() {
        return colour;
    }

    /** The share of maximum reiryoku a call costs. */
    public double cost() {
        return BleachConfig.get(numbers.cost());
    }

    /** How long it rests after that, in ticks. */
    public int rest() {
        return BleachConfig.get(numbers.restSeconds()) * 20;
    }

    /** What its art does: in full Ceros, or in blows, or in seconds, as its section of the config tells. */
    public double share() {
        return BleachConfig.get(numbers.share());
    }

    /** Such as "Web". */
    public Component displayName() {
        return Component.translatable("gift.bleach." + name);
    }

    /** What it does, for one who is new to it. */
    public Component does() {
        return Component.translatable("gift.bleach." + name + ".does");
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
