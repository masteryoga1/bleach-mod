package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.GreatHado;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.function.IntFunction;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What a great Kidō raises in the world: Gochūtekkan's five pillars about the creature they pin, Kurohitsugi's black coffin,
 * Senjū Kōten Taihō's lances, Ittō Kasō's fire, Bankin's songs and Goryūtenmetsu's dragons. One that strikes does so when its time has come ({@link GreatHado}). The server says what it is,
 * how big, in what colour, since when and until when, and a client draws it from that. Never saved (its type is
 * {@code noSave}), and hidden from the unaware as a spirit ({@code #bleach:spirits}).
 */
public final class GreatKido extends Entity {
    /** What it is. Sent by its place, so append only. */
    public enum Kind {
        /** Five iron pillars, chained together, that come down about a creature and stand while it is held. */
        PILLARS,
        /** Kurohitsugi's black box, which rises about whoever stands there, shuts, and is run through from every side. */
        COFFIN,
        /** Senjū Kōten Taihō's lances of light, which gather about the caster, fly to one place and burst there. */
        LANCES,
        /** Ittō Kasō's blade of fire, which breaks out of the ground after a ring of embers has shown where. */
        PYRE,
        /** Bankin's three songs about the creature it holds: the cloth, the bolts, and the great weight that falls on it. */
        SEAL,
        /** Goryūtenmetsu's five dragons, which break out of the ground in a ring after it has cracked and shone. */
        DRAGONS;

        private static final IntFunction<Kind> BY_ID = ByIdMap.continuous(Kind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    }

    /** Ticks a pillar takes to fall, and how many later each comes than the one before; and those they all sink in at the end. */
    public static final int FALL_TICKS = 5, STAGGER_TICKS = 1, PILLARS = 5, SINK_TICKS = 6;
    /** How far out of the ring's middle the dragons break out, as a share of how wide it is, and how hard they throw a body up. */
    public static final double DRAGONS_OUT = 0.55;
    private static final float DRAGONS_THROW = 1.1F;
    /** How far from the middle a creature has left them, in blocks. */
    private static final double STRAYED = 1.5;
    /** Ticks the coffin's walls take to rise, those until it is run through, and until it has gone; and those it goes in. */
    public static final int COFFIN_SHUT = 14, COFFIN_STRIKE = 20, COFFIN_GONE = 40, COFFIN_FADE = 12;
    /** How many lances gather; the ticks until they fly, and until they burst, when they are gone. */
    public static final int LANCES = 16, LANCES_FLY = 18, LANCES_BURST = 28;
    /** Ticks the embers glow before the blade of fire breaks out, and until it has gone; and those it goes in. */
    public static final int PYRE_STRIKE = 14, PYRE_GONE = 44, PYRE_FADE = 14;
    /** The ticks of Bankin's songs: the cloth's end, the bolts, and the weight, which falls for the last few before it lands. */
    public static final int SEAL_CLOTH = 14, SEAL_BOLTS = 26, SEAL_WEIGHT = 50, SEAL_FALL = 7;
    /** How many dragons; the ticks the ground cracks before they break out, and until they have gone; and those they go in. */
    public static final int DRAGONS = 5, DRAGONS_STRIKE = 20, DRAGONS_GONE = 64, DRAGONS_FADE = 14;
    /** How far a thing of its size is still seen: the box a client looks for it in, to its sides and up. */
    private static final double SEEN_ACROSS = 4.0, SEEN_UP = 18.0;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_COLOUR = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.FLOAT);
    /** The game times it began and will be gone. */
    private static final EntityDataAccessor<Long> DATA_SINCE = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> DATA_UNTIL = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.LONG);

    /** From where it stands to where it will strike, for one that flies. */
    private static final EntityDataAccessor<Vector3f> DATA_REACH = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.VECTOR3);

    /** The creature it stands about, or that it is aimed at until it flies. Server side. */
    @Nullable
    private LivingEntity target;
    /** What strikes when its time comes; null for one that strikes nobody, or has. Server side. */
    @Nullable
    private GreatHado.Blow blow;

    public GreatKido(EntityType<? extends GreatKido> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Brings the pillars down about this creature, which a bind holds from now on. Null where the level would not take them. */
    @Nullable
    public static GreatKido pillars(LivingEntity target, int colour) {
        MobEffectInstance hold = target.getEffect(ModEffects.BAKUDO_HELD);
        if (hold == null || !(target.level() instanceof ServerLevel level)) {
            return null;
        }
        GreatKido made = make(level, Kind.PILLARS, target.position(), target.getYRot(), colour, target.getBbWidth() * 0.5F + 0.55F,
                Math.max(4.0F, target.getBbHeight() + 1.8F), hold.getDuration());
        made.target = target;
        return level.addFreshEntity(made) ? made : null;
    }

    /** Raises the coffin here, so wide to each side and so tall, about this creature if it was aimed at one. */
    @Nullable
    public static GreatKido coffin(ServerLevel level, Vec3 at, @Nullable LivingEntity target, float yaw, float half, float height,
                                   GreatHado.Blow blow) {
        GreatKido made = make(level, Kind.COFFIN, at, yaw, blow.spell().look().colour(), half, height, COFFIN_GONE);
        made.target = target;
        made.blow = blow;
        return level.addFreshEntity(made) ? made : null;
    }

    /** Gathers the lances about this place, to fly to that one, or to this creature wherever it is when they do. */
    @Nullable
    public static GreatKido lances(ServerLevel level, Vec3 from, Vec3 mark, @Nullable LivingEntity target, float yaw, GreatHado.Blow blow) {
        GreatKido made = make(level, Kind.LANCES, from, yaw, blow.spell().look().colour(), blow.spell().effect().blastRadius(), 1.0F,
                LANCES_BURST + 2);
        made.entityData.set(DATA_REACH, mark.subtract(from).toVector3f());
        made.target = target;
        made.blow = blow;
        return level.addFreshEntity(made) ? made : null;
    }

    /** Sets one here that strikes all about it once its time has come: this one's blade of fire or dragons. */
    @Nullable
    public static GreatKido erupting(ServerLevel level, Kind kind, Vec3 at, float yaw, GreatHado.Blow blow) {
        GreatKido made = make(level, kind, at, yaw, blow.spell().look().colour(), blow.spell().effect().blastRadius(),
                (float) GreatHado.TALL, kind == Kind.PYRE ? PYRE_GONE : DRAGONS_GONE);
        made.blow = blow;
        return level.addFreshEntity(made) ? made : null;
    }

    /** Sings Bankin over this creature, which a bind holds from now on. */
    @Nullable
    public static GreatKido seal(LivingEntity target, GreatHado.Blow blow) {
        MobEffectInstance hold = target.getEffect(ModEffects.BAKUDO_HELD);
        if (hold == null || !(target.level() instanceof ServerLevel level)) {
            return null;
        }
        GreatKido made = make(level, Kind.SEAL, target.position(), target.yBodyRot, blow.spell().look().colour(),
                target.getBbWidth() * 0.5F + 0.15F, target.getBbHeight() + 0.1F, hold.getDuration());
        made.target = target;
        made.blow = blow;
        return level.addFreshEntity(made) ? made : null;
    }

    private static GreatKido make(ServerLevel level, Kind kind, Vec3 at, float yaw, int colour, float size, float height, int ticks) {
        GreatKido made = new GreatKido(ModEntities.GREAT_KIDO.get(), level);
        long now = level.getGameTime();
        made.entityData.set(DATA_KIND, (byte) kind.ordinal());
        made.entityData.set(DATA_COLOUR, colour);
        made.entityData.set(DATA_SIZE, size);
        made.entityData.set(DATA_HEIGHT, height);
        made.entityData.set(DATA_SINCE, now);
        made.entityData.set(DATA_UNTIL, now + ticks);
        made.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        return made;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_COLOUR, 0xFFFFFF);
        builder.define(DATA_SIZE, 1.0F);
        builder.define(DATA_HEIGHT, 1.0F);
        builder.define(DATA_SINCE, 0L);
        builder.define(DATA_UNTIL, 0L);
        builder.define(DATA_REACH, new Vector3f());
    }

    public Kind kind() {
        return Kind.BY_ID.apply(entityData.get(DATA_KIND));
    }

    public int colour() {
        return entityData.get(DATA_COLOUR);
    }

    /** Half its width, in blocks. */
    public float size() {
        return entityData.get(DATA_SIZE);
    }

    public float height() {
        return entityData.get(DATA_HEIGHT);
    }

    /** Where it strikes: its own place, or the one it flies to. */
    public Vec3 mark() {
        return position().add(new Vec3(entityData.get(DATA_REACH)));
    }

    /** Ticks since it began, and until it is gone. Both sides. */
    public float age(float partialTick) {
        return level().getGameTime() - entityData.get(DATA_SINCE) + partialTick;
    }

    public float left(float partialTick) {
        return entityData.get(DATA_UNTIL) - level().getGameTime() - partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (left(0.0F) <= 0.0F) {
            discard();
            return;
        }
        int age = (int) age(0.0F);
        switch (kind()) {
            case PILLARS -> tickPillars(level, age);
            case COFFIN -> tickCoffin(level, age);
            case LANCES -> tickLances(level, age);
            case PYRE -> tickPyre(level, age);
            case SEAL -> tickSeal(level, age);
            case DRAGONS -> tickDragons(level, age);
        }
    }

    /** Goes down with the creature it holds, and in good time once that is freed, or carried off. Returns whether it is there. */
    private boolean staysWithIt(ServerLevel level) {
        boolean there = target != null && target.isAlive() && !target.isRemoved() && target.level() == level
                && BakudoEffect.held(target) && target.position().subtract(position()).horizontalDistance() < STRAYED;
        if (there && target.getY() < getY()) {
            // Caught in the air, it falls still, and they with it.
            setPos(getX(), target.getY(), getZ());
        }
        // Freed before its time, or carried off: they sink as they would have at the end.
        if (!there && left(0.0F) > SINK_TICKS) {
            entityData.set(DATA_UNTIL, level.getGameTime() + SINK_TICKS);
        }
        return there;
    }

    private void tickPillars(ServerLevel level, int age) {
        staysWithIt(level);
        int landed = age - FALL_TICKS;
        if (landed >= 0 && landed < PILLARS * STAGGER_TICKS && landed % STAGGER_TICKS == 0) {
            int which = landed / STAGGER_TICKS;
            double angle = angleOf(which);
            SpiritSenses.play(level, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, 0.55F + 0.05F * which, false);
            PowerLooks.blast(level, position().add(Math.cos(angle) * size(), 0.15, Math.sin(angle) * size()), PowerTint.of(colour()), 0.5F);
        }
    }

    private void tickCoffin(ServerLevel level, int age) {
        if (age <= COFFIN_STRIKE && target != null && target.isAlive() && BakudoEffect.held(target) && target.getY() < getY()
                && target.position().subtract(position()).horizontalDistance() < STRAYED && target.level() == level) {
            // Caught in the air, it falls still, and its box with it.
            setPos(getX(), target.getY(), getZ());
        }
        double wide = size(), middle = getY() + height() * 0.5;
        if (age < COFFIN_STRIKE && age % 2 == 0) {
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, getX(), getY() + 0.2, getZ(), 6, wide * 0.7, 0.1, wide * 0.7, 0.02);
        } else if (age == COFFIN_STRIKE) {
            GreatHado.strike(level, blow, new Vec3(getX(), middle, getZ()), new AABB(getX() - wide, getY() - 0.5, getZ() - wide,
                    getX() + wide, getY() + height(), getZ() + wide));
            blow = null;
            PowerLooks.blast(level, new Vec3(getX(), middle, getZ()), PowerTint.of(colour()), (float) wide * 1.6F);
        } else if (age == COFFIN_GONE - COFFIN_FADE) {
            SpiritSenses.particles(level, ParticleTypes.LARGE_SMOKE, getX(), middle, getZ(), (int) (20 * wide), wide * 0.6, height() * 0.3, wide * 0.6, 0.02);
        }
    }

    private void tickLances(ServerLevel level, int age) {
        if (age <= LANCES_FLY && target != null && target.isAlive() && target.level() == level) {
            // Only as far as the spell reaches: one that ran, or was carried off, is out of it.
            Vec3 way = target.getBoundingBox().getCenter().subtract(position());
            if (blow != null && way.length() <= blow.spell().effect().range() + 4.0) {
                entityData.set(DATA_REACH, way.toVector3f());
            }
        }
        if (age == LANCES_BURST) {
            Vec3 mark = mark();
            GreatHado.burst(level, blow, mark);
            blow = null;
            PowerLooks.blast(level, mark, PowerTint.of(colour()), size());
            SpiritSenses.particles(level, ParticleTypes.EXPLOSION, mark.x, mark.y, mark.z, 8, size() * 0.3, size() * 0.3, size() * 0.3, 0.0);
        }
    }

    private void tickPyre(ServerLevel level, int age) {
        double wide = size();
        if (age < PYRE_STRIKE) {
            SpiritSenses.particles(level, ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 6, wide * 0.5, 0.05, wide * 0.5, 0.02);
        } else if (age == PYRE_STRIKE) {
            GreatHado.erupt(level, blow, position(), 0.0F);
            blow = null;
            PowerLooks.blast(level, position().add(0.0, 1.0, 0.0), PowerTint.of(colour()), (float) wide * 1.4F);
            SpiritSenses.particles(level, ParticleTypes.LAVA, getX(), getY() + 0.5, getZ(), 40, wide * 0.4, 0.4, wide * 0.4, 0.0);
        } else if (left(0.0F) > PYRE_FADE) {
            SpiritSenses.particles(level, ParticleTypes.FLAME, getX(), getY() + 3.0, getZ(), 14, wide * 0.4, 3.0, wide * 0.4, 0.06);
        }
    }

    private void tickSeal(ServerLevel level, int age) {
        boolean there = staysWithIt(level);
        double middle = getY() + height() * 0.5;
        if (!there) {
            // Free before the last song: that is not sung.
            blow = null;
        } else if (age == SEAL_BOLTS) {
            SpiritSenses.play(level, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.5F, 0.6F, false);
            SpiritSenses.play(level, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5F, 1.5F, false);
        } else if (age == SEAL_WEIGHT && blow != null) {
            GreatHado.weigh(level, blow, target);
            blow = null;
            SpiritSenses.play(level, getX(), getY(), getZ(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.6F, 0.6F, false);
            PowerLooks.blast(level, new Vec3(getX(), middle, getZ()), PowerTint.of(colour()), size() * 3.0F);
            SpiritSenses.particles(level, ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 24, size(), 0.1, size(), 0.12);
        }
    }

    private void tickDragons(ServerLevel level, int age) {
        double wide = size();
        if (age < DRAGONS_STRIKE) {
            SpiritSenses.particles(level, ParticleTypes.END_ROD, getX(), getY() + 0.1, getZ(), 6, wide * 0.5, 0.05, wide * 0.5, 0.05);
        } else if (age == DRAGONS_STRIKE) {
            GreatHado.erupt(level, blow, position(), DRAGONS_THROW);
            blow = null;
            PowerLooks.blast(level, position().add(0.0, 1.0, 0.0), PowerTint.of(colour()), (float) wide);
            for (int i = 0; i < DRAGONS; i++) {
                double angle = Math.toRadians(getYRot()) + Math.PI * 2.0 * i / DRAGONS;
                Vec3 from = position().add(Math.cos(angle) * wide * DRAGONS_OUT, 0.3, Math.sin(angle) * wide * DRAGONS_OUT);
                SpiritSenses.particles(level, ParticleTypes.EXPLOSION, from.x, from.y, from.z, 3, 0.8, 0.3, 0.8, 0.0);
                PowerLooks.blast(level, from, PowerTint.of(colour()), 2.5F);
            }
        }
    }

    /** Which way from the middle this pillar stands, in radians. */
    public double angleOf(int pillar) {
        return Math.toRadians(getYRot()) + Math.PI * 2.0 * pillar / PILLARS;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(position(), SEEN_ACROSS + 2.0 * size(), 1.0, SEEN_ACROSS + 2.0 * size()).expandTowards(0.0, SEEN_UP, 0.0)
                .expandTowards(new Vec3(entityData.get(DATA_REACH)));
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
