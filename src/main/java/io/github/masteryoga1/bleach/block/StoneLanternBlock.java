package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A little stone lantern, with a flame behind its four windows. */
public final class StoneLanternBlock extends Block {
    public static final MapCodec<StoneLanternBlock> CODEC = simpleCodec(StoneLanternBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(3.0, 0.0, 3.0, 13.0, 2.0, 13.0), box(6.0, 2.0, 6.0, 10.0, 6.0, 10.0), box(4.0, 6.0, 4.0, 12.0, 11.0, 12.0), box(1.5, 11.0, 1.5, 14.5, 13.0, 14.5), box(4.0, 13.0, 4.0, 12.0, 16.0, 12.0));

    public StoneLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<StoneLanternBlock> codec() {
        return CODEC;
    }

    /** What walks goes round it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.56, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
        }
    }
}
