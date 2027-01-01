package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.festival.Festival;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The light of a festival's lanterns, which are no blocks themselves: air that shines. It looks now and then whether the festival is
 * still on where it is, and goes out if not, so that none is ever left behind, even by a world that was closed in the middle of one.
 */
public final class FestivalLightBlock extends AirBlock {
    public static final MapCodec<AirBlock> CODEC = simpleCodec(FestivalLightBlock::new);
    private static final int LOOKS = 60;

    public FestivalLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<AirBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved) {
        level.scheduleTick(pos, this, LOOKS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Festival.lights(level, pos)) {
            level.scheduleTick(pos, this, LOOKS);
        } else {
            level.removeBlock(pos, false);
        }
    }
}
