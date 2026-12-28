package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.world.Shakonmaku;
import java.util.Comparator;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Jigokuchō, a Hell Butterfly, loose in Seireitei, where the Gotei 13 keeps them
 * ({@link io.github.masteryoga1.bleach.world.HellButterflies} lets them out). It flits from place to place about the souls
 * that see it, now and then settling on whatever lies highest there, a lantern, a wall or a roof, its wings opening and
 * closing slowly, and is off again when such a soul comes close, unless the soul sneaks. It is no creature: no blow, blast
 * or art finds it, no Hollow hunts it and nothing senses it. Only those who see spirits see it. It crosses the Shakonmaku
 * neither way, goes once no soul that sees it is about, and is never saved.
 */
public final class HellButterfly extends Entity {
    /** Its speed as it flits and as it flees, in blocks a tick, and the share of the gap to that it closes each tick. */
    private static final double SPEED = 0.12;
    private static final double FLEE_SPEED = 0.3;
    private static final double STEER = 0.15;
    /** How far it is thrown about each tick, either way: a butterfly never flies straight. */
    private static final double FLUTTER = 0.05;
    /** How far across its next place may lie, and how high over the ground or roof there it flies. */
    private static final double WANDER = 10.0;
    private static final double LEAST_HEIGHT = 1.0;
    private static final double MOST_HEIGHT = 4.0;
    /** How far up or down its next place may lie: over a hall's roof, but not up Sōkyoku Hill's cliff. */
    private static final double CLIMB = 12.0;
    /** How far across from the nearest soul that sees it it keeps, turning back once further. */
    private static final double NEAR_SOULS = 28.0;
    /** The places drawn in one look for its next. */
    private static final int TRIES = 6;
    /** The chance its next place is one to settle on, and for how many ticks it settles. */
    private static final float SETTLE_CHANCE = 0.35F;
    private static final int LEAST_REST = 60;
    private static final int MOST_REST = 240;
    /** How near a soul's body may come before it is off. */
    public static final double SHY_RANGE = 2.5;
    /** How near its place is near enough, and how near is near enough to settle there. */
    private static final double ARRIVED = 0.5;
    private static final double SET_DOWN = 0.15;
    /** How many ticks it tries for one place, flees, and hangs in the air when it finds none. */
    private static final int LEG_TICKS = 160;
    private static final int FLEE_TICKS = 25;
    private static final int HOVER_TICKS = 10;
    /** How far across the nearest soul that sees it may be before it goes: past where it is still sent to a client. */
    public static final double KEPT_RANGE = 80.0;
    /** Whether it has settled, synced for its wings. */
    private static final EntityDataAccessor<Boolean> DATA_SETTLED =
            SynchedEntityData.defineId(HellButterfly.class, EntityDataSerializers.BOOLEAN);

    // Server side, never saved: a butterfly never is.
    /** Where it flies, if anywhere, whether it means to settle there, and whether it flees. */
    @Nullable
    private Vec3 goal;
    private boolean settling;
    private boolean fleeing;
    /** Ticks left of this flight or this rest. */
    private int ticksLeft;

    // Client side: where the server last had it, and in how many ticks it will be there.
    private int lerpSteps;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYRot;

    public HellButterfly(EntityType<? extends HellButterfly> type, Level level) {
        super(type, level);
    }

    /** Lets one out here; null if the world refuses it. */
    @Nullable
    public static HellButterfly loose(ServerLevel level, Vec3 at) {
        HellButterfly butterfly = ModEntities.HELL_BUTTERFLY.get().create(level);
        if (butterfly == null) {
            return null;
        }
        butterfly.moveTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        return level.addFreshEntity(butterfly) ? butterfly : null;
    }

    /** The souls in this world that see it: a spectator watches, and neither keeps nor scares it. */
    public static Stream<ServerPlayer> souls(ServerLevel level) {
        return level.players().stream().filter(player -> !player.isSpectator() && SoulLogic.seesSpirits(player));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_SETTLED, false);
    }

    /** Whether it has settled somewhere, on both sides. */
    public boolean isSettled() {
        return entityData.get(DATA_SETTLED);
    }

    /** Settles where it is, for this many ticks unless disturbed; the tests too. */
    public void settle(int ticks) {
        entityData.set(DATA_SETTLED, true);
        setDeltaMovement(Vec3.ZERO);
        ticksLeft = ticks;
    }

    /** Sets off for this place, fleeing or not; the tests too. */
    public void headFor(Vec3 place, boolean flee) {
        entityData.set(DATA_SETTLED, false);
        goal = place;
        settling = false;
        fleeing = flee;
        ticksLeft = flee ? FLEE_TICKS : LEG_TICKS;
    }

    /** Only the server flies it; a client takes it smoothly to where the server last had it. */
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            if (lerpSteps > 0) {
                lerpPositionAndRotationStep(lerpSteps, lerpTo.x, lerpTo.y, lerpTo.z, lerpYRot, 0.0);
                lerpSteps--;
            }
            return;
        }
        if (tickCount % 20 == 0 && souls(server).noneMatch(soul -> across(soul.position()) <= KEPT_RANGE)) {
            discard();
            return;
        }
        ticksLeft--;
        if (!fleeing) {
            souls(server).filter(this::scares).min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(this::flee);
        }
        if (!isSettled()) {
            fly(server);
        } else if (ticksLeft <= 0 || level().noCollision(this, getBoundingBox().move(0.0, -0.1, 0.0))) {
            // Its rest is over, or what it had settled on is gone.
            chooseGoal(server);
        }
    }

    private double across(Vec3 to) {
        return to.subtract(position()).horizontalDistance();
    }

    private boolean scares(ServerPlayer soul) {
        return !soul.isShiftKeyDown() && soul.getBoundingBox().distanceToSqr(position()) < SHY_RANGE * SHY_RANGE;
    }

    /** Off, up and away from this soul. */
    private void flee(ServerPlayer soul) {
        Vec3 away = position().subtract(soul.position()).multiply(1.0, 0.0, 1.0);
        Vec3 way = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : away.normalize();
        headFor(position().add(way.scale(WANDER)).add(0.0, MOST_HEIGHT, 0.0), true);
    }

    /** One tick's flight: a little nearer its place, thrown about on the way, up and over what stands in it. */
    private void fly(ServerLevel server) {
        Vec3 to = goal == null ? Vec3.ZERO : goal.subtract(position());
        double left = to.length();
        if (goal != null && settling && left < SET_DOWN) {
            setPos(goal);
            settle(random.nextIntBetweenInclusive(LEAST_REST, MOST_REST));
            return;
        }
        if (ticksLeft <= 0 || goal != null && !settling && left < ARRIVED) {
            chooseGoal(server);
            return;
        }
        double speed = Math.min(fleeing ? FLEE_SPEED : SPEED, left);
        // Set down gently: it is thrown about less the nearer it is to where it settles.
        double flutter = settling ? FLUTTER * Math.min(1.0, left * 0.5) : FLUTTER;
        Vec3 motion = getDeltaMovement();
        motion = motion.add((left < 1.0E-4 ? Vec3.ZERO : to.scale(speed / left)).subtract(motion).scale(STEER))
                .add(random.triangle(0.0, flutter), random.triangle(0.0, flutter), random.triangle(0.0, flutter));
        if (horizontalCollision) {
            motion = new Vec3(motion.x, SPEED, motion.z);
        }
        if (Shakonmaku.in(server) && Shakonmaku.bodyCrosses(position(), position().add(motion))) {
            setDeltaMovement(Vec3.ZERO);
            chooseGoal(server);
            return;
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        if (motion.horizontalDistanceSqr() > 1.0E-4) {
            setYRot(Mth.rotLerp(0.3F, getYRot(), (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0F));
        }
    }

    /**
     * Chooses its next place: over, or on, what lies highest in some column near it that is loaded now, on its own side of
     * the Shakonmaku, and no further from the nearest soul than it may go or is already. Finding none, it hangs in the air
     * a moment.
     */
    private void chooseGoal(ServerLevel server) {
        entityData.set(DATA_SETTLED, false);
        fleeing = false;
        goal = null;
        ticksLeft = HOVER_TICKS;
        Vec3 soul = souls(server).map(Entity::position).min(Comparator.comparingDouble(this::across)).orElse(position());
        double bound = Math.max(NEAR_SOULS, across(soul));
        for (int i = 0; i < TRIES && goal == null; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F).scale(WANDER * Math.sqrt(random.nextDouble()));
            settling = random.nextFloat() < SETTLE_CHANCE;
            Vec3 place = placeAt(server, BlockPos.containing(position().add(way)), settling);
            if (place != null && Math.abs(place.y - getY()) <= CLIMB && place.subtract(soul).horizontalDistance() <= bound
                    && !(Shakonmaku.in(server) && Shakonmaku.bodyCrosses(position(), place))) {
                goal = place;
                ticksLeft = LEG_TICKS;
            }
        }
    }

    /** The top of what lies highest in this column, or somewhere over it; null if it is not loaded, or no place to settle. */
    @Nullable
    private Vec3 placeAt(ServerLevel server, BlockPos column, boolean settle) {
        if (!server.isLoaded(column)) {
            return null;
        }
        BlockPos top = server.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below();
        Vec3 over = Vec3.atBottomCenterOf(top);
        if (!settle) {
            return over.add(0.0, 1.0 + Mth.nextDouble(random, LEAST_HEIGHT, MOST_HEIGHT), 0.0);
        }
        BlockState state = server.getBlockState(top);
        VoxelShape shape = state.getCollisionShape(server, top);
        // A fence's shape stands half a block higher than the fence looks, so none settles on one.
        return shape.isEmpty() || shape.max(Direction.Axis.Y) > 1.0 || !state.getFluidState().isEmpty() ? null
                : over.add(0.0, shape.max(Direction.Axis.Y), 0.0);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYRot = yRot;
        lerpSteps = steps;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpTo.x : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpTo.y : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpTo.z : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? lerpYRot : getYRot();
    }

    /** Nothing harms it: the crosshair and every shot pass through it, and so does the rest. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    /** No blast throws it about. */
    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    /** No steps, sounds or vibrations as it moves, which the unaware would hear or feel. */
    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    /** Water thrown up by nothing would show it to those who cannot see spirits. */
    @Override
    protected void doWaterSplashEffect() {
    }

    /** No vibration it is the source of reaches a sculk sensor or a Warden, as for any spirit. */
    @Override
    public boolean dampensVibrations() {
        return true;
    }

    /** Pressure plates and tripwires never feel it, as they never feel a Hollow. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    /** It stays where the Gotei 13 keeps it. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    /** Never saved (see the type's noSave). */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
