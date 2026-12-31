package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.function.IntFunction;
import javax.annotation.Nullable;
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

/**
 * What a great Kidō raises in the world: for now Gochūtekkan's five pillars about the creature they pin. The server says what
 * it is, how big, in what colour, since when and until when, and a client draws it from that. Never saved (its type is
 * {@code noSave}), and hidden from the unaware as a spirit ({@code #bleach:spirits}).
 */
public final class GreatKido extends Entity {
    /** What it is. Sent by its place, so append only. */
    public enum Kind {
        /** Five iron pillars, chained together, that come down about a creature and stand while it is held. */
        PILLARS;

        private static final IntFunction<Kind> BY_ID = ByIdMap.continuous(Kind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    }

    /** Ticks a pillar takes to fall, and how many later each comes than the one before; and those they all sink in at the end. */
    public static final int FALL_TICKS = 5, STAGGER_TICKS = 1, PILLARS = 5, SINK_TICKS = 6;
    /** How far from the middle a creature has left them, in blocks. */
    private static final double STRAYED = 1.5;
    /** How far a thing of its size is still seen: the box a client looks for it in, to its sides and up. */
    private static final double SEEN_ACROSS = 4.0, SEEN_UP = 18.0;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_COLOUR = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.FLOAT);
    /** The game times it began and will be gone. */
    private static final EntityDataAccessor<Long> DATA_SINCE = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> DATA_UNTIL = SynchedEntityData.defineId(GreatKido.class, EntityDataSerializers.LONG);

    /** The creature it stands about. Server side. */
    @Nullable
    private LivingEntity target;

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
        GreatKido made = make(level, Kind.PILLARS, target, colour, target.getBbWidth() * 0.5F + 0.55F,
                Math.max(4.0F, target.getBbHeight() + 1.8F), hold.getDuration());
        made.target = target;
        return level.addFreshEntity(made) ? made : null;
    }

    private static GreatKido make(ServerLevel level, Kind kind, Entity at, int colour, float size, float height, int ticks) {
        GreatKido made = new GreatKido(ModEntities.GREAT_KIDO.get(), level);
        long now = level.getGameTime();
        made.entityData.set(DATA_KIND, (byte) kind.ordinal());
        made.entityData.set(DATA_COLOUR, colour);
        made.entityData.set(DATA_SIZE, size);
        made.entityData.set(DATA_HEIGHT, height);
        made.entityData.set(DATA_SINCE, now);
        made.entityData.set(DATA_UNTIL, now + ticks);
        made.moveTo(at.getX(), at.getY(), at.getZ(), at.getYRot(), 0.0F);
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
        long now = level.getGameTime();
        int age = (int) age(0.0F);
        boolean there = target != null && target.isAlive() && !target.isRemoved() && target.level() == level
                && BakudoEffect.held(target) && target.position().subtract(position()).horizontalDistance() < STRAYED;
        if (there && target.getY() < getY()) {
            // Caught in the air, it falls still, and they with it.
            setPos(getX(), target.getY(), getZ());
        }
        // Freed before its time, or carried off: they sink as they would have at the end.
        if (!there && left(0.0F) > SINK_TICKS) {
            entityData.set(DATA_UNTIL, now + SINK_TICKS);
        }
        int landed = age - FALL_TICKS;
        if (landed >= 0 && landed < PILLARS * STAGGER_TICKS && landed % STAGGER_TICKS == 0) {
            int which = landed / STAGGER_TICKS;
            double angle = angleOf(which);
            SpiritSenses.play(level, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, 0.55F + 0.05F * which, false);
            PowerLooks.blast(level, position().add(Math.cos(angle) * size(), 0.15, Math.sin(angle) * size()), PowerTint.of(colour()), 0.5F);
        }
    }

    /** Which way from the middle this pillar stands, in radians. */
    public double angleOf(int pillar) {
        return Math.toRadians(getYRot()) + Math.PI * 2.0 * pillar / PILLARS;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(position(), SEEN_ACROSS + 2.0 * size(), 1.0, SEEN_ACROSS + 2.0 * size()).expandTowards(0.0, SEEN_UP, 0.0);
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
