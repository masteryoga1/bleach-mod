package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.Hell;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * One of Hell's great chains, hung from the top of the world down into the ground or the lava: upright links of black iron,
 * each turned a quarter from the last and hung through it.
 */
public final class HellChainFeature extends Feature<NoneFeatureConfiguration> {
    /** A link's height, and how far below one the next begins, so that its top bar lies in the hole of the one above. */
    static final int LINK = 7, STEP = 5;
    /** How far a link reaches to each side of the chain's middle. */
    static final int HALF = 2;
    /** How far into the ground it goes. */
    private static final int BURIED = 4;

    public HellChainFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int x = context.origin().getX(), z = context.origin().getZ();
        int foot = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - BURIED;
        BlockState iron = ModBlocks.BLACK_IRON.get().defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean turned = context.random().nextBoolean();
        for (int top = Hell.TOP - 1; top - LINK + 1 >= foot; top -= STEP, turned = !turned) {
            for (int down = 0; down < LINK; down++) {
                for (int across = -HALF; across <= HALF; across++) {
                    if (isIron(across, down)) {
                        setBlock(level, pos.set(turned ? x : x + across, top - down, turned ? z + across : z), iron);
                    }
                }
            }
        }
        return true;
    }

    /** Whether this cell of a link, so far across from its middle and so far down it, is iron: a ring with cut corners. */
    static boolean isIron(int across, int down) {
        int side = Math.abs(across);
        boolean end = down == 0 || down == LINK - 1;
        return end ? side < HALF : side == HALF || side == HALF - 1 && (down == 1 || down == LINK - 2);
    }
}
