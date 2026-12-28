package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Tsurigane, the Last Toll: the mod's own boss, in no telling of Bleach. A great hanging bell of old green bronze that
 * got down from its beam and walks, with no face, indigo rope round its arms and its own striking-log in its right.
 * It is no Hollow: it has no mask, and no blade purifies it. It walks slowly at a soul who sees spirits and swings its
 * log. Its health and its blow are the server's to set, and its bar shows to the souls about it who see spirits. It is
 * never saved, and one is about at a time (see {@link io.github.masteryoga1.bleach.soul.TsuriganeComing}).
 */
public class Tsurigane extends Monster {
    /** Its box, in blocks: its model at the renderer's size, to the bell's lip and its crown. */
    public static final float WIDTH = 2.0F, HEIGHT = 3.8F;
    private static final double SPEED = 0.22, ARMOUR = 10.0, SIGHT = 48.0, STEP = 1.1;
    /** It speaks as a struck bell does, far below a village bell's note. */
    private static final float LOW_NOTE = 0.5F;

    private final BossBar bar = new BossBar(this, "bossbar.bleach.tsurigane", BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.NOTCHED_6);

    public Tsurigane(EntityType<? extends Tsurigane> type, Level level) {
        super(type, level);
        xpReward = 0;
        if (!level.isClientSide) {
            setBase(Attributes.MAX_HEALTH, BleachConfig.get(BleachConfig.TSURIGANE_HEALTH));
            setBase(Attributes.ATTACK_DAMAGE, BleachConfig.get(BleachConfig.TSURIGANE_DAMAGE));
            setHealth(getMaxHealth());
        }
    }

    /** Its body before the config's health and blow, which its constructor sets. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 700.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.MOVEMENT_SPEED, SPEED)
                .add(Attributes.ARMOR, ARMOUR)
                .add(Attributes.FOLLOW_RANGE, SIGHT)
                .add(Attributes.STEP_HEIGHT, STEP)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0);
    }

    private void setBase(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                soul -> soul instanceof Player player && SoulLogic.seesSpirits(player)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            bar.tick();
        }
    }

    public BossBar bossBar() {
        return bar;
    }

    /** A soul that stops seeing it loses its bar at once. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BELL_RESONATE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BELL_BLOCK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BELL_RESONATE;
    }

    @Override
    public float getVoicePitch() {
        return LOW_NOTE + random.nextFloat() * 0.1F;
    }

    // ---- A spirit's senses, as every spirit's ----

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

    @Override
    protected void doWaterSplashEffect() {
        if (level() instanceof ServerLevel server) {
            super.doWaterSplashEffect();
            SpiritSenses.splash(server, this);
        }
    }

    @Override
    public boolean isSteppingCarefully() {
        return true;
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }
}
