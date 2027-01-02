package io.github.masteryoga1.bleach.fullbring;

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
 * The Fullbring somebody made up itself: its name, what its bearer calls as it draws it out, what the cherished object turns into
 * then, and what that does. {@code OwnFullbrings} says who may make one, and {@code FullbringArts} does what it does. Its words are cleaned as they are made ({@link SwordNames}), wherever they come
 * from, so any design may be shown.
 */
public record FullbringDesign(String name, String call, Look look, Arts arts) {
    private static final String NAME = "My Treasure", CALL = "Wake up";
    /** What a new one begins as, and what stands in for a part that cannot be read. */
    public static final FullbringDesign PLAIN = new FullbringDesign(NAME, CALL, Look.PLAIN, Arts.PLAIN);

    private static final String[] FIRSTS = {"Dirty", "Golden", "Secret", "Silver", "Lucky", "Midnight", "Little", "Wild", "Thunder", "Sunny", "Lonely", "Magic"};
    private static final String[] LASTS = {"Heart", "Hero", "Dream", "Parade", "Moon", "Treasure", "Song", "Giant", "Comet", "Garden", "Promise", "Machine"};
    private static final String[] CALLS = {"Wake up", "Let's play", "Show them", "Here we go", "Stand by me", "Shine", "Get loud", "Time to go"};

    // Every field is read leniently: a part that a later build has lost leaves the rest as it was.
    public static final Codec<FullbringDesign> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", NAME).forGetter(FullbringDesign::name),
            Codec.STRING.lenientOptionalFieldOf("call", CALL).forGetter(FullbringDesign::call),
            Look.CODEC.lenientOptionalFieldOf("look", Look.PLAIN).forGetter(FullbringDesign::look),
            Arts.CODEC.lenientOptionalFieldOf("arts", Arts.PLAIN).forGetter(FullbringDesign::arts)
    ).apply(instance, FullbringDesign::new));
    /** No more of a name is read than a page sends. */
    public static final StreamCodec<ByteBuf, FullbringDesign> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(SwordNames.LONGEST), FullbringDesign::name, ByteBufCodecs.stringUtf8(SwordNames.LONGEST), FullbringDesign::call,
            Look.STREAM_CODEC, FullbringDesign::look, Arts.STREAM_CODEC, FullbringDesign::arts, FullbringDesign::new);

    /** One that only looks like this, and does what a new one does. */
    public FullbringDesign(String name, String call, Look look) {
        this(name, call, look, Arts.PLAIN);
    }

    public FullbringDesign {
        name = SwordNames.clean(name, NAME);
        call = SwordNames.clean(call, CALL);
    }

    /** One put together by chance, its name too. */
    public static FullbringDesign random(RandomSource random) {
        return new FullbringDesign(pick(random, FIRSTS) + " " + pick(random, LASTS), pick(random, CALLS), Look.random(random), Arts.random(random));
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

    /** The same by this name, and called by these words. */
    public FullbringDesign called(String name, String call) {
        return new FullbringDesign(name, call, look, arts);
    }

    /** The same with this part in place of the one of its kind. */
    public FullbringDesign with(SwordDesign.Part part) {
        return new FullbringDesign(name, call, look.with(part), arts.with(part));
    }

    /** The same in these colours. */
    public FullbringDesign in(int main, int trim, int light) {
        return new FullbringDesign(name, call, new Look(main, trim, light, look.form, look.boots), arts);
    }

    /** The same but doing this. */
    public FullbringDesign doing(Arts arts) {
        return new FullbringDesign(name, call, look, arts);
    }

    /** Whether this part is one of its own. */
    public boolean has(SwordDesign.Part part) {
        return Arrays.asList(look.parts()).contains(part) || Arrays.asList(arts.parts()).contains(part);
    }

    /**
     * How it looks: all that others are told of it. Only colours and shapes, so none of it is worth more than another.
     *
     * @param main  the RGB colour of most of it, and of the armour of a Complete Fullbring
     * @param trim  that of its edges, rings and grips
     * @param light that of what shines on it
     * @param form  what an object held in a hand turns into
     * @param boots what cherished boots do
     */
    public record Look(int main, int trim, int light, Form form, Boots boots) {
        private static final int MAIN = 0x3A3A46, TRIM = 0xE8EDF4, LIGHT = 0x9BFF8A;
        public static final Look PLAIN = new Look(MAIN, TRIM, LIGHT, Form.SWORD, Boots.GREAVES);

        private static final int[] MAINS = {0x3A3A46, 0xE8EDF4, 0xC8202E, 0x2B3A67, 0x2F8F5A, 0x8C5FD0, 0xF7A8C8, 0x8A5A34, 0xFF8A3A, 0x4FA8FF};
        private static final int[] TRIMS = {0xE8EDF4, 0xD9B04A, 0x3A3A46, 0x8A5A34, 0xC8202E, 0xFFFFFF};
        private static final int[] LIGHTS = {0x7FE4FF, 0x4FA8FF, 0xFFE04A, 0xFF6AB0, 0x9BFF8A, 0xC88CFF, 0xFF8A3A, 0xFFFFFF, 0xFF4A4A, 0x5AFFD8};

        public static final Codec<Look> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("main", MAIN).forGetter(Look::main),
                Codec.INT.lenientOptionalFieldOf("trim", TRIM).forGetter(Look::trim),
                Codec.INT.lenientOptionalFieldOf("light", LIGHT).forGetter(Look::light),
                StringRepresentable.fromEnum(Form::values).lenientOptionalFieldOf("form", Form.SWORD).forGetter(Look::form),
                StringRepresentable.fromEnum(Boots::values).lenientOptionalFieldOf("boots", Boots.GREAVES).forGetter(Look::boots)
        ).apply(instance, Look::new));

        public static final StreamCodec<ByteBuf, Look> STREAM_CODEC = StreamCodec.of((buffer, look) -> {
            for (int colour : new int[]{look.main, look.trim, look.light}) {
                buffer.writeMedium(colour);
            }
            for (Enum<?> part : look.parts()) {
                buffer.writeByte(part.ordinal());
            }
        }, buffer -> new Look(buffer.readUnsignedMedium(), buffer.readUnsignedMedium(), buffer.readUnsignedMedium(), read(buffer, Form.values()), read(buffer, Boots.values())));

        public Look {
            main &= 0xFFFFFF;
            trim &= 0xFFFFFF;
            light &= 0xFFFFFF;
        }

        private static Look random(RandomSource random) {
            return new Look(pick(random, MAINS), pick(random, TRIMS), pick(random, LIGHTS), pick(random, Form.values()), pick(random, Boots.values()));
        }

        /** Every part that is chosen out of a few, in the order they are sent. */
        private Enum<?>[] parts() {
            return new Enum<?>[]{form, boots};
        }

        private Look with(SwordDesign.Part part) {
            return new Look(main, trim, light, part instanceof Form to ? to : form, part instanceof Boots to ? to : boots);
        }
    }

    /** What it does: a move, and what that is made of. No choice is the best one: whatever hits harder rests longer. */
    public record Arts(SwordDesign.Element element, Move move) {
        public static final Arts PLAIN = new Arts(SwordDesign.Element.LIGHT, Move.FIST);

        public static final Codec<Arts> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StringRepresentable.fromEnum(SwordDesign.Element::values).lenientOptionalFieldOf("element", SwordDesign.Element.LIGHT).forGetter(Arts::element),
                StringRepresentable.fromEnum(Move::values).lenientOptionalFieldOf("move", Move.FIST).forGetter(Arts::move)
        ).apply(instance, Arts::new));
        public static final StreamCodec<ByteBuf, Arts> STREAM_CODEC = StreamCodec.of((buffer, arts) -> {
            for (Enum<?> part : arts.parts()) {
                buffer.writeByte(part.ordinal());
            }
        }, buffer -> new Arts(read(buffer, SwordDesign.Element.values()), read(buffer, Move.values())));

        private static Arts random(RandomSource random) {
            return new Arts(pick(random, SwordDesign.Element.values()), pick(random, Move.values()));
        }

        private Enum<?>[] parts() {
            return new Enum<?>[]{element, move};
        }

        private Arts with(SwordDesign.Part part) {
            return new Arts(part instanceof SwordDesign.Element to ? to : element, part instanceof Move to ? to : move);
        }
    }

    /** One choice of a part: saved and sent as its own name, and told in words by its key. */
    public interface Part extends SwordDesign.Part {
        @Override
        default String key() {
            return "fullbring_design.bleach." + ((Enum<?>) this).getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT) + "." + getSerializedName();
        }
    }

    /** What an object held in a hand turns into: {@code tools/art/own_fullbring.py} draws each. */
    public enum Form implements Part {
        SWORD, HAMMER, CLAWS, BLASTER, GUITAR, FAN, LANTERN, BOOK
    }

    /** What cherished boots grow. */
    public enum Boots implements Part {
        GREAVES, WINGED, SKATES, SPRINGS, TALONS, ROCKETS
    }

    /** What it does on the Technique key ({@code FullbringArts}): the more it does, the longer until the next. */
    public enum Move implements Part {
        /** A great fist of light, off and away. */
        FIST(0.12F, 12, 1.0F),
        /** Round and round, at all about its bearer. */
        SPIN(0.10F, 9, 0.9F),
        /** Five stars, each after a foe. */
        STARS(0.12F, 12, 1.1F),
        /** A great jump, and all about its landing are thrown up. */
        STOMP(0.10F, 10, 0.9F),
        /** All before its bearer are drawn to it. */
        MAGNET(0.10F, 12, 0.5F),
        /** Its bearer and its friends are hurt less, and run faster. */
        PARTY(0.14F, 25, 0.0F);

        /** What it costs, of its bearer's maximum reiryoku; what it does in all to one foe, beside a share of somebody else's; and the seconds until the next. */
        public final float cost, share;
        public final int seconds;

        Move(float cost, int seconds, float share) {
            this.cost = cost;
            this.seconds = seconds;
            this.share = share;
        }
    }
}
