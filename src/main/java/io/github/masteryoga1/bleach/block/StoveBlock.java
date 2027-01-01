package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A kamado, a clay stove with an iron pot, that needs no fuel: a hand on it opens the kitchen's page ({@link Kitchen}), stirs the pot
 * while something cooks, and takes what is done ({@link StoveBlockEntity}).
 */
public final class StoveBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** What it is at: nothing, cooking, cooking and to be stirred now, or done, with the dish over its pot. */
    public enum Phase implements StringRepresentable {
        IDLE, COOKS, BUBBLES, READY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public boolean isHot() {
            return this == COOKS || this == BUBBLES;
        }
    }

    public static final MapCodec<StoveBlock> CODEC = simpleCodec(StoveBlock::new);
    public static final EnumProperty<Phase> PHASE = EnumProperty.create("phase", Phase.class);
    public static final int LIGHT = 11;
    private static final VoxelShape SHAPE = Shapes.or(box(0.0, 0.0, 0.0, 16.0, 11.0, 16.0), box(2.0, 11.0, 2.0, 14.0, 16.0, 14.0));

    public StoveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PHASE, Phase.IDLE));
    }

    @Override
    protected MapCodec<StoveBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PHASE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoveBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !state.getValue(PHASE).isHot() || type != ModBlockEntities.STOVE.get() ? null : (world, pos, here, stove) -> ((StoveBlockEntity) stove).tick();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer cook && level.getBlockEntity(pos) instanceof StoveBlockEntity stove) {
            switch (state.getValue(PHASE)) {
                case IDLE -> Kitchen.open(cook, pos);
                case COOKS, BUBBLES -> stove.stir(cook);
                case READY -> stove.serve(cook);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof StoveBlockEntity stove) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stove.dish());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    /** Fire in its mouth and steam over its pot, more of it when it wants to be stirred. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Phase phase = state.getValue(PHASE);
        if (!phase.isHot()) {
            return;
        }
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        if (random.nextInt(4) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.0F, false);
        }
        if (random.nextInt(2) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.5F, 0.6F + random.nextFloat() * 0.3F, false);
        }
        for (int i = phase == Phase.BUBBLES ? 4 : 2; i > 0; i--) {
            level.addParticle(ParticleTypes.CLOUD, x + (random.nextDouble() - 0.5) * 0.5, y + 1.05, z + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.06, 0.0);
        }
        Direction front = state.getValue(FACING);
        double aside = (random.nextDouble() - 0.5) * 0.35;
        level.addParticle(ParticleTypes.SMALL_FLAME, x + front.getStepX() * 0.52 + front.getStepZ() * aside, y + 0.2 + random.nextDouble() * 0.2, z + front.getStepZ() * 0.52 + front.getStepX() * aside, 0.0, 0.0, 0.0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.stove").withStyle(ChatFormatting.GRAY));
    }
}
