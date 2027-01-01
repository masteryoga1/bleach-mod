package io.github.masteryoga1.bleach.block;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.item.HotPotItem;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A low table to sit at on a cushion, with one thing on it. Tables side by side are one table, with legs at its corners alone. */
public final class LowTableBlock extends DisplayBlock {
    public static final MapCodec<LowTableBlock> CODEC = simpleCodec(LowTableBlock::new);
    /** The sides on which it runs on. */
    public static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final List<Spot> SPOTS = List.of(new Spot(8.0, 8.0, 8.0, 0.5F, Lie.FLAT));
    private static final VoxelShape TOP = box(0.0, 6.0, 0.0, 16.0, 8.0, 16.0);
    private final ImmutableMap<BlockState, VoxelShape> shapes;

    public LowTableBlock(Properties properties) {
        super(properties);
        BlockState alone = defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            alone = alone.setValue(JOINED.get(side), false);
        }
        registerDefaultState(alone);
        shapes = getShapeForEachState(LowTableBlock::shape);
    }

    private static VoxelShape shape(BlockState state) {
        VoxelShape shape = TOP;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction next = side.getClockWise();
            if (!state.getValue(JOINED.get(side)) && !state.getValue(JOINED.get(next))) {
                double x = side.getStepX() + next.getStepX() > 0 ? 13.0 : 1.0, z = side.getStepZ() + next.getStepZ() > 0 ? 13.0 : 1.0;
                shape = Shapes.or(shape, box(x, 0.0, z, x + 2.0, 6.0, z + 2.0));
            }
        }
        return shape;
    }

    @Override
    protected MapCodec<LowTableBlock> codec() {
        return CODEC;
    }

    @Override
    public List<Spot> spots() {
        return SPOTS;
    }

    @Override
    protected int spotAt(double across, double up) {
        return 0;
    }

    /** A hot pot is set down on it as a block is. */
    @Override
    public boolean takes(ItemStack stack) {
        return !(stack.getItem() instanceof HotPotItem);
    }

    private static boolean bearsPot(Level level, BlockPos pos) {
        return level.getBlockState(pos.above()).getBlock() instanceof HotPotBlock;
    }

    /** With a hot pot on it there is room for nothing else, and a hand on it is one on the pot. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return bearsPot(level, pos) ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos above = pos.above();
        return bearsPot(level, pos) ? level.getBlockState(above).useWithoutItem(level, player, hit.withPosition(above)) : super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        Direction.Plane.HORIZONTAL.forEach(side -> builder.add(JOINED.get(side)));
    }

    /** It faces whoever sets it down, set against a wall or not: that is how what is on it lies. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(JOINED.get(side), context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        return from.getAxis().isHorizontal() ? state.setValue(JOINED.get(from), beside.is(this)) : state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = super.rotate(state, rotation);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = turned.setValue(JOINED.get(rotation.rotate(side)), state.getValue(JOINED.get(side)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = turned.setValue(JOINED.get(mirror.mirror(side)), state.getValue(JOINED.get(side)));
        }
        return turned;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }
}
