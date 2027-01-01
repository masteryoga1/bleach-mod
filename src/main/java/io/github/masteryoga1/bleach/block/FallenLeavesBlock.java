package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Leaves that have come down from a garden's tree, one to four lots of them to a block. They lie flat on whatever ground there is, and do not grow. */
public final class FallenLeavesBlock extends PinkPetalsBlock {
    public static final MapCodec<PinkPetalsBlock> CODEC = simpleCodec(FallenLeavesBlock::new);
    private static final VoxelShape FLAT = box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public FallenLeavesBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<PinkPetalsBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FLAT;
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return false;
    }
}
