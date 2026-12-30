package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.soul.EmperorsCup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The golden cup of the emperor's blood, before his throne in Silbern: a Quincy who drinks of it bears a letter ({@link EmperorsCup}). */
public final class EmperorsCupBlock extends Block {
    public static final MapCodec<EmperorsCupBlock> CODEC = simpleCodec(EmperorsCupBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(5.0, 0.0, 5.0, 11.0, 6.0, 11.0), box(4.0, 6.0, 4.0, 12.0, 13.0, 12.0));
    private static final DustParticleOptions BLOOD = new DustParticleOptions(Vec3.fromRGB24(0xC01828).toVector3f(), 0.7F);

    public EmperorsCupBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer soul) {
            EmperorsCup.use(soul);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(BLOOD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.9,
                pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.0, 0.0);
    }
}
