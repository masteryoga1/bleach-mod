package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

/** A kitchen counter with a cupboard under it, as high as the stove's top, with one thing on it. */
public final class CounterBlock extends DisplayBlock {
    public static final MapCodec<CounterBlock> CODEC = simpleCodec(CounterBlock::new);
    private static final List<Spot> SPOTS = List.of(new Spot(8.0, 16.0, 8.0, 0.5F, Lie.FLAT));

    public CounterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CounterBlock> codec() {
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

    /** Its doors look at whoever sets it down, so that a row of them is one. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
