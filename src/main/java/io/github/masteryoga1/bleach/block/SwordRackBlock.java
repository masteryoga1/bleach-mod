package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.registry.BleachTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A katana-kake: a stand on which two swords rest, one over the other. */
public final class SwordRackBlock extends DisplayBlock {
    public static final MapCodec<SwordRackBlock> CODEC = simpleCodec(SwordRackBlock::new);
    /** As long as the block is wide, so that racks side by side do not cross swords. */
    private static final List<Spot> SPOTS = List.of(new Spot(8.0, 11.5, 8.0, 0.75F, Lie.BLADE), new Spot(8.0, 6.5, 8.0, 0.75F, Lie.BLADE));
    private static final VoxelShape ACROSS_X = box(1.0, 0.0, 5.0, 15.0, 14.0, 11.0), ACROSS_Z = box(5.0, 0.0, 1.0, 11.0, 14.0, 15.0);

    public SwordRackBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SwordRackBlock> codec() {
        return CODEC;
    }

    @Override
    public List<Spot> spots() {
        return SPOTS;
    }

    @Override
    public boolean takes(ItemStack stack) {
        return stack.is(BleachTags.SWORD_RACK_HOLDS);
    }

    @Override
    protected int spotAt(double across, double up) {
        return up > 0.55 ? 0 : 1;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ACROSS_X : ACROSS_Z;
    }
}
