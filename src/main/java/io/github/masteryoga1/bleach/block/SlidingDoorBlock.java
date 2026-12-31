package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A paper door that slides: a door in all it does, but opened it runs along the wall on the side a door would have its hinge,
 * past a pane or into a whole block there, and leaves only its edge in the way. Two that meet open and shut together by hand.
 */
public final class SlidingDoorBlock extends DoorBlock {
    public static final MapCodec<SlidingDoorBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockSetType.CODEC.fieldOf("block_set_type").forGetter(SlidingDoorBlock::type), propertiesCodec()).apply(instance, SlidingDoorBlock::new));
    /** Its track, this far in from the side of whoever set it down, before a pane's middle; how thick it is; the edge that is left when open. */
    private static final double TRACK = 4.0, THICK = 2.0, EDGE = 2.0;

    public SlidingDoorBlock(BlockSetType type, Properties properties) {
        super(type, properties);
    }

    @Override
    public MapCodec<SlidingDoorBlock> codec() {
        return CODEC;
    }

    /** The side it slides to: the left of whoever set it down, or the right. */
    private static Direction slidesTo(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(HINGE) == DoorHingeSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING), to = slidesTo(state);
        double near = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? TRACK : 16.0 - TRACK - THICK;
        double from = 0.0, end = 16.0;
        if (state.getValue(OPEN)) {
            boolean low = to.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
            from = low ? 0.0 : 16.0 - EDGE;
            end = low ? EDGE : 16.0;
        }
        return facing.getAxis() == Direction.Axis.X ? box(near, 0.0, from, near + THICK, 16.0, end) : box(from, 0.0, near, end, 16.0, near + THICK);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult result = super.useWithoutItem(state, level, pos, player, hit);
        BlockPos beside = pos.relative(slidesTo(state).getOpposite());
        BlockState other = level.getBlockState(beside);
        boolean open = !state.getValue(OPEN);
        // The other of the two shuts against this one: it slides the other way.
        if (result.consumesAction() && other.is(this) && other.getValue(FACING) == state.getValue(FACING) && other.getValue(HALF) == state.getValue(HALF)
                && other.getValue(HINGE) != state.getValue(HINGE) && other.getValue(OPEN) != open) {
            level.setBlock(beside, other.setValue(OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.sliding_door").withStyle(ChatFormatting.GRAY));
    }
}
