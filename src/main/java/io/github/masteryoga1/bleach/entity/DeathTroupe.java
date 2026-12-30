package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Butodan;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The golden hands and dancers of Kinshara Butōdan, for show, as {@link ZabimaruLash} is: what a program does is
 * {@link Butodan}'s. This is where its wielder is; where each dancer is, two rows before him or a ring about what they dance
 * for, every client works out for itself.
 */
public class DeathTroupe extends ZabimaruLash {
    /** What they dance. */
    public enum Program {
        REST, SEA, FIRE, LIFE
    }

    public static final int DANCERS = 12;
    /** At rest: how far to either side of him the rows are, how far before him they begin, and the step from one to the next. */
    private static final double ASIDE = 2.7, AHEAD = 1.2, STEP = 1.5;
    /** The share of the way to its place that a dancer goes in a tick, and that the rows turn after him. */
    private static final double GOES = 0.28;
    private static final float TURNS = 0.2F;
    private static final double SEEN_FROM = 128.0;
    private static final EntityDataAccessor<Integer> DATA_PROGRAM =
            SynchedEntityData.defineId(DeathTroupe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_PLACE =
            SynchedEntityData.defineId(DeathTroupe.class, EntityDataSerializers.VECTOR3);
    /** Client side: where each dancer is and was, how the rows lie, and since when they dance what they do. */
    private final Vec3[] at = new Vec3[DANCERS], before = new Vec3[DANCERS];
    private float yaw = Float.NaN;
    private int since;

    public DeathTroupe(EntityType<? extends DeathTroupe> type, Level level) {
        super(type, level);
    }

    /** One about this wielder, added to the level. */
    public static DeathTroupe about(ServerLevel level, Player wielder) {
        DeathTroupe troupe = new DeathTroupe(ModEntities.DEATH_TROUPE.get(), level);
        troupe.leave(wielder, wielder.position());
        level.addFreshEntity(troupe);
        return troupe;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PROGRAM, 0);
        builder.define(DATA_PLACE, new Vector3f());
    }

    @Override
    public int lifeTicks() {
        return Integer.MAX_VALUE;
    }

    /** They dance this now, about here. */
    public void plays(Program program, Vec3 place) {
        entityData.set(DATA_PROGRAM, program.ordinal());
        if (program == Program.SEA || program == Program.FIRE) { // Any other is about him, whom every client sees.
            entityData.set(DATA_PLACE, place.toVector3f());
        }
    }

    public Program program() {
        return Program.values()[entityData.get(DATA_PROGRAM)];
    }

    public Vec3 place() {
        return new Vec3(entityData.get(DATA_PLACE));
    }

    /** The ticks for which they have danced what they do. */
    public int since() {
        return tickCount - since;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PROGRAM.equals(key)) {
            since = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (!isRemoved() && !(owner() instanceof Player wielder && wielder.isAlive() && Butodan.dances(wielder, this))) {
                discard();
            }
            return;
        }
        if (owner() instanceof Player wielder) {
            yaw = Float.isNaN(yaw) ? wielder.getYRot() : Mth.rotLerp(TURNS, yaw, wielder.getYRot());
            for (int i = 0; i < DANCERS; i++) {
                Vec3 goal = goal(wielder, i);
                before[i] = at[i] == null ? wielder.position() : at[i];
                at[i] = before[i].lerp(goal, GOES);
            }
        }
    }

    /** Where this dancer goes. */
    private Vec3 goal(Entity wielder, int which) {
        double turn = Mth.TWO_PI * which / DANCERS + tickCount * (program() == Program.SEA ? 0.16 : 0.05);
        return switch (program()) {
            case REST -> wielder.position().add(new Vec3(which % 2 == 0 ? ASIDE : -ASIDE, 0.0, AHEAD + STEP * (which / 2))
                    .yRot(-yaw * Mth.DEG_TO_RAD));
            case SEA -> place().add(4.8 * Math.cos(turn), 0.0, 4.8 * Math.sin(turn));
            case FIRE -> place().add(4.4 * Math.cos(turn), 0.0, 4.4 * Math.sin(turn));
            case LIFE -> wielder.position().add(6.5 * Math.cos(turn), 0.6 + 0.6 * Math.sin(turn * 3.0), 6.5 * Math.sin(turn));
        };
    }

    /** Where this dancer is between two ticks, or null for as long as nobody knows. */
    @Nullable
    public Vec3 dancer(int which, float partialTick) {
        return at[which] == null ? null : before[which].lerp(at[which], partialTick);
    }

    /** What the dancers look at: the middle of what they dance round, or the one across. */
    public Vec3 facing(int which, Vec3 from) {
        return switch (program()) {
            case REST -> from.add(new Vec3(which % 2 == 0 ? -1.0 : 1.0, 0.0, 0.0).yRot(-yaw * Mth.DEG_TO_RAD));
            case SEA, FIRE -> place();
            case LIFE -> position();
        };
    }

    /** The way the rows lie, in degrees. */
    public float yaw() {
        return Float.isNaN(yaw) ? 0.0F : yaw;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), position()).inflate(28.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN_FROM * SEEN_FROM;
    }
}
