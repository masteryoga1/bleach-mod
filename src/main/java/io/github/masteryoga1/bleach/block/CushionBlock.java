package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.entity.Seat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A zabuton, a cushion for the floor. A player who uses it sits down on it ({@link Seat}), one at a time. */
public final class CushionBlock extends Block {
    public static final MapCodec<CushionBlock> CODEC = simpleCodec(CushionBlock::new);
    /** How high it is, in blocks. */
    public static final double HEIGHT = 3.0 / 16.0;
    private static final VoxelShape SHAPE = box(1.0, 0.0, 1.0, 15.0, HEIGHT * 16.0, 15.0);

    public CushionBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CushionBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** It lies on anything, as a carpet does, but not on nothing. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.isEmptyBlock(pos.below());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        return state.canSurvive(level, pos) ? super.updateShape(state, from, beside, level, pos, besidePos) : Blocks.AIR.defaultBlockState();
    }

    /** Not under a block, where the head would be in it. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() || player.isPassenger() || level.getBlockState(pos.above()).isSuffocating(level, pos.above())) {
            return InteractionResult.PASS;
        }
        return level instanceof ServerLevel server ? Seat.sit(server, pos, player) ? InteractionResult.CONSUME : InteractionResult.PASS : InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.cushion").withStyle(ChatFormatting.GRAY));
    }
}
