package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Sand with lines raked into it, as in a garden of stones. A hoe rakes them into sand, and turns them: straight ones, and round the four corners. It does not fall. */
public final class RakedSandBlock extends Block {
    public static final MapCodec<RakedSandBlock> CODEC = simpleCodec(RakedSandBlock::new);
    public static final EnumProperty<Lines> LINES = EnumProperty.create("lines", Lines.class);

    /** Which way the lines run; the round ones go about the corner they are named for, clockwise from one to the next. */
    public enum Lines implements StringRepresentable {
        NORTH_SOUTH("north_south"), EAST_WEST("east_west"), NORTH_WEST("north_west"), NORTH_EAST("north_east"), SOUTH_EAST("south_east"), SOUTH_WEST("south_west");

        private final String name;

        Lines(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        static Lines along(Direction way) {
            return way.getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
        }

        private Lines turned(int quarters) {
            return ordinal() < 2 ? values()[(ordinal() + quarters) % 2] : values()[2 + (ordinal() - 2 + quarters) % 4];
        }
    }

    public RakedSandBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LINES, Lines.NORTH_SOUTH));
    }

    @Override
    protected MapCodec<RakedSandBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINES);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LINES, Lines.along(context.getHorizontalDirection()));
    }

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        return ability == ItemAbilities.HOE_TILL ? state.cycle(LINES) : super.getToolModifiedState(state, context, ability, simulate);
    }

    /** A hoe on the top of sand, with nothing on it, rakes lines along the way one looks. */
    public static void onTool(BlockEvent.BlockToolModificationEvent event) {
        UseOnContext context = event.getContext();
        if (event.getItemAbility() == ItemAbilities.HOE_TILL && event.getState().is(Blocks.SAND) && context.getClickedFace() == Direction.UP && context.getLevel().isEmptyBlock(context.getClickedPos().above())) {
            event.setFinalState(ModBlocks.RAKED_SAND.get().defaultBlockState().setValue(LINES, Lines.along(context.getHorizontalDirection())));
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(LINES, state.getValue(LINES).turned(rotation.ordinal()));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Lines lines = state.getValue(LINES);
        return switch (mirror) {
            case NONE -> state;
            // North and south change places.
            case LEFT_RIGHT -> state.setValue(LINES, switch (lines) {
                case NORTH_WEST -> Lines.SOUTH_WEST;
                case SOUTH_WEST -> Lines.NORTH_WEST;
                case NORTH_EAST -> Lines.SOUTH_EAST;
                case SOUTH_EAST -> Lines.NORTH_EAST;
                default -> lines;
            });
            case FRONT_BACK -> state.setValue(LINES, switch (lines) {
                case NORTH_WEST -> Lines.NORTH_EAST;
                case NORTH_EAST -> Lines.NORTH_WEST;
                case SOUTH_WEST -> Lines.SOUTH_EAST;
                case SOUTH_EAST -> Lines.SOUTH_WEST;
                default -> lines;
            });
        };
    }
}
