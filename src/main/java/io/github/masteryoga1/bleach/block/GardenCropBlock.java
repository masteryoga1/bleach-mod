package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A plant of the garden ({@link GardenPlant}). It grows as vanilla's crops do, in three steps. A hand on a ripe one picks it, and it
 * stays in the ground and grows again; who breaks it has all of it, and nothing stays.
 */
public class GardenCropBlock extends CropBlock {
    public static final MapCodec<GardenCropBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(GardenPlant::values).fieldOf("plant").forGetter(GardenCropBlock::plant), propertiesCodec()).apply(instance, GardenCropBlock::new));
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape[] SHAPES = {box(1.0, 0.0, 1.0, 15.0, 4.0, 15.0), box(1.0, 0.0, 1.0, 15.0, 8.0, 15.0), box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0), box(1.0, 0.0, 1.0, 15.0, 15.0, 15.0)};
    private final GardenPlant plant;

    public GardenCropBlock(GardenPlant plant, Properties properties) {
        super(properties);
        this.plant = plant;
    }

    @Override
    public MapCodec<? extends GardenCropBlock> codec() {
        return CODEC;
    }

    public GardenPlant plant() {
        return plant;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[getAge(state)];
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return GardenPlant.RIPE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return ModItems.GARDEN_CROPS.get(plant);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    /** How good it has it where it stands, as vanilla counts that: 1 is poor, 10 the best there is. */
    protected float thrives(BlockState state, ServerLevel level, BlockPos pos) {
        return getGrowthSpeed(state, level, pos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 1) || level.getRawBrightness(pos, 0) < 9 || isMaxAge(state)) {
            return;
        }
        // It has fewer steps to go than wheat, and takes the longer for each, as beetroot does.
        boolean grows = random.nextInt(3) != 0 && random.nextInt((int) (25.0F / thrives(state, level, pos)) + 1) == 0;
        if (CommonHooks.canCropGrow(level, pos, state, grows)) {
            level.setBlock(pos, state.setValue(AGE, getAge(state) + 1), 2);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(getMaxAge(), getAge(state) + getBonemealAgeIncrease(level))), 2);
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return super.getBonemealAgeIncrease(level) / 3;
    }

    /** Water out of a can is for it, and not a hand that picks. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.is(ModItems.WATERING_CAN) ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isMaxAge(state)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel here) {
            List<ItemStack> picked = Block.getDrops(state, here, pos, null, player, player.getMainHandItem());
            if (plant.isReplanted()) {
                // One of them goes back into the ground.
                picked.stream().filter(stack -> stack.is(getBaseSeedId().asItem())).findFirst().ifPresent(stack -> stack.shrink(1));
            }
            picked.forEach(stack -> popResource(here, pos, stack));
            BlockState left = state.setValue(AGE, plant.after());
            here.setBlock(pos, left, 2);
            here.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, left));
            here.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + here.random.nextFloat() * 0.4F);
            picked(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        if (isMaxAge(state)) {
            picked(player);
        }
    }

    private void picked(Player player) {
        if (player instanceof ServerPlayer gardener) {
            Garden.note(gardener, plant.getSerializedName());
            Milestones.grant(gardener, Milestones.GARDEN);
        }
    }
}
