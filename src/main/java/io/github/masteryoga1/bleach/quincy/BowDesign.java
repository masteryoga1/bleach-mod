package io.github.masteryoga1.bleach.quincy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * The spirit bow a Quincy made up itself: its name, and how it and its arrows look. {@code OwnBows} says who may make one. Its
 * name is cleaned as it is made ({@link SwordNames}), wherever it comes from, so any design may be shown.
 */
public record BowDesign(String name, Look look) {
    private static final String NAME = "Silberbogen";
    /** What a new one begins as, and what stands in for a part that cannot be read. */
    public static final BowDesign PLAIN = new BowDesign(NAME, Look.PLAIN);

    private static final String[] FIRSTS = {"Silber", "Licht", "Stern", "Mond", "Eis", "Donner", "Sturm", "Nacht", "Rosen", "Himmel", "Kristall", "Feuer"};
    private static final String[] LASTS = {"bogen", "flug", "herz", "feder", "dorn", "regen", "blume", "tanz", "ritter", "funke"};

    // Every field is read leniently: a part that a later build has lost leaves the rest as it was.
    public static final Codec<BowDesign> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", NAME).forGetter(BowDesign::name),
            Look.CODEC.lenientOptionalFieldOf("look", Look.PLAIN).forGetter(BowDesign::look)
    ).apply(instance, BowDesign::new));
    /** No more of a name is read than a page sends. */
    public static final StreamCodec<ByteBuf, BowDesign> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(SwordNames.LONGEST), BowDesign::name, Look.STREAM_CODEC, BowDesign::look, BowDesign::new);

    public BowDesign {
        name = SwordNames.clean(name, NAME);
    }

    /** One put together by chance, its name too. */
    public static BowDesign random(RandomSource random) {
        return new BowDesign(pick(random, FIRSTS) + pick(random, LASTS), Look.random(random));
    }

    private static <T> T pick(RandomSource random, T[] out) {
        return out[random.nextInt(out.length)];
    }

    private static int pick(RandomSource random, int... out) {
        return out[random.nextInt(out.length)];
    }

    /** One that is none of these, as from a later build, is read as the first. */
    private static <T> T read(ByteBuf buffer, T[] parts) {
        int which = buffer.readUnsignedByte();
        return parts[which < parts.length ? which : 0];
    }

    /** The same by this name. */
    public BowDesign called(String name) {
        return new BowDesign(name, look);
    }

    /** The same with this part in place of the one of its kind. */
    public BowDesign with(SwordDesign.Part part) {
        return new BowDesign(name, look.with(part));
    }

    /** The same in these colours. */
    public BowDesign in(int bow, int light, int charm) {
        return new BowDesign(name, new Look(bow, light, charm, look.shape, look.hangs, look.arrow));
    }

    /** Whether this part is one of its own. */
    public boolean has(SwordDesign.Part part) {
        return Arrays.asList(look.parts()).contains(part);
    }

    /**
     * How it looks: all that others are told of it. Only colours and shapes, so none of it is worth more than another.
     *
     * @param bow   the RGB colour of the bow itself
     * @param light that of its string, its arrows and what they do
     * @param charm that of what hangs on it
     */
    public record Look(int bow, int light, int charm, Shape shape, Charm hangs, Arrow arrow) {
        private static final int BOW = 0x8FC8F0, LIGHT = 0x7FE4FF, CHARM = 0xE8EDF4;
        public static final Look PLAIN = new Look(BOW, LIGHT, CHARM, Shape.LONG, Charm.NONE, Arrow.NEEDLE);

        private static final int[] BOWS = {0xE8EDF4, 0x8FC8F0, 0x2B3A67, 0xD9B04A, 0x3A3A46, 0xC8202E, 0x2F8F5A, 0x8C5FD0, 0xF7A8C8, 0x8A5A34};
        private static final int[] LIGHTS = {0x7FE4FF, 0x4FA8FF, 0xFFE04A, 0xFF6AB0, 0x9BFF8A, 0xC88CFF, 0xFF8A3A, 0xFFFFFF, 0xFF4A4A, 0x5AFFD8};

        public static final Codec<Look> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("bow", BOW).forGetter(Look::bow),
                Codec.INT.lenientOptionalFieldOf("light", LIGHT).forGetter(Look::light),
                Codec.INT.lenientOptionalFieldOf("charm", CHARM).forGetter(Look::charm),
                StringRepresentable.fromEnum(Shape::values).lenientOptionalFieldOf("shape", Shape.LONG).forGetter(Look::shape),
                StringRepresentable.fromEnum(Charm::values).lenientOptionalFieldOf("hangs", Charm.NONE).forGetter(Look::hangs),
                StringRepresentable.fromEnum(Arrow::values).lenientOptionalFieldOf("arrow", Arrow.NEEDLE).forGetter(Look::arrow)
        ).apply(instance, Look::new));

        public static final StreamCodec<ByteBuf, Look> STREAM_CODEC = StreamCodec.of((buffer, look) -> {
            for (int colour : new int[]{look.bow, look.light, look.charm}) {
                buffer.writeMedium(colour);
            }
            for (Enum<?> part : look.parts()) {
                buffer.writeByte(part.ordinal());
            }
        }, buffer -> new Look(buffer.readUnsignedMedium(), buffer.readUnsignedMedium(), buffer.readUnsignedMedium(),
                read(buffer, Shape.values()), read(buffer, Charm.values()), read(buffer, Arrow.values())));

        public Look {
            bow &= 0xFFFFFF;
            light &= 0xFFFFFF;
            charm &= 0xFFFFFF;
        }

        private static Look random(RandomSource random) {
            return new Look(pick(random, BOWS), pick(random, LIGHTS), pick(random, LIGHTS), pick(random, Shape.values()), pick(random, Charm.values()),
                    pick(random, Arrow.values()));
        }

        /** Every part that is chosen out of a few, in the order they are sent. */
        private Enum<?>[] parts() {
            return new Enum<?>[]{shape, hangs, arrow};
        }

        private Look with(SwordDesign.Part part) {
            return new Look(bow, light, charm, part instanceof Shape to ? to : shape, part instanceof Charm to ? to : hangs, part instanceof Arrow to ? to : arrow);
        }
    }

    /** One choice of a part: saved and sent as its own name, and told in words by its key. */
    public interface Part extends SwordDesign.Part {
        @Override
        default String key() {
            return "bow_design.bleach." + ((Enum<?>) this).getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT) + "." + getSerializedName();
        }
    }

    /** What the bow looks like: {@code tools/art/own_bow.py} draws each. */
    public enum Shape implements Part {
        LONG, MOON, WING, STAR, THORN, WEB, CRYSTAL, HEART
    }

    /** What hangs on it. */
    public enum Charm implements Part {
        NONE, GEM, CROSS, FEATHER, RIBBON, FLOWER
    }

    /** What its arrows look like. */
    public enum Arrow implements Part {
        NEEDLE, FEATHER, BOLT, STAR, HEART, LEAF
    }
}
