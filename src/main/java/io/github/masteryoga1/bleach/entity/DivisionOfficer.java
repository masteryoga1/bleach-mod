package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.SoulData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/**
 * An officer of one of the Gotei 13's divisions, who has no name but his place: {@code /summon bleach:division_officer ~ ~ ~
 * {Division:6}} brings the Sixth's. Only {@code /kill} and the void harm him, nothing moves him and no creature hunts him,
 * as with {@link KisukeUrahara}. He offers nobody what other Shinigami do, not even Konsō. He is never saved, as a
 * {@link DutyShinigami} is not.
 */
public final class DivisionOfficer extends ShinigamiNpc {
    private static final String DIVISION_TAG = "Division";
    private static final float REIRYOKU = 600.0F;
    /** How far his body turns back a tick towards where he was set, as fast as his head follows it. */
    private static final float SETTLE_DEGREES = 10.0F;
    /** His division's number, 1 to 13. */
    private static final EntityDataAccessor<Byte> DIVISION =
            SynchedEntityData.defineId(DivisionOfficer.class, EntityDataSerializers.BYTE);

    public DivisionOfficer(EntityType<? extends DivisionOfficer> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    /** A Shinigami NPC's, unmoved by a blow or a blast. He can strike too: with no attack damage a mob's blow throws. */
    public static AttributeSupplier.Builder createAttributes() {
        return ShinigamiNpc.createAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DIVISION, (byte) 1);
    }

    public Division division() {
        return Division.of(entityData.get(DIVISION));
    }

    public void setDivision(Division division) {
        entityData.set(DIVISION, (byte) division.number());
    }

    /** "Officer of the Sixth Division", in chat, over his dialogue and in a command's answer, unless he is given a name. */
    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.bleach.division_officer.of", division().displayName());
    }

    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        return DialogueView.RESTING;
    }

    @Override
    public String dialogueKey() {
        return "officer";
    }

    @Override
    protected float soulReiryoku() {
        return REIRYOKU;
    }

    /** Never asked, as he performs no Konsō. */
    @Override
    protected boolean sendsOn() {
        return false;
    }

    /** He only turns to a player near him: no step, and no idle glance about. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    /** With no player to look at, his body turns back to where he was set and his head follows it there. */
    @Override
    protected void customServerAiStep() {
        if (!getLookControl().isLookingAtTarget()) {
            yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), SETTLE_DEGREES);
        }
    }

    /** Set down, his body and head face as he does, with no tick. */
    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        super.moveTo(x, y, z, yRot, xRot);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(DIVISION_TAG, (byte) division().number());
    }

    /**
     * A summon's data. A number that is no division's, or none at all, is read as the First's; it is read whole, as a byte
     * of it would make the Sixth's of 262. Data without an "Invulnerable" entry keeps him invulnerable.
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Division named = Division.of(tag.getInt(DIVISION_TAG));
        setDivision(named == null ? Division.FIRST : named);
        if (!tag.contains("Invulnerable")) {
            setInvulnerable(true);
        }
    }

    /** Never saved. He still counts as one to save, so that a chunk that unloads takes him with it. */
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return false;
    }

    /** Only {@code /kill} and the void reach him: no blow, a creative player's too, and no fire, fall, blast or art. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isRemoved() || !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }

    /** No creature takes him for a foe. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    /** He never moves: no step, fall, knockback, blast, push or current carries him, though he pushes back. */
    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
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

    /** Nothing carries him off: not a boat or a cart, Negación's light or a Caja, nor a portal. */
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
