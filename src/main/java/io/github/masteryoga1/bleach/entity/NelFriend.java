package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EndlessTag;
import io.github.masteryoga1.bleach.world.NelCompany;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of the three who play Endless Tag on the white sand: little Nel, and Pesche and Dondochakka, who call themselves her
 * brothers. Nel fights nobody, her brothers only beside her friend ({@link NelCompany}), nothing hurts them but the void or a command, and none is ever saved: {@link EndlessTag}
 * brings the three together, moves them and takes them away, and so does the company. One struck by a soul cries.
 */
public class NelFriend extends PathfinderMob implements CeroBeam.Caster {
    /** Who one is: how fast on its feet, once in how many ticks of running it falls on its face, and for how many. */
    public enum Who {
        NEL(0.345, 150, 26, 1.7F, 300.0F), PESCHE(0.34, 200, 20, 1.15F, 900.0F), DONDOCHAKKA(0.32, 110, 34, 0.7F, 900.0F),
        /** {@link Nelliel}, who never falls. */
        NELLIEL(0.37, Integer.MAX_VALUE, 1, 1.2F, 2_400.0F);

        public final double speed;
        final int trips, down;
        final float pitch;
        /** What its blows and Ceros are weighed by. */
        final float reiryoku;

        Who(double speed, int trips, int down, float pitch, float reiryoku) {
            this.speed = speed;
            this.trips = trips;
            this.down = down;
            this.pitch = pitch;
            this.reiryoku = reiryoku;
        }

        /** Its name in keys and files. */
        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** What one is about: on its feet, on its face in the sand, sitting out the game, in tears, or drooling on a friend. */
    public enum Mood { WELL, TRIPPED, CAUGHT, CRIES, DROOLS }

    private static final EntityDataAccessor<Byte> DATA_MOOD = SynchedEntityData.defineId(NelFriend.class, EntityDataSerializers.BYTE);
    /** Whether it has its weapon out: Pesche's Ultima, a blade of light, or Dondochakka's club. */
    private static final EntityDataAccessor<Boolean> DATA_ARMED = SynchedEntityData.defineId(NelFriend.class, EntityDataSerializers.BOOLEAN);
    /** How long one that ran into something goes round it, in ticks. */
    private static final int ROUND_TICKS = 20;

    /** Whom it fights; the server's. */
    @Nullable
    private LivingEntity foe;
    /** And beside whom. */
    @Nullable
    private ServerPlayer friend;
    private int moodTicks, roundTicks;
    private float round = 1.6F;

    public NelFriend(EntityType<? extends NelFriend> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true); // So that no soul's reiatsu weighs on it either.
        if (!level.isClientSide) {
            SoulData soul = getData(SoulAttachments.SOUL);
            SoulLogic.initialize(soul);
            SoulLogic.changeState(soul, SoulState.ARRANCAR);
            soul.setMaxReiryoku(who().reiryoku);
            soul.setReiryoku(who().reiryoku);
        }
    }

    public static AttributeSupplier.Builder createAttributes(Who who) {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, who.speed)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 60.0);
    }

    public Who who() {
        return getType() == ModEntities.PESCHE.get() ? Who.PESCHE
                : getType() == ModEntities.DONDOCHAKKA.get() ? Who.DONDOCHAKKA : Who.NEL;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOOD, (byte) 0);
        builder.define(DATA_ARMED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    /** What it is about now, on both sides. */
    public Mood mood() {
        return Mood.values()[entityData.get(DATA_MOOD)];
    }

    /** From now on it is about this; one that fell is up again by itself. */
    public void mood(Mood mood) {
        entityData.set(DATA_MOOD, (byte) mood.ordinal());
        moodTicks = mood == Mood.TRIPPED ? who().down : 0;
        if (mood == Mood.TRIPPED || mood == Mood.CAUGHT) {
            stand();
        }
    }

    // ---- How it moves ----

    /** Runs this way for a tick, over the ground: round what stands in its way, and now and then onto its face. */
    public void run(Vec3 way) {
        Vec3 flat = way.multiply(1.0, 0.0, 1.0);
        if (mood() == Mood.TRIPPED || mood() == Mood.CAUGHT || flat.lengthSqr() < 1.0E-6) {
            return;
        }
        if (mood() == Mood.WELL && onGround() && random.nextInt(who().trips) == 0) {
            mood(Mood.TRIPPED);
            return;
        }
        if (horizontalCollision && roundTicks <= 0) {
            roundTicks = ROUND_TICKS;
            round = -round;
        }
        if (--roundTicks > 0) {
            flat = flat.yRot(round);
        }
        Vec3 to = position().add(flat.normalize().scale(4.0));
        getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0);
    }

    /** Stands where it is. */
    public void stand() {
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
        setZza(0.0F);
    }

    /** Stands, and looks at this one. */
    public void face(Entity whom) {
        stand();
        if (mood() != Mood.TRIPPED) {
            getLookControl().setLookAt(whom, 30.0F, 30.0F);
            yBodyRot = yHeadRot;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (moodTicks > 0 && --moodTicks == 0) {
            mood(Mood.WELL);
        }
        shows();
    }

    /** Tears, drool, and the sand it throws up as it runs, for those who see spirits. */
    private void shows() {
        if (!(level() instanceof ServerLevel server) || tickCount % 3 != 0) {
            return;
        }
        if (mood() == Mood.CRIES || mood() == Mood.DROOLS) {
            Vec3 look = Vec3.directionFromRotation(0.0F, yHeadRot).scale(getBbWidth() * 0.6);
            SpiritSenses.particles(server, ParticleTypes.SPLASH, getX() + look.x, getEyeY(), getZ() + look.z, 3, 0.1, 0.05, 0.1, 0.1);
        } else if (onGround() && walkAnimation.speed() > 0.6F && !getBlockStateOn().isAir()) {
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1,
                    getZ(), 3, getBbWidth() * 0.4, 0.05, getBbWidth() * 0.4, 0.1);
        }
    }

    /** Every sound, footsteps included, goes only to those who can hear spirits. Nothing is played on the client. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (!isSilent() && !level().isClientSide) {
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

    // ---- What it does to a foe of Nel's friend ----

    /** From now on it fights this one beside this soul, its weapon out, or nobody. */
    public void fight(@Nullable LivingEntity whom, ServerPlayer beside) {
        foe = whom;
        friend = beside;
        entityData.set(DATA_ARMED, whom != null);
    }

    @Nullable
    public LivingEntity foe() {
        return foe;
    }

    public boolean isArmed() {
        return entityData.get(DATA_ARMED);
    }

    /** Whether its Cero may strike this one: its foe, and whatever else is after its friend and fair to fight. */
    boolean mayStrike(LivingEntity target) {
        return foe != null && target.isAlive() && (target == foe || friend != null && target instanceof Mob mob
                && mob.getTarget() == friend && NelCompany.fair(friend, mob));
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return getEyePosition(partialTick).add(getViewVector(partialTick).scale(getBbWidth() * 0.5 + 0.5));
    }

    @Nullable
    @Override
    public Vec3 ceroAim() {
        Vec3 way = foe == null || !foe.isAlive() ? Vec3.ZERO : foe.getBoundingBox().getCenter().subtract(ceroMuzzle(1.0F));
        return way.lengthSqr() < 1.0E-4 ? null : way.normalize();
    }

    @Override
    public boolean keepsCharging() {
        return mood() == Mood.WELL && foe != null && foe.isAlive() && foe.level() == level();
    }

    @Override
    public void onCeroFired(CeroBeam.Shot shot) {
    }

    @Override
    public void onCeroCancelled() {
    }

    // ---- What a soul does to it ----

    /** Says this line of its own, {@code message.bleach.<who>.<line>}, in chat to these souls, under its name. */
    public void say(Iterable<ServerPlayer> souls, String line, Object... args) {
        Component said = Component.translatable("chat.type.text", getDisplayName(),
                Component.translatable("message.bleach." + who().id() + "." + line, args));
        souls.forEach(soul -> soul.sendSystemMessage(said));
    }

    /** Laughs, or bawls. */
    public void cry(boolean sad) {
        playSound((sad ? ModSounds.NEL_CRIES : ModSounds.NEL_LAUGHS).get(), 1.0F, who().pitch * (0.95F + random.nextFloat() * 0.1F));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !SoulLogic.seesSpirits(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer soul) {
            EndlessTag.asked(soul, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A soul's own blow does no more than touch it, or make it cry. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer soul) {
            EndlessTag.struck(soul, this, true);
        }
        return attacker instanceof Player;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() instanceof ServerPlayer soul && !level().isClientSide) {
            EndlessTag.struck(soul, this, false);
        }
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.NEL_CRIES.get();
    }

    @Override
    public float getVoicePitch() {
        return who().pitch;
    }

    @Override
    protected int getBaseExperienceReward() {
        return 0;
    }
}
