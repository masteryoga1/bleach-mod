package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Nemurazu, a giant owl with a Hollow's mask, who has not slept for a hundred years. Nobody can kill him and nobody has to: each blow
 * makes him a little more tired. Three times he is tired out; twice he hides in his feathers then, and only dreams bring him out of them
 * ({@link OwlScene}); the third time he falls asleep. All he does is told beforehand by red light on the sand, out of which one can run,
 * and like all foes of the story adventure he makes dizzy whom he would beat. He is never saved.
 */
public final class Nemurazu extends PathfinderMob implements StoryFoe {
    public enum Doing {
        /** He sits on his nest and can't sleep. */
        SITS,
        /** He flies about one of them, low enough to be hit. */
        CIRCLES,
        /** He looks for the place to swoop from; then the way he will take is red, and then he takes it. */
        RISES, AIMS, SWOOPS,
        /** He sits on the sand and pants: now one can hit him well. */
        RESTS,
        /** He shakes feathers out of his wings, which come down where one stands. */
        SHEDS,
        /** He comes down before one of them, swells up, and hoots. */
        LANDS, SWELLS,
        /** Nothing reaches him in his feathers; then he nods, and can be hit for a good while. */
        HIDES, NODS,
        /** He flies home to his nest with heavy eyes, and sleeps. */
        DROOPS, SLEEPS
    }

    private static final EntityDataAccessor<Byte> DOING = SynchedEntityData.defineId(Nemurazu.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> WAY = SynchedEntityData.defineId(Nemurazu.class, EntityDataSerializers.FLOAT);
    /** How often he is tired out before he sleeps, how many blows each time takes, and by what part more for each friend. */
    public static final int TIMES = 3;
    private static final int BLOWS = 14;
    private static final float MORE = 0.6F;
    /** What a strong blow is, which counts for two, and how soon the same hand counts again, in ticks. */
    private static final float STRONG = 10.0F;
    private static final int AGAIN = 7;
    /** How long each thing takes, in ticks. */
    public static final int AIMS = 26, SWOOPS = 18, SWELLS = 36;
    private static final int RISES = 22, RESTS = 75, LANDS = 24, NODS = 70, VOLLEY = 16, SHAKES = 14;
    /** How far he swoops, and how far his hoot is felt. */
    public static final float SWOOP = 20.0F, HOOT = 7.5F;
    /** What a swoop and a hoot take of a player's whole health. */
    private static final float SWOOP_SHARE = 0.14F, HOOT_SHARE = 0.12F;
    /** How far off he notices them, and how far from his nest he goes, or they may go before he is home again. */
    private static final double NOTICES = 26.0, STRAYS = 30.0, LETS_BE = 52.0;
    private static final double ROUND = 6.5, LOW = 2.6;
    private static final int STRAY_TICKS = 10, STAYS_TICKS = 400;

    private final ServerBossEvent bar = new ServerBossEvent(StoryFace.NEMURAZU.title(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
    @Nullable
    private StoryRun run;
    private Vec3 nest = Vec3.ZERO;
    @Nullable
    private UUID prey;
    private final Map<UUID, Long> struck = new HashMap<>();
    private final Set<UUID> hit = new HashSet<>();
    /** How often he was tired out, how many blows he has had since, and how many it takes. */
    private int times, blows, takes = BLOWS;
    /** How long he is at what he does, how long he circles, and what he did last. */
    private int time, pause = 60, last, over;
    private double turn;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    /** Client side: how long he is at that. */
    private int shown;

    public Nemurazu(EntityType<? extends Nemurazu> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        // Others may build where he sits: they do not see him.
        blocksBuilding = false;
        noPhysics = true;
        setNoGravity(true);
        noCulling = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    /** One on this nest, who was tired out so often already, and hides from that now; or who sleeps if it is often enough. */
    public static Nemurazu of(ServerLevel level, StoryRun run, BlockPos nest, int times, boolean hides, @Nullable Entity towards) {
        Nemurazu owl = new Nemurazu(ModEntities.NEMURAZU.get(), level);
        owl.run = run;
        owl.nest = nest.getBottomCenter().add(0.0, 0.55, 0.0);
        owl.times = times;
        owl.moveTo(owl.nest);
        if (towards != null) {
            owl.turnTo(towards.position(), 360.0F);
        }
        owl.does(times >= TIMES ? Doing.SLEEPS : hides ? Doing.HIDES : Doing.SITS);
        return owl;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOING, (byte) 0);
        builder.define(WAY, 0.0F);
    }

    public Doing doing() {
        return Doing.values()[Mth.clamp(entityData.get(DOING), 0, Doing.values().length - 1)];
    }

    private void does(Doing now) {
        entityData.set(DOING, (byte) now.ordinal());
        time = 0;
        hit.clear();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DOING.equals(key)) {
            shown = 0;
        }
    }

    /** For how long he is at it, in ticks. Client side. */
    public float shown(float partialTick) {
        return shown + partialTick;
    }

    /** Which way he swoops, as a turn about the height. */
    public float way() {
        return entityData.get(WAY);
    }

    /** How far his lids are down, from 0 to 1. */
    public float lids() {
        return switch (doing()) {
            case SLEEPS -> 1.0F;
            case DROOPS, NODS -> 0.72F;
            case HIDES -> 0.55F;
            case RESTS, SITS -> 0.42F;
            case SWELLS, AIMS, SWOOPS -> 0.0F;
            default -> 0.24F;
        };
    }

    public boolean flies() {
        return switch (doing()) {
            case CIRCLES, RISES, AIMS, SWOOPS, SHEDS, LANDS, DROOPS -> true;
            default -> false;
        };
    }

    public boolean isAsleep() {
        return doing() == Doing.SLEEPS;
    }

    @Nullable
    @Override
    public StoryRun run() {
        return run;
    }

    /** How often he was tired out. */
    public int times() {
        return times;
    }

    /** He hides in his feathers, and is on his nest already. */
    public boolean waits() {
        return doing() == Doing.HIDES && position().distanceToSqr(nest) < 1.0;
    }

    public boolean isHiding() {
        return doing() == Doing.HIDES;
    }

    /** The dreams have come to him: he comes out of his feathers, and nods. */
    void nods() {
        takes(0);
        does(Doing.NODS);
        playSound(ModSounds.OWL_SNORE.get(), 1.4F, 1.25F);
        sends(ParticleTypes.HEART, 10, 1.6);
    }

    private void takes(int had) {
        blows = had;
        int many = run == null ? 1 : Math.max(1, (int) run.here((ServerLevel) level()).stream().filter(each -> each.position().distanceToSqr(nest) < LETS_BE * LETS_BE).count());
        takes = Math.round(BLOWS * (1.0F + MORE * (many - 1)));
    }

    private void sends(ParticleOptions what, int many, double wide) {
        if (run != null) {
            for (ServerPlayer each : run.here((ServerLevel) level())) {
                each.serverLevel().sendParticles(each, what, true, getX(), getY() + 2.4, getZ(), many, wide, 1.0, wide, 0.02);
            }
        }
    }

    // ---- What he does ----

    @Override
    public void tick() {
        super.tick();
        shown++;
        if (level().isClientSide) {
            if (doing() == Doing.HIDES && random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.PORTAL, getRandomX(0.8), getY() + random.nextDouble() * 3.5, getRandomZ(0.8), 0.0, 0.1, 0.0);
            }
            return;
        }
        boolean gone = run == null || run.over;
        over = gone ? over + 1 : 0;
        if (over > (isAsleep() ? STAYS_TICKS : STRAY_TICKS)) {
            discard();
            return;
        }
        boolean fights = !gone && doing() != Doing.SITS && !isAsleep();
        bar.setVisible(fights);
        if (fights) {
            bar.setProgress(Mth.clamp(1.0F - (times + Math.min(1.0F, blows / (float) takes)) / TIMES, 0.0F, 1.0F));
            List<ServerPlayer> here = run.here((ServerLevel) level());
            List.copyOf(bar.getPlayers()).stream().filter(each -> !here.contains(each)).forEach(bar::removePlayer);
            here.forEach(bar::addPlayer);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    /** Those of them he may go for. */
    private List<ServerPlayer> ready() {
        return run == null ? List.of() : run.here((ServerLevel) level()).stream().filter(each -> !run.rests(each) && each.position().distanceToSqr(nest) < LETS_BE * LETS_BE).toList();
    }

    @Nullable
    private ServerPlayer prey(List<ServerPlayer> ready) {
        return ready.stream().filter(each -> each.getUUID().equals(prey)).findFirst().orElse(null);
    }

    /** From now on it is another one's turn, if there is another. */
    private void looks(List<ServerPlayer> ready) {
        prey = ready.stream().filter(each -> !each.getUUID().equals(prey)).min(Comparator.comparingDouble(this::distanceToSqr)).or(() -> ready.stream().findFirst()).map(Entity::getUUID).orElse(null);
    }

    @Override
    protected void customServerAiStep() {
        time++;
        if (run == null || run.over) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        List<ServerPlayer> ready = ready();
        ServerPlayer one = prey(ready);
        if (one == null && !ready.isEmpty()) {
            looks(ready);
            one = prey(ready);
        }
        switch (doing()) {
            case SITS -> {
                glides(nest, 0.3);
                ServerPlayer near = run.here((ServerLevel) level()).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if (near != null) {
                    turnTo(near.position(), 3.0F);
                }
                if (run.scene() instanceof OwlScene && ready.stream().anyMatch(each -> each.position().distanceToSqr(nest) < NOTICES * NOTICES)) {
                    takes(0);
                    playSound(ModSounds.OWL_HOOT.get(), 3.0F, 0.9F);
                    does(Doing.CIRCLES);
                }
            }
            case CIRCLES -> circles(ready, one);
            case RISES -> {
                if (one == null) {
                    does(Doing.CIRCLES);
                    return;
                }
                if (time == 1) {
                    Vec3 off = position().subtract(one.position()).multiply(1.0, 0.0, 1.0);
                    off = off.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : off.normalize();
                    to = above(one.position().add(off.scale(SWOOP * 0.55)), 3.4);
                }
                glides(to, 0.75);
                turnTo(one.position(), 20.0F);
                if (time >= RISES) {
                    Vec3 way = one.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                    way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, getYRot()) : way.normalize();
                    from = position();
                    to = above(from.add(way.scale(SWOOP)), 0.0);
                    entityData.set(WAY, (float) Math.toDegrees(Mth.atan2(-way.x, way.z)));
                    does(Doing.AIMS);
                    playSound(SoundEvents.PHANTOM_AMBIENT, 2.0F, 0.6F);
                }
            }
            case AIMS -> {
                // From now on he goes straight on: whoever steps aside is not hit.
                setDeltaMovement(Vec3.ZERO);
                turnTo(to, 30.0F);
                if (time >= AIMS) {
                    does(Doing.SWOOPS);
                    playSound(SoundEvents.PHANTOM_SWOOP, 3.0F, 0.55F);
                }
            }
            case SWOOPS -> {
                float far = Math.min(1.0F, time / (float) SWOOPS);
                Vec3 at = from.lerp(to, far);
                double down = above(at, 0.35).y;
                setDeltaMovement(new Vec3(at.x, Mth.lerp(Math.min(1.0, far * 3.5), from.y, down), at.z).subtract(position()));
                for (ServerPlayer each : run.here((ServerLevel) level())) {
                    if (!run.rests(each) && each.getBoundingBox().inflate(0.1).intersects(getBoundingBox().inflate(0.0, 0.6, 0.0)) && hit.add(each.getUUID())) {
                        Stories.strike(this, each, SWOOP_SHARE);
                        Vec3 side = to.subtract(from).normalize().yRot(Mth.HALF_PI);
                        side = side.dot(each.position().subtract(position())) < 0.0 ? side.reverse() : side;
                        throwsOff(each, side.scale(0.9));
                    }
                }
                if (time >= SWOOPS) {
                    rests();
                }
            }
            case SHEDS -> {
                glides(above(position(), 4.2), 0.3);
                if (one != null) {
                    turnTo(one.position(), 12.0F);
                }
                int volleys = 1 + times;
                if (time >= SHAKES && (time - SHAKES) % VOLLEY == 0 && (time - SHAKES) / VOLLEY < volleys) {
                    feathers(ready);
                }
                if (time > SHAKES + VOLLEY * volleys + StoryThing.FALLS) {
                    rests();
                }
            }
            case LANDS -> {
                if (one == null) {
                    does(Doing.CIRCLES);
                    return;
                }
                if (time == 1) {
                    Vec3 off = position().subtract(one.position()).multiply(1.0, 0.0, 1.0);
                    to = above(one.position().add((off.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : off.normalize()).scale(3.6)), 0.0);
                }
                glides(to, 0.6);
                turnTo(one.position(), 15.0F);
                if (time >= LANDS) {
                    does(Doing.SWELLS);
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 0.5F);
                }
            }
            case SWELLS -> {
                setDeltaMovement(Vec3.ZERO);
                if (time >= SWELLS) {
                    hoots();
                    rests();
                }
            }
            case RESTS -> {
                glides(above(position(), 0.0), 0.4);
                if (one != null && time > 12) {
                    turnTo(one.position(), 7.0F);
                }
                if (time >= RESTS) {
                    circlesOn();
                }
            }
            case HIDES -> {
                glides(nest, 0.7);
                if (one != null) {
                    turnTo(one.position(), 2.5F);
                }
            }
            case NODS -> {
                glides(nest, 0.3);
                if (time >= NODS) {
                    playSound(ModSounds.OWL_HOOT.get(), 3.0F, 1.0F);
                    circlesOn();
                }
            }
            case DROOPS -> {
                glides(nest, 0.45);
                if (time > 20 && position().distanceToSqr(nest) < 0.3) {
                    does(Doing.SLEEPS);
                    playSound(ModSounds.OWL_SNORE.get(), 2.0F, 1.0F);
                }
            }
            case SLEEPS -> {
                glides(nest, 0.2);
                if (time % 90 == 0) {
                    playSound(ModSounds.OWL_SNORE.get(), 1.5F, 1.0F);
                }
                if (time % 30 == 0) {
                    sends(ParticleTypes.NOTE, 1, 0.5);
                }
            }
        }
    }

    private void circles(List<ServerPlayer> ready, @Nullable ServerPlayer one) {
        if (one == null) {
            glides(nest.add(0.0, 3.0, 0.0), 0.4);
            if (run.here((ServerLevel) level()).stream().noneMatch(each -> each.position().distanceToSqr(nest) < LETS_BE * LETS_BE)) {
                does(Doing.SITS);
            }
            return;
        }
        turn += 0.045;
        glides(above(one.position().add(Math.cos(turn) * ROUND, 0.0, Math.sin(turn) * ROUND), LOW + 0.5 * Mth.sin(tickCount * 0.1F)), 0.5);
        turnTo(one.position(), 12.0F);
        if (time >= pause) {
            last = (last + 1) % 3;
            looks(ready);
            does(last == 0 ? Doing.SHEDS : last == 1 ? Doing.RISES : Doing.LANDS);
            if (last == 0) {
                playSound(SoundEvents.PHANTOM_FLAP, 3.0F, 0.6F);
            }
        }
    }

    private void circlesOn() {
        pause = Math.max(24, 50 - 10 * times) + random.nextInt(24);
        turn = Math.atan2(getZ() - nest.z, getX() - nest.x);
        does(Doing.CIRCLES);
    }

    private void rests() {
        setDeltaMovement(Vec3.ZERO);
        does(Doing.RESTS);
        playSound(SoundEvents.FOX_SNIFF, 2.0F, 0.5F);
    }

    /** One comes down where each of them stands, and a few about them. */
    private void feathers(List<ServerPlayer> ready) {
        playSound(SoundEvents.PHANTOM_FLAP, 3.0F, 0.9F);
        for (ServerPlayer each : ready) {
            feather(each.position());
            for (int i = 0; i < 2; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI, far = 2.5 + random.nextDouble() * 3.0;
                feather(each.position().add(Math.cos(angle) * far, 0.0, Math.sin(angle) * far));
            }
        }
    }

    private void feather(Vec3 at) {
        run.enter((ServerLevel) level(), StoryThing.feather((ServerLevel) level(), run, above(at, 0.0), this));
    }

    private void hoots() {
        playSound(ModSounds.OWL_HOOT.get(), 4.0F, 0.75F);
        sends(ParticleTypes.CLOUD, 30, 2.0);
        for (ServerPlayer each : run.here((ServerLevel) level())) {
            Vec3 off = each.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            if (!run.rests(each) && off.length() < HOOT && Math.abs(each.getY() - getY()) < 6.0) {
                Stories.strike(this, each, HOOT_SHARE);
                throwsOff(each, (off.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : off.normalize()).scale(1.2));
            }
        }
    }

    private static void throwsOff(ServerPlayer one, Vec3 way) {
        one.setDeltaMovement(way.add(0.0, 0.42, 0.0));
        one.hurtMarked = true;
    }

    // ---- How he gets about ----

    /** So high over the ground there, no farther from his nest than he goes. */
    private Vec3 above(Vec3 at, double high) {
        Vec3 off = at.subtract(nest).multiply(1.0, 0.0, 1.0);
        Vec3 there = off.length() > STRAYS ? nest.add(off.normalize().scale(STRAYS)) : at;
        BlockPos column = BlockPos.containing(there);
        double ground = level().getChunkSource().hasChunk(column.getX() >> 4, column.getZ() >> 4) ? level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) : nest.y;
        // Not up on a tree, nor down into a pit.
        return new Vec3(there.x, Mth.clamp(ground, nest.y - 8.0, nest.y + 5.0) + high, there.z);
    }

    private void glides(Vec3 there, double fastest) {
        Vec3 way = there.subtract(position());
        double fast = Math.min(fastest, way.length() * 0.2);
        setDeltaMovement(way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(fast));
    }

    private void turnTo(Vec3 there, float fastest) {
        float yaw = (float) Math.toDegrees(Mth.atan2(getX() - there.x, there.z - getZ()));
        float now = Mth.approachDegrees(getYRot(), yaw, fastest);
        setYRot(now);
        setYBodyRot(now);
        setYHeadRot(now);
    }

    /** He flies where he will. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            setPos(position().add(getDeltaMovement()));
        }
    }

    // ---- The blows he gets ----

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (run == null || !(source.getEntity() instanceof ServerPlayer by) || !run.has(by.getUUID()));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (level().isClientSide || isInvulnerableTo(source) || amount <= 0.0F || !(source.getEntity() instanceof ServerPlayer by) || !(run.scene() instanceof OwlScene scene)) {
            return false;
        }
        long now = level().getGameTime();
        if (now - struck.getOrDefault(by.getUUID(), -100L) < AGAIN) {
            return false;
        }
        struck.put(by.getUUID(), now);
        switch (doing()) {
            case SITS -> {
                // Who hits him first has woken him.
                takes(0);
                does(Doing.CIRCLES);
            }
            case HIDES, DROOPS, SLEEPS -> {
                playSound(SoundEvents.WOOL_HIT, 1.6F, 0.6F);
                by.displayClientMessage(scene.tells(run), true);
                return false;
            }
            default -> {
            }
        }
        blows += amount >= STRONG ? 2 : 1;
        level().broadcastDamageEvent(this, source);
        playSound(SoundEvents.PARROT_HURT, 1.6F, 0.45F + random.nextFloat() * 0.1F);
        ((ServerLevel) level()).getPlayers(this::broadcastToPlayer).forEach(each -> ((ServerLevel) level()).sendParticles(each, ParticleTypes.CRIT, false, getX(), getY() + 1.6, getZ(), 5, 0.8, 0.8, 0.8, 0.1));
        if (blows >= takes) {
            tired();
        }
        return true;
    }

    private void tired() {
        times++;
        blows = 0;
        OwlScene.tired(run, (ServerLevel) level());
        if (times >= TIMES) {
            does(Doing.DROOPS);
            playSound(ModSounds.OWL_HOOT.get(), 2.0F, 1.3F);
        } else {
            does(Doing.HIDES);
            playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 3.0F, 0.5F);
        }
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return run != null && run.has(player.getUUID());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return false;
    }

    // ---- He stays as he is ----

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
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

    @Override
    protected void pushEntities() {
    }
}
