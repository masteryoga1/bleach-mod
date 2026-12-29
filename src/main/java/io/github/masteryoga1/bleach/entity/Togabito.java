package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A Togabito, a sinner chained in Hell for good, who goes for any player that comes there. There are three kinds: a
 * wretch, quick and all claws; a lasher, which swings the chain of its wrist and drags in whoever it catches; and a brute,
 * half as large again, whose two fists shake the ground. All flee a warden that comes near. The arts of the last two are told before they come ({@link Art}).
 */
public class Togabito extends HellBeing {
    /** What one is: its health, blow, speed, armour, footing, size, reiryoku, and the experience it leaves. */
    public enum Kind {
        WRETCH(45.0, 8.0, 0.35, 0.0, 0.0, 1.0, 150.0F, 12),
        LASHER(60.0, 8.0, 0.27, 4.0, 0.2, 1.0, 250.0F, 18),
        BRUTE(130.0, 14.0, 0.24, 8.0, 0.8, 1.5, 500.0F, 35);

        final double health, blow, speed, armour, footing, size;
        final float reiryoku;
        final int experience;

        Kind(double health, double blow, double speed, double armour, double footing, double size, float reiryoku,
             int experience) {
            this.health = health;
            this.blow = blow;
            this.speed = speed;
            this.armour = armour;
            this.footing = footing;
            this.size = size;
            this.reiryoku = reiryoku;
            this.experience = experience;
        }

        /** Its name in a save, a summons and a texture's file. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** One in two is a wretch, one in three a lasher, and the last one in six a brute. */
        static Kind roll(RandomSource random) {
            int roll = random.nextInt(6);
            return roll < 3 ? WRETCH : roll < 5 ? LASHER : BRUTE;
        }
    }

    /** How long a lasher's chain is told, how far it reaches, and how near a foe is too near for it. */
    public static final int LASH_TICKS = 16;
    public static final double LASH_REACH = 8.0;
    static final double LASH_LEAST = 2.5;
    /** Half the angle in which a chain swung one way still catches: a step aside is enough at any distance. */
    private static final double LASH_COS = Math.cos(Math.toRadians(12.0));
    /** How hard it drags one it caught, in blocks a tick for each block between them. */
    private static final double DRAG = 0.17;
    /** How long a brute's fists are told, how far their shock goes, how high over the ground it is out of, and its share. */
    public static final int SLAM_TICKS = 24;
    public static final double SLAM_REACH = 4.0;
    static final double SLAM_HEIGHT = 1.0;
    private static final float SLAM_SHARE = 1.25F;
    /** Ticks before a lash or a slam in which it turns no more: the time to step out of it. */
    private static final int LOCKED_TICKS = 6;
    /** Ticks from one art to the next. */
    private static final int LASH_REST = 90, SLAM_REST = 110;
    /** How long a chain swung out is seen. */
    private static final int LASH_SHOWN = 8;
    private static final Vector3f NO_LASH = new Vector3f();

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(Togabito.class, EntityDataSerializers.BYTE);
    /** Whether it winds up to its art now. */
    private static final EntityDataAccessor<Boolean> DATA_WINDS =
            SynchedEntityData.defineId(Togabito.class, EntityDataSerializers.BOOLEAN);
    /** Where the end of its chain is, from its feet; nowhere while it swings none. */
    private static final EntityDataAccessor<Vector3f> DATA_LASH =
            SynchedEntityData.defineId(Togabito.class, EntityDataSerializers.VECTOR3);

    private long artAt;
    private int lashShown;
    /** Whom the chain that is out has caught, whom its end stays with. */
    @Nullable
    private LivingEntity caught;

    public Togabito(EntityType<? extends Togabito> type, Level level) {
        super(type, level);
    }

    /** A wretch's, until {@link #setUp} gives each kind its own. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, Kind.WRETCH.health)
                .add(Attributes.ATTACK_DAMAGE, Kind.WRETCH.blow)
                .add(Attributes.MOVEMENT_SPEED, Kind.WRETCH.speed)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_WINDS, false);
        builder.define(DATA_LASH, NO_LASH);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(DATA_KIND), 0, Kind.values().length - 1)];
    }

    /** Makes it of this kind, at full health. Server side. */
    public void become(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
        ensoul(kind.reiryoku);
        weigh(kind);
        setBase(Attributes.MOVEMENT_SPEED, kind.speed);
        setBase(Attributes.ARMOR, kind.armour);
        setBase(Attributes.KNOCKBACK_RESISTANCE, kind.footing);
        setBase(Attributes.SCALE, kind.size);
        setHealth(getMaxHealth());
    }

    /** Its health and its blow, as the server has them now. */
    private void weigh(Kind kind) {
        setBase(Attributes.MAX_HEALTH, kind.health * BleachConfig.get(BleachConfig.TOGABITO_HEALTH));
        setBase(Attributes.ATTACK_DAMAGE, kind.blow * BleachConfig.get(BleachConfig.TOGABITO_DAMAGE));
    }

    @Override
    protected void setUp() {
        become(kind());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group) {
        become(Kind.roll(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public int experience() {
        return kind().experience;
    }

    @Override
    public String milestone() {
        return Milestones.TOGABITO;
    }

    @Override
    public int toll() {
        return kind() == Kind.BRUTE ? 2 : 1;
    }

    /** Whether it winds up to its art. Both sides. */
    public boolean winds() {
        return entityData.get(DATA_WINDS);
    }

    /** Where the end of the chain it swings is, from its feet, or null with none out. Both sides. */
    @Nullable
    public Vec3 lash() {
        Vector3f end = entityData.get(DATA_LASH);
        return end.lengthSquared() < 1.0E-4F ? null : new Vec3(end);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeWarden(this));
        goalSelector.addGoal(1, new Art());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Togabito.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** It never turns on another that Hell keeps, sinner or warden. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof HellBeing) && super.canAttack(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && lashShown > 0) {
            if (--lashShown == 0) {
                caught = null;
                entityData.set(DATA_LASH, NO_LASH);
            } else if (caught != null && caught.isAlive() && caught.level() == level()) {
                entityData.set(DATA_LASH, caught.getBoundingBox().getCenter().subtract(position()).toVector3f());
            }
        }
    }

    /** Its goals stop with its life, so its art is let go here. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            entityData.set(DATA_WINDS, false);
        }
    }

    /**
     * Swings its chain this way, a unit vector from its eyes: the foe it is after is struck and dragged to it if the way
     * leads to them, within reach and in its sight, and else it strikes nothing. Returns whether it caught them.
     */
    public boolean lash(Vec3 way) {
        LivingEntity foe = getTarget();
        Vec3 hand = getEyePosition();
        Vec3 to = foe == null ? Vec3.ZERO : foe.getBoundingBox().getCenter().subtract(hand);
        boolean meets = foe != null && canAttack(foe) && to.length() <= LASH_REACH + 1.0 && to.normalize().dot(way) >= LASH_COS
                && hasLineOfSight(foe);
        Vec3 end = meets ? foe.getBoundingBox().getCenter() : hand.add(way.scale(LASH_REACH));
        entityData.set(DATA_LASH, end.subtract(position()).toVector3f());
        lashShown = LASH_SHOWN;
        playSound(ModSounds.TOGABITO_LASH.get(), 1.0F, 1.0F);
        caught = null;
        if (!meets || !foe.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
            return false;
        }
        caught = foe;
        double left = 1.0 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 pull = position().subtract(foe.position()).multiply(1.0, 0.0, 1.0).scale(DRAG * left);
        foe.setDeltaMovement(pull.x, 0.3 * left, pull.z);
        foe.hurtMarked = true;
        return true;
    }

    /**
     * Brings both fists down: whoever it may attack is struck and thrown up and back within {@link #SLAM_REACH} of it with
     * their feet near its own height, so that a jump at the right time clears it. Returns how many it struck.
     */
    public int slam() {
        if (!(level() instanceof ServerLevel server)) {
            return 0;
        }
        playSound(ModSounds.TOGABITO_SLAM.get(), 1.2F, 0.8F);
        BlockState ground = getBlockStateOn();
        for (int i = 0; i < 24 && !ground.isAir(); i++) {
            double angle = Math.PI * i / 12.0, out = i % 2 == 0 ? SLAM_REACH * 0.9 : SLAM_REACH * 0.5;
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, ground), getX() + Math.cos(angle) * out,
                    getY() + 0.2, getZ() + Math.sin(angle) * out, 6, 0.3, 0.1, 0.3, 0.2);
        }
        int struck = 0;
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_REACH, 1.0, SLAM_REACH),
                other -> other != this && (other == getTarget() || other instanceof Player) && canAttack(other))) {
            Vec3 away = foe.position().subtract(position());
            if (away.horizontalDistance() - foe.getBbWidth() * 0.5 > SLAM_REACH || Math.abs(away.y) > SLAM_HEIGHT) {
                continue;
            }
            if (foe.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * SLAM_SHARE)) {
                foe.knockback(0.9, -away.x, -away.z);
                foe.push(0.0, 0.25, 0.0);
                foe.hurtMarked = true;
                struck++;
            }
        }
        return struck;
    }

    /** Away from a warden within {@link #SHY} blocks, whom vanilla's own goal would not find, as a sinner never fights one. */
    private static final class FleeWarden extends AvoidEntityGoal<Kushanada> {
        private static final float SHY = 11.0F;

        private FleeWarden(Togabito sinner) {
            super(sinner, Kushanada.class, SHY, 1.1, 1.3);
        }

        @Override
        public boolean canUse() {
            toAvoid = mob.level().getEntitiesOfClass(Kushanada.class, mob.getBoundingBox().inflate(SHY),
                    warden -> warden.isAlive() && warden.distanceTo(mob) <= SHY).stream().findFirst().orElse(null);
            Vec3 away = toAvoid == null ? null : DefaultRandomPos.getPosAway(mob, 16, 7, toAvoid.position());
            if (away == null || toAvoid.distanceToSqr(away) < toAvoid.distanceToSqr(mob)) {
                return false;
            }
            path = pathNav.createPath(away.x, away.y, away.z, 0);
            return path != null;
        }
    }

    /** A lasher's chain or a brute's fists: it stands and tells it, turns no more in the last moment, and lets it go. */
    private final class Art extends Goal {
        private int ticks;
        private Vec3 way = Vec3.ZERO;

        private Art() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private int told() {
            return kind() == Kind.BRUTE ? SLAM_TICKS : LASH_TICKS;
        }

        @Override
        public boolean canUse() {
            LivingEntity foe = getTarget();
            if (kind() == Kind.WRETCH || foe == null || !foe.isAlive() || level().getGameTime() < artAt || !onGround()
                    || BakudoEffect.bound(Togabito.this) || !hasLineOfSight(foe)) {
                return false;
            }
            double far = distanceTo(foe);
            return kind() == Kind.BRUTE ? far <= SLAM_REACH - 0.5 : far >= LASH_LEAST && far <= LASH_REACH;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < told() && isAlive() && !isImmobile() && !BakudoEffect.bound(Togabito.this);
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            aim();
            entityData.set(DATA_WINDS, true);
            playSound(ModSounds.TOGABITO_WINDS.get(), 1.0F, kind() == Kind.BRUTE ? 0.7F : 1.0F);
            artAt = level().getGameTime() + (kind() == Kind.BRUTE ? SLAM_REST : LASH_REST) + random.nextInt(20);
        }

        private void aim() {
            LivingEntity foe = getTarget();
            if (foe != null) {
                way = foe.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
            }
        }

        @Override
        public void tick() {
            if (told() - ticks > LOCKED_TICKS) {
                aim();
            }
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            if (++ticks == told()) {
                entityData.set(DATA_WINDS, false);
                if (kind() == Kind.BRUTE) {
                    slam();
                } else {
                    lash(way);
                }
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_WINDS, false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }
    }

    // ---- What is heard and saved ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TOGABITO_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TOGABITO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TOGABITO_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (kind() == Kind.BRUTE ? 0.6F : kind() == Kind.LASHER ? 0.85F : 1.05F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kind().key());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Kind kind : Kind.values()) {
            if (kind.key().equals(tag.getString("Kind"))) {
                entityData.set(DATA_KIND, (byte) kind.ordinal());
                float share = getHealth() / getMaxHealth();
                weigh(kind);
                setHealth(share * getMaxHealth());
            }
        }
    }
}
