package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * A creature a named Espada made, his alone: once he is beaten, dead, gone or in another world, it is gone on its next
 * tick. It knows him by his entity id, as each body kept at his post has the last one's UUID and must not take on the last
 * one's creatures. Its type is never saved and is in {@code #bleach:spirits}, and it is a {@link Mob} and no
 * {@code Enemy}, so that cutting one down grows no soul; it leaves no loot or experience either, and nothing carries it off.
 */
public abstract class EspadaCreature extends Mob {
    private int ownerId = -1;

    protected EspadaCreature(EntityType<? extends EspadaCreature> type, Level level) {
        super(type, level);
    }

    /** Makes it this Espada's, before it joins his world. */
    public void setOwner(NamedEspada owner) {
        ownerId = owner.getId();
    }

    /** Sets it here as this Espada's, whole, before it joins his world. */
    void setUp(NamedEspada owner, Vec3 at, ModConfigSpec.DoubleValue health) {
        setOwner(owner);
        moveTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BleachConfig.get(health));
        setHealth(getMaxHealth());
    }

    /** Its Espada while he stands in its world, unbeaten, or null. Server side only. */
    @Nullable
    public NamedEspada owner() {
        return level().getEntity(ownerId) instanceof NamedEspada his && his.isAlive() && !his.isBeaten() ? his : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && !isRemoved() && orphaned()) {
            discard();
        }
    }

    /** Whether whoever made it has it no more, so that it goes. */
    protected boolean orphaned() {
        return owner() == null;
    }

    /** On its Espada's own ground a soul's blow from off it lands nothing, as none does on him, and the soul is told so. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel && source.getEntity() instanceof Player soul && beyondReach(soul)) {
            soul.displayClientMessage(Component.translatable(NamedEspada.FAR, getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        return super.hurt(source, amount);
    }

    /** Whether this soul stands off the ground its Espada keeps, if he keeps one. */
    protected boolean beyondReach(Player soul) {
        NamedEspada his = owner();
        return his != null && !his.isWithinRestriction(soul.blockPosition());
    }

    /** Only a creature's blow harms it, never its own Espada's; {@code /kill} and the void do too. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (!(source.getEntity() instanceof LivingEntity striker) || striker == owner());
    }

    /** Nobody's: vanilla's count of kills and its advancements ask this. */
    @Override
    @Nullable
    public LivingEntity getKillCredit() {
        return null;
    }

    /** Ended, it is gone on the next tick. */
    @Override
    protected void tickDeath() {
        vanish();
    }

    /** Goes now, in a puff only those who see spirits see. */
    public void vanish() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            SpiritSenses.particles(server, ParticleTypes.POOF, getX(), getY(0.5), getZ(), 20, 0.3, 0.4, 0.3, 0.02);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** No boat, Negación or Caja takes it, forced or not. */
    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** Pushed only by what can touch a spirit, as it pushes no other. */
    @Override
    public void push(Entity entity) {
        if (SpiritSenses.bodiesTouch(this, entity)) {
            super.push(entity);
        }
    }

    @Override
    protected void doPush(Entity entity) {
        if (SpiritSenses.bodiesTouch(this, entity)) {
            super.doPush(entity);
        }
    }

    /** Only the aware see it splash into water. The sound goes through {@link #playSound}. */
    @Override
    protected void doWaterSplashEffect() {
        if (level() instanceof ServerLevel server) {
            super.doWaterSplashEffect();
            SpiritSenses.splash(server, this);
        }
    }

    /** Pressure plates and tripwires never feel it. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    /** No vibrations from its steps. */
    @Override
    public boolean isSteppingCarefully() {
        return true;
    }

    /** Every sound goes only to those who hear spirits. Nothing is played on the client. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (!isSilent() && !level().isClientSide()) {
            SpiritSenses.play(this, sound, getSoundSource(), volume, pitch, false);
        }
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }
}
