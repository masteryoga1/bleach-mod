package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.camera.PictureFrame;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.camera.Prints;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A printed picture on a wall. It hangs there as a painting does, comes off as one does, and is as large as its owner wants it, where the wall has room: its long
 * side is one to {@link #LARGEST} blocks. Used, it shows its page ({@link Prints}).
 */
public final class WallPicture extends HangingEntity {
    public static final int LARGEST = 4;
    /** What a picture is hung up at, where there is room for it. */
    private static final int FIRST = 2;
    public static final float DEPTH = 0.0625F;
    private static final EntityDataAccessor<ItemStack> PICTURE = SynchedEntityData.defineId(WallPicture.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(WallPicture.class, EntityDataSerializers.INT);
    private static final String PICTURE_TAG = "picture", SIZE_TAG = "size", FACING_TAG = "facing";

    public WallPicture(EntityType<? extends WallPicture> type, Level level) {
        super(type, level);
    }

    /** This one picture for the wall behind this block, as large as it is hung up at first or smaller; or null if there is no room for it. */
    @Nullable
    public static WallPicture hang(Level level, BlockPos at, Direction facing, ItemStack stack) {
        WallPicture picture = new WallPicture(ModEntities.WALL_PICTURE.get(), level);
        picture.pos = at;
        picture.entityData.set(PICTURE, stack.copyWithCount(1));
        picture.setDirection(facing);
        for (int size = FIRST; size > 0; size--) {
            picture.entityData.set(SIZE, size);
            picture.recalculateBoundingBox();
            if (picture.survives()) {
                return picture;
            }
        }
        return null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PICTURE, ItemStack.EMPTY);
        builder.define(SIZE, 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (PICTURE.equals(key) || SIZE.equals(key)) {
            recalculateBoundingBox();
        }
    }

    // ---- What it is ----

    /** What is printed on it, or null. */
    @Nullable
    public Print print() {
        return Print.of(entityData.get(PICTURE));
    }

    public int size() {
        return Mth.clamp(entityData.get(SIZE), 1, LARGEST);
    }

    public void setFrame(PictureFrame frame) {
        ItemStack other = entityData.get(PICTURE).copy();
        Print print = Print.of(other);
        if (print != null) {
            other.set(ModComponents.PRINT, print.in(frame));
            entityData.set(PICTURE, other);
        }
    }

    /** Makes it larger, or smaller, by as little as the wall has room for. Returns whether there was any. */
    public boolean resize(boolean larger) {
        int before = size();
        for (int size = before + (larger ? 1 : -1); size >= 1 && size <= LARGEST; size += larger ? 1 : -1) {
            entityData.set(SIZE, size);
            if (survives()) {
                return true;
            }
        }
        entityData.set(SIZE, before);
        return false;
    }

    private boolean tall() {
        Print print = print();
        return print != null && print.photo().tall();
    }

    /** How wide it is with its frame, in blocks. */
    public float wide() {
        return size() * (tall() ? 0.75F : 1.0F);
    }

    /** How high it is with its frame, in blocks. */
    public float high() {
        return size() * (tall() ? 1.0F : 0.75F);
    }

    // ---- On its wall ----

    /** In the middle of as many whole blocks as it takes, the block it was put up at being the middle one or, of an even number, the one left below it. */
    @Override
    protected AABB calculateBoundingBox(BlockPos at, Direction facing) {
        Vec3 middle = Vec3.atCenterOf(at).relative(facing, -0.5 + DEPTH / 2.0).relative(facing.getCounterClockWise(), aside(wide())).relative(Direction.UP, aside(high()));
        boolean alongX = facing.getAxis() == Direction.Axis.Z;
        return AABB.ofSize(middle, alongX ? wide() : DEPTH, high(), alongX ? DEPTH : wide());
    }

    private static double aside(float side) {
        return Mth.ceil(side) % 2 == 0 ? 0.5 : 0.0;
    }

    @Override
    public void playPlacementSound() {
        playSound(SoundEvents.PAINTING_PLACE, 1.0F, 1.0F);
    }

    @Override
    public void dropItem(@Nullable Entity breaker) {
        if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            playSound(SoundEvents.PAINTING_BREAK, 1.0F, 1.0F);
            if (!(breaker instanceof Player player && player.hasInfiniteMaterials()) && !entityData.get(PICTURE).isEmpty()) {
                spawnAtLocation(entityData.get(PICTURE).copy());
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer looker) {
            Prints.show(looker, getId());
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public ItemStack getPickResult() {
        return entityData.get(PICTURE).copy();
    }

    @Override
    protected Component getTypeName() {
        Print print = print();
        return print == null ? super.getTypeName() : print.photo().title();
    }

    // ---- Saved and sent ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!entityData.get(PICTURE).isEmpty()) {
            tag.put(PICTURE_TAG, entityData.get(PICTURE).save(registryAccess()));
        }
        tag.putByte(SIZE_TAG, (byte) size());
        tag.putByte(FACING_TAG, (byte) direction.get2DDataValue());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PICTURE, ItemStack.parse(registryAccess(), tag.getCompound(PICTURE_TAG)).orElse(ItemStack.EMPTY));
        entityData.set(SIZE, Mth.clamp(tag.getByte(SIZE_TAG), 1, LARGEST));
        setDirection(Direction.from2DDataValue(tag.getByte(FACING_TAG)));
    }

    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        setPos(x, y, z);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        setPos(x, y, z);
    }

    @Override
    public Vec3 trackingPosition() {
        return Vec3.atLowerCornerOf(pos);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return new ClientboundAddEntityPacket(this, direction.get3DDataValue(), getPos());
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDirection(Direction.from3DDataValue(packet.getData()));
    }
}
