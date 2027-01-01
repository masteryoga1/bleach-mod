package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A sapling of one of the garden's trees ({@link GardenTree}). Who plants one has had that tree. */
public final class GardenSaplingBlock extends SaplingBlock {
    public static final MapCodec<GardenSaplingBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(GardenTree::values).fieldOf("tree").forGetter(block -> block.tree), propertiesCodec()).apply(instance, GardenSaplingBlock::new));
    private static final int FALLEN = 14;
    private static final int FAR = 3;
    private final GardenTree tree;

    public GardenSaplingBlock(GardenTree tree, Properties properties) {
        super(tree.grower(), properties);
        this.tree = tree;
    }

    @Override
    public MapCodec<GardenSaplingBlock> codec() {
        return CODEC;
    }

    /** A tree that has just grown has some of its leaves on the ground about it already. */
    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        super.advanceTree(level, pos, state, random);
        if (state.getValue(STAGE) == 0 || level.getBlockState(pos).is(this)) {
            return;
        }
        for (int i = 0; i < FALLEN; i++) {
            BlockPos at = pos.offset(random.nextInt(2 * FAR + 1) - FAR, 1, random.nextInt(2 * FAR + 1) - FAR);
            for (int down = 0; down < 3 && level.isLoaded(at) && level.isEmptyBlock(at); down++, at = at.below()) {
                // Only on earth as it is: never on a floor or a field.
                if (level.getBlockState(at.below()).is(BlockTags.DIRT)) {
                    level.setBlock(at, ModBlocks.FALLEN_LEAVES.get(tree).get().defaultBlockState().setValue(FallenLeavesBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
                            .setValue(FallenLeavesBlock.AMOUNT, 1 + random.nextInt(4)), UPDATE_ALL);
                    break;
                }
            }
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player) {
            Garden.note(player, tree.getSerializedName());
        }
    }
}
