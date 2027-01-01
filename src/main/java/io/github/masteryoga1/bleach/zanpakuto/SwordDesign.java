package io.github.masteryoga1.bleach.zanpakuto;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * A zanpakutō a player made up: its name and the word that wakes it, its looks, and what its release does, each part one
 * of a few that are as good as each other. {@code OwnSwords} keeps it, and makes the spirit of it that all else reads.
 * Its names are cleaned as it is made ({@link SwordNames}), wherever it comes from, so any design may be shown.
 *
 * @param name  what it is called
 * @param call  what its wielder calls to release it
 * @param bankai what its Bankai is called
 * @param blade the RGB colour of its blade
 * @param power that of its edge, and of all its power
 * @param hilt  that of its hilt
 * @param metal that of its guard
 * @param shape its blade once released; sealed, it is a plain katana in these colours
 */
public record SwordDesign(String name, String call, String bankai, int blade, int power, int hilt, int metal, Shape shape,
                          Guard guard, Element element, First first, Second second, Feel feel, Might might) {
    private static final String NAME = "Hoshikage", CALL = "Shine", BANKAI = "Ten no Hoshikage";
    private static final int BLADE = 0xE8EDF4, POWER = 0x4FA8FF, HILT = 0x2B3A67, METAL = 0xD9B04A;
    /** What a new one begins as, and what stands in for a part that cannot be read. */
    public static final SwordDesign PLAIN = new SwordDesign(NAME, CALL, BANKAI, BLADE, POWER, HILT, METAL, Shape.KATANA,
            Guard.ROUND, Element.LIGHT, First.WAVE, Second.WALL, Feel.EVEN, Might.STORM);

    private static final String[] FIRSTS = {"Hoshi", "Tsuki", "Kaze", "Hono", "Yuki", "Kage", "Rai", "Sora", "Kuro", "Shiro", "Aka",
            "Ryu", "Tora", "Hana", "Umi", "Yama"};
    private static final String[] LASTS = {"kage", "maru", "kiba", "hane", "tsubaki", "kiri", "zuki", "hime", "gami", "nami", "bana",
            "tsume"};
    private static final String[] CALLS = {"Shine", "Roar", "Wake up", "Dance", "Rise", "Howl", "Bloom", "Fly", "Strike", "Burn bright",
            "Sing", "Bite"};
    private static final String[] GREATS = {"Ten no", "Shin", "Dai", "Zan", "Kami no", "Yume no"};
    private static final int[] BLADES = {0xE8EDF4, 0xC9D3DE, 0x2B2B33, 0xF7E9D0, 0xA9B6C8, 0x4A3F5C, 0xF5D9E4};
    private static final int[] HILTS = {0x2B3A67, 0x7A1F2B, 0x1E1E24, 0x2F6B4F, 0xE4E4E8, 0x5A3B7A, 0xB0682A};
    private static final int[] METALS = {0xD9B04A, 0xC0C4CC, 0xA0623A, 0x3A3A42, 0xF2D6A0};

    // Every field is read leniently: a part that a later build has lost leaves the rest of the sword as it was.
    public static final Codec<SwordDesign> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", NAME).forGetter(SwordDesign::name),
            Codec.STRING.lenientOptionalFieldOf("call", CALL).forGetter(SwordDesign::call),
            Codec.STRING.lenientOptionalFieldOf("bankai", BANKAI).forGetter(SwordDesign::bankai),
            Codec.INT.lenientOptionalFieldOf("blade", BLADE).forGetter(SwordDesign::blade),
            Codec.INT.lenientOptionalFieldOf("power", POWER).forGetter(SwordDesign::power),
            Codec.INT.lenientOptionalFieldOf("hilt", HILT).forGetter(SwordDesign::hilt),
            Codec.INT.lenientOptionalFieldOf("metal", METAL).forGetter(SwordDesign::metal),
            StringRepresentable.fromEnum(Shape::values).lenientOptionalFieldOf("shape", Shape.KATANA).forGetter(SwordDesign::shape),
            StringRepresentable.fromEnum(Guard::values).lenientOptionalFieldOf("guard", Guard.ROUND).forGetter(SwordDesign::guard),
            StringRepresentable.fromEnum(Element::values).lenientOptionalFieldOf("element", Element.LIGHT)
                    .forGetter(SwordDesign::element),
            StringRepresentable.fromEnum(First::values).lenientOptionalFieldOf("first", First.WAVE).forGetter(SwordDesign::first),
            StringRepresentable.fromEnum(Second::values).lenientOptionalFieldOf("second", Second.WALL)
                    .forGetter(SwordDesign::second),
            StringRepresentable.fromEnum(Feel::values).lenientOptionalFieldOf("feel", Feel.EVEN).forGetter(SwordDesign::feel),
            StringRepresentable.fromEnum(Might::values).lenientOptionalFieldOf("might", Might.STORM).forGetter(SwordDesign::might)
    ).apply(instance, SwordDesign::new));

    /** Long enough for what a page sends, and no more is read. */
    private static final StreamCodec<ByteBuf, String> SAID = ByteBufCodecs.stringUtf8(SwordNames.LONGEST);
    public static final StreamCodec<ByteBuf, SwordDesign> STREAM_CODEC = StreamCodec.of((buffer, design) -> {
        for (String said : new String[]{design.name, design.call, design.bankai}) {
            SAID.encode(buffer, said);
        }
        for (int colour : new int[]{design.blade, design.power, design.hilt, design.metal}) {
            buffer.writeMedium(colour);
        }
        for (Enum<?> part : design.parts()) {
            buffer.writeByte(part.ordinal());
        }
    }, buffer -> new SwordDesign(SAID.decode(buffer), SAID.decode(buffer), SAID.decode(buffer), buffer.readUnsignedMedium(),
            buffer.readUnsignedMedium(), buffer.readUnsignedMedium(), buffer.readUnsignedMedium(), read(buffer, Shape.values()),
            read(buffer, Guard.values()), read(buffer, Element.values()), read(buffer, First.values()),
            read(buffer, Second.values()), read(buffer, Feel.values()), read(buffer, Might.values())));

    public SwordDesign {
        name = SwordNames.clean(name, NAME);
        call = SwordNames.clean(call, CALL).replaceAll("[ .,!]+$", ""); // Whoever shows it adds the sign it is called with.
        bankai = SwordNames.clean(bankai, BANKAI);
        blade &= 0xFFFFFF;
        power &= 0xFFFFFF;
        hilt &= 0xFFFFFF;
        metal &= 0xFFFFFF;
    }

    /** One put together by chance, its name too: two words out of a few that go with any sword. */
    public static SwordDesign random(RandomSource random) {
        Element element = pick(random, Element.values());
        String first = pick(random, FIRSTS), name = first + pick(random, LASTS);
        int power = pick(random, element.colours);
        return new SwordDesign(name, pick(random, CALLS), pick(random, GREATS) + " " + name, pick(random, BLADES), power,
                pick(random, HILTS), pick(random, METALS), pick(random, Shape.values()), pick(random, Guard.values()), element,
                pick(random, First.values()), pick(random, Second.values()), pick(random, Feel.values()), pick(random, Might.values()));
    }

    private static <T> T pick(RandomSource random, T[] out) {
        return out[random.nextInt(out.length)];
    }

    private static int pick(RandomSource random, int[] out) {
        return out[random.nextInt(out.length)];
    }

    /** Every part that is chosen out of a few, in the order they are sent. */
    private Enum<?>[] parts() {
        return new Enum<?>[]{shape, guard, element, first, second, feel, might};
    }

    /** One that is none of these, as from a later build, is read as the first. */
    private static <T> T read(ByteBuf buffer, T[] parts) {
        int which = buffer.readUnsignedByte();
        return parts[which < parts.length ? which : 0];
    }

    /** Whether the other does all that this one does, whatever it looks like and is called. */
    public boolean fightsAs(SwordDesign other) {
        return element == other.element && first == other.first && second == other.second && feel == other.feel
                && might == other.might;
    }

    /** The same to look at and to call, but it does all that the other does. */
    public SwordDesign doing(SwordDesign other) {
        return with(other.element).with(other.first).with(other.second).with(other.feel).with(other.might);
    }

    /** The same with this part in place of the one of its kind. */
    public SwordDesign with(Part part) {
        return new SwordDesign(name, call, bankai, blade, power, hilt, metal, part instanceof Shape to ? to : shape,
                part instanceof Guard to ? to : guard, part instanceof Element to ? to : element,
                part instanceof First to ? to : first, part instanceof Second to ? to : second,
                part instanceof Feel to ? to : feel, part instanceof Might to ? to : might);
    }

    /** Whether this part is one of its own. */
    public boolean has(Part part) {
        return Arrays.asList(parts()).contains(part);
    }

    /** The same by these names. */
    public SwordDesign called(String name, String call, String bankai) {
        return new SwordDesign(name, call, bankai, blade, power, hilt, metal, shape, guard, element, first, second, feel, might);
    }

    /** The same by this name, which its Bankai's goes along with as long as the old one ends it, whole or cut off for want of room. */
    public SwordDesign named(String to) {
        String now = SwordNames.clean(to, NAME);
        boolean full = bankai.length() >= SwordNames.LONGEST - 1; // A space that it was cut off at is gone.
        for (int at = 0; at < bankai.length(); at++) {
            String end = bankai.substring(at);
            if (end.equals(name) || full && name.startsWith(end)) {
                return called(now, call, bankai.substring(0, at) + now);
            }
        }
        return called(now, call, bankai);
    }

    /** The same in these colours. */
    public SwordDesign in(SwordColours to) {
        return new SwordDesign(name, call, bankai, to.blade(), to.power(), to.hilt(), to.metal(), shape, guard, element, first,
                second, feel, might);
    }

    /** The colours it is drawn in, as an item's stack carries them. */
    public SwordColours colours() {
        return new SwordColours(blade, power, hilt, metal, might);
    }

    /** One choice of a part: saved and sent as its own name, and told in words by its key. */
    public interface Part extends StringRepresentable {
        @Override
        default String getSerializedName() {
            return ((Enum<?>) this).name().toLowerCase(Locale.ROOT);
        }

        default String key() {
            return "sword_design.bleach." + ((Enum<?>) this).getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT) + "."
                    + getSerializedName();
        }
    }

    /** What the blade looks like. */
    public enum Shape implements Part {
        KATANA, CLEAVER, SPEAR, SCYTHE, RAPIER, FANG, CRESCENT, FEATHER
    }

    /** What stands between the blade and the hand. */
    public enum Guard implements Part {
        ROUND, SQUARE, CROSS, FLOWER, STAR, NONE
    }

    /** What its power is made of: what a full blow of it, and each of its moves, leaves on whom it strikes. */
    public enum Element implements Part {
        FIRE(0xFF5A1F, 0xFF9A2E, 0xE0182C), ICE(0x9BE3FF, 0x4FA8FF, 0xDDF1FA), THUNDER(0xFFE04A, 0x8C7BFF, 0x5AF0FF),
        WIND(0x9CF5C4, 0xCFEFE6, 0x6FD3E0), STONE(0xC08A4A, 0x9AA0A8, 0xD9A066), POISON(0x9BE33A, 0xB04FD8, 0x4FC26A),
        LIGHT(0xFFF3B0, 0xFFD24A, 0xFFC8EE), SHADOW(0x6A3FB0, 0x3A4A9A, 0x8E2A5A);

        /** What it may glow in when nobody has chosen. */
        private final int[] colours;

        Element(int... colours) {
            this.colours = colours;
        }
    }

    /** A move on the Technique key: what it costs, of maximum reiryoku, and the ticks from one to the next. */
    public interface Move extends Part {
        float cost();

        int rest();
    }

    /** What the Technique key does: the more it does, the longer until the next. */
    public enum First implements Move {
        WAVE(0.08F, 50, 0.6F), BOLT(0.05F, 25, 0.5F), LANCE(0.08F, 50, 0.7F), RING(0.09F, 60, 0.7F), PILLAR(0.10F, 70, 0.9F),
        DASH(0.08F, 60, 0.7F);

        private final float cost, share;
        private final int rest;

        First(float cost, int rest, float share) {
            this.cost = cost;
            this.rest = rest;
            this.share = share;
        }

        @Override
        public float cost() {
            return cost;
        }

        @Override
        public int rest() {
            return rest;
        }

        /** What it does to each it strikes, of a Getsuga Tenshō's base. */
        public float share() {
            return share;
        }
    }

    /** What the Technique key does while sneaking. */
    public enum Second implements Move {
        WALL(0.10F, 240, 0.0F), LEAP(0.08F, 160, 0.5F), MIST(0.10F, 300, 0.0F), CHAIN(0.08F, 160, 0.25F), MEND(0.15F, 900, 0.0F),
        TRAP(0.10F, 200, 1.0F);

        private final float cost, share;
        private final int rest;

        Second(float cost, int rest, float share) {
            this.cost = cost;
            this.rest = rest;
            this.share = share;
        }

        @Override
        public float cost() {
            return cost;
        }

        @Override
        public int rest() {
            return rest;
        }

        /** The same of it: 0 for one that harms nobody. */
        public float share() {
            return share;
        }
    }

    /** How the released blade hits by hand. */
    public enum Feel implements Part {
        EVEN(6.0F, 1.6F, 0.0F), LIGHT(4.5F, 2.1F, 0.0F), HEAVY(8.0F, 1.2F, 0.0F), LONG(5.5F, 1.5F, 1.0F);

        private final float damage, speed, reach;

        Feel(float damage, float speed, float reach) {
            this.damage = damage;
            this.speed = speed;
            this.reach = reach;
        }

        /** Its blow, in this look. */
        public ZanpakutoSpirit.Form form(int model) {
            return new ZanpakutoSpirit.Form(model, damage, speed, reach);
        }
    }

    /** The one great thing that its Bankai brings beside its two arts ({@code OwnBankai}). */
    public enum Might implements Part {
        STORM, GIANT, ARMOUR, WINGS, SWARM
    }
}
