package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A bad dream that got too fat: a round ball of smoke with two eyes. It floats about one of those who are in the story adventure,
 * swells up, and bumps into it. It is beaten in so many blows and not by so much harm, so that a child with bare hands beats it as well
 * as a captain; and it never kills: whom it would, it makes dizzy. Only they see it, and it is never saved.
 */
public final class BadDream extends PathfinderMob implements StoryFoe {
    private enum Doing {
        FLOATS, SWELLS, BUMPS, RESTS, FADES
    }

    private static final EntityDataAccessor<Byte> DOING = SynchedEntityData.defineId(BadDream.class, EntityDataSerializers.BYTE);
    /** How many blows it takes, where a strong one counts for two; what a strong one is; and how soon the same hand counts again, in ticks. */
    private static final int BLOWS = 3, AGAIN = 7;
    private static final float STRONG = 10.0F;
    /** How long it swells before it bumps, how long it flies then, and how long it is out of breath after that. */
    public static final int SWELLS = 16;
    private static final int BUMPS = 14, RESTS = 30;
    /** How far off it floats, and how fast it is. */
    private static final double ROUND = 3.6, FLOATS = 0.17, BUMP = 0.5;
    /** What a bump takes of a player's whole health. */
    private static final float SHARE = 0.1F;
    private static final int FADES = 10, LOST_TICKS = 100, STRAY_TICKS = 10;

    @Nullable
    private StoryRun run;
    @Nullable
    private UUID prey;
    private int blows = BLOWS;
    private final Map<UUID, Long> struck = new HashMap<>();
    /** How long it is at what it does, and how long it floats till it swells next. */
    private int time, pause = 30;
    private Vec3 way = Vec3.ZERO;
    private boolean bumped;
    private double turn;
    private int lost;
    /** Client side: how long it is at that. */
    private int shown;

    public BadDream(EntityType<? extends BadDream> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        // Others may build where it stands: they do not see it.
        blocksBuilding = false;
        setNoGravity(true);
        turn = random.nextDouble() * Mth.TWO_PI;
        pause = 20 + random.nextInt(40);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.FOLLOW_RANGE, 48.0);
    }

    static BadDream of(ServerLevel level, StoryRun run, ServerPlayer prey) {
        BadDream dream = new BadDream(ModEntities.BAD_DREAM.get(), level);
        dream.run = run;
        dream.prey = prey.getUUID();
        dream.moveTo(dream.about(prey, 6.0 + level.random.nextDouble() * 2.0));
        dream.playSound(SoundEvents.VEX_AMBIENT, 0.6F, 0.7F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, dream.getX(), dream.getY() + 0.5, dream.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        return dream;
    }

    /** A place so far from it, where it can see it. */
    private Vec3 about(ServerPlayer one, double far) {
        Vec3 eyes = one.getEyePosition(), best = eyes.add(0.0, 1.0, 0.0);
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            Vec3 to = eyes.add(Math.cos(angle) * far, 0.3 + random.nextDouble() * 1.5, Math.sin(angle) * far);
            HitResult hit = SpiritClip.clip(level(), new ClipContext(eyes, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, one)).block();
            if (hit.getType() == HitResult.Type.MISS) {
                return to.add(0.0, -0.5, 0.0);
            }
            Vec3 there = eyes.lerp(hit.getLocation(), 0.7);
            if (there.distanceToSqr(eyes) > best.distanceToSqr(eyes)) {
                best = there.add(0.0, -0.5, 0.0);
            }
        }
        return best;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOING, (byte) 0);
    }

    private Doing doing() {
        return Doing.values()[Mth.clamp(entityData.get(DOING), 0, Doing.values().length - 1)];
    }

    private void does(Doing now) {
        entityData.set(DOING, (byte) now.ordinal());
        time = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DOING.equals(key)) {
            shown = 0;
        }
    }

    /** How swollen it is, from 0 to 1. Client side. */
    public float swollen(float partialTick) {
        return switch (doing()) {
            case SWELLS -> Mth.clamp((shown + partialTick) / SWELLS, 0.0F, 1.0F);
            case BUMPS -> 1.0F - Mth.clamp((shown + partialTick) / BUMPS, 0.0F, 1.0F) * 0.6F;
            case RESTS -> 0.4F - Mth.clamp((shown + partialTick) / 8.0F, 0.0F, 1.0F) * 0.4F;
            default -> 0.0F;
        };
    }

    /** How much of it is still there, from 1 to 0. Client side. */
    public float left(float partialTick) {
        return isFading() ? Mth.clamp(1.0F - (shown + partialTick) / FADES, 0.0F, 1.0F) : 1.0F;
    }

    /** Whether it is out of breath, and its eyes turn round. */
    public boolean isDizzy() {
        return doing() == Doing.RESTS;
    }

    @Nullable
    @Override
    public StoryRun run() {
        return run;
    }

    @Nullable
    ServerPlayer prey() {
        return prey == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(prey);
    }

    /** It goes up in smoke, beaten or not. */
    void fade() {
        if (!isFading()) {
            does(Doing.FADES);
        }
    }

    public boolean isFading() {
        return doing() == Doing.FADES;
    }

    // ---- What it does ----

    @Override
    public void tick() {
        super.tick();
        shown++;
        if (level().isClientSide) {
            if (random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.SMOKE, getRandomX(0.6), getY() + random.nextDouble() * 0.5, getRandomZ(0.6), 0.0, 0.01, 0.0);
            }
        } else if ((run == null || run.over) && tickCount > STRAY_TICKS || isFading() && time > FADES) {
            discard();
        }
    }

    @Override
    protected void customServerAiStep() {
        time++;
        if (run == null || isFading()) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        ServerPlayer one = prey();
        if (one == null || one.level() != level() || !StoryRun.free(one) || run.rests(one) || tickCount % 60 == 0) {
            // Another one, if there is one that has its hands free.
            ServerPlayer other = run.here((ServerLevel) level()).stream().filter(each -> !run.rests(each)).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            prey = other == null ? prey : other.getUUID();
            one = other;
        }
        if (one == null) {
            does(Doing.FLOATS);
            setDeltaMovement(0.0, Mth.sin(tickCount * 0.1F) * 0.02, 0.0);
            return;
        }
        getLookControl().setLookAt(one, 40.0F, 40.0F);
        setYBodyRot(Mth.approachDegrees(yBodyRot, getYHeadRot(), 20.0F));
        switch (doing()) {
            case FLOATS -> {
                turn += 0.03;
                Vec3 to = one.getEyePosition().add(Math.cos(turn) * ROUND, -0.2 + Mth.sin(tickCount * 0.08F) * 0.35, Math.sin(turn) * ROUND).subtract(position().add(0.0, 0.5, 0.0));
                setDeltaMovement(getDeltaMovement().scale(0.7).add(to.normalize().scale(Math.min(FLOATS, to.length() * 0.1) * (to.length() > 8.0 ? 1.1 : 0.4))));
                lost = distanceToSqr(one) > 64.0 || !hasLineOfSight(one) ? lost + 1 : 0;
                if (lost > LOST_TICKS) {
                    // It is stuck behind something, or too slow.
                    moveTo(about(one, 5.0));
                    lost = 0;
                } else if (time > pause && distanceToSqr(one) < 36.0 && hasLineOfSight(one)) {
                    does(Doing.SWELLS);
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 0.8F, 0.8F);
                }
            }
            case SWELLS -> {
                setDeltaMovement(getDeltaMovement().scale(0.6));
                if (time >= SWELLS) {
                    // Straight on from now: whoever steps aside is not hit.
                    way = one.position().add(0.0, one.getBbHeight() * 0.5, 0.0).subtract(position().add(0.0, 0.5, 0.0)).normalize().scale(BUMP);
                    bumped = false;
                    does(Doing.BUMPS);
                    playSound(SoundEvents.PHANTOM_SWOOP, 0.6F, 1.6F);
                }
            }
            case BUMPS -> {
                setDeltaMovement(way);
                for (ServerPlayer each : run.here((ServerLevel) level())) {
                    if (!bumped && !run.rests(each) && each.getBoundingBox().inflate(0.15).intersects(getBoundingBox())) {
                        bumped = true;
                        Stories.strike(this, each, SHARE);
                        each.knockback(0.35, getX() - each.getX(), getZ() - each.getZ());
                        each.hurtMarked = true;
                    }
                }
                if (bumped || time >= BUMPS || horizontalCollision) {
                    does(Doing.RESTS);
                }
            }
            case RESTS -> {
                setDeltaMovement(getDeltaMovement().scale(0.75));
                if (time >= RESTS) {
                    pause = 25 + random.nextInt(35);
                    does(Doing.FLOATS);
                }
            }
            case FADES -> {
            }
        }
    }

    /** It floats: nothing slows it but itself. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    // ---- The blows it gets ----

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (isFading() || run == null || !(source.getEntity() instanceof ServerPlayer by) || !run.has(by.getUUID()));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (level().isClientSide || isInvulnerableTo(source) || amount <= 0.0F || !(source.getEntity() instanceof ServerPlayer by)) {
            return false;
        }
        long now = level().getGameTime();
        if (now - struck.getOrDefault(by.getUUID(), -100L) < AGAIN) {
            return false;
        }
        struck.put(by.getUUID(), now);
        blows -= amount >= STRONG ? 2 : 1;
        level().broadcastDamageEvent(this, source);
        playSound(blows > 0 ? SoundEvents.SLIME_SQUISH_SMALL : SoundEvents.PUFFER_FISH_BLOW_OUT, 1.0F, 0.9F + random.nextFloat() * 0.3F);
        Vec3 off = position().subtract(by.position()).multiply(1.0, 0.0, 1.0).normalize();
        setDeltaMovement(off.scale(0.35).add(0.0, 0.08, 0.0));
        if (blows <= 0) {
            fade();
            Stories.beaten(this, by);
        } else if (doing() == Doing.SWELLS) {
            // A blow in time lets the air out of it.
            does(Doing.RESTS);
        }
        return true;
    }

    /** What is shot or thrown by one of them hits it; what others shoot goes past. */
    @Override
    public boolean canBeHitByProjectile() {
        return super.canBeHitByProjectile() && !isFading();
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !isFading();
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return run != null && run.has(player.getUUID());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isFading() ? null : SoundEvents.VEX_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F + random.nextFloat() * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    // ---- It stays as it is ----

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed() {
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
}
