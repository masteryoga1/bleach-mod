package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.world.WahrweltPlan;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays Wahrwelt in its chunk as {@link WahrweltPlan} has it. */
public final class WahrweltFeature extends Feature<NoneFeatureConfiguration> {
    public WahrweltFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        ChunkPos chunk = new ChunkPos(context.origin());
        Brush brush = Brush.of(context.level(), chunk, WahrweltPlan.GROUND_Y);
        if (!brush.touches(-WahrweltPlan.POINT, -WahrweltPlan.POINT, WahrweltPlan.POINT, WahrweltPlan.POINT)) {
            return false;
        }
        new Wahrwelt(brush, chunk).draw();
        return true;
    }
}
