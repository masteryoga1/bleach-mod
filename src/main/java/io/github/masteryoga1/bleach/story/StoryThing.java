package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.hunt.Hunts;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** A thing of the story adventure to put a hand on, or to walk through. Only those who are in it see it, it lies in nobody's way, and it is never saved. */
public final class StoryThing extends Entity implements StoryPart {
    public enum Kind {
        /** Somebody's dream, as a marble that glows. */
        DREAM(1.0F, 1.4F, 0),
        /** A ball of spirit yarn, which hops away from whoever comes until it is tired. */
        YARN(1.0F, 1.0F, 2),
        /** A night lamp: dark, until a hand is put on it, and it stays when it is lit. */
        LAMP(0.8F, 1.9F, 0),
        /** Granny Ito's spinning wheel, only to look at. */
        WHEEL(1.0F, 1.2F, 0),
        /** A dream door: whoever walks into it is where its story goes on, or home again. */
        DOOR(1.5F, 2.7F, 0),
        /** The owl's nest of a hundred pillows, only to look at. */
        NEST(5.0F, 1.0F, 0),
        /** A great feather that comes down where a red ring is, and hurts whoever still stands there. */
        FEATHER(1.0F, 1.5F, 0);

        private final EntityDimensions size;
        private final int hops;

        Kind(float wide, float high, int hops) {
            this.size = EntityDimensions.fixed(wide, high);
            this.hops = hops;
        }

        /** Whether it only stands there, and no hand is put on it. */
        boolean isDecor() {
            return this == WHEEL || this == NEST;
        }
    }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(StoryThing.class, EntityDataSerializers.BYTE), INDEX = SynchedEntityData.defineId(StoryThing.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(StoryThing.class, EntityDataSerializers.BOOLEAN);
    /** How long it takes to be gone once it is found. */
    public static final int BURSTS = 10;
    private static final int STRAY_TICKS = 10, STAYS_TICKS = 160;
    /** From how near it hops away, how far it hops and how long that takes, and how far it gets from where it lay. */
    private static final double SCARED = 3.4, HOP = 7.0, STRAYS = 16.0;
    private static final int HOP_TICKS = 14, BREATH_TICKS = 12;
    /** How long a door takes to open, and how long one home stands open, in ticks. */
    public static final int OPENS = 12;
    private static final int HOME_TICKS = 90 * 20;
    /** How long a feather takes to come down, how long it sticks there, how far about it one is hit, and what it takes of a player's whole health. */
    public static final int FALLS = 28;
    private static final int STICKS = 14;
    public static final float WIDE = 1.6F;
    private static final float FEATHER_SHARE = 0.1F;

    @Nullable
    private StoryRun run;
    /** Whose door this is, where it is one. */
    @Nullable
    private UUID owner;
    /** Out of whose wing it fell. */
    @Nullable
    private LivingEntity by;
    /** How long ago it was found. */
    private int burst, over;
    /** How often it has hopped, how far it is with a hop, and from where to where. */
    private int hopped, hop = -BREATH_TICKS;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO, lay = Vec3.ZERO;

    public StoryThing(EntityType<? extends StoryThing> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static StoryThing of(ServerLevel level, StoryRun run, Kind kind, int index, BlockPos at) {
        StoryThing thing = new StoryThing(ModEntities.STORY_THING.get(), level);
        thing.run = run;
        thing.entityData.set(KIND, (byte) kind.ordinal());
        thing.entityData.set(INDEX, (byte) index);
        thing.moveTo(at.getBottomCenter());
        thing.lay = thing.position();
        return thing;
    }

    /** One of his feathers, that comes down here. */
    public static StoryThing feather(ServerLevel level, StoryRun run, Vec3 at, LivingEntity by) {
        StoryThing feather = of(level, run, Kind.FEATHER, level.random.nextInt(8), BlockPos.containing(at));
        feather.moveTo(at);
        feather.by = by;
        return feather;
    }

    /** It is down: whoever is under it is hit. */
    private void comesDown() {
        playTo(SoundEvents.TRIDENT_HIT_GROUND, 1.4F);
        if (by == null || by.isRemoved()) {
            return;
        }
        for (ServerPlayer each : run.here((ServerLevel) level())) {
            if (!run.rests(each) && Mth.square(each.getX() - getX()) + Mth.square(each.getZ() - getZ()) < WIDE * WIDE && Math.abs(each.getY() - getY()) < 2.5) {
                Stories.strike(by, each, FEATHER_SHARE);
            }
        }
    }

    /** A door before this player, that leads to where its story goes on; only it can see it, and its friends have their own. */
    static StoryThing door(ServerLevel level, StoryRun run, BlockPos at, ServerPlayer before) {
        StoryThing door = of(level, run, Kind.DOOR, 0, at);
        door.owner = before.getUUID();
        door.turnTo(before);
        return door;
    }

    /** A door before this player, that leads home; only it can see it. */
    static StoryThing home(ServerLevel level, BlockPos at, ServerPlayer before) {
        StoryThing door = new StoryThing(ModEntities.STORY_THING.get(), level);
        door.entityData.set(KIND, (byte) Kind.DOOR.ordinal());
        door.entityData.set(INDEX, (byte) 1);
        door.owner = before.getUUID();
        door.moveTo(at.getBottomCenter());
        door.turnTo(before);
        return door;
    }

    void turnTo(Entity one) {
        setYRot((float) Math.toDegrees(Mth.atan2(getX() - one.getX(), one.getZ() - getZ())));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(INDEX, (byte) 0);
        builder.define(BURST, false);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return kind().size;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (KIND.equals(changed)) {
            refreshDimensions();
        }
    }

    /** Which of its like it is, from 0. */
    public int index() {
        return entityData.get(INDEX);
    }

    @Nullable
    @Override
    public StoryRun run() {
        return run;
    }

    /** It is found, or needed no more: gone in a moment, or if it is a lamp, lit. */
    void burst() {
        entityData.set(BURST, true);
    }

    public boolean isBurst() {
        return entityData.get(BURST);
    }

    /** How much of it is still there, from 1 to 0. Client side. */
    public float left(float partialTick) {
        return isBurst() ? Mth.clamp(1.0F - (burst + partialTick) / BURSTS, 0.0F, 1.0F) : 1.0F;
    }

    /** Whether this door leads home. */
    public boolean leadsHome() {
        return kind() == Kind.DOOR && index() == 1;
    }

    /** Whether it lets itself be caught: it has no breath left to hop. */
    public boolean isTired() {
        return hopped >= kind().hops && hop < 0;
    }

    /** Away from this one, to where there is a floor for it. */
    void hop(ServerPlayer before) {
        if (hop >= 0 || hopped >= kind().hops) {
            return;
        }
        Vec3 away = position().subtract(before.position()).multiply(1.0, 0.0, 1.0);
        away = away.lengthSqr() < 1.0E-3 ? Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F) : away.normalize();
        for (int turn = 0; turn < 6 && hop < 0; turn++) {
            // Straight away from it if it can, and else ever more to one side.
            Vec3 way = away.yRot((turn % 2 == 0 ? 1 : -1) * (0.3F + 0.35F * turn) * (0.5F + 0.5F * random.nextFloat()));
            BlockPos wanted = BlockPos.containing(position().add(way.scale(HOP)));
            BlockPos at = Hunts.settle((ServerLevel) level(), wanted);
            if (Math.abs(at.getY() - getBlockY()) <= 3 && at.distToCenterSqr(lay) < STRAYS * STRAYS && at.distToCenterSqr(position()) > 9.0) {
                from = position();
                to = at.getBottomCenter();
                hop = 0;
                hopped++;
                playTo(SoundEvents.RABBIT_JUMP, 1.3F);
            }
        }
        if (hop < 0) {
            // It has nowhere to go.
            hopped = kind().hops;
        }
    }

    private void hops() {
        if (hop >= HOP_TICKS) {
            setPos(to);
            hop = -BREATH_TICKS;
            playTo(SoundEvents.WOOL_FALL, 1.2F);
        } else if (hop >= 0) {
            hop++;
            double far = hop / (double) HOP_TICKS;
            setPos(from.lerp(to, far).add(0.0, Math.sin(far * Math.PI) * 2.0, 0.0));
            hasImpulse = true;
        } else if (hop < -1) {
            hop++;
        } else if (level().getNearestPlayer(getX(), getY(), getZ(), SCARED, one -> one instanceof ServerPlayer player && run.has(player.getUUID()) && StoryRun.free(player)) instanceof ServerPlayer near) {
            hop(near);
        }
    }

    private void playTo(SoundEvent sound, float pitch) {
        run.each(level().getServer(), each -> each.playNotifySound(sound, SoundSource.NEUTRAL, 0.8F, pitch));
    }

    /** Whoever has it before the eyes and walks into it goes through. */
    private void leads() {
        if (owner == null || leadsHome() && tickCount > HOME_TICKS || level().getPlayerByUUID(owner) == null || run != null && !run.has(owner)) {
            burst();
        } else if (tickCount > OPENS) {
            for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().deflate(0.2), this::broadcastToPlayer)) {
                Stories.through(player, this);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = kind();
        if (isBurst()) {
            burst++;
        }
        if (!level().isClientSide) {
            over = owner == null && (run == null || run.over) ? over + 1 : 0;
            // What only stands there is gone together with the people.
            if (burst > BURSTS && kind != Kind.LAMP || over > (kind == Kind.LAMP || kind.isDecor() ? STAYS_TICKS : STRAY_TICKS)) {
                discard();
            } else if (kind == Kind.DOOR && !isBurst()) {
                leads();
            } else if (kind == Kind.YARN && !isBurst() && run != null) {
                hops();
            } else if (kind == Kind.FEATHER && !isBurst() && run != null) {
                if (tickCount == FALLS) {
                    comesDown();
                } else if (tickCount > FALLS + STICKS) {
                    burst();
                }
            }
        } else if (kind == Kind.DOOR) {
            if (random.nextInt(3) > 0) {
                return;
            }
            level().addParticle(ParticleTypes.END_ROD, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0.0, 0.03, 0.0);
        } else if (kind == Kind.LAMP) {
            if (isBurst() && random.nextInt(8) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.4), getY() + 1.2 + random.nextDouble() * 0.5, getRandomZ(0.4), 0.0, 0.02, 0.0);
            }
        } else if (!kind.isDecor() && kind != Kind.FEATHER && (isBurst() || random.nextInt(4) == 0)) {
            level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 0.9, getY() + 0.4 + random.nextDouble() * 0.9, getZ() + (random.nextDouble() - 0.5) * 0.9, 0.0, isBurst() ? 0.15 : 0.02, 0.0);
        }
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return owner != null ? player.getUUID().equals(owner) : run != null && run.has(player.getUUID());
    }

    // ---- A hand on it ----

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isBurst() && !kind().isDecor() && kind() != Kind.FEATHER;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer one) {
            Stories.touch(one, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer one) {
            Stories.touch(one, this);
        }
        return true;
    }

    // ---- Nothing moves or harms it ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
