package io.github.masteryoga1.bleach.closet;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/** What a closet puts on with a top, as part of its look: each in a colour, and one in a place at a time. */
public enum Extra implements StringRepresentable {
    STRAW_HAT(Place.HEAD, 0xE8C878), STRIPED_HAT(Place.HEAD, 0x2F7A3C), CAT_EARS(Place.HEAD, 0x2A2A32), BOW(Place.HEAD, 0xE03C3C),
    GLASSES(Place.FACE, 0x2E2E36), VISOR(Place.FACE, 0xF08430), EYEPATCH(Place.FACE, 0x2A2A32), SCARF(Place.NECK, 0xF4F4F0), COAT(Place.BACK, 0xF4F4F0);

    /** Where it is worn. */
    public enum Place {
        HEAD, FACE, NECK, BACK
    }

    static final StreamCodec<ByteBuf, Extra> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Extra::ordinal);

    private final Place place;
    private final int colour;

    Extra(Place place, int colour) {
        this.place = place;
        this.colour = colour;
    }

    public Place place() {
        return place;
    }

    /** The colour it has before another is chosen. */
    public int colour() {
        return colour;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** These, by name, without any that this version does not know. */
    static Map<Extra, Integer> known(Map<String, Integer> named) {
        Map<Extra, Integer> known = new EnumMap<>(Extra.class);
        for (Extra each : values()) {
            Integer colour = named.get(each.getSerializedName());
            if (colour != null) {
                known.put(each, colour);
            }
        }
        return known;
    }

    static Map<String, Integer> named(Map<Extra, Integer> extras) {
        Map<String, Integer> named = new TreeMap<>();
        extras.forEach((extra, colour) -> named.put(extra.getSerializedName(), colour));
        return named;
    }

    /** These as a look can have them: one in a place, the first there is, each in a colour. */
    static Map<Extra, Integer> tidy(Map<Extra, Integer> extras) {
        if (extras.isEmpty()) {
            return Map.of();
        }
        Map<Extra, Integer> tidy = new EnumMap<>(Extra.class);
        Set<Place> taken = EnumSet.noneOf(Place.class);
        for (Extra each : values()) {
            Integer colour = extras.get(each);
            if (colour != null && taken.add(each.place)) {
                tidy.put(each, colour < 0 ? each.colour : colour & 0xFFFFFF);
            }
        }
        return Collections.unmodifiableMap(tidy);
    }
}
