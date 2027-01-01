package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Wisteria blossoms that hang from a tree's leaves, a beam or a roof. One more set to them makes them longer, three times at most; the longest hang into the block below. */
public final class WisteriaBlossomsBlock extends Block {
    public static final MapCodec<WisteriaBlossomsBlock> CODEC = simpleCodec(WisteriaBlossomsBlock::new);
    public static final int LONGEST = 3;
    public static final IntegerProperty LENGTH = IntegerProperty.create("length", 1, LONGEST);
    private static final VoxelShape[] SHAPES = {box(3.0, 6.0, 3.0, 13.0, 16.0, 13.0), box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0), box(3.0, -10.0, 3.0, 13.0, 16.0, 13.0)};

    public WisteriaBlossomsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LENGTH, 1));
    }

    @Override
    protected MapCodec<WisteriaBlossomsBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LENGTH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LENGTH) - 1];
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(BlockTags.LEAVES) || canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos other) {
        return from == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, from, neighbour, level, pos, other);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && state.getValue(LENGTH) < LONGEST || super.canBeReplaced(state, context);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState there = context.getLevel().getBlockState(context.getClickedPos());
        return there.is(this) ? there.setValue(LENGTH, Math.min(LONGEST, there.getValue(LENGTH) + 1)) : super.getStateForPlacement(context);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
