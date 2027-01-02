package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowSlope;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * The hill for sleds that stands by the river of Karakura Town while it snows there ({@link SnowSlope}). It is no block of the town's:
 * it grows out of the snow, bears whoever walks on it by its parts, sinks away as the snow melts, and is never saved. Where a player has
 * built more than a few blocks in its place there is none.
 */
public final class SnowHill extends Entity {
    private static final UUID ID = UUID.nameUUIDFromBytes("bleach:snow_hill".getBytes(StandardCharsets.UTF_8));
    /** How many sleds there are at most that nobody has brought, and how often it is looked that some wait. */
    private static final int SLEDS = 14, LOOKS = 30;
    /** From how far under its snow, beside what it has just grown, somebody is lifted onto it. */
    private static final double LIFTS = 1.0;
    /** So many blocks in its place are only hidden in it, or stand out of it. */
    private static final int FEW = 6;
    /** The snow day on which it was last told that it can't stand, as the time that began. Not saved. */
    private static long told = Long.MIN_VALUE;

    /** The one that stands, on each side of the game. */
    private static WeakReference<SnowHill> here = new WeakReference<>(null), seen = new WeakReference<>(null);

    private final Part[] parts;
    private float grown = -1.0F;

    public SnowHill(EntityType<? extends SnowHill> type, Level level) {
        super(type, level);
        noPhysics = true;
        parts = new Part[SnowSlope.PARTS.size()];
        for (int part = 0; part < parts.length; part++) {
            parts[part] = new Part(this);
        }
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    /** One look at whether it is to stand, and there is room for it. Public for tests. */
    public static void look(ServerLevel overworld, BlockPos corner, int age) {
        if (age < SnowSlope.GROWS || age >= SnowSlope.SINKS || overworld.getEntity(ID) != null) {
            return;
        }
        Vec3 at = Vec3.atLowerCornerOf(corner).add((SnowSlope.WEST + SnowSlope.EAST) / 2.0, SnowSlope.GRASS, SnowSlope.TOP);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        AABB all = SnowSlope.ALL.move(corner);
        if (!overworld.hasChunksAt(BlockPos.containing(all.minX, all.minY, all.minZ), BlockPos.containing(all.maxX, all.maxY, all.maxZ)) || !overworld.areEntitiesLoaded(chunk.toLong())
                || !overworld.isPositionEntityTicking(chunk.getWorldPosition())) {
            return;
        }
        Set<BlockPos> built = inTheWay(overworld, corner);
        if (built.size() > FEW) {
            refuse(overworld, corner, built.iterator().next());
            return;
        }
        SnowHill hill = new SnowHill(ModEntities.SNOW_HILL.get(), overworld);
        hill.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        hill.setUUID(ID);
        overworld.addFreshEntity(hill);
    }

    /** What stands in its place and is higher than a carpet. Public for tests. */
    public static Set<BlockPos> inTheWay(ServerLevel overworld, BlockPos corner) {
        Set<BlockPos> blocks = new LinkedHashSet<>();
        for (AABB whole : SnowSlope.PARTS) {
            AABB part = whole.move(corner);
            for (VoxelShape shape : overworld.getBlockCollisions(null,
                    new AABB(part.minX + 0.05, part.minY + 0.01, part.minZ + 0.05, part.maxX - 0.05, Math.max(part.minY + 0.02, part.maxY - 0.05), part.maxZ - 0.05))) {
                if (!shape.isEmpty() && shape.bounds().getYsize() > 0.2) {
                    blocks.add(BlockPos.containing(shape.bounds().getCenter()));
                }
            }
        }
        return blocks;
    }

    /** Somebody has built in its place: whoever is in the town then hears where, once in a snow day. */
    private static void refuse(ServerLevel overworld, BlockPos corner, BlockPos built) {
        long day = SnowMark.get(overworld).began();
        if (told == day) {
            return;
        }
        told = day;
        for (ServerPlayer player : overworld.players()) {
            if (KarakuraPlan.out(player.getBlockX() - corner.getX(), player.getBlockZ() - corner.getZ()) <= KarakuraPlan.MARGIN) {
                player.sendSystemMessage(Component.translatable("message.bleach.sled.no_hill", Component.literal(built.toShortString()).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.AQUA));
            }
        }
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
        SnowGround.Fall fall = hill == null ? null : SnowGround.in(level);
        if (fall == null) {
            return Double.NaN;
        }
        double high = SnowSlope.high(x - fall.corner().getX(), z - fall.corner().getZ()) * hill.grown;
        return high <= 0.0 ? Double.NaN : fall.corner().getY() + SnowSlope.GRASS + high;
    }

    /** Whether this one stands on it, so that it does not hang in the air. */
    public static boolean bears(Entity one) {
        double floor = floor(one.level(), one.getX(), one.getZ());
        return Math.abs(one.getY() - floor) < 1.0;
    }

    /** How much of its height it has. */
    public float grown(float partialTick) {
        SnowGround.Fall fall = SnowGround.in(level());
        return fall == null ? 0.0F : SnowSlope.grown(fall.age(level()) + partialTick);
    }

    @Override
    public void tick() {
        super.tick();
        SnowGround.Fall fall = SnowGround.in(level());
        int age = fall == null ? SnowSlope.GONE : fall.age(level());
        if (level() instanceof ServerLevel town) {
            here = new WeakReference<>(this);
            if (age >= SnowSlope.GONE) {
                discard();
                return;
            }
            if (tickCount % LOOKS == 0 && age >= SnowSlope.STANDS && age < SnowSlope.SINKS) {
                offer(town, fall.corner());
            }
        } else {
            seen = new WeakReference<>(this);
        }
        if (fall == null) {
            return;
        }
        float now = SnowSlope.grown(age);
        double grows = (now - Math.max(0.0F, grown)) * SnowSlope.HIGH;
        if (now != grown) {
            grown = now;
            for (int part = 0; part < parts.length; part++) {
                AABB whole = SnowSlope.PARTS.get(part).move(fall.corner());
                double ground = fall.corner().getY() + SnowSlope.GRASS, top = ground + (whole.maxY - ground) * now;
                parts[part].fill(whole.setMaxY(Math.max(whole.minY + 0.001, top)));
            }
        }
        if (grows > 0.0) {
            lift(SnowSlope.ALL.move(fall.corner()), grows + LIFTS);
        }
    }

    /** Whoever and whatever stands where it grows is lifted with it, also if it is there at once since the town was asleep: each side sees to those it moves itself. */
    private void lift(AABB all, double most) {
        for (Entity one : level().getEntitiesOfClass(Entity.class, all, one -> !(one instanceof SnowHill) && !(one instanceof PartEntity<?>) && !one.isPassenger()
                && (level().isClientSide ? one instanceof Player player && player.isLocalPlayer() : !(one instanceof Player)))) {
            double floor = floor(level(), one.getX(), one.getZ());
            if (one.getY() < floor && one.getY() > floor - most) {
                one.setPos(one.getX(), floor, one.getZ());
                one.fallDistance = 0.0F;
            }
        }
    }

    /** Sees to it that sleds wait on top. */
    private void offer(ServerLevel town, BlockPos corner) {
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

    @Override
    public void setId(int id) {
        super.setId(id);
        // Null only while the entity itself is being made.
        for (int part = 0; parts != null && part < parts.length; part++) {
            parts[part].setId(id + part + 1);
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

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** It is long, and its flags and its finish are far from it. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 40000.0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 4.0, getY() - 1.0, getZ() - 75.0, getX() + 15.0, getY() + 11.0, getZ() + 6.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    /** A piece of it, as a box: there to stand on and to stand in the way, and for nothing else. */
    private static final class Part extends PartEntity<SnowHill> {
        private Part(SnowHill hill) {
            super(hill);
            noPhysics = true;
            setInvulnerable(true);
        }

        private void fill(AABB box) {
            setPosRaw(box.getCenter().x, box.minY, box.getCenter().z);
            setBoundingBox(box);
        }

        @Override
        public boolean canBeCollidedWith() {
            return !getParent().isRemoved();
        }

        @Override
        public boolean isPickable() {
            return false;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        public boolean is(Entity entity) {
            return this == entity || getParent() == entity;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        public PushReaction getPistonPushReaction() {
            return PushReaction.IGNORE;
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
        }
    }
}
