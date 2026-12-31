package io.github.masteryoga1.bleach.closet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * How a piece of the mod's clothes was made its wearer's own at a closet: the colours of its cloth and of its edges, a picture sewn on it
 * and that one's colour, each {@link #OWN} for as it was sewn, how it is cut, and, on a top, what is worn with it, each in its colour. It is
 * on the item, so whoever sees it worn sees this.
 */
public record ClothesLook(int cloth, int edge, Picture picture, int ink, Cut cut, Map<Extra, Integer> extras) {
    /** No colour chosen: that the piece was sewn in, or, for a picture, one that shows on it. */
    public static final int OWN = -1;
    public static final ClothesLook PLAIN = new ClothesLook(OWN, OWN, Picture.NONE, OWN, Cut.WHOLE, Map.of());

    /** A picture sewn on. One this version does not know, from a later one, is none, so that the clothes are not lost with it. */
    public enum Picture implements StringRepresentable {
        NONE, STRIPES, BANDS, CHECKS, WAVES, FLAMES, BLOSSOMS, STARS, SNOW, LIGHTNING, CLAWS, MOON, HOLLOW, CROSS, WINGS;

        static final Codec<Picture> CODEC = Codec.STRING.xmap(name -> named(values(), name), Picture::getSerializedName);
        static final StreamCodec<ByteBuf, Picture> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Picture::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** As it was sewn; with short sleeves or legs; with no sleeves; or with every hem in rags. */
    public enum Cut implements StringRepresentable {
        WHOLE, SHORT, BARE, TORN;

        static final Codec<Cut> CODEC = Codec.STRING.xmap(name -> named(values(), name), Cut::getSerializedName);
        static final StreamCodec<ByteBuf, Cut> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Cut::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Whether what is worn here can be cut so: only a top has sleeves to lose, and shoes and caps stay whole. */
        public boolean fits(EquipmentSlot slot) {
            return this == WHOLE || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS && this != BARE;
        }
    }

    public static final Codec<ClothesLook> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("cloth", OWN).forGetter(ClothesLook::cloth), Codec.INT.lenientOptionalFieldOf("edge", OWN).forGetter(ClothesLook::edge),
            Picture.CODEC.lenientOptionalFieldOf("picture", Picture.NONE).forGetter(ClothesLook::picture), Codec.INT.lenientOptionalFieldOf("ink", OWN).forGetter(ClothesLook::ink),
            Cut.CODEC.lenientOptionalFieldOf("cut", Cut.WHOLE).forGetter(ClothesLook::cut),
            Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(Extra::known, Extra::named).lenientOptionalFieldOf("extras", Map.of()).forGetter(ClothesLook::extras)).apply(instance, ClothesLook::new));
    public static final StreamCodec<ByteBuf, ClothesLook> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, ClothesLook::cloth, ByteBufCodecs.INT, ClothesLook::edge,
            Picture.STREAM_CODEC, ClothesLook::picture, ByteBufCodecs.INT, ClothesLook::ink, Cut.STREAM_CODEC, ClothesLook::cut,
            ByteBufCodecs.map(size -> new EnumMap<>(Extra.class), Extra.STREAM_CODEC, ByteBufCodecs.INT, Extra.values().length), ClothesLook::extras, ClothesLook::new);

    public ClothesLook {
        cloth = colour(cloth);
        edge = colour(edge);
        ink = picture == Picture.NONE ? OWN : colour(ink);
        extras = Extra.tidy(extras);
    }

    private static int colour(int colour) {
        return colour < 0 ? OWN : colour & 0xFFFFFF;
    }

    /** The one of this name, or the first, which changes nothing. */
    private static <T extends StringRepresentable> T named(T[] all, String name) {
        for (T each : all) {
            if (each.getSerializedName().equals(name)) {
                return each;
            }
        }
        return all[0];
    }

    /** Whether it looks as it was sewn. */
    public boolean isPlain() {
        return equals(PLAIN);
    }

    public ClothesLook withCloth(int colour) {
        return new ClothesLook(colour, edge, picture, ink, cut, extras);
    }

    public ClothesLook withEdge(int colour) {
        return new ClothesLook(cloth, colour, picture, ink, cut, extras);
    }

    public ClothesLook withPicture(Picture other) {
        return new ClothesLook(cloth, edge, other, ink, cut, extras);
    }

    public ClothesLook withInk(int colour) {
        return new ClothesLook(cloth, edge, picture, colour, cut, extras);
    }

    public ClothesLook withCut(Cut other) {
        return new ClothesLook(cloth, edge, picture, ink, other, extras);
    }

    /** With this put on in this colour, in place of what is worn where it goes. */
    public ClothesLook withExtra(Extra extra, int colour) {
        Map<Extra, Integer> others = new EnumMap<>(Extra.class);
        extras.forEach((each, its) -> {
            if (each.place() != extra.place()) {
                others.put(each, its);
            }
        });
        others.put(extra, colour);
        return withExtras(others);
    }

    public ClothesLook without(Extra extra) {
        Map<Extra, Integer> others = new EnumMap<>(Extra.class);
        others.putAll(extras);
        others.remove(extra);
        return withExtras(others);
    }

    public ClothesLook withExtras(Map<Extra, Integer> others) {
        return new ClothesLook(cloth, edge, picture, ink, cut, others);
    }

    /** This look as a piece worn here can have it: extras go with a top. */
    public ClothesLook fitting(EquipmentSlot slot) {
        ClothesLook fitting = cut.fits(slot) ? this : withCut(Cut.WHOLE);
        return slot == EquipmentSlot.CHEST || extras.isEmpty() ? fitting : fitting.withExtras(Map.of());
    }
}
