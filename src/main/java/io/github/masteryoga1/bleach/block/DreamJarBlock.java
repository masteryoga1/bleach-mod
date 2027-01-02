package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.story.DreamJar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A glass jar with a few dreams in it, which give a soft light. */
public final class DreamJarBlock extends Block {
    public static final MapCodec<DreamJarBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromValues(DreamJar::values).fieldOf("jar").forGetter(block -> block.jar), propertiesCodec()).apply(instance, DreamJarBlock::new));
    private static final VoxelShape SHAPE = Shapes.or(box(3.0, 0.0, 3.0, 13.0, 10.0, 13.0), box(4.0, 10.0, 4.0, 12.0, 14.2, 12.0));

    private final DreamJar jar;

    public DreamJarBlock(DreamJar jar, Properties properties) {
        super(properties);
        this.jar = jar;
    }

    @Override
    protected MapCodec<DreamJarBlock> codec() {
        return CODEC;
    }

    /** What walks goes round it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(new DustParticleOptions(Vec3.fromRGB24(jar.glow()).toVector3f(), 0.7F), pos.getX() + 0.15 + 0.7 * random.nextDouble(), pos.getY() + 0.3 + 0.8 * random.nextDouble(),
                    pos.getZ() + 0.15 + 0.7 * random.nextDouble(), 0.0, 0.02, 0.0);
        }
    }
}
