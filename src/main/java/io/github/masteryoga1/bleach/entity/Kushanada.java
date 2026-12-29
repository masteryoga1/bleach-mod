package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.HellDwellers;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A Kushanāda, a warden of Hell: a giant of bone on four legs that devours sinners and hunts whoever does not belong
 * there. It strides straight at its prey, too big to find a path; what it cannot walk to it goes down into the ground for,
 * and comes up by ({@link Act#DIVE}, {@link Act#RISE}). Its two arts are told before they come: a foot brought down
 * ({@link Act#STOMP}) and its jaws ({@link Act#BITE}), which swallow any sinner whole. Each quarter of its health lost
 * brings it to its knees, its skull within a blade's reach ({@link Act#KNEEL}).
 */
public class Kushanada extends HellBeing {
    /** What it does now: how long it takes, and at which tick of it the blow falls. */
    public enum Act {
        NONE(0, 0), RISE(40, 0), DIVE(30, 0), STOMP(36, 24), BITE(32, 20), KNEEL(70, 0);

        public final int ticks, strikes;

        Act(int ticks, int strikes) {
            this.ticks = ticks;
            this.strikes = strikes;
        }
    }

    public static final float WIDTH = 3.2F, HEIGHT = 9.5F, EYE_HEIGHT = 8.4F;
    static final double HEALTH = 360.0, BLOW = 18.0;
    private static final float REIRYOKU = 2500.0F;
    /** How far from its middle its foot shakes the ground, and how high over the ground is out of it. */
    public static final double STOMP_REACH = 6.0;
    static final double STOMP_HEIGHT = 1.0;
    /** How far from its middle its jaws come down, and half the angle they catch in. */
    public static final double BITE_REACH = 7.5;
    private static final double BITE_COS = Math.cos(Math.toRadians(32.0));
    private static final float BITE_SHARE = 1.25F;
    /** Ticks before its jaws come down in which it turns no more. */
    private static final int LOCKED_TICKS = 7;
    /** What a sinner swallowed gives it back, of its full health. */
    private static final float MEAL = 0.1F;
    /** The part of its health that brings it to its knees when lost, and how much harder it is struck there. */
    private static final float KNEEL_SHARE = 0.25F, KNEELING_HARM = 1.5F;
    /** Ticks from one art to the next, and from one dive to the next. */
    private static final int ART_REST = 26, DIVE_REST = 160;
    /** How far under its feet and over them its jaws reach. */
    private static final double BITE_UNDER = 4.0, BITE_OVER = 8.0;
    /** Further than this from its prey it dives, as for one its jaws could not reach; it comes up so far from it. */
    private static final double FAR = 26.0, UP_NEAREST = 10.0, UP_FURTHEST = 16.0;

    private static final EntityDataAccessor<Byte> DATA_ACT = SynchedEntityData.defineId(Kushanada.class, EntityDataSerializers.BYTE);
    /** The world's time its act began, on both sides. */
    private static final EntityDataAccessor<Long> DATA_ACT_AT = SynchedEntityData.defineId(Kushanada.class, EntityDataSerializers.LONG);

    private final Part[] parts;
    private final BossBar bar = new BossBar(this, "entity.bleach.kushanada", BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS);
    private long artAt, diveAt;
    /** The health lost since it last knelt. */
    private float wounds;
    /** Whom its jaws are after, and the way they come down, flat. */
    @Nullable
    private LivingEntity morsel;
    private Vec3 way = Vec3.ZERO;

    public Kushanada(EntityType<? extends Kushanada> type, Level level) {
        super(type, level);
        parts = new Part[] {new Part(this, WIDTH, 4.6F), new Part(this, 2.4F, 2.4F)};
        // Ids for itself and both parts, as the Ender Dragon takes them: the client gives the parts theirs the same way.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BLOW)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 2.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 40.0)
                .add(Attributes.FOLLOW_RANGE, 56.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, (byte) 0);
        builder.define(DATA_ACT_AT, 0L);
    }

    @Override
    protected void setUp() {
        ensoul(REIRYOKU);
        weigh();
        setHealth(getMaxHealth());
    }

    /** Its health and its blow, as the server has them now. */
    private void weigh() {
        setBase(Attributes.MAX_HEALTH, HEALTH * BleachConfig.get(BleachConfig.KUSHANADA_HEALTH));
        setBase(Attributes.ATTACK_DAMAGE, BLOW * BleachConfig.get(BleachConfig.KUSHANADA_DAMAGE));
    }

    /** However it comes, it comes up out of the ground. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group) {
        begin(Act.RISE);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        float share = getHealth() / getMaxHealth();
        weigh();
        setHealth(share * getMaxHealth());
    }

    @Override
    public int experience() {
        return 150;
    }

    @Override
    public int toll() {
        return 5;
    }

    @Override
    public String milestone() {
        return Milestones.KUSHANADA;
    }

    // ---- What it does now ----

    public Act act() {
        return Act.values()[Mth.clamp(entityData.get(DATA_ACT), 0, Act.values().length - 1)];
    }

    /** Ticks since its act began. Both sides. */
    public long actAge() {
        return level().getGameTime() - entityData.get(DATA_ACT_AT);
    }

    /** How much of it is still in the ground, from 0 to 1, as it rises or dives. */
    public float sunk(float partialTick) {
        float done = Mth.clamp((actAge() + partialTick) / Math.max(1, act().ticks), 0.0F, 1.0F);
        return switch (act()) {
            case RISE -> (1.0F - done) * (1.0F - done);
            case DIVE -> done * done;
            default -> 0.0F;
        };
    }

    /** Begins this act now. Server side. */
    public void begin(Act act) {
        entityData.set(DATA_ACT, (byte) act.ordinal());
        entityData.set(DATA_ACT_AT, level().getGameTime());
        getNavigation().stop();
        switch (act) {
            case RISE, DIVE -> playSound(ModSounds.KUSHANADA_RISE.get(), 3.0F, 1.0F);
            case STOMP, BITE -> playSound(ModSounds.KUSHANADA_WINDS.get(), 2.0F, act == Act.BITE ? 1.2F : 1.0F);
            case KNEEL -> playSound(ModSounds.KUSHANADA_STOMP.get(), 2.0F, 0.7F);
            default -> { }
        }
    }

    private boolean buried() {
        return act() == Act.RISE || act() == Act.DIVE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Stride());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false,
                other -> other instanceof Player || other instanceof Togabito));
    }

    /** It hunts any but its own kind. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof Kushanada) && super.canAttack(target);
    }

    /** Whether its arts strike this creature: a player, a sinner, or whoever it is after. */
    private boolean strikes(LivingEntity other) {
        return other != this && other.isAlive() && (other instanceof Player || other instanceof Togabito || other == getTarget())
                && canAttack(other);
    }

    @Override
    public void tick() {
        super.tick();
        Part body = parts[0], head = parts[1];
        double low = act() == Act.KNEEL ? 3.0 : 0.0, up = -getBbHeight() * sunk(0.0F);
        body.placeAt(getX(), getY() + 3.0 - low * 0.5 + up, getZ());
        Vec3 fore = Vec3.directionFromRotation(0.0F, yBodyRot).scale(2.8);
        head.placeAt(getX() + fore.x, getY() + 7.1 - low + up, getZ() + fore.z);
        if (!level().isClientSide()) {
            bar.tick();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        Act act = act();
        long age = actAge(), now = server.getGameTime();
        if (act == Act.NONE) {
            choose(now);
            return;
        }
        if (act.strikes > 0 && age < act.strikes && BakudoEffect.bound(this)) {
            begin(Act.NONE);
            return;
        }
        if (buried() && age % 3 == 0) {
            crumble(server, 24, WIDTH * 0.5);
        }
        if (act == Act.BITE && age < act.strikes) {
            if (age < act.strikes - LOCKED_TICKS && morsel != null) {
                aim(morsel);
            }
            face();
        }
        if (act.strikes > 0 && age == act.strikes) {
            if (act == Act.STOMP) {
                stomp();
            } else {
                bite(way);
            }
        }
        if (age >= act.ticks) {
            if (act == Act.DIVE) {
                comeUp(server);
                begin(Act.RISE);
            } else {
                begin(Act.NONE);
                artAt = now + (act == Act.KNEEL ? 5 : ART_REST);
            }
        }
    }

    /** Its next art, if one is ready and anyone stands near enough: sinners first, who are its due. */
    private void choose(long now) {
        if (now < artAt || BakudoEffect.bound(this) || !onGround()) {
            return;
        }
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BITE_REACH),
                other -> strikes(other) && flat(other).length() <= BITE_REACH - 0.8 && level(other) && hasLineOfSight(other));
        if (near.isEmpty()) {
            return;
        }
        morsel = near.stream().filter(Togabito.class::isInstance).findFirst()
                .orElse(getTarget() != null && near.contains(getTarget()) ? getTarget() : near.get(0));
        long underfoot = near.stream().filter(other -> flat(other).length() <= STOMP_REACH - 1.5
                && Math.abs(other.getY() - getY()) <= STOMP_HEIGHT).count();
        boolean stomps = underfoot > 0 && !(morsel instanceof Togabito) && (underfoot > 1 || random.nextFloat() < 0.5F);
        aim(morsel);
        begin(stomps ? Act.STOMP : Act.BITE);
    }

    /** Whether its jaws reach as low or as high as this one stands. */
    private boolean level(Entity other) {
        double up = other.getY() - getY();
        return up >= -BITE_UNDER && up <= BITE_OVER;
    }

    private Vec3 flat(Entity other) {
        return other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
    }

    private void aim(LivingEntity at) {
        Vec3 to = flat(at);
        way = to.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : to.normalize();
    }

    private void face() {
        float yaw = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 15.0F);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /**
     * Its foot comes down: whoever it strikes at is struck and thrown up and back within {@link #STOMP_REACH} of its middle
     * with their feet near its own height, so that a jump at the right time clears it. Returns how many it struck.
     */
    public int stomp() {
        if (level() instanceof ServerLevel server) {
            crumble(server, 60, STOMP_REACH * 0.6);
        }
        playSound(ModSounds.KUSHANADA_STOMP.get(), 3.0F, 1.0F);
        int struck = 0;
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STOMP_REACH, 1.0, STOMP_REACH),
                this::strikes)) {
            Vec3 away = flat(foe);
            if (away.length() - foe.getBbWidth() * 0.5 <= STOMP_REACH && Math.abs(foe.getY() - getY()) <= STOMP_HEIGHT
                    && foe.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                foe.knockback(1.1, -away.x, -away.z);
                foe.push(0.0, 0.3, 0.0);
                foe.hurtMarked = true;
                struck++;
            }
        }
        return struck;
    }

    /**
     * Its jaws come down this way, a flat unit vector, on whoever there it sees: sinners are swallowed whole, which heals it, and anyone else it
     * strikes at is struck hard and thrown on. Returns how many it caught.
     */
    public int bite(Vec3 way) {
        playSound(ModSounds.KUSHANADA_BITE.get(), 2.0F, 1.0F);
        int caught = 0;
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BITE_REACH, BITE_UNDER, BITE_REACH),
                this::strikes)) {
            Vec3 to = flat(foe);
            double far = to.length();
            if (far - foe.getBbWidth() * 0.5 > BITE_REACH || far > 0.5 && to.scale(1.0 / far).dot(way) < BITE_COS
                    || !level(foe) || !hasLineOfSight(foe)) {
                continue;
            }
            if (foe instanceof Togabito sinner) {
                sinner.hurt(damageSources().mobAttack(this), Float.MAX_VALUE);
                if (!sinner.isAlive()) {
                    if (level() instanceof ServerLevel server) {
                        SpiritSenses.particles(server, ParticleTypes.SQUID_INK, foe.getX(), foe.getY(0.5), foe.getZ(), 20,
                                0.4, 0.5, 0.4, 0.05);
                    }
                    sinner.discard();
                    heal(getMaxHealth() * MEAL);
                    caught++;
                }
            } else if (foe.hurt(damageSources().mobAttack(this),
                    (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * BITE_SHARE)) {
                foe.knockback(1.4, -way.x, -way.z);
                foe.hurtMarked = true;
                caught++;
            }
        }
        return caught;
    }

    /** Moves it, deep in the ground, under a place near its prey that will hold it; it comes up where it went with none. */
    private void comeUp(ServerLevel server) {
        LivingEntity prey = getTarget();
        BlockPos spot = prey == null ? null
                : HellDwellers.spot(server, random, prey.position(), UP_NEAREST, UP_FURTHEST, getType(), 0.0);
        if (spot != null) {
            teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            aim(prey);
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        diveAt = server.getGameTime() + DIVE_REST;
    }

    /** The ground it stands on breaks up about it, which only the aware see. */
    private void crumble(ServerLevel server, int count, double spread) {
        BlockState ground = getBlockStateOn();
        if (!ground.isAir()) {
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.3, getZ(),
                    count, spread, 0.3, spread, 0.3);
        }
    }

    // ---- What strikes it ----

    /** In the ground nothing reaches it but what reaches anything; nor do walls smother it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypes.IN_WALL)
                || buried() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** Struck harder on its knees, and brought to them by each {@link #KNEEL_SHARE} of its health it loses. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean hurt = super.hurt(source, act() == Act.KNEEL ? amount * KNEELING_HARM : amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            wounds += Math.max(0.0F, before - getHealth());
            if (wounds >= getMaxHealth() * KNEEL_SHARE && act() != Act.KNEEL && !buried()) {
                wounds = 0.0F;
                begin(Act.KNEEL);
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            entityData.set(DATA_ACT, (byte) 0);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** Its hit boxes: the body above its legs, and the skull. */
    public static final class Part extends GiantPart<Kushanada> {
        Part(Kushanada parent, float width, float height) {
            super(parent, width, height);
        }
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        // Null while the entity is being made; the constructor sets the ids again once the parts exist.
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) {
                parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    /** Its head, arms and tail stick out of its box. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.0, 1.0, 4.0);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    /** Straight at its prey, or down into the ground for one too far, too high, or behind what it cannot pass. */
    private final class Stride extends Goal {
        /** Where it was when it was last looked at, and the ticks until it is again. */
        private Vec3 from = Vec3.ZERO;
        private int look;

        private Stride() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return act() == Act.NONE && getTarget() != null && getTarget().isAlive() && !BakudoEffect.bound(Kushanada.this);
        }

        @Override
        public void start() {
            from = position();
            look = 40;
        }

        @Override
        public void tick() {
            LivingEntity prey = getTarget();
            // An art or its knees may have begun since this was last asked whether it goes on.
            if (prey == null || act() != Act.NONE) {
                return;
            }
            getLookControl().setLookAt(prey, 20.0F, 30.0F);
            double far = flat(prey).length();
            // One near but hidden from it, as under a small roof, is one it cannot reach.
            boolean there = far <= STOMP_REACH - 2.0 && hasLineOfSight(prey);
            if (!there) {
                // Set again every tick: the move control stops after one tick without a new aim.
                getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), 1.0);
            }
            if (--look <= 0) {
                boolean stuck = !there && position().distanceTo(from) < 1.5;
                if ((stuck || far > FAR || far < BITE_REACH * 2.0 && !level(prey)) && level().getGameTime() >= diveAt
                        && !BakudoEffect.held(Kushanada.this)) {
                    begin(Act.DIVE);
                }
                from = position();
                look = 40;
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    // ---- What is heard ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.KUSHANADA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.KUSHANADA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.KUSHANADA_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected float nextStep() {
        return moveDist + 2.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.KUSHANADA_STEP.get(), 1.5F, 1.0F);
    }
}
