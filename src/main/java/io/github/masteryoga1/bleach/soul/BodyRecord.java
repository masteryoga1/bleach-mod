package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Where a soul's body is when the soul is not simply in it: a living Human's own body left behind ({@link Kind#LEFT}), or
 * a gigai, the artificial body a soul that has passed on can wear ({@link Kind#WORN}) or leave standing empty ({@link
 * Kind#GIGAI}). Part of {@link SoulData}, saved with it and sent to the owner's client. This record is the truth about the
 * body: what stands in the world is made from it.
 *
 * <p>Whether the soul is a spirit hangs on it ({@link SoulData#isSpirit}): what a soul is ({@link SoulState}) never changes
 * by leaving a body or getting into one.
 *
 * @param at     where the body lies or stands, for a kind that is somewhere without its soul, or, with a Gikon walking it,
 *               where its soul left it; empty for the others
 * @param yaw    which way it faces there
 * @param health the share of its health it has left, 0 to 1
 * @param driven whether a Gikon, the artificial soul in a Soul Candy, runs it while its soul is out
 * @param kon    whether that is no Gikon but Kon, the Mod Soul
 */
public record BodyRecord(Kind kind, Optional<Place> at, float yaw, float health, boolean driven, boolean kon) {
    /** How a soul stands with a body. */
    public enum Kind implements StringRepresentable {
        /** As its {@link SoulState} says: a living Human in its own body, any other soul in none. */
        NONE("none", false),
        /** A living Human out of its own body, which it left somewhere. */
        LEFT("left", true),
        /** A soul that has passed on, whose gigai stands empty somewhere. */
        GIGAI("gigai", true),
        /** A soul that has passed on, inside its gigai. */
        WORN("worn", false);

        private static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final String name;
        private final boolean apart;

        Kind(String name, boolean apart) {
            this.name = name;
            this.apart = apart;
        }

        /** Whether the body is somewhere of its own, without its soul. */
        public boolean isApart() {
            return apart;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** A spot in a world, to the fraction of a block: a body on a slab or over an edge lies there again as it lay. */
    public record Place(ResourceKey<Level> world, Vec3 pos) {
        private static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("world").forGetter(Place::world),
                Vec3.CODEC.fieldOf("pos").forGetter(Place::pos)
        ).apply(instance, Place::new));

        /** Where this stands now. */
        public static Place of(Entity entity) {
            return new Place(entity.level().dimension(), entity.position());
        }
    }

    public static final BodyRecord NONE = new BodyRecord(Kind.NONE, Optional.empty(), 0.0F, 1.0F, false, false);
    public static final BodyRecord WORN = new BodyRecord(Kind.WORN, Optional.empty(), 0.0F, 1.0F, false, false);

    /**
     * The bits of {@link SoulAppearance#bodyLook}: a living soul out of its body, a soul inside a gigai, and a soul dressed
     * in the Shihakushō its power gives it, as a Substitute out of its body is.
     */
    public static final int LOOK_OUT = 1, LOOK_GIGAI = 2, LOOK_GARB = 4;
    /** Shunkō is about it: the server alone knows, and tells its owner too (see {@link Shunko}). */
    public static final int LOOK_SHUNKO = 8;
    /** Its body is a puddle (see {@link LiquidEffect}). */
    public static final int LOOK_LIQUID = 16;
    /** It wears the crown of Hueco Mundo (see {@link HollowCrown}). */
    public static final int LOOK_CROWN = 32;

    // Read leniently, so a bad or missing value falls back to its default on its own.
    public static final Codec<BodyRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Kind.CODEC.lenientOptionalFieldOf("kind", Kind.NONE).forGetter(BodyRecord::kind),
            Place.CODEC.lenientOptionalFieldOf("at").forGetter(BodyRecord::at),
            Codec.FLOAT.lenientOptionalFieldOf("yaw", 0.0F).forGetter(BodyRecord::yaw),
            Codec.FLOAT.lenientOptionalFieldOf("health", 1.0F).forGetter(BodyRecord::health),
            Codec.BOOL.lenientOptionalFieldOf("driven", false).forGetter(BodyRecord::driven),
            Codec.BOOL.lenientOptionalFieldOf("kon", false).forGetter(BodyRecord::kon)
    ).apply(instance, BodyRecord::new));

    /** A body apart that is nowhere is no body, and one that is not apart keeps nothing of a place. */
    public BodyRecord {
        if (kind.isApart() && at.isEmpty()) {
            kind = Kind.NONE;
        }
        if (!kind.isApart()) {
            at = Optional.empty();
            yaw = 0.0F;
            health = 1.0F;
            driven = false;
        }
        kon &= driven;
        health = Mth.clamp(health, 0.0F, 1.0F);
    }

    /** A living Human's own body, left here with this share of its health. */
    public static BodyRecord left(Place at, float yaw, float health, boolean driven) {
        return new BodyRecord(Kind.LEFT, Optional.of(at), yaw, health, driven, false);
    }

    /** A gigai standing here with nobody in it. */
    public static BodyRecord gigai(Place at, float yaw, float health, boolean driven) {
        return new BodyRecord(Kind.GIGAI, Optional.of(at), yaw, health, driven, false);
    }

    /** The same body, moved here. */
    public BodyRecord movedTo(Place place, float facing) {
        return new BodyRecord(kind, Optional.of(place), facing, health, driven, kon);
    }

    /** The same body with this share of its health left. */
    public BodyRecord withHealth(float share) {
        return new BodyRecord(kind, at, yaw, share, driven, kon);
    }

    /** The same body, with the soul of a pill in it now. */
    public BodyRecord withPill(boolean modSoul) {
        return new BodyRecord(kind, at, yaw, health, true, modSoul);
    }

    /** Whether a soul in this state can have this: only the living leave a body, and only a soul that {@link #wearsGigai} has one. */
    public boolean fits(SoulState state) {
        return switch (kind) {
            case NONE -> true;
            case LEFT -> state == SoulState.HUMAN;
            case GIGAI, WORN -> wearsGigai(state);
        };
    }

    /**
     * Whether a gigai is made for a soul in this state: a Shinigami, or a soul that has passed on. A Plus is still chained
     * to the body it lost, and a Hollow and an Arrancar are nobody Kisuke Urahara makes one for.
     */
    public static boolean wearsGigai(SoulState state) {
        return state == SoulState.SHINIGAMI || state == SoulState.RUKONGAI;
    }

    /** What death leaves of it: the body a soul dies out of or in is gone, and a gigai standing elsewhere stands on. */
    public BodyRecord afterDeath() {
        return kind == Kind.GIGAI ? this : NONE;
    }

    /** How it shows on the soul, as the {@code LOOK_} bits. */
    public int look() {
        return switch (kind) {
            case LEFT -> LOOK_OUT;
            case WORN -> LOOK_GIGAI;
            default -> 0;
        };
    }
}
