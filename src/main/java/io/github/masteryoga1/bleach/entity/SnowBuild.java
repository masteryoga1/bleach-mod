package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import io.github.masteryoga1.bleach.snow.SnowSlope;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Something big of snow that stands in Karakura Town while it snows there. It is no block of the town's: it grows out of the snow, bears
 * whoever walks on it by its parts, sinks away as the snow melts, and is never saved. Where a player has built more than a few blocks in
 * its place there is none. A bare hand has snowballs out of it.
 */
public abstract class SnowBuild extends Entity {
    /** From how far under its snow, beside what it has just grown, somebody is lifted onto it. */
    private static final double LIFTS = 1.0;
    /** So many blocks in its place are only hidden in it, or stand out of it. */
    private static final int FEW = 6;
    /** The snow day on which it was last told that one of them can't stand, as the time that began. Not saved. */
    private static final Map<String, Long> TOLD = new HashMap<>();

    /** What of it bears those who walk on it while it stands, in the town's own terms. */
    private final List<AABB> shape;
    private final AABB whole;
    private final Part[] parts;
    private float grown = -1.0F;

    protected SnowBuild(EntityType<? extends SnowBuild> type, Level level, List<AABB> shape, AABB whole) {
        super(type, level);
        this.shape = shape;
        this.whole = whole;
        noPhysics = true;
        parts = new Part[shape.size()];
        for (int part = 0; part < parts.length; part++) {
            parts[part] = new Part(this, part);
        }
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    /**
     * One look at whether one is to stand, and there is room for it.
     *
     * @param id    the one it always is
     * @param place its own place, in the town's terms
     * @param not   the words for that it can't stand, which are told where something is built in its place
     */
    protected static void look(ServerLevel overworld, BlockPos corner, int age, UUID id, Vec3 place, List<AABB> shape, AABB whole, String not, Supplier<? extends SnowBuild> made) {
        if (age < SnowSlope.GROWS || age >= SnowSlope.SINKS || overworld.getEntity(id) != null) {
            return;
        }
        Vec3 at = Vec3.atLowerCornerOf(corner).add(place);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        AABB all = whole.move(corner);
        if (!overworld.hasChunksAt(BlockPos.containing(all.minX, all.minY, all.minZ), BlockPos.containing(all.maxX, all.maxY, all.maxZ)) || !overworld.areEntitiesLoaded(chunk.toLong())
                || !overworld.isPositionEntityTicking(chunk.getWorldPosition())) {
            return;
        }
        Set<BlockPos> built = inTheWay(overworld, corner, shape);
        if (built.size() > FEW) {
            refuse(overworld, corner, built.iterator().next(), not);
            return;
        }
        SnowBuild build = made.get();
        build.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        build.setUUID(id);
        overworld.addFreshEntity(build);
    }

    /** What stands in the place of this shape and is higher than a carpet. Public for tests. */
    public static Set<BlockPos> inTheWay(ServerLevel overworld, BlockPos corner, List<AABB> shape) {
        Set<BlockPos> blocks = new LinkedHashSet<>();
        for (AABB one : shape) {
            AABB part = one.move(corner);
            for (VoxelShape block : overworld.getBlockCollisions(null,
                    new AABB(part.minX + 0.05, part.minY + 0.01, part.minZ + 0.05, part.maxX - 0.05, Math.max(part.minY + 0.02, part.maxY - 0.05), part.maxZ - 0.05))) {
                if (!block.isEmpty() && block.bounds().getYsize() > 0.2) {
                    blocks.add(BlockPos.containing(block.bounds().getCenter()));
                }
            }
        }
        return blocks;
    }

    /** Somebody has built in its place: whoever is in the town then hears where, once in a snow day. */
    private static void refuse(ServerLevel overworld, BlockPos corner, BlockPos built, String not) {
        long day = SnowMark.get(overworld).began();
        Long told = TOLD.put(not, day);
        if (told != null && told == day) {
            return;
        }
        for (ServerPlayer player : overworld.players()) {
            if (KarakuraPlan.out(player.getBlockX() - corner.getX(), player.getBlockZ() - corner.getZ()) <= KarakuraPlan.MARGIN) {
                player.sendSystemMessage(Component.translatable(not, Component.literal(built.toShortString()).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    /** How high its snow lies over the grass at this place while it stands, in the town's own terms, or 0 where there is none of it. */
    protected abstract double high(double x, double z);

    /** How high its snow lies now at this place of the world, or NaN where there is none of it. */
    protected double floor(double x, double z) {
        SnowGround.Fall fall = SnowGround.in(level());
        double high = fall == null ? 0.0 : high(x - fall.corner().getX(), z - fall.corner().getZ()) * grown;
        return high <= 0.0 ? Double.NaN : fall.corner().getY() + SnowSlope.GRASS + high;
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
            if (age >= SnowSlope.GONE) {
                discard();
                return;
            }
            if (age >= SnowSlope.STANDS && age < SnowSlope.SINKS) {
                stands(town, fall.corner());
            }
        }
        if (fall == null) {
            return;
        }
        float now = SnowSlope.grown(age);
        double grows = (now - Math.max(0.0F, grown)) * whole.getYsize();
        if (now != grown) {
            grown = now;
            for (int part = 0; part < parts.length; part++) {
                AABB one = shape.get(part).move(fall.corner());
                double ground = fall.corner().getY() + SnowSlope.GRASS, top = ground + (one.maxY - ground) * now;
                parts[part].fill(one.setMaxY(Math.max(one.minY + 0.001, top)));
            }
        }
        if (grows > 0.0) {
            lift(whole.move(fall.corner()), grows + LIFTS);
        }
        if (level() instanceof ServerLevel town) {
            stop(town, whole.move(fall.corner()));
        }
    }

    /** Snowballs burst on it, just where it is. */
    private void stop(ServerLevel town, AABB all) {
        for (Snowball ball : town.getEntitiesOfClass(Snowball.class, all.inflate(2.0))) {
            Vec3 from = ball.position(), to = from.add(ball.getDeltaMovement());
            for (Part part : parts) {
                Vec3 at = part.getBoundingBox().clip(from, to).orElse(null);
                // Whoever stands before the wall is hit first, by the ball's own tick.
                if (at != null && ProjectileUtil.getEntityHitResult(town, ball, from, at, ball.getBoundingBox().expandTowards(ball.getDeltaMovement()).inflate(1.0), one -> SnowPlay.meets(ball, one)) == null) {
                    SnowPlay.puff(town, at, 10);
                    town.playSound(null, at.x, at.y, at.z, ModSounds.SNOW_SPLAT.get(), getSoundSource(), 0.7F, 1.3F);
                    ball.discard();
                    break;
                }
            }
        }
    }

    /** One tick while it stands at its full height. On the server. */
    protected void stands(ServerLevel town, BlockPos corner) {
    }

    /** Whoever and whatever stands where it grows is lifted with it, also if it is there at once since the town was asleep: each side sees to those it moves itself. */
    private void lift(AABB all, double most) {
        for (Entity one : level().getEntitiesOfClass(Entity.class, all, one -> !(one instanceof SnowBuild) && !(one instanceof PartEntity<?>) && !one.isPassenger()
                && (level().isClientSide ? one instanceof Player player && player.isLocalPlayer() : !(one instanceof Player)))) {
            double floor = floor(one.getX(), one.getZ());
            if (one.getY() < floor && one.getY() > floor - most) {
                one.setPos(one.getX(), floor, one.getZ());
                one.fallDistance = 0.0F;
            }
        }
    }

    /** This part of it is clicked: there is snow to have. Asked on both sides. */
    protected InteractionResult touched(Player player, InteractionHand hand, int part) {
        ItemStack held = player.getMainHandItem();
        boolean more = held.is(Items.SNOWBALL) && player.isSecondaryUseActive();
        if (hand != InteractionHand.MAIN_HAND || !held.isEmpty() && !more || player.isSpectator() || player.getCooldowns().isOnCooldown(Items.SNOWBALL)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer one) {
            SnowPlay.scoop(one, one.getEyePosition().add(one.getLookAngle()));
        }
        player.getCooldowns().addCooldown(Items.SNOWBALL, SnowPlay.HOLDS);
        return InteractionResult.sidedSuccess(level().isClientSide);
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

    /** It is big, and seen from far. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 40000.0;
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

    /** A piece of it, as a box: to stand on, to stand in the way, and to take snow from. */
    private static final class Part extends PartEntity<SnowBuild> {
        private final int place;

        private Part(SnowBuild build, int place) {
            super(build);
            this.place = place;
            noPhysics = true;
            setInvulnerable(true);
        }

        private void fill(AABB box) {
            setPosRaw(box.getCenter().x, box.minY, box.getCenter().z);
            setBoundingBox(box);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            return getParent().touched(player, hand, place);
        }

        @Override
        public boolean canBeCollidedWith() {
            return !getParent().isRemoved();
        }

        @Override
        public boolean isPickable() {
            return !getParent().isRemoved();
        }

        /** What flies meets a body a third of a block before it gets there, so nobody could throw over a wall: see {@link SnowBuild#stop}. */
        @Override
        public boolean canBeHitByProjectile() {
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
