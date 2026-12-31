package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.WonBy;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A trophy put up: a stand with its picture on it, that faces whoever set it down. Used, it says who won it and when. Broken,
 * even by hand, it gives itself back with its winner's name, so it needs no loot table.
 */
public final class TrophyBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<TrophyBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(Trophy::values).fieldOf("trophy").forGetter(TrophyBlock::trophy), propertiesCodec())
            .apply(instance, TrophyBlock::new));
    /** The stand, and over it the picture, which is flat: across the way it faces. */
    private static final VoxelShape STAND = Shapes.or(box(3.0, 0.0, 3.0, 13.0, 1.0, 13.0), box(3.5, 1.0, 3.5, 12.5, 5.5, 12.5)),
            ACROSS_X = Shapes.or(STAND, box(3.0, 5.5, 6.5, 13.0, 16.0, 9.5)), ACROSS_Z = Shapes.or(STAND, box(6.5, 5.5, 3.0, 9.5, 16.0, 13.0));

    private final Trophy trophy;

    public TrophyBlock(Trophy trophy, Properties properties) {
        super(properties);
        this.trophy = trophy;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Trophy trophy() {
        return trophy;
    }

    @Override
    protected MapCodec<TrophyBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ACROSS_X : ACROSS_Z;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrophyBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player) {
            Milestones.grant(player, Milestones.TROPHY);
        }
    }

    /** Says who won it, with a glint. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel world) {
            WonBy won = level.getBlockEntity(pos) instanceof TrophyBlockEntity stood ? stood.wonBy() : null;
            player.displayClientMessage(won == null ? getName() : Component.translatable("message.bleach.trophy.look", getName(), won.line()), true);
            world.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
            world.sendParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.3, 0.25, 0.3, 0.0);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Itself, with all that was on the item it was set down from. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(stack(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return stack(level.getBlockEntity(pos));
    }

    private ItemStack stack(@Nullable BlockEntity stood) {
        ItemStack stack = new ItemStack(this);
        if (stood != null) {
            stack.applyComponents(stood.collectComponents());
        }
        return stack;
    }

    /** Who won it, else what has to be done for it. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        WonBy won = stack.get(ModComponents.WON_BY);
        tooltip.add((won == null ? trophy.how() : won.line()).copy().withStyle(ChatFormatting.GRAY));
    }
}
