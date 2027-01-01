package io.github.masteryoga1.bleach.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.masteryoga1.bleach.block.GardenCropBlock;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A farmer of a village breaks every ripe crop and sows its own seeds in its place. It has none of the garden's, and some of those
 * ({@link GardenCropBlock}) are to stay in the ground and bear again: it lets them be, for whoever planted them.
 */
@Mixin(HarvestFarmland.class)
public abstract class HarvestFarmlandMixin {
    @WrapOperation(method = {"validPos", "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/Villager;J)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CropBlock;isMaxAge(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean bleach$leavesTheGarden(CropBlock crop, BlockState state, Operation<Boolean> original) {
        return !(crop instanceof GardenCropBlock) && original.call(crop, state);
    }
}
