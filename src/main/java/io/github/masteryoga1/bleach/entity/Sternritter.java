package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * One of the Sternritter, the star cross knights, the best of the Wandenreich, each with a letter of its own from the
 * emperor. It fights by its letter's arts ({@link Art}), one at a time, each told by its body before it comes and aimed
 * no more in the last {@link #LOCK_TICKS} of the telling; keeps the distance it likes, by Hirenkyaku too; and at half its
 * health, once, puts on its Vollständig ({@link #RELEASE}), wings and halo, after which its arts come faster and harder.
 */
public abstract class Sternritter extends WandenreichQuincy {
    /** How its body tells an art. */
    public enum Pose { POINT, SWING, GROUND, SPREAD, LIFT }

    /**
     * An art: the ticks it is told for, how often it strikes after that and every how many ticks, the ticks it stands
     * there when done, and those until its next.
     */
    public record Art(String name, Pose pose, int tell, int times, int every, int after, int rest) {
        public Art(String name, Pose pose, int tell, int after, int rest) {
            this(name, pose, tell, 1, 1, after, rest);
        }

        public int ticks() {
            return tell + (times - 1) * every + after;
        }
    }

    /** Its Vollständig coming over it: nothing harms it meanwhile. */
    public static final Art RELEASE = new Art("vollstandig", Pose.SPREAD, 30, 20, 10);
    /** The ticks before a first strike in which it aims no more. */
    public static final int LOCK_TICKS = 6;
    private static final float RELEASE_AT = 0.5F;
    /** In its Vollständig: what its rests shrink to, and its harm grows to. */
    private static final double RELEASED_REST = 0.65, RELEASED_BLOW = 1.2;
    protected static final int FLAG_RELEASED = 2;
    private static final int TIER = 5, EXPERIENCE = 120;
    /** Between one step of Hirenkyaku and the next; further off than this it steps up. */
    private static final int STEP_REST = 60;
    private static final double STEP_FAR = 16.0, STEP_MOST = 12.0, STEP_LEAST = 2.5;
    /** Ticks with no foe after which it mends, and how much of itself each second. */
    private static final int MENDS_AFTER = 300;
    private static final float MENDS = 0.02F;

    /** Its art now, by its place in {@link #arts}, from 1; 0 for none; and the world's time it began. */
    private static final EntityDataAccessor<Byte> DATA_ART = SynchedEntityData.defineId(Sternritter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> DATA_ART_AT = SynchedEntityData.defineId(Sternritter.class, EntityDataSerializers.LONG);

    private final BossBar bar = new BossBar(this, nameKey(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    protected long artAt;
    private int idle;
    /** The way its art goes: a unit vector from its chest to its foe's middle, as it last aimed. */
    protected Vec3 way = new Vec3(0.0, 0.0, 1.0);

    protected Sternritter(EntityType<? extends Sternritter> type, Level level) {
        super(type, level);
        xpReward = EXPERIENCE;
    }

    // ---- What each is ----

    /** Its health and its blow before the config, its reiryoku. */
    protected abstract double health();

    protected abstract double blow();

    protected abstract float reiryoku();

    /** All its arts, {@link #RELEASE} first; the same list always. */
    public abstract List<Art> arts();

    /** Its next art for this foe so far away in sight, or null for none now. */
    @Nullable
    protected abstract Art choose(LivingEntity foe, double far);

    /** This art strikes, for the {@code beat}th time from 0. */
    protected abstract void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe);

    /** Each tick an art is told, for what is seen of it. */
    protected void tell(ServerLevel level, Art art, int age) {
    }

    /** The distances it likes to fight between. */
    protected abstract double near();

    protected abstract double far();

    /** What rises off it in its Vollständig. */
    protected abstract ParticleOptions aura();

    private String nameKey() {
        return getType().getDescriptionId();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 60.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ART, (byte) 0);
        builder.define(DATA_ART_AT, 0L);
    }

    @Override
    protected void setUp() {
        ensoul(TIER, reiryoku());
        weigh();
        setHealth(getMaxHealth());
        equip(EquipmentSlot.CHEST, new ItemStack(ModItems.WANDENREICH_COAT.get()));
        equip(EquipmentSlot.LEGS, new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
        equip(EquipmentSlot.FEET, new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
    }

    private void weigh() {
        setBase(Attributes.MAX_HEALTH, health() * BleachConfig.get(BleachConfig.STERNRITTER_HEALTH));
        setBase(Attributes.ATTACK_DAMAGE, blow() * BleachConfig.get(BleachConfig.STERNRITTER_DAMAGE));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group) {
        setUp();
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    // ---- Its arts ----

    /** Its art now, or null. Both sides. */
    @Nullable
    public Art art() {
        int index = entityData.get(DATA_ART) - 1;
        return index >= 0 && index < arts().size() ? arts().get(index) : null;
    }

    /** Ticks since it began. Both sides. */
    public long artAge() {
        return level().getGameTime() - entityData.get(DATA_ART_AT);
    }

    /** Begins this art now, whatever it did, aimed at its foe; null for none. Server side. */
    public void begin(@Nullable Art art) {
        entityData.set(DATA_ART, (byte) (art == null ? 0 : arts().indexOf(art) + 1));
        entityData.set(DATA_ART_AT, level().getGameTime());
        getNavigation().stop();
        if (art != null) {
            aim(getTarget());
            playSound(art == RELEASE ? ModSounds.STERNRITTER_RELEASE.get() : ModSounds.STERNRITTER_WINDS.get(), 2.0F, 1.0F);
        }
    }

    /** Whether it has put on its Vollständig. Both sides. */
    public boolean released() {
        return flag(FLAG_RELEASED);
    }

    /** Puts it on, or takes it off, at once. Server side. */
    public void setReleased(boolean released) {
        setFlag(FLAG_RELEASED, released);
        bar.restyle(released ? nameKey() + ".vollstandig" : nameKey(),
                released ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    }

    private void aim(@Nullable LivingEntity foe) {
        if (foe != null) {
            Vec3 to = foe.getBoundingBox().getCenter().subtract(chest());
            if (to.lengthSqr() > 1.0E-4) {
                way = to.normalize();
            }
        }
    }

    protected final Vec3 chest() {
        return position().add(0.0, getBbHeight() * 0.72, 0.0);
    }

    /** Its hand held out the way it aims. */
    protected final Vec3 hand() {
        return chest().add(way.scale(0.8));
    }

    /** This much of its blow, as this art deals it now. */
    protected final float harm(double share) {
        return (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * share * (released() ? RELEASED_BLOW : 1.0));
    }

    protected final DamageSource source(ResourceKey<DamageType> type) {
        return new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), this);
    }

    /** The world's time its next art may come, an art done, as its rest asks. */
    private long rested(Art art) {
        return level().getGameTime() + Math.round(art.rest * (released() ? RELEASED_REST : 1.0));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            bar.tick();
        } else if (released() && isAlive() && random.nextInt(3) == 0) {
            level().addParticle(aura(), getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0.0, 0.05, 0.0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        LivingEntity foe = getTarget() != null && getTarget().isAlive() ? getTarget() : null;
        Art art = art();
        if (art != null) {
            carryOn(server, art, (int) artAge(), foe);
            return;
        }
        if (!released() && getHealth() <= getMaxHealth() * RELEASE_AT) {
            begin(RELEASE);
            return;
        }
        if (foe == null) {
            if (++idle >= MENDS_AFTER && idle % 20 == 0) {
                heal(getMaxHealth() * MENDS);
            }
            return;
        }
        idle = 0;
        double far = distanceTo(foe);
        if (!hasLineOfSight(foe) || BakudoEffect.bound(this)) {
            return;
        }
        if (server.getGameTime() >= artAt) {
            Art next = choose(foe, far);
            if (next != null) {
                begin(next);
                return;
            }
        }
        stepAbout(foe);
    }

    private void carryOn(ServerLevel server, Art art, int age, @Nullable LivingEntity foe) {
        if (art != RELEASE && age < art.tell && BakudoEffect.bound(this)) {
            begin(null);
            artAt = rested(art);
            return;
        }
        int struck = age - art.tell;
        // Aimed until shortly before its first strike, and again between strikes far enough apart to step out of.
        if (struck < -LOCK_TICKS || struck > 0 && art.every > LOCK_TICKS && struck % art.every < art.every - LOCK_TICKS) {
            aim(foe);
        }
        face();
        if (struck < 0) {
            tell(server, art, age);
        } else if (struck % art.every == 0 && struck / art.every < art.times) {
            if (art == RELEASE) {
                release(server);
            } else {
                strike(server, art, struck / art.every, foe);
            }
        }
        if (age >= art.ticks() && art() == art) {
            begin(null);
            artAt = rested(art);
        }
    }

    /** Its Vollständig is on: a pillar of light, and whoever stands close is thrown back. */
    private void release(ServerLevel server) {
        setReleased(true);
        BluePillar.raise(server, position(), BluePillar.GREAT, List.of());
        for (LivingEntity near : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0),
                near -> near != this && canAttack(near))) {
            near.knockback(1.4, getX() - near.getX(), getZ() - near.getZ());
            near.hurtMarked = true;
        }
    }

    private void face() {
        float yaw = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 20.0F);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** A step of Hirenkyaku up to a foe far off, or away from one too close. Returns whether it stepped. */
    private boolean stepAbout(LivingEntity foe) {
        Vec3 to = foe.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = to.length();
        if (far > Math.max(STEP_FAR, far())) {
            return step(to, Math.min(STEP_MOST, far - far() + 1.0), STEP_LEAST, STEP_REST);
        }
        // Aside as much as away, to either hand, so that a wall behind it is no trap.
        return far < near() && step(to.scale(-1.0).yRot((random.nextBoolean() ? 1.0F : -1.0F) * (0.5F + random.nextFloat())),
                near() + 4.0, STEP_LEAST, STEP_REST);
    }

    // ---- How it carries itself ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Keep());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, WandenreichQuincy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Hollow.class, true));
    }

    /** Between the distances it likes, circling; still while an art lasts. */
    private final class Keep extends Goal {
        private int turn = 1, look;

        private Keep() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity foe = getTarget();
            if (foe == null || art() != null || BakudoEffect.bound(Sternritter.this)) {
                return;
            }
            getLookControl().setLookAt(foe, 30.0F, 30.0F);
            double far = distanceTo(foe);
            if (far > far() || !hasLineOfSight(foe)) {
                if (--look <= 0 || getNavigation().isDone()) {
                    look = 10;
                    getNavigation().moveTo(foe, 1.1);
                }
                return;
            }
            getNavigation().stop();
            if (--look <= 0) {
                look = 30 + random.nextInt(30);
                turn = -turn;
            }
            getMoveControl().strafe(far < near() ? -0.6F : 0.0F, 0.45F * turn);
        }
    }

    // ---- What strikes it ----

    /** Nothing harms it while its Vollständig comes over it, but what harms anything. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || art() == RELEASE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            entityData.set(DATA_ART, (byte) 0);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    // ---- Its bow, which it leaves to its soldiers ----

    @Override
    public int shotInterval() {
        return 20;
    }

    @Override
    public float minRange() {
        return (float) near();
    }

    @Override
    public float maxRange() {
        return (float) far();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        QuincyArcher.loose(this, target, harm(0.5), 1.0F);
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Released", released());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        float share = getHealth() / getMaxHealth();
        weigh();
        setHealth(share * getMaxHealth());
        if (tag.getBoolean("Released")) {
            setReleased(true);
        }
    }

    // ---- What is heard ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STERNRITTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STERNRITTER_DEATH.get();
    }

    protected final void puff(ServerLevel level, ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(what, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** A line of this from one place to the next, one each {@code gap} blocks. */
    protected final void line(ServerLevel level, ParticleOptions what, Vec3 from, Vec3 to, double gap) {
        double length = from.distanceTo(to);
        for (double at = 0.0; at < length; at += gap) {
            Vec3 spot = from.lerp(to, at / length);
            level.sendParticles(what, spot.x, spot.y, spot.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    protected final ParticleOptions spark() {
        return ParticleTypes.END_ROD;
    }
}
