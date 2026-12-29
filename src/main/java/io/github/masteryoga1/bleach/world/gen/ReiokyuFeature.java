package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.world.ReiokyuPlan.Island;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays the Soul King Palace's islands in its chunk as {@link io.github.masteryoga1.bleach.world.ReiokyuPlan} has them. */
public final class ReiokyuFeature extends Feature<NoneFeatureConfiguration> {
    public ReiokyuFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        ChunkPos chunk = new ChunkPos(context.origin());
        Brush world = Brush.of(context.level(), chunk, 0);
        boolean laid = false;
        for (Island island : Island.values()) {
            Brush brush = world.at(island.x, island.z, 1, Rotation.NONE).up(island.y);
            if (brush.touches(-island.radius, -island.radius, island.radius, island.radius)) {
                Reiokyu.draw(brush, chunk, island);
                laid = true;
            }
        }
        return laid;
    }
}
