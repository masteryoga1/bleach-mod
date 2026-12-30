package io.github.masteryoga1.bleach.entity;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/**
 * A Shinigami who is kept at a post: only {@code /kill} and the void harm it, nothing moves it and no creature hunts it, as
 * with {@link KisukeUrahara}. It performs no Konsō, and is never saved, as a {@link DutyShinigami} is not, but set down by a
 * keeper; only one that a building's template holds is ({@link #saved}). One that is to fight somebody lets go of all that for
 * that one alone ({@link #fights}, {@link #loose}).
 */
public abstract class KeptShinigami extends ShinigamiNpc {
    /** How far its body turns back a tick towards where it was set, as fast as its head follows it. */
    private static final float SETTLE_DEGREES = 10.0F;

    protected KeptShinigami(EntityType<? extends KeptShinigami> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    /** A Shinigami NPC's, unmoved by a blow or a blast. */
    public static AttributeSupplier.Builder createAttributes() {
        return ShinigamiNpc.createAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0);
    }

    /** Whether it fights this one now: it alone it may harm, and be harmed by. */
    public boolean fights(@Nullable Entity other) {
        return false;
    }

    /** Whether it moves about now, as in a fight. */
    protected boolean loose() {
        return false;
    }

    /** Never asked, as it performs no Konsō. */
    @Override
    protected boolean sendsOn() {
        return false;
    }

    /** With nobody to look at, its body turns back to where it was set and its head follows it there. */
    @Override
    protected void customServerAiStep() {
        if (!getLookControl().isLookingAtTarget()) {
            yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), SETTLE_DEGREES);
        }
    }

    /** Set down, its body and head face as it does, with no tick. */
    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        super.moveTo(x, y, z, yRot, xRot);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    /** Data without an "Invulnerable" entry, as a summon's, keeps it invulnerable. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("Invulnerable")) {
            setInvulnerable(true);
        }
    }

    /** Whether it is saved with its chunk: not one a keeper sets down again. */
    protected boolean saved() {
        return false;
    }

    /** Never saved, unless it says so. It still counts as one to save, so that a chunk that unloads takes it with it. */
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return saved() && super.saveAsPassenger(tag);
    }

    /**
     * Only {@code /kill}, the void and what comes from the one it fights reach it: no other blow, a creative player's too,
     * and no fire, fall, blast or art.
     */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isRemoved() || !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && !fights(source.getEntity());
    }

    /** No potion thrown or left in a cloud works on it, whoever threw it. */
    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    /** No creature takes it for a foe, in a fight either: a Hollow or the soul's own wolf could do nothing but crowd it. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    /** But in a fight it never moves: no step, fall, knockback, blast, push or current carries it, though it pushes back. */
    @Override
    public void travel(Vec3 input) {
        // On a client this moves nobody, and only swings its legs as it goes.
        if (loose() || level().isClientSide()) {
            super.travel(input);
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public boolean isPushable() {
        return loose() && super.isPushable();
    }

    /** A boat or a Shulker set down in it takes no room from it, or it would drive it from its post. */
    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** Nothing carries it off: not a boat or a cart, Negación's light or a Caja, nor a portal. */
    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }
}
