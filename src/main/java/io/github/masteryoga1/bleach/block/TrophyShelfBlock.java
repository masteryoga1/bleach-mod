package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A shelf of two boards for the wall, with room for four trophies, or whatever else its owner likes to look at. */
public final class TrophyShelfBlock extends DisplayBlock {
    public static final MapCodec<TrophyShelfBlock> CODEC = simpleCodec(TrophyShelfBlock::new);
    /** From the top left to the bottom right, seen from the front: a shelf that faces north has its left in the east. */
    private static final List<Spot> SPOTS = List.of(spot(12.0, 9.0), spot(4.0, 9.0), spot(12.0, 1.0), spot(4.0, 1.0));
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, box(0.0, 0.0, 8.0, 16.0, 16.0, 16.0), Direction.SOUTH, box(0.0, 0.0, 0.0, 16.0, 16.0, 8.0),
            Direction.WEST, box(8.0, 0.0, 0.0, 16.0, 16.0, 16.0), Direction.EAST, box(0.0, 0.0, 0.0, 8.0, 16.0, 16.0));

    public TrophyShelfBlock(Properties properties) {
        super(properties);
    }

    private static Spot spot(double x, double y) {
        return new Spot(x, y, 11.5, 0.42F, Lie.STANDING);
    }

    @Override
    protected MapCodec<TrophyShelfBlock> codec() {
        return CODEC;
    }

    @Override
    public List<Spot> spots() {
        return SPOTS;
    }

    @Override
    protected int spotAt(double across, double up) {
        return (up > 0.5 ? 0 : 2) + (across < 0.5 ? 0 : 1);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }
}
