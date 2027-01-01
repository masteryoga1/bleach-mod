package io.github.masteryoga1.bleach.kido;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * A Kidō spell, read from a data pack at {@code data/<namespace>/bleach/kido_spell/<id>.json} when a world loads
 * (not on {@code /reload}). Its id is its key: {@code bleach:byakurai} is Hadō #4 Byakurai. It says what kind of
 * spell it is and its number in that kind, its name, what it does ({@link Shape}, which is Java, so data cannot
 * invent behaviour), the Kidō levels it needs, what it costs and how long the hands stay busy after it, the Kidō
 * xp it trains, how it looks, its numbers, and how long it gathers in the palm cast by name. The rules of casting
 * are in {@link io.github.masteryoga1.bleach.soul.KidoLogic}.
 *
 * <p>Every field may be left out and every number is clamped to its range, so a mistake in one spell file falls
 * back field by field instead of stopping the world from loading, as any error in a data pack registry would. A
 * shape this version does not know reads as {@link Shape#NONE}, which is never cast.
 *
 * <p>The spells are sent to clients as they join (see {@link #register}), so a client may look them up from its
 * own level once logged in: it names and colours them.
 *
 * @param number        its number within its kind, from 0 to {@link #MAX_NUMBER}
 * @param name          its name, usually a translation such as {@code kido.bleach.byakurai}
 * @param level         the Kidō level to cast it at all: by its incantation, or by name if it has none
 * @param byNameLevel   the Kidō level to cast it by name alone, never below {@code level}; read only for a spell
 *                      with an incantation
 * @param chantTicks    ticks of chanting before a chanted cast goes off
 * @param incantations  the whole chants that cast it in chat, at most {@link #MAX_INCANTATIONS}, each at most
 *                      {@link #MAX_INCANTATION_LENGTH} characters (chat's limit); none means it has no known
 *                      incantation and loses nothing cast by name
 * @param costShare     the share of maximum reiryoku a cast costs, from 0 to 1; for a heal, each pulse's
 * @param minCost       the least reiryoku a cast costs; for a heal, each pulse's
 * @param cooldownTicks ticks before the caster's hands can cast again, at least 1; for a heal, each pulse's
 * @param xp            the Kidō xp a cast trains; for a heal, each pulse's
 * @param gatherTicks   ticks a cast by name gathers in the palm, the Kidō key held, before it goes off (0 for at
 *                      once), at most five seconds
 * @param lesson        for one of the great spells, the deed Tessai asks before he teaches it: the Kidō level alone never
 *                      unlocks it (see {@link io.github.masteryoga1.bleach.soul.KidoLessons}); empty for every other
 */
public record KidoSpell(Kind kind, int number, Component name, Shape shape, int level, int byNameLevel,
                        int chantTicks, List<String> incantations, float costShare, float minCost,
                        int cooldownTicks, int xp, Look look, Effect effect, int gatherTicks,
                        Optional<Lesson> lesson) {
    public static final int MAX_NUMBER = 999;
    public static final int MAX_LEVEL = 1_000;
    public static final int MAX_INCANTATIONS = 8;
    public static final int MAX_INCANTATION_LENGTH = 256;
    /** The farthest a gust reaches, whatever its range says, so the box it looks in stays small. */
    public static final double GUST_MAX_RANGE = 32.0;
    private static final int MAX_CHANT_TICKS = 1_200;
    /** The longest a spell gathers in the palm: five seconds of a held key. */
    private static final int MAX_GATHER_TICKS = 100;
    private static final int MAX_COOLDOWN_TICKS = 6_000;
    private static final int MAX_XP = 1_000;
    private static final float MAX_MIN_COST = 10_000.0F;
    /** The longest a bind holds, whatever its file says: a minute. */
    private static final float MAX_BIND_SECONDS = 60.0F;

    // Every field is read leniently, so one bad value falls back to its own default and the rest of the spell stays.
    public static final Codec<KidoSpell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Kind.CODEC.lenientOptionalFieldOf("kind", Kind.HADO).forGetter(KidoSpell::kind),
            Codec.INT.lenientOptionalFieldOf("number", 0).forGetter(KidoSpell::number),
            ComponentSerialization.CODEC.lenientOptionalFieldOf("name", Component.literal("?")).forGetter(KidoSpell::name),
            Shape.CODEC.lenientOptionalFieldOf("shape", Shape.NONE).forGetter(KidoSpell::shape),
            Codec.INT.lenientOptionalFieldOf("level", 0).forGetter(KidoSpell::level),
            Codec.INT.lenientOptionalFieldOf("by_name_level", 0).forGetter(KidoSpell::byNameLevel),
            Codec.INT.lenientOptionalFieldOf("chant_ticks", 0).forGetter(KidoSpell::chantTicks),
            Codec.STRING.listOf().lenientOptionalFieldOf("incantations", List.of()).forGetter(KidoSpell::incantations),
            Codec.FLOAT.lenientOptionalFieldOf("cost_share", 0.05F).forGetter(KidoSpell::costShare),
            Codec.FLOAT.lenientOptionalFieldOf("min_cost", 1.0F).forGetter(KidoSpell::minCost),
            Codec.INT.lenientOptionalFieldOf("cooldown_ticks", 20).forGetter(KidoSpell::cooldownTicks),
            Codec.INT.lenientOptionalFieldOf("xp", 1).forGetter(KidoSpell::xp),
            Look.CODEC.lenientOptionalFieldOf("look", Look.NONE).forGetter(KidoSpell::look),
            Effect.CODEC.lenientOptionalFieldOf("effect", Effect.NONE).forGetter(KidoSpell::effect),
            Codec.INT.lenientOptionalFieldOf("gather_ticks", 0).forGetter(KidoSpell::gatherTicks),
            Lesson.CODEC.lenientOptionalFieldOf("lesson").forGetter(KidoSpell::lesson)
    ).apply(instance, KidoSpell::new));

    // ---- The registry ----

    public static final ResourceKey<Registry<KidoSpell>> REGISTRY =
            ResourceKey.createRegistryKey(BleachMod.id("kido_spell"));

    /** Hadō #1 Shō, a push from the fingertip. */
    public static final ResourceKey<KidoSpell> SHO = ResourceKey.create(REGISTRY, BleachMod.id("sho"));
    /** Hadō #4 Byakurai, a narrow pale bolt from the index finger. */
    public static final ResourceKey<KidoSpell> BYAKURAI = ResourceKey.create(REGISTRY, BleachMod.id("byakurai"));
    /** Hadō #31 Shakkahō, a crimson blast that bursts and burns. */
    public static final ResourceKey<KidoSpell> SHAKKAHO = ResourceKey.create(REGISTRY, BleachMod.id("shakkaho"));
    /** Hadō #33 Sōkatsui, a wide blue blast. */
    public static final ResourceKey<KidoSpell> SOKATSUI = ResourceKey.create(REGISTRY, BleachMod.id("sokatsui"));
    /** Hadō #58 Tenran, a gust widening from the hand. */
    public static final ResourceKey<KidoSpell> TENRAN = ResourceKey.create(REGISTRY, BleachMod.id("tenran"));
    /** Hadō #63 Raikōhō, a yellow bolt gathered in the palm. */
    public static final ResourceKey<KidoSpell> RAIKOHO = ResourceKey.create(REGISTRY, BleachMod.id("raikoho"));
    /** Hadō #73 Sōren Sōkatsui, two of Sōkatsui's blue blasts at once, one from each hand. */
    public static final ResourceKey<KidoSpell> SOREN_SOKATSUI = ResourceKey.create(REGISTRY, BleachMod.id("soren_sokatsui"));
    /** Hadō #88 Hiryū Gekizoku Shinten Raihō, a beam of lightning as wide as a house that nothing on its way stops. */
    public static final ResourceKey<KidoSpell> RAIHO = ResourceKey.create(REGISTRY, BleachMod.id("raiho"));
    /** Hadō #90, the black coffin. */
    public static final ResourceKey<KidoSpell> KUROHITSUGI = ResourceKey.create(REGISTRY, BleachMod.id("kurohitsugi"));
    /** Hadō #91, the thousand hands' lances of light. */
    public static final ResourceKey<KidoSpell> SENJU_KOTEN_TAIHO = ResourceKey.create(REGISTRY, BleachMod.id("senju_koten_taiho"));
    /** Hadō #96, the blade of fire paid for with the caster's own body. */
    public static final ResourceKey<KidoSpell> ITTO_KASO = ResourceKey.create(REGISTRY, BleachMod.id("itto_kaso"));
    /** Hadō #99, the five dragons. */
    public static final ResourceKey<KidoSpell> GORYU_TENMETSU = ResourceKey.create(REGISTRY, BleachMod.id("goryu_tenmetsu"));
    /** Bakudō #1 Sai, which binds the arms behind the back. */
    public static final ResourceKey<KidoSpell> SAI = ResourceKey.create(REGISTRY, BleachMod.id("sai"));
    /** Bakudō #4 Hainawa, a rope that holds a creature where it stands. */
    public static final ResourceKey<KidoSpell> HAINAWA = ResourceKey.create(REGISTRY, BleachMod.id("hainawa"));
    /** Bakudō #9 Geki, a red glow that binds the arms and holds the body at once. */
    public static final ResourceKey<KidoSpell> GEKI = ResourceKey.create(REGISTRY, BleachMod.id("geki"));
    /** Bakudō #21 Sekienton, a cloud of red smoke to slip away in. */
    public static final ResourceKey<KidoSpell> SEKIENTON = ResourceKey.create(REGISTRY, BleachMod.id("sekienton"));
    /** Bakudō #39 Enkōsen, a round shield held before the caster. */
    public static final ResourceKey<KidoSpell> ENKOSEN = ResourceKey.create(REGISTRY, BleachMod.id("enkosen"));
    /** Bakudō #61 Rikujōkōrō, six rods of light struck into the waist, which bind the arms and hold the body at once. */
    public static final ResourceKey<KidoSpell> RIKUJOKORO = ResourceKey.create(REGISTRY, BleachMod.id("rikujokoro"));
    /** Bakudō #75 Gochūtekkan, five iron pillars out of the sky that pin a creature where it stands. */
    public static final ResourceKey<KidoSpell> GOCHUTEKKAN = ResourceKey.create(REGISTRY, BleachMod.id("gochutekkan"));
    /** Bakudō #99, the three songs. */
    public static final ResourceKey<KidoSpell> BANKIN = ResourceKey.create(REGISTRY, BleachMod.id("bankin"));
    /** Bakudō #81 Dankū, a wall of light before the caster that stops what is shot at it. */
    public static final ResourceKey<KidoSpell> DANKU = ResourceKey.create(REGISTRY, BleachMod.id("danku"));
    /** Kaidō, the healing way: a heal channelled while the Kidō key is held. */
    public static final ResourceKey<KidoSpell> KAIDO = ResourceKey.create(REGISTRY, BleachMod.id("kaido"));

    /** Kind, then number, then id: the order spells are listed and chosen in. */
    public static final Comparator<Holder.Reference<KidoSpell>> ORDER =
            Comparator.<Holder.Reference<KidoSpell>, Kind>comparing(spell -> spell.value().kind())
                    .thenComparingInt(spell -> spell.value().number())
                    .thenComparing(spell -> spell.key().location());

    /** Keeps every number in its range and the incantations clean; anything missing takes its default. */
    public KidoSpell {
        kind = kind == null ? Kind.HADO : kind;
        number = Mth.clamp(number, 0, MAX_NUMBER);
        name = name == null ? Component.literal("?") : name;
        shape = shape == null ? Shape.NONE : shape;
        level = Mth.clamp(level, 0, MAX_LEVEL);
        byNameLevel = Mth.clamp(byNameLevel, level, MAX_LEVEL);
        chantTicks = Mth.clamp(chantTicks, 0, MAX_CHANT_TICKS);
        // A heal is channelled on the key: never chanted, never gathered.
        incantations = shape == Shape.HEAL ? List.of() : cleaned(incantations);
        costShare = Clamp.within(costShare, 0.0F, 1.0F);
        minCost = Clamp.within(minCost, 0.0F, MAX_MIN_COST);
        cooldownTicks = Mth.clamp(cooldownTicks, 1, MAX_COOLDOWN_TICKS);
        xp = Mth.clamp(xp, 0, MAX_XP);
        look = look == null ? Look.NONE : look;
        effect = effect == null ? Effect.NONE : effect;
        gatherTicks = shape == Shape.HEAL ? 0 : Mth.clamp(gatherTicks, 0, MAX_GATHER_TICKS);
        lesson = lesson == null ? Optional.empty() : lesson;
    }

    /** A spell the Kidō level alone unlocks: one with no {@link Lesson}. */
    public KidoSpell(Kind kind, int number, Component name, Shape shape, int level, int byNameLevel, int chantTicks,
                     List<String> incantations, float costShare, float minCost, int cooldownTicks, int xp, Look look,
                     Effect effect, int gatherTicks) {
        this(kind, number, name, shape, level, byNameLevel, chantTicks, incantations, costShare, minCost, cooldownTicks, xp,
                look, effect, gatherTicks, Optional.empty());
    }

    /**
     * Registers the spells as a data pack registry synced to clients, with the codec as its own network codec: a
     * client needs them to name and colour spells, so it cannot join without them.
     */
    public static void register(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY, CODEC, CODEC);
    }

    /** The world's spells: the server's own, or on a client the copy it was sent on joining. */
    public static Optional<Registry<KidoSpell>> registry(Level level) {
        return level.registryAccess().registry(REGISTRY);
    }

    /** The spell with this id, if the world has it. */
    public static Optional<Holder.Reference<KidoSpell>> get(Level level, ResourceLocation id) {
        return registry(level).flatMap(spells -> spells.getHolder(id));
    }

    /** Every spell, in {@link #ORDER}. */
    public static List<Holder.Reference<KidoSpell>> sorted(Registry<KidoSpell> spells) {
        return spells.holders().sorted(ORDER).toList();
    }

    /** The spells of this kind and number, in {@link #ORDER}: a list, as Bakudō #9 holds two. */
    public static List<Holder.Reference<KidoSpell>> byNumber(Registry<KidoSpell> spells, Kind kind, int number) {
        return spells.holders()
                .filter(spell -> spell.value().kind() == kind && spell.value().number() == number)
                .sorted(ORDER)
                .toList();
    }

    // ---- The spell ----

    /** Whether it does anything: a spell of {@link Shape#NONE} is never cast or listed. */
    public boolean castable() {
        return shape != Shape.NONE;
    }

    /** Whether it has a known incantation, so casting it by name alone weakens it and needs a higher level. */
    public boolean chantable() {
        return !incantations.isEmpty();
    }

    /** Whether a cast by name gathers in the palm, the Kidō key held, before it goes off. */
    public boolean gathers() {
        return gatherTicks > 0;
    }

    /** Whether it has a number: Kaidō has none, and is named alone. */
    public boolean numbered() {
        return number > 0;
    }

    /**
     * Its title, such as "Hadō #4 Byakurai": its kind's name, its number and its name, or its name alone if it has no
     * number.
     */
    public Component title() {
        return numbered()
                ? Component.translatable("kido.bleach.title", Component.translatable(kind.translationKey()), number, name)
                : name.copy();
    }

    /** What its caster calls out by name, such as "Hadō #4, Byakurai!", or its name alone if it has no number. */
    public Component call() {
        return numbered()
                ? Component.translatable("kido.bleach.call", Component.translatable(kind.translationKey()), number, name)
                : name.copy();
    }

    // ---- Helpers ----

    /** Incantations stripped, with blank ones and those longer than chat allows dropped, and at most the most kept. */
    private static List<String> cleaned(List<String> incantations) {
        List<String> kept = new ArrayList<>();
        if (incantations != null) {
            for (String line : incantations) {
                String stripped = line == null ? "" : line.strip();
                if (!stripped.isEmpty() && stripped.length() <= MAX_INCANTATION_LENGTH && kept.size() < MAX_INCANTATIONS) {
                    kept.add(stripped);
                }
            }
        }
        return List.copyOf(kept);
    }

    /**
     * The clamp the spell and its parts share. It stands apart from the spell, so that making a part's {@code NONE}
     * first never sets the spell up, whose codec would then read that {@code NONE} before it is made.
     */
    private static final class Clamp {
        /** A value kept between the two, with not a number read as the low end. */
        static float within(float value, float min, float max) {
            return Float.isNaN(value) ? min : Mth.clamp(value, min, max);
        }
    }

    /** The three kinds of Kidō, each numbered by difficulty. */
    public enum Kind implements StringRepresentable {
        /** Destruction: the spells that strike. */
        HADO,
        /** Binding: the spells that hold, seal and ward. */
        BAKUDO,
        /** Healing. */
        KAIDO;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The key of its name, such as {@code kido_kind.bleach.hado} ("Hadō"). */
        public String translationKey() {
            return "kido_kind.bleach." + getSerializedName();
        }
    }

    /** What a spell does. Later shapes are appended; written by name, so their order is free. */
    public enum Shape implements StringRepresentable {
        /** Nothing: the default, and what an unknown shape reads as. Never cast. */
        NONE,
        /** A beam struck at once along the caster's look, through the Cero's engine. */
        BEAM,
        /** A gust widening from the hand, striking and pushing every creature in it at once, and blinding the players. */
        GUST,
        /**
         * A bind: the first creature it may bind in the caster's sight, its arms bound, its body held, or both, for a
         * time weighed against its reiatsu.
         */
        BIND,
        /**
         * A cloud of smoke where the caster stands, which stays there: the creatures in it lose the caster, the
         * players in it are blinded, and the caster is quickened (see KidoSmoke).
         */
        SMOKE,
        /** A round shield before the caster, which takes the blows from the front up to its strength (see KidoWard). */
        SHIELD,
        /**
         * A wall of light before the caster, which stands a while and stops the Hadō and projectiles shot at it, and
         * weighs the rest (see DankuWall).
         */
        WALL,
        /**
         * A heal channelled while the Kidō key is held: the first creature in reach and sight, or from a Kidō level
         * (self_level, 40 by default) the healer itself, a pulse a second (see KidoHeal).
         */
        HEAL,
        /**
         * A black box that rises about the creature in the caster's sight, shuts, and is then run through: twice as wide when
         * chanted, and it strikes all who are in it then (see GreatHado).
         */
        COFFIN,
        /** Lances of light that gather about the caster, fly to one place and burst there (see GreatHado). */
        LANCES,
        /** A blade of fire out of the ground, which burns all about it and costs the caster health of its own (see GreatHado). */
        PYRE,
        /** Five dragons out of the ground in a ring, which strike all within it and throw them up (see GreatHado). */
        DRAGONS;

        public static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * How a bind is drawn on the creature it binds or holds, for those who see spirits, in its spell's colour. Only a
     * {@link Shape#BIND} reads it. Later styles are appended; written by name, so their order is free, and an unknown
     * one reads as {@link #DEFAULT}.
     */
    public enum BindStyle implements StringRepresentable {
        /** The binds' own look: pale motes at the bound wrists, and a ring with a crackling spark at the held waist. */
        DEFAULT,
        /** A glow about the whole body, darkening as it fades: Geki's. */
        GLOW,
        /** Six rods of light struck into the waist: Rikujōkōrō's. */
        RODS,
        /** Five iron pillars, chained together, come down about the body: Gochūtekkan's (see {@code GreatKido}). */
        PILLARS,
        /** Nothing but a crackle: the body stands in Kurohitsugi's box (see {@code GreatKido}). */
        COFFIN,
        /** Cloth, bolts and a great weight, one after another: Bankin's songs (see {@code GreatKido}). */
        SONGS;

        public static final Codec<BindStyle> CODEC = StringRepresentable.fromEnum(BindStyle::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * How a spell is seen and heard. The sound and the particle are looked up by id when it is cast, and left out
     * when there is none by that id (or the particle needs options of its own).
     *
     * @param colour   the colour of its trace, written as {@code "#RRGGBB"}, and of a bind's look on the creature
     * @param sound    the sound played at the hand, for those who see spirits
     * @param pitch    that sound's pitch, from 0.5 to 2
     * @param particle the simple particle puffed where it strikes, along a gust, out of a misfire and by a ward, a heal,
     *                 a smoke or a wall, for those who see spirits
     * @param bind     for a bind, how it is drawn on the creature it binds or holds; {@link BindStyle#DEFAULT} when
     *                 left out or not known
     * @param twin     for a beam, whether it is drawn as two side by side, one from each hand; it strikes as one all the same
     */
    public record Look(int colour, Optional<ResourceLocation> sound, float pitch, Optional<ResourceLocation> particle,
                       BindStyle bind, boolean twin) {
        // Built before NONE, with plain defaults, so that it needs nothing made first.
        public static final Codec<Look> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ZanpakutoSpirit.COLOUR_CODEC.lenientOptionalFieldOf("colour", 0xFFFFFF).forGetter(Look::colour),
                ResourceLocation.CODEC.lenientOptionalFieldOf("sound").forGetter(Look::sound),
                Codec.FLOAT.lenientOptionalFieldOf("pitch", 1.0F).forGetter(Look::pitch),
                ResourceLocation.CODEC.lenientOptionalFieldOf("particle").forGetter(Look::particle),
                BindStyle.CODEC.lenientOptionalFieldOf("bind", BindStyle.DEFAULT).forGetter(Look::bind),
                Codec.BOOL.lenientOptionalFieldOf("twin", false).forGetter(Look::twin)
        ).apply(instance, Look::new));

        /** White, silent, with no particle, and the binds' own look. */
        public static final Look NONE = new Look(0xFFFFFF, Optional.empty(), 1.0F, Optional.empty());

        public Look {
            colour &= 0xFFFFFF;
            sound = sound == null ? Optional.empty() : sound;
            pitch = Clamp.within(pitch, 0.5F, 2.0F);
            particle = particle == null ? Optional.empty() : particle;
            bind = bind == null ? BindStyle.DEFAULT : bind;
        }

        /** A look drawn once. */
        public Look(int colour, Optional<ResourceLocation> sound, float pitch, Optional<ResourceLocation> particle,
                    BindStyle bind) {
            this(colour, sound, pitch, particle, bind, false);
        }

        /** A look whose bind, if it is one, is drawn in the binds' own way ({@link BindStyle#DEFAULT}). */
        public Look(int colour, Optional<ResourceLocation> sound, float pitch, Optional<ResourceLocation> particle) {
            this(colour, sound, pitch, particle, BindStyle.DEFAULT);
        }
    }

    /** What Tessai asks a soul to do so many times before he teaches it a great spell. */
    public enum Deed implements StringRepresentable {
        /** Fell a Hollow or an Arrancar with a Hadō. */
        FELL,
        /** Bind a creature with a Bakudō. */
        BIND;

        public static final Codec<Deed> CODEC = StringRepresentable.fromEnum(Deed::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What a great spell asks of a soul before Tessai teaches it.
     *
     * @param deed    what is to be done
     * @param with    the spell it is to be done with, or empty for any of the deed's kind
     * @param count   how many times, from 1 to {@link #MAX_COUNT}
     * @param held    whether the creature must be bound or held by a Bakudō as it falls
     * @param chanted whether the spell must have been cast by its whole incantation
     * @param xp      the Kidō xp the soul is given as it learns the spell
     */
    public record Lesson(Deed deed, Optional<ResourceLocation> with, int count, boolean held, boolean chanted, int xp) {
        public static final int MAX_COUNT = 1_000;
        private static final int MAX_LESSON_XP = 100_000;

        public static final Codec<Lesson> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Deed.CODEC.lenientOptionalFieldOf("deed", Deed.FELL).forGetter(Lesson::deed),
                ResourceLocation.CODEC.lenientOptionalFieldOf("with").forGetter(Lesson::with),
                Codec.INT.lenientOptionalFieldOf("count", 10).forGetter(Lesson::count),
                Codec.BOOL.lenientOptionalFieldOf("held", false).forGetter(Lesson::held),
                Codec.BOOL.lenientOptionalFieldOf("chanted", false).forGetter(Lesson::chanted),
                Codec.INT.lenientOptionalFieldOf("xp", 0).forGetter(Lesson::xp)
        ).apply(instance, Lesson::new));

        public Lesson {
            deed = deed == null ? Deed.FELL : deed;
            with = with == null ? Optional.empty() : with;
            count = Mth.clamp(count, 1, MAX_COUNT);
            xp = Mth.clamp(xp, 0, MAX_LESSON_XP);
        }
    }

    /**
     * A spell's numbers: one bag shared by every shape, each shape reading the ones it needs.
     *
     * @param damage        damage before reiryoku is added (for a shield, strength)
     * @param damagePerRoot damage added per square root of the caster's maximum reiryoku (for a shield, strength)
     * @param maxDamage     the most damage once the Kidō level has grown it, before the form's share is taken (for a
     *                      shield, the most strength)
     * @param range         how far it reaches, in blocks (a gust at most {@link KidoSpell#GUST_MAX_RANGE}); for a wall,
     *                      how far before the caster it rises (the wall keeps 1 to 8); for a heal, its reach from the
     *                      eyes
     * @param radius        its half-width, in blocks (for a gust, only its streak's; for a bind, its ray's margin; for
     *                      a smoke, its cloud's; for a shield, the ring it is drawn as; for a wall, its half-width, which
     *                      the wall keeps 0.25 to 2.75; for a heal, its aim's margin, as a bind's)
     * @param pierce        how many creatures it may strike that it meets before it stops
     * @param blastRadius   how far about where it bursts the blast reaches, in blocks (0 for none)
     * @param blastShare    the blast's share of the damage
     * @param knockback     push along it (a gust's, away from the caster), on top of the blow's own
     * @param burnSeconds   seconds a creature it strikes burns
     * @param angle         a gust's whole width, or the arc a shield covers before its caster, in degrees, from 1
     *                      to 180
     * @param blindSeconds  seconds a player it reaches, or one in a smoke's cloud, is blinded, from 0 to 30
     * @param bareShare     the share of its strength left to a caster with no zanpakutō at hand, from 0 to 1
     * @param boundSeconds  seconds a bind ties the arms of the creature it reaches, at its full strength, from 0 to 60
     * @param heldSeconds   seconds a bind holds that creature where it stands, at its full strength, from 0 to 60
     * @param ward          for a smoke, a shield or a wall, its own numbers ({@link Ward}); {@link Ward#NONE} when
     *                      left out or not read
     */
    public record Effect(float damage, float damagePerRoot, float maxDamage, double range, float radius, int pierce,
                         float blastRadius, float blastShare, float knockback, float burnSeconds, float angle,
                         float blindSeconds, float bareShare, float boundSeconds, float heldSeconds, Ward ward) {
        // Built before NONE, with plain defaults, so that it needs nothing made first.
        public static final Codec<Effect> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.lenientOptionalFieldOf("damage", 0.0F).forGetter(Effect::damage),
                Codec.FLOAT.lenientOptionalFieldOf("damage_per_root", 0.0F).forGetter(Effect::damagePerRoot),
                Codec.FLOAT.lenientOptionalFieldOf("max_damage", 1_000.0F).forGetter(Effect::maxDamage),
                Codec.DOUBLE.lenientOptionalFieldOf("range", 16.0).forGetter(Effect::range),
                Codec.FLOAT.lenientOptionalFieldOf("radius", 0.2F).forGetter(Effect::radius),
                Codec.INT.lenientOptionalFieldOf("pierce", 1).forGetter(Effect::pierce),
                Codec.FLOAT.lenientOptionalFieldOf("blast_radius", 0.0F).forGetter(Effect::blastRadius),
                Codec.FLOAT.lenientOptionalFieldOf("blast_share", 0.5F).forGetter(Effect::blastShare),
                Codec.FLOAT.lenientOptionalFieldOf("knockback", 0.0F).forGetter(Effect::knockback),
                Codec.FLOAT.lenientOptionalFieldOf("burn_seconds", 0.0F).forGetter(Effect::burnSeconds),
                Codec.FLOAT.lenientOptionalFieldOf("angle", 60.0F).forGetter(Effect::angle),
                Codec.FLOAT.lenientOptionalFieldOf("blind_seconds", 0.0F).forGetter(Effect::blindSeconds),
                Codec.FLOAT.lenientOptionalFieldOf("bare_share", 1.0F).forGetter(Effect::bareShare),
                Codec.FLOAT.lenientOptionalFieldOf("bound_seconds", 0.0F).forGetter(Effect::boundSeconds),
                Codec.FLOAT.lenientOptionalFieldOf("held_seconds", 0.0F).forGetter(Effect::heldSeconds),
                Ward.CODEC.lenientOptionalFieldOf("ward", Ward.NONE).forGetter(Effect::ward)
        ).apply(instance, Effect::new));

        /**
         * No damage, a reach of 16 blocks, a fifth of a block either side of its line, stopping at the first creature;
         * a sixty-degree gust that blinds no one, no loss without a blade, no bind and no ward.
         */
        public static final Effect NONE = new Effect(0.0F, 0.0F, 1_000.0F, 16.0, 0.2F, 1, 0.0F, 0.5F, 0.0F, 0.0F, 60.0F,
                0.0F, 1.0F, 0.0F, 0.0F);

        public Effect {
            damage = Clamp.within(damage, 0.0F, 1_000.0F);
            damagePerRoot = Clamp.within(damagePerRoot, 0.0F, 50.0F);
            maxDamage = Clamp.within(maxDamage, 0.0F, 1_000.0F);
            range = Double.isNaN(range) ? 1.0 : Mth.clamp(range, 1.0, 128.0);
            radius = Clamp.within(radius, 0.05F, 8.0F);
            pierce = Mth.clamp(pierce, 1, 64);
            blastRadius = Clamp.within(blastRadius, 0.0F, 16.0F);
            blastShare = Clamp.within(blastShare, 0.0F, 1.0F);
            knockback = Clamp.within(knockback, 0.0F, 10.0F);
            burnSeconds = Clamp.within(burnSeconds, 0.0F, 60.0F);
            angle = Clamp.within(angle, 1.0F, 180.0F);
            blindSeconds = Clamp.within(blindSeconds, 0.0F, 30.0F);
            bareShare = Clamp.within(bareShare, 0.0F, 1.0F);
            boundSeconds = Clamp.within(boundSeconds, 0.0F, MAX_BIND_SECONDS);
            heldSeconds = Clamp.within(heldSeconds, 0.0F, MAX_BIND_SECONDS);
            ward = ward == null ? Ward.NONE : ward;
        }

        /** An effect with no ward. */
        public Effect(float damage, float damagePerRoot, float maxDamage, double range, float radius, int pierce,
                      float blastRadius, float blastShare, float knockback, float burnSeconds, float angle,
                      float blindSeconds, float bareShare, float boundSeconds, float heldSeconds) {
            this(damage, damagePerRoot, maxDamage, range, radius, pierce, blastRadius, blastShare, knockback,
                    burnSeconds, angle, blindSeconds, bareShare, boundSeconds, heldSeconds, Ward.NONE);
        }
    }

    /**
     * A ward's own numbers, read only by the shapes that stand a while: a {@link Shape#SMOKE}, a {@link Shape#SHIELD}
     * and a {@link Shape#WALL}. Every other spell leaves it out, as {@link #NONE}. What a ward shares with a strike,
     * such as a smoke's radius or a shield's strength, stays in {@link Effect}.
     *
     * @param seconds      how long it stands, from 0 to {@link #MAX_SECONDS}: a smoke's cloud, a shield and a wall alike
     * @param lostSeconds  for a smoke, seconds a creature in it loses the caster, at its full strength, from 0 to 30
     * @param speedSeconds for a smoke, seconds its caster is quickened, at its full strength, from 0 to 30
     * @param speedLevel   for a smoke, the level of its caster's Speed, from 0 (none) to 5
     * @param height       for a wall, how tall it stands from the caster's feet, from 0 to {@link #MAX_HEIGHT}
     */
    public record Ward(float seconds, float lostSeconds, float speedSeconds, int speedLevel, float height) {
        /** The longest a ward stands, whatever its file says: a minute. */
        public static final float MAX_SECONDS = 60.0F;
        /** The tallest a wall stands, whatever its file says. */
        public static final float MAX_HEIGHT = 4.0F;
        private static final float MAX_LOST_SECONDS = 30.0F;
        private static final float MAX_SPEED_SECONDS = 30.0F;
        private static final int MAX_SPEED_LEVEL = 5;

        // Built before NONE, with plain defaults, as Look's and Effect's are.
        public static final Codec<Ward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.lenientOptionalFieldOf("seconds", 0.0F).forGetter(Ward::seconds),
                Codec.FLOAT.lenientOptionalFieldOf("lost_seconds", 0.0F).forGetter(Ward::lostSeconds),
                Codec.FLOAT.lenientOptionalFieldOf("speed_seconds", 0.0F).forGetter(Ward::speedSeconds),
                Codec.INT.lenientOptionalFieldOf("speed_level", 0).forGetter(Ward::speedLevel),
                Codec.FLOAT.lenientOptionalFieldOf("height", 0.0F).forGetter(Ward::height)
        ).apply(instance, Ward::new));

        /** No ward: it stands no time, loses no one, quickens no one and has no height. */
        public static final Ward NONE = new Ward(0.0F, 0.0F, 0.0F, 0, 0.0F);

        public Ward {
            seconds = Clamp.within(seconds, 0.0F, MAX_SECONDS);
            lostSeconds = Clamp.within(lostSeconds, 0.0F, MAX_LOST_SECONDS);
            speedSeconds = Clamp.within(speedSeconds, 0.0F, MAX_SPEED_SECONDS);
            speedLevel = Mth.clamp(speedLevel, 0, MAX_SPEED_LEVEL);
            height = Clamp.within(height, 0.0F, MAX_HEIGHT);
        }
    }
}
