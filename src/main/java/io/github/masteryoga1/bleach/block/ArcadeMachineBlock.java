package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Yukio's arcade machine, two blocks high, its screen towards whoever set it down: a hand on it opens the Hollow arena's page ({@link ArenaPage}). */
public final class ArcadeMachineBlock extends TallBlock {
    public static final MapCodec<ArcadeMachineBlock> CODEC = simpleCodec(ArcadeMachineBlock::new);
    /** How far back from the front the halves begin. */
    private static final Map<Direction, VoxelShape> LOWER = shapes(1.0), UPPER = shapes(4.0);

    public ArcadeMachineBlock(Properties properties) {
        super(properties);
    }

    private static Map<Direction, VoxelShape> shapes(double front) {
        return Map.of(Direction.NORTH, box(0.0, 0.0, front, 16.0, 16.0, 16.0), Direction.SOUTH, box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0 - front),
                Direction.WEST, box(front, 0.0, 0.0, 16.0, 16.0, 16.0), Direction.EAST, box(0.0, 0.0, 0.0, 16.0 - front, 16.0, 16.0));
    }

    @Override
    protected MapCodec<ArcadeMachineBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER).get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer soul) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.7F, 1.6F);
            ArenaPage.open(soul);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.arcade_machine").withStyle(ChatFormatting.GRAY));
    }
}
