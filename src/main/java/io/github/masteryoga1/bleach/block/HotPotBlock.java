package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.soul.HollowPlayerEvents;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pot of good things on a small burner, for friends to eat of together ({@link Kitchen#share}): a hand on it takes a bowlful, and
 * after the last it is gone. On a low table it stands on the table's top, which is half a block lower than it would be: a hand on
 * that table is one on the pot.
 */
public final class HotPotBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<HotPotBlock> CODEC = simpleCodec(HotPotBlock::new);
    public static final int FULL = 6;
    public static final IntegerProperty BOWLS = IntegerProperty.create("bowls", 1, FULL);
    public static final BooleanProperty ON_TABLE = BooleanProperty.create("on_table");
    /** How much lower it is on a table, in blocks. */
    private static final double LOWER = 0.5;
    private static final VoxelShape SHAPE = box(1.5, 0.0, 1.5, 14.5, 10.0, 14.5), LOW_SHAPE = SHAPE.move(0.0, -LOWER, 0.0);

    public HotPotBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BOWLS, FULL).setValue(ON_TABLE, false));
    }

    @Override
    protected MapCodec<HotPotBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BOWLS, ON_TABLE);
    }

    private static boolean onTable(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof LowTableBlock;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(ON_TABLE, onTable(context.getLevel(), context.getClickedPos()));
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** What was on the table makes room for it. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && state.getValue(ON_TABLE) && level.getBlockEntity(pos.below()) instanceof DisplayBlockEntity table) {
            for (int i = 0; i < table.items().size(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), table.set(i, ItemStack.EMPTY));
            }
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return onTable(level, pos) || canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        if (from != Direction.DOWN) {
            return state;
        }
        return canSurvive(state, level, pos) ? state.setValue(ON_TABLE, onTable(level, pos)) : Blocks.AIR.defaultBlockState();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HotPotBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(ON_TABLE) ? LOW_SHAPE : SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // A mindless Gillian eats nothing but souls.
        if (player instanceof ServerPlayer guest && !HollowPlayerEvents.refusedMindless(guest)) {
            Kitchen.share(guest, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** One bowlful less in it. */
    public static void takeBowl(Level level, BlockPos pos, BlockState state) {
        int left = state.getValue(BOWLS) - 1;
        if (left > 0) {
            level.setBlockAndUpdate(pos, state.setValue(BOWLS, left));
        } else {
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(BOWLS) * 2;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.65 - (state.getValue(ON_TABLE) ? LOWER : 0.0), z = pos.getZ() + 0.5;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CLOUD, x + (random.nextDouble() - 0.5) * 0.4, y, z + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.04, 0.0);
        }
        if (random.nextInt(8) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.4F, 0.5F + random.nextFloat() * 0.3F, false);
        }
    }
}
