package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.HellDeeds;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * One of those Hell keeps: a spirit's body, which only those who see spirits hear, touch or are kept awake by, at home in
 * fire, that no portal takes out. Felled, it does not lie dead: Hell draws it down into the ground ({@link #tickDeath}).
 */
public abstract class HellBeing extends Monster {
    /** Ticks from its fall until the ground has closed over it. */
    public static final int SINK_TICKS = 30;

    protected HellBeing(EntityType<? extends HellBeing> type, Level level) {
        super(type, level);
        // No orbs: the unaware would see them. Its slayer is given its experience directly.
        xpReward = 0;
        setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
    }

    /** The experience its slayer is given. */
    public abstract int experience();

    /** What felling one is remembered as ({@code Milestones}). */
    public abstract String milestone();

    /** How many sinners its fall counts for in the toll of whoever felled it. */
    public abstract int toll();

    /** Makes it what it is, on the server, once in its life: its soul above all ({@link #ensoul}). */
    protected abstract void setUp();

    /** Gives it the soul of one that has passed on, with this much reiryoku, full: what its reiatsu is weighed by. */
    protected final void ensoul(float reiryoku) {
        SoulData soul = getData(SoulAttachments.SOUL);
        SoulLogic.initialize(soul);
        SoulLogic.changeState(soul, SoulState.PLUS);
        soul.setMaxReiryoku(reiryoku);
        soul.setReiryoku(reiryoku);
    }

    protected final void setBase(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** One never set up, as a summons with data leaves it, is set up as it first ticks. */
    @Override
    public void tick() {
        if (!level().isClientSide() && !SoulLogic.hasSoul(this)) {
            setUp();
        }
        super.tick();
    }

    /** The unaware can neither see nor strike it, so it leaves them be. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof Player player && !SoulLogic.seesSpirits(player)) && super.canAttack(target);
    }

    // ---- Its fall ----

    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        // A cancelled death leaves it alive, and a second call does nothing: only a real first death counts.
        if (!wasDead && dead && !level().isClientSide()) {
            HellDeeds.onFelled(this, source);
        }
    }

    /** Hell takes it back: it goes down into the ground it fell on, which only the aware see broken. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel server && !isRemoved()) {
            BlockState ground = getBlockStateOn();
            if (deathTime % 3 == 0 && !ground.isAir()) {
                SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1,
                        getZ(), 8, getBbWidth() * 0.5, 0.05, getBbWidth() * 0.5, 0.1);
            }
            if (deathTime >= SINK_TICKS) {
                SpiritSenses.particles(server, ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 12,
                        getBbWidth() * 0.4, 0.1, getBbWidth() * 0.4, 0.02);
                remove(RemovalReason.KILLED);
            }
        }
    }

    // ---- A spirit's senses ----

    /** Only those who can see it are kept from sleeping by one. */
    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return SoulLogic.seesSpirits(player);
    }

    /** Every sound, footsteps included, goes only to those who can hear spirits. Nothing is played on the client. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (!isSilent() && !level().isClientSide()) {
            SpiritSenses.play(this, sound, getSoundSource(), volume, pitch, false);
        }
    }

    /** Pushed only by what can touch a spirit. */
    @Override
    public void push(Entity entity) {
        if (SpiritSenses.bodiesTouch(this, entity)) {
            super.push(entity);
        }
    }

    /** Pushes only what can touch a spirit. */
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

    /** No vibrations from its steps. */
    @Override
    public boolean isSteppingCarefully() {
        return true;
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }

    /** Pressure plates and tripwires never feel it. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected boolean doesEmitEquipEvent(EquipmentSlot slot) {
        return false;
    }

    // ---- What Hell keeps ----

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    /** No portal takes it out of Hell. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }
}
