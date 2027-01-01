package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rice: on a ploughed field as any crop, or in a paddy, which is water one block deep over earth, where it grows best. It is not in
 * {@code #minecraft:crops}: a bee makes what is in there grow without a look at the water, and would take it away.
 */
public final class RicePlantBlock extends GardenCropBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<RicePlantBlock> CODEC = simpleCodec(RicePlantBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final float IN_WATER = 10.0F;
    /** It looks out of the water, and so stands higher in it. */
    private static final VoxelShape IN_PADDY = box(1.0, 0.0, 1.0, 15.0, 20.0, 15.0);

    public RicePlantBlock(Properties properties) {
        super(GardenPlant.RICE, properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    public MapCodec<RicePlantBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(WATERLOGGED) ? IN_PADDY : super.getShape(state, level, pos, context);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        return defaultBlockState().setValue(WATERLOGGED, fluid.is(FluidTags.WATER) && fluid.isSource());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!state.getValue(WATERLOGGED)) {
            return super.canSurvive(state, level, pos);
        }
        BlockState ground = level.getBlockState(pos.below());
        return hasSufficientLight(level, pos) && level.getFluidState(pos.above()).isEmpty() && (ground.is(BlockTags.DIRT) || ground.getBlock() instanceof FarmBlock);
    }

    @Override
    protected float thrives(BlockState state, ServerLevel level, BlockPos pos) {
        return state.getValue(WATERLOGGED) ? IN_WATER : super.thrives(state, level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos other) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, from, neighbour, level, pos, other);
    }

    /** Out of the water it stands only on a ploughed field. */
    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        ItemStack bucket = SimpleWaterloggedBlock.super.pickupBlock(player, level, pos, state);
        BlockState dry = level.getBlockState(pos);
        if (dry.is(this) && !dry.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
        }
        return bucket;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
