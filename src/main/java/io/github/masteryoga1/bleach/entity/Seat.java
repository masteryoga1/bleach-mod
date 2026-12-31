package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.block.CushionBlock;
import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

/**
 * What a player who sits on a cushion rides: nothing to see, on the cushion's top, gone as soon as nobody sits there or the
 * cushion does. The game saves it with a player who leaves while seated, as it does a boat, so the player comes back seated;
 * else it would come back with its feet in the floor.
 */
public final class Seat extends Entity {
    public Seat(EntityType<? extends Seat> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Sits this player down on the cushion here. False if someone sits there, or the player cannot. */
    public static boolean sit(ServerLevel level, BlockPos pos, Player player) {
        Seat seat = new Seat(ModEntities.SEAT.get(), level);
        if (!seat.taken(pos)) {
            seat.moveTo(pos.getX() + 0.5, pos.getY() + CushionBlock.HEIGHT, pos.getZ() + 0.5, player.getYRot(), 0.0F);
            level.addFreshEntity(seat);
            if (player.startRiding(seat)) {
                return true;
            }
            seat.discard();
        }
        return false;
    }

    /** Whether another sits on the cushion here. */
    private boolean taken(BlockPos pos) {
        return !level().getEntitiesOfClass(Seat.class, new AABB(pos), other -> other != this && other.isVehicle()).isEmpty();
    }

    /** One who comes back seated finds the cushion taken, if another sat down meanwhile. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (!isVehicle() || !(level().getBlockState(blockPosition()).getBlock() instanceof CushionBlock) || tickCount == 1 && taken(blockPosition()))) {
            discard();
        }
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
