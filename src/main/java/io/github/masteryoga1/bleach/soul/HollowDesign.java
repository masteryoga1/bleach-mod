package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * The Hollow a player made up itself: its name, what it calls as it lets its power out, and how it looks. {@link OwnHollows}
 * says who may make one. It stays with the soul whatever that becomes: a Hollow wears all of it, a sealed Arrancar what is left
 * of its mask and, released, all of it again, and a Visored the mask alone. Its words are cleaned as it is made
 * ({@link SwordNames}), wherever it comes from, so any design may be shown.
 *
 * @param name what it is called
 * @param call what an Arrancar calls to let it out
 */
public record HollowDesign(String name, String call, Look look, Arts arts) {
    private static final String NAME = "Kurokiba", CALL = "Howl";
    /** What a new one begins as, and what stands in for a part that cannot be read. */
    public static final HollowDesign PLAIN = new HollowDesign(NAME, CALL, Look.PLAIN);

    private static final String[] FIRSTS = {"Kuro", "Shiro", "Aka", "Hone", "Yami", "Tsuki", "Oni", "Kage", "Tora", "Hebi", "Rei", "Gin"};
    private static final String[] LASTS = {"kiba", "tsume", "maru", "gami", "zora", "tsuno", "hane", "gao", "mushi", "ookami"};
    private static final String[] CALLS = {"Howl", "Hunt", "Devour", "Rise", "Crush", "Tear", "Scream", "Dive", "Bite", "Run wild", "Bloom", "Burn"};

    // Every field is read leniently: a part that a later build has lost leaves the rest as it was.
    public static final Codec<HollowDesign> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", NAME).forGetter(HollowDesign::name),
            Codec.STRING.lenientOptionalFieldOf("call", CALL).forGetter(HollowDesign::call),
            Look.CODEC.lenientOptionalFieldOf("look", Look.PLAIN).forGetter(HollowDesign::look),
            Arts.CODEC.lenientOptionalFieldOf("arts", Arts.PLAIN).forGetter(HollowDesign::arts)
    ).apply(instance, HollowDesign::new));

    /** Long enough for what a page sends, and no more is read. */
    private static final StreamCodec<ByteBuf, String> SAID = ByteBufCodecs.stringUtf8(SwordNames.LONGEST);
    public static final StreamCodec<ByteBuf, HollowDesign> STREAM_CODEC = StreamCodec.composite(
            SAID, HollowDesign::name,
            SAID, HollowDesign::call,
            Look.STREAM_CODEC, HollowDesign::look,
            Arts.STREAM_CODEC, HollowDesign::arts,
            HollowDesign::new);

    public HollowDesign {
        name = SwordNames.clean(name, NAME);
        call = SwordNames.clean(call, CALL).replaceAll("[ .,!]+$", ""); // Whoever shows it adds the sign it is called with.
    }

    /** One that does what a plain one does. */
    public HollowDesign(String name, String call, Look look) {
        this(name, call, look, Arts.PLAIN);
    }

    /** One put together by chance, its name too. */
    public static HollowDesign random(RandomSource random) {
        return new HollowDesign(pick(random, FIRSTS) + pick(random, LASTS), pick(random, CALLS), Look.random(random), Arts.random(random));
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

    /** The same by these names. */
    public HollowDesign called(String name, String call) {
        return new HollowDesign(name, call, look, arts);
    }

    /** The same with this part in place of the one of its kind. */
    public HollowDesign with(SwordDesign.Part part) {
        return new HollowDesign(name, call, look.with(part), arts.with(part));
    }

    /** The same, but what it does is this. */
    public HollowDesign doing(Arts arts) {
        return new HollowDesign(name, call, look, arts);
    }

    /** The same in these colours. */
    public HollowDesign in(int bone, int mark, int hide, int power) {
        return new HollowDesign(name, call, look.in(bone, mark, hide, power), arts);
    }

    /** Whether this part is one of its own. */
    public boolean has(SwordDesign.Part part) {
        return Arrays.asList(look.parts()).contains(part) || part == arts.element || part == arts.move || part == arts.cero;
    }

    /**
     * How it looks: all that others are told of it. Only colours and shapes, so none of it is worth more than another.
     *
     * @param bone  the RGB colour of its mask and its bones
     * @param mark  that of what is painted on the mask, and of its mane or cloak
     * @param hide  that of its skin
     * @param power that of its eyes, and of its power
     * @param rest  what an Arrancar keeps of the mask
     */
    public record Look(int bone, int mark, int hide, int power, Mask mask, Horns horns, Marks marks, Hide skin, Back back,
                       Rest rest, Hole hole) {
        private static final int BONE = 0xF6F1E4, MARK = 0xC8202E, HIDE = 0x2E2A36, POWER = 0xFFD23C;
        public static final Look PLAIN = new Look(BONE, MARK, HIDE, POWER, Mask.SKULL, Horns.NONE, Marks.NONE, Hide.BARE, Back.NONE,
                Rest.JAW, Hole.CHEST);

        private static final int[] BONES = {0xF6F1E4, 0xFFFFFF, 0xE8DCC0, 0xCFD6DE, 0x2B2B33, 0xF7D9DC, 0xF2D070, 0xBFE3F2};
        private static final int[] PAINTS = {0xC8202E, 0x1E1E24, 0x2F6BD8, 0x8C3FD0, 0xF08A24, 0x2FA85A, 0xE85AA8, 0xF2C230};
        private static final int[] HIDES = {0x2E2A36, 0xE8E6EC, 0x6A3B2A, 0x3A5A3A, 0x2C3E66, 0x7A2A34, 0x5A3B7A, 0xC79A4A};
        private static final int[] POWERS = {0xFFD23C, 0xFF3B30, 0x4FA8FF, 0x5AE08A, 0xB96BFF, 0xFF7AC8, 0x5AF0FF, 0xFF9A2E};

        public static final Codec<Look> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("bone", BONE).forGetter(Look::bone),
                Codec.INT.lenientOptionalFieldOf("mark", MARK).forGetter(Look::mark),
                Codec.INT.lenientOptionalFieldOf("hide", HIDE).forGetter(Look::hide),
                Codec.INT.lenientOptionalFieldOf("power", POWER).forGetter(Look::power),
                StringRepresentable.fromEnum(Mask::values).lenientOptionalFieldOf("mask", Mask.SKULL).forGetter(Look::mask),
                StringRepresentable.fromEnum(Horns::values).lenientOptionalFieldOf("horns", Horns.NONE).forGetter(Look::horns),
                StringRepresentable.fromEnum(Marks::values).lenientOptionalFieldOf("marks", Marks.NONE).forGetter(Look::marks),
                StringRepresentable.fromEnum(Hide::values).lenientOptionalFieldOf("skin", Hide.BARE).forGetter(Look::skin),
                StringRepresentable.fromEnum(Back::values).lenientOptionalFieldOf("back", Back.NONE).forGetter(Look::back),
                StringRepresentable.fromEnum(Rest::values).lenientOptionalFieldOf("rest", Rest.JAW).forGetter(Look::rest),
                StringRepresentable.fromEnum(Hole::values).lenientOptionalFieldOf("hole", Hole.CHEST).forGetter(Look::hole)
        ).apply(instance, Look::new));

        public static final StreamCodec<ByteBuf, Look> STREAM_CODEC = StreamCodec.of((buffer, look) -> {
            for (int colour : new int[]{look.bone, look.mark, look.hide, look.power}) {
                buffer.writeMedium(colour);
            }
            for (Enum<?> part : look.parts()) {
                buffer.writeByte(part.ordinal());
            }
        }, buffer -> new Look(buffer.readUnsignedMedium(), buffer.readUnsignedMedium(), buffer.readUnsignedMedium(),
                buffer.readUnsignedMedium(), read(buffer, Mask.values()), read(buffer, Horns.values()), read(buffer, Marks.values()),
                read(buffer, Hide.values()), read(buffer, Back.values()), read(buffer, Rest.values()), read(buffer, Hole.values())));

        public Look {
            bone &= 0xFFFFFF;
            mark &= 0xFFFFFF;
            hide &= 0xFFFFFF;
            power &= 0xFFFFFF;
        }

        private static Look random(RandomSource random) {
            return new Look(pick(random, BONES), pick(random, PAINTS), pick(random, HIDES), pick(random, POWERS),
                    pick(random, Mask.values()), pick(random, Horns.values()), pick(random, Marks.values()), pick(random, Hide.values()),
                    pick(random, Back.values()), pick(random, Rest.values()), pick(random, Hole.values()));
        }

        /** Every part that is chosen out of a few, in the order they are sent. */
        private Enum<?>[] parts() {
            return new Enum<?>[]{mask, horns, marks, skin, back, rest, hole};
        }

        private Look with(SwordDesign.Part part) {
            return new Look(bone, mark, hide, power, part instanceof Mask to ? to : mask, part instanceof Horns to ? to : horns,
                    part instanceof Marks to ? to : marks, part instanceof Hide to ? to : skin, part instanceof Back to ? to : back,
                    part instanceof Rest to ? to : rest, part instanceof Hole to ? to : hole);
        }

        private Look in(int bone, int mark, int hide, int power) {
            return new Look(bone, mark, hide, power, mask, horns, marks, skin, back, rest, hole);
        }
    }

    /**
     * What it does: a move of its own, what that leaves on whom it strikes, and the shape of its Cero. No choice is worth more than
     * another, and none does more than what a Hollow may eat or an Arrancar win.
     */
    public record Arts(SwordDesign.Element element, Move move, Cero cero) {
        public static final Arts PLAIN = new Arts(SwordDesign.Element.FIRE, Move.CLAWS, Cero.EVEN);
        public static final Codec<Arts> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StringRepresentable.fromEnum(SwordDesign.Element::values).lenientOptionalFieldOf("element", SwordDesign.Element.FIRE).forGetter(Arts::element),
                StringRepresentable.fromEnum(Move::values).lenientOptionalFieldOf("move", Move.CLAWS).forGetter(Arts::move),
                StringRepresentable.fromEnum(Cero::values).lenientOptionalFieldOf("cero", Cero.EVEN).forGetter(Arts::cero)
        ).apply(instance, Arts::new));
        public static final StreamCodec<ByteBuf, Arts> STREAM_CODEC = StreamCodec.of((buffer, arts) -> {
            buffer.writeByte(arts.element.ordinal());
            buffer.writeByte(arts.move.ordinal());
            buffer.writeByte(arts.cero.ordinal());
        }, buffer -> new Arts(read(buffer, SwordDesign.Element.values()), read(buffer, Move.values()), read(buffer, Cero.values())));

        private static Arts random(RandomSource random) {
            return new Arts(pick(random, SwordDesign.Element.values()), pick(random, Move.values()), pick(random, Cero.values()));
        }

        private Arts with(SwordDesign.Part part) {
            return new Arts(part instanceof SwordDesign.Element to ? to : element, part instanceof Move to ? to : move, part instanceof Cero to ? to : cero);
        }
    }

    /** What it does on the advanced art key ({@link OwnGift}): the more it does, the longer until the next. */
    public enum Move implements Part {
        /** Three cuts, one after the other, for whoever is close before it. */
        CLAWS(0.10F, 14, 1.2F),
        /** A cry that throws back whoever is about it. */
        ROAR(0.10F, 14, 0.6F),
        /** A ball that flies, and bursts where it lands. */
        SPIT(0.10F, 12, 0.9F),
        /** Bones out of the ground, in a line. */
        SPIKES(0.10F, 16, 1.1F),
        /** A great leap, and a crash where it comes down. */
        CRASH(0.10F, 16, 1.0F),
        /** It breathes out for a while, wherever it looks. */
        BREATH(0.12F, 18, 1.3F);

        /** The share of maximum reiryoku it costs, the seconds until the next, and what it does in all, in full Ceros of its bearer's. */
        public final float cost, share;
        public final int seconds;

        Move(float cost, int seconds, float share) {
            this.cost = cost;
            this.seconds = seconds;
            this.share = share;
        }
    }

    /** What its Cero is like: whatever it is better at, it is worse at something else ({@link HollowCero#spec}). */
    public enum Cero implements Part {
        EVEN(1.0F, 1.0F, 1.0F, 1.0F),
        /** Broad, but it does not go far. */
        WIDE(0.9F, 1.4F, 0.6F, 1.0F),
        /** Thin, and it goes far. */
        LONG(1.0F, 0.65F, 1.5F, 1.0F),
        /** Soon ready, and weaker. */
        QUICK(0.85F, 0.85F, 1.0F, 0.6F),
        /** Stronger, and long in coming. */
        HEAVY(1.15F, 1.0F, 1.0F, 1.5F);

        /** What these are multiplied by: what it does, how wide it is, how far it goes, and how long it gathers. */
        public final float harm, width, reach, gather;

        Cero(float harm, float width, float reach, float gather) {
            this.harm = harm;
            this.width = width;
            this.reach = reach;
            this.gather = gather;
        }
    }

    /** One choice of a part: saved and sent as its own name, and told in words by its key. */
    public interface Part extends SwordDesign.Part {
        @Override
        default String key() {
            return "hollow_design.bleach." + ((Enum<?>) this).getDeclaringClass().getSimpleName().toLowerCase(java.util.Locale.ROOT) + "."
                    + getSerializedName();
        }
    }

    /** The shape of the mask. */
    public enum Mask implements Part {
        SKULL, FANG, BEAK, CAT, DRAGON, BUG, KNIGHT, SMILE
    }

    /** What grows out of it. */
    public enum Horns implements Part {
        NONE, BULL, RAM, DEER, UNICORN, CROWN, DEVIL, CREST
    }

    /** What is painted on it. */
    public enum Marks implements Part {
        NONE, STRIPES, TEARS, FLAMES, STAR, SPOTS, CROSS, HEART
    }

    /** What covers the body. */
    public enum Hide implements Part {
        /** The player's own skin, but for the forearms and the hole. */
        BARE,
        FUR, SCALES, BONES, FEATHERS, STONE
    }

    /** What it bears behind. */
    public enum Back implements Part {
        NONE, MANE, SPIKES, WINGS, TAIL, CLOAK
    }

    /** What an Arrancar keeps of its mask. */
    public enum Rest implements Part {
        JAW, SIDE, HORNS, CROWN, COLLAR, GLASSES
    }

    /** Where the hole of a sealed Arrancar is. */
    public enum Hole implements Part {
        THROAT, CHEST, BELLY
    }
}
