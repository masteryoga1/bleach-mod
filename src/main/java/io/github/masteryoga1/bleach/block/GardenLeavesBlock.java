package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The leaves of one of the garden's trees, which come down one by one as a cherry's do. */
public final class GardenLeavesBlock extends LeavesBlock {
    public static final MapCodec<GardenLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(GardenTree::values).fieldOf("tree").forGetter(block -> block.tree), propertiesCodec()).apply(instance, GardenLeavesBlock::new));
    private static final int SELDOM = 14;
    private final GardenTree tree;

    public GardenLeavesBlock(GardenTree tree, Properties properties) {
        super(properties);
        this.tree = tree;
    }

    @Override
    public MapCodec<GardenLeavesBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        BlockPos below = pos.below();
        if (random.nextInt(SELDOM) == 0 && !isFaceFull(level.getBlockState(below).getCollisionShape(level, below), Direction.UP)) {
            ParticleUtils.spawnParticleBelow(level, pos, random, ModParticles.FALLING.get(tree).get());
        }
    }
}
