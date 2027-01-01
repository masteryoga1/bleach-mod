package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.BleachTags;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A tank in which up to four spirit fish swim about. Tanks that touch, beside or over each other, have no glass between them and are one
 * large one. It shines a little by itself. Its water is only a look, as a goldfish bowl's.
 */
public final class FishTankBlock extends DisplayBlock {
    public static final MapCodec<FishTankBlock> CODEC = simpleCodec(FishTankBlock::new);
    /** Whether there is another to this side. */
    public static final Map<Direction, BooleanProperty> JOINS = PipeBlock.PROPERTY_BY_DIRECTION;
    /** Where each swims about (the first at the left, as seen from the front), and how large it is there ({@code TankFish} draws them). */
    private static final List<Spot> SPOTS = List.of(new Spot(11.5, 11.0, 10.5, 0.44F, Lie.STANDING), new Spot(4.5, 10.0, 6.0, 0.44F, Lie.STANDING),
            new Spot(11.5, 6.0, 5.0, 0.44F, Lie.STANDING), new Spot(4.5, 5.5, 11.5, 0.44F, Lie.STANDING));

    public FishTankBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState();
        for (BooleanProperty join : JOINS.values()) {
            state = state.setValue(join, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<FishTankBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        JOINS.values().forEach(builder::add);
    }

    @Override
    public List<Spot> spots() {
        return SPOTS;
    }

    @Override
    public boolean takes(ItemStack stack) {
        return stack.is(BleachTags.SPIRIT_FISH);
    }

    @Override
    protected int spotAt(double across, double up) {
        return (across < 0.5 ? 0 : 1) + (up > 0.5 ? 0 : 2);
    }

    @Override
    protected SoundEvent sound(boolean in) {
        return in ? SoundEvents.BUCKET_EMPTY_FISH : SoundEvents.BUCKET_FILL_FISH;
    }

    /** A fish there is no room for is not eaten, as it would be with the button held down. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult used = super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (used != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION || hand != InteractionHand.MAIN_HAND || !takes(stack) || !player.mayBuild()) {
            return used;
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.bleach.fish.tank_full"), true);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected void shown(ServerPlayer player, ItemStack stack) {
        Milestones.grant(player, Milestones.FISH_TANK);
    }

    // ---- Side by side ----

    /** Its fish swim past whoever sets it down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()), context.getLevel(), context.getClickedPos());
    }

    private BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> join : JOINS.entrySet()) {
            state = state.setValue(join.getValue(), level.getBlockState(pos.relative(join.getKey())).is(this));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction from, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos other) {
        return state.setValue(JOINS.get(from), neighbour.is(this));
    }

    /** What is to each side of it goes along as it is turned. */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState to = super.rotate(state, rotation);
        for (Direction side : Direction.values()) {
            to = to.setValue(JOINS.get(rotation.rotate(side)), state.getValue(JOINS.get(side)));
        }
        return to;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState to = state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        for (Direction side : Direction.values()) {
            to = to.setValue(JOINS.get(mirror.mirror(side)), state.getValue(JOINS.get(side)));
        }
        return to;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
