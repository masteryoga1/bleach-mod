package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A paper lantern of the festival's, to hang up or set down at home as any lantern is. */
public final class FestivalLanternBlock extends LanternBlock {
    public static final MapCodec<LanternBlock> CODEC = simpleCodec(FestivalLanternBlock::new);
    private static final VoxelShape STANDS = box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0), HANGS = box(3.0, 3.0, 3.0, 13.0, 16.0, 13.0);

    public FestivalLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<LanternBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGS : STANDS;
    }
}
