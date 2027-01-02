package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.squad.SquadFlags;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A squad's flag on a pole in the ground, or, as {@link Wall}, hung on a wall: small, or a giant one that is seen from far. Only its foot is a block; pole and cloth
 * are drawn by the client, and nobody bumps into them. Used, it opens its squad's page or says whose it is. Broken, it gives itself back with its mark.
 */
public class SquadFlagBlock extends BaseEntityBlock {
    /** How large a flag is: how far its cloth reaches from the pole and down, and how high the pole is, in blocks. */
    public enum Size implements StringRepresentable {
        SMALL("small", 1.6F, 2.75F), GIANT("giant", 4.0F, 6.0F);

        private final String name;
        private final float wide, pole;

        Size(String name, float wide, float pole) {
            this.name = name;
            this.wide = wide;
            this.pole = pole;
        }

        public float wide() {
            return wide;
        }

        /** As high as its 32 by 20 dots make it. */
        public float high() {
            return wide * 20.0F / 32.0F;
        }

        public float pole() {
            return pole;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<SquadFlagBlock> CODEC = codec(SquadFlagBlock::new);
    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
    private static final VoxelShape FOOT = box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);

    private final Size size;

    public SquadFlagBlock(Size size, Properties properties) {
        super(properties);
        this.size = size;
        registerDefaultState(first());
    }

    protected static <T extends SquadFlagBlock> MapCodec<T> codec(java.util.function.BiFunction<Size, Properties, T> maker) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(StringRepresentable.fromEnum(Size::values).fieldOf("size").forGetter(SquadFlagBlock::size), propertiesCodec())
                .apply(instance, maker));
    }

    /** What it is when nothing else is said. */
    protected BlockState first() {
        return stateDefinition.any().setValue(ROTATION, 0);
    }

    public final Size size() {
        return size;
    }

    /** Which way its front looks, as a yaw. */
    public float yaw(BlockState state) {
        return RotationSegment.convertToDegrees(state.getValue(ROTATION));
    }

    @Override
    protected MapCodec<? extends SquadFlagBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    /** It looks at whoever puts it up. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(ROTATION, RotationSegment.convertToSegment(context.getRotation() + 180.0F));
    }

    /** Where what holds it is, from it. */
    protected Direction held(BlockState state) {
        return Direction.DOWN;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(held(state))).isSolid();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos from) {
        return side == held(state) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, beside, level, pos, from);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FOOT;
    }

    @Override
    public boolean isPossibleToRespawnInThis(BlockState state) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SquadFlagBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof SquadFlagBlockEntity flag) {
            SquadFlags.putUp(player, flag);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer soul && level.getBlockEntity(pos) instanceof SquadFlagBlockEntity flag) {
            SquadFlags.used(soul, flag);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(stack(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return stack(level.getBlockEntity(pos));
    }

    private ItemStack stack(@Nullable BlockEntity flag) {
        ItemStack stack = new ItemStack(this);
        if (flag != null) {
            stack.applyComponents(flag.collectComponents());
        }
        return stack;
    }

    /** Hung flat on a wall by a bar along its upper edge. */
    public static final class Wall extends SquadFlagBlock {
        public static final MapCodec<Wall> CODEC = codec(Wall::new);

        public Wall(Size size, Properties properties) {
            super(size, properties);
        }

        @Override
        protected BlockState first() {
            return stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        }

        @Override
        public float yaw(BlockState state) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        }

        @Override
        protected MapCodec<Wall> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.HORIZONTAL_FACING);
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            for (Direction looks : context.getNearestLookingDirections()) {
                if (looks.getAxis().isHorizontal()) {
                    BlockState state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, looks.getOpposite());
                    if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                        return state;
                    }
                }
            }
            return null;
        }

        @Override
        protected Direction held(BlockState state) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                case SOUTH -> box(0.0, 0.0, 0.0, 16.0, 16.0, 2.0);
                case WEST -> box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0);
                case EAST -> box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0);
                default -> box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0);
            };
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
    }
}
