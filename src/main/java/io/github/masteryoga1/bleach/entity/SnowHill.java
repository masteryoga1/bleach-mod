package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.snow.SnowSlope;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The hill for sleds that stands by the river of Karakura Town while it snows there ({@link SnowSlope}), with some that wait on it. */
public final class SnowHill extends SnowBuild {
    private static final UUID ID = UUID.nameUUIDFromBytes("bleach:snow_hill".getBytes(StandardCharsets.UTF_8));
    /** How many sleds there are at most that nobody has brought, and how often it is looked that some wait. */
    private static final int SLEDS = 14, LOOKS = 30;

    /** The one that stands, on each side of the game. */
    private static WeakReference<SnowHill> here = new WeakReference<>(null), seen = new WeakReference<>(null);

    public SnowHill(EntityType<? extends SnowHill> type, Level level) {
        super(type, level, SnowSlope.PARTS, SnowSlope.ALL);
    }

    /** One look at whether it is to stand. Public for tests. */
    public static void look(ServerLevel overworld, BlockPos corner, int age) {
        look(overworld, corner, age, ID, new Vec3((SnowSlope.WEST + SnowSlope.EAST) / 2.0, SnowSlope.GRASS, SnowSlope.TOP), SnowSlope.PARTS, SnowSlope.ALL, "message.bleach.sled.no_hill",
                () -> new SnowHill(ModEntities.SNOW_HILL.get(), overworld));
    }

    /** The one that stands in this world, or null. */
    @Nullable
    public static SnowHill in(Level level) {
        SnowHill hill = (level.isClientSide ? seen : here).get();
        return hill != null && !hill.isRemoved() && hill.level() == level ? hill : null;
    }

    /** How high its snow lies at this place of the world, or NaN where there is none of it. */
    public static double floor(Level level, double x, double z) {
        SnowHill hill = in(level);
        return hill == null ? Double.NaN : hill.floor(x, z);
    }

    /** Whether this one stands on it, so that it does not hang in the air. */
    public static boolean bears(Entity one) {
        double floor = floor(one.level(), one.getX(), one.getZ());
        return Math.abs(one.getY() - floor) < 1.0;
    }

    @Override
    protected double high(double x, double z) {
        return SnowSlope.high(x, z);
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            seen = new WeakReference<>(this);
        } else {
            here = new WeakReference<>(this);
        }
        super.tick();
    }

    /** Sees to it that sleds wait on top. */
    @Override
    protected void stands(ServerLevel town, BlockPos corner) {
        if (tickCount % LOOKS != 0) {
            return;
        }
        List<Sled> sleds = town.getEntitiesOfClass(Sled.class, new AABB(corner).inflate(200.0, 40.0, 200.0), Sled::isLent);
        int many = sleds.size();
        for (double[] place : SnowSlope.WAITING) {
            Vec3 at = Vec3.atLowerCornerOf(corner).add(place[0], SnowSlope.GRASS + SnowSlope.HIGH, place[1]);
            if (many < SLEDS && town.getEntitiesOfClass(Sled.class, AABB.ofSize(at, 2.2, 3.0, 2.2)).isEmpty() && town.getEntitiesOfClass(Player.class, AABB.ofSize(at, 1.0, 3.0, 1.0)).isEmpty()) {
                town.addFreshEntity(Sled.lent(town, at));
                many++;
            }
        }
    }

    /** Its flags and its finish are far from it. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 4.0, getY() - 1.0, getZ() - 75.0, getX() + 15.0, getY() + 11.0, getZ() + 6.0);
    }
}
