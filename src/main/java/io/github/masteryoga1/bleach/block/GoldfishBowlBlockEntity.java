package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Has the fish of a goldfish bowl drawn where they swim. It remembers nothing. */
public final class GoldfishBowlBlockEntity extends BlockEntity {
    public GoldfishBowlBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GOLDFISH_BOWL.get(), pos, state);
    }
}
