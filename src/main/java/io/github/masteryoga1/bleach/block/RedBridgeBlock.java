package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of a red bridge. Pieces in a row make one that goes up at one end and down at the other; rows beside each other make it wider.
 * A handrail stands at each side where no other piece is.
 */
public final class RedBridgeBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<RedBridgeBlock> CODEC = simpleCodec(RedBridgeBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** Whether the bridge goes on to the north or west of it, and to the south or east. */
    public static final BooleanProperty FRONT = BooleanProperty.create("front"), BACK = BooleanProperty.create("back");
    /** Whether there is a handrail to the left and to the right of one who looks to its front. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final int STEPS = 4;
    private final VoxelShape[] seen, walked, boards;

    public RedBridgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(FRONT, false).setValue(BACK, false).setValue(LEFT, true).setValue(RIGHT, true).setValue(WATERLOGGED, false));
        seen = shapes(9.0, 1.5);
        // None falls off by stepping over, and a pig or a cow fits in between.
        walked = shapes(16.0, 0.5);
        boards = shapes(0.0, 0.0);
    }

    @Override
    protected MapCodec<RedBridgeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, FRONT, BACK, LEFT, RIGHT, WATERLOGGED);
    }

    private static Direction front(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Direction.NORTH : Direction.WEST;
    }

    /** One shape for each way a piece can be, its handrails so high over the boards and so thick. */
    private VoxelShape[] shapes(double rail, double thick) {
        VoxelShape[] shapes = new VoxelShape[32];
        for (int i = 0; i < shapes.length; i++) {
            BlockState state = defaultBlockState().setValue(AXIS, (i & 16) == 0 ? Direction.Axis.Z : Direction.Axis.X).setValue(FRONT, (i & 1) != 0).setValue(BACK, (i & 2) != 0).setValue(LEFT, (i & 4) != 0).setValue(RIGHT, (i & 8) != 0);
            Direction front = front(state);
            VoxelShape shape = Shapes.empty();
            for (int step = 0; step < STEPS; step++) {
                // Steps are counted from the front.
                double top = state.getValue(FRONT) == state.getValue(BACK) ? 8.0 : 2.0 * (state.getValue(FRONT) ? STEPS - step : step + 1);
                shape = Shapes.or(shape, turned(front, 0.0, top - 2.0, 4.0 * step, 16.0, top, 4.0 * step + 4.0));
                if (rail > 0.0 && state.getValue(LEFT)) {
                    shape = Shapes.or(shape, turned(front, 0.0, top, 4.0 * step, thick, top + rail, 4.0 * step + 4.0));
                }
                if (rail > 0.0 && state.getValue(RIGHT)) {
                    shape = Shapes.or(shape, turned(front, 16.0 - thick, top, 4.0 * step, 16.0, top + rail, 4.0 * step + 4.0));
                }
            }
            shapes[i] = shape.optimize();
        }
        return shapes;
    }

    /** A box given as for a bridge whose front is the north, turned for one whose front is the west. */
    private static VoxelShape turned(Direction front, double x0, double y0, double z0, double x1, double y1, double z1) {
        return front == Direction.NORTH ? box(x0, y0, z0, x1, y1, z1) : box(z0, y0, 16.0 - x1, z1, y1, 16.0 - x0);
    }

    private static int index(BlockState state) {
        return (state.getValue(FRONT) ? 1 : 0) | (state.getValue(BACK) ? 2 : 0) | (state.getValue(LEFT) ? 4 : 0) | (state.getValue(RIGHT) ? 8 : 0) | (state.getValue(AXIS) == Direction.Axis.X ? 16 : 0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return seen[index(state)];
    }

    /** Who looks for a way asks for nobody, and takes the top of what is told for the ground: that is the boards, not the handrails. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (context == CollisionContext.empty() ? boards : walked)[index(state)];
    }

    /** One walks over it, not through it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type != PathComputationType.LAND && super.isPathfindable(state, type);
    }

    /** It runs the way one looks, or as the bridge it is set to. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState on = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        Direction.Axis axis = on.is(this) && context.getClickedFace().getAxis().isHorizontal() ? on.getValue(AXIS) : context.getHorizontalDirection().getAxis();
        return joined(defaultBlockState().setValue(AXIS, axis).setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER), context.getLevel(), context.getClickedPos());
    }

    private BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
        Direction front = front(state);
        return state.setValue(FRONT, goesOn(state, level, pos.relative(front))).setValue(BACK, goesOn(state, level, pos.relative(front.getOpposite())))
                .setValue(LEFT, !goesOn(state, level, pos.relative(front.getCounterClockWise()))).setValue(RIGHT, !goesOn(state, level, pos.relative(front.getClockWise())));
    }

    private boolean goesOn(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState other = level.getBlockState(pos);
        return other.is(this) && other.getValue(AXIS) == state.getValue(AXIS);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos other) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return from.getAxis().isHorizontal() ? joined(state, level, pos) : super.updateShape(state, from, neighbour, level, pos, other);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** What is to each side of it goes along as it is turned. */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moved(state, rotation.rotate(front(state)), rotation.rotate(front(state).getCounterClockWise()));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moved(state, mirror.mirror(front(state)), mirror.mirror(front(state).getCounterClockWise()));
    }

    private static BlockState moved(BlockState state, Direction front, Direction left) {
        BlockState to = state.setValue(AXIS, front.getAxis());
        boolean round = front(to) != front, over = front(to).getCounterClockWise() != left;
        return to.setValue(FRONT, state.getValue(round ? BACK : FRONT)).setValue(BACK, state.getValue(round ? FRONT : BACK)).setValue(LEFT, state.getValue(over ? RIGHT : LEFT)).setValue(RIGHT, state.getValue(over ? LEFT : RIGHT));
    }
}
