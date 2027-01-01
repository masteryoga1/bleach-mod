package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.trophy.WonBy;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A piece of furniture that things are put on to be seen ({@link DisplayBlockEntity} keeps them): used with a thing it takes, it
 * takes one of it; used with an empty hand, it gives one back. Broken, it lets go of all it holds. Fire leaves it alone, or what
 * is on it would burn.
 */
public abstract class DisplayBlock extends HorizontalDirectionalBlock implements EntityBlock {
    protected DisplayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** The places on it, for a piece that faces north. */
    public abstract List<Spot> spots();

    /** Whether it holds things like this one. */
    public boolean takes(ItemStack stack) {
        return true;
    }

    /** The place this point of it belongs to, across from 0 to 1 (seen from the front, from the left) and up from 0 to 1. */
    protected abstract int spotAt(double across, double up);

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Set against a wall it faces out of it, else whoever set it down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DisplayBlockEntity(pos, state);
    }

    private int spotAt(BlockState state, BlockPos pos, BlockHitResult hit) {
        // From the front, the left is the way that is clockwise of where it faces.
        Direction left = state.getValue(FACING).getClockWise();
        Vec3 at = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        return spotAt(0.5 - at.x * left.getStepX() - at.z * left.getStepZ(), at.y + 0.5);
    }

    /** Puts one of the held things on it, where it was clicked or else where there is room. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || stack.isEmpty() || !takes(stack) || !player.mayBuild() || !(level.getBlockEntity(pos) instanceof DisplayBlockEntity shown)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int spot = shown.near(spotAt(state, pos, hit), true);
        if (spot < 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ItemStack one = stack.consumeAndReturn(1, player);
            // A blade that is put away sleeps, as one on the ground does, and so does what a Fullbringer drew out.
            if (one.getItem() instanceof ZanpakutoItem && ShikaiEvents.lapses(ZanpakutoItem.blade(one))) {
                ShikaiEvents.lapseStack(one, level);
            }
            if (FullbringLogic.isReleased(one)) {
                FullbringEvents.seal(one);
            }
            shown.set(spot, one);
            level.playSound(null, pos, sound(true), SoundSource.BLOCKS, 1.0F, 1.0F);
            if (player instanceof ServerPlayer server) {
                shown(server, one);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Gives an empty hand one back, the one that was clicked or else another. A trophy says who won it as it comes off. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.mayBuild() || !(level.getBlockEntity(pos) instanceof DisplayBlockEntity shown)) {
            return InteractionResult.PASS;
        }
        int spot = shown.near(spotAt(state, pos, hit), false);
        if (spot < 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack taken = shown.set(spot, ItemStack.EMPTY);
            WonBy won = taken.get(ModComponents.WON_BY);
            if (won != null) {
                player.displayClientMessage(Component.translatable("message.bleach.trophy.look", taken.getHoverName(), won.line()), true);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, taken);
            level.playSound(null, pos, sound(false), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What is heard as something goes on it, or comes off. */
    protected SoundEvent sound(boolean in) {
        return in ? SoundEvents.ITEM_FRAME_ADD_ITEM : SoundEvents.ITEM_FRAME_REMOVE_ITEM;
    }

    /** This player has put this on it. */
    protected void shown(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof TrophyBlock) {
            Milestones.grant(player, Milestones.TROPHY);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof DisplayBlockEntity shown) {
            Containers.dropContents(level, pos, shown.items());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip." + getDescriptionId().substring("block.".length())).withStyle(ChatFormatting.GRAY));
    }

    /** A place for one thing: the middle of its foot, in pixels, how big it is shown there, and how it lies. */
    public record Spot(double x, double y, double z, float size, Lie lie) {
    }

    /** What stands is seen from the front; a flat thing on a table lies on its back; a blade rests with its point to one side. */
    public enum Lie {
        STANDING, FLAT, BLADE
    }
}
