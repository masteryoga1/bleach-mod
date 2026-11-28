package io.github.masteryoga1.bleach.world.gen;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.registry.ModWorldgen;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * {@code bleach:sexta_palace}: the Sexta's palace under Las Noches' dome, one piece set out on his ground wherever it is
 * started; its set starts it in the centre's chunk, as the halls' does, and its step lays it after the halls in each chunk.
 */
public final class SextaPalaceStructure extends Structure {
    public static final MapCodec<SextaPalaceStructure> CODEC = simpleCodec(SextaPalaceStructure::new);

    public SextaPalaceStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // The biome is read here, on the floor over the centre column, as the halls' is: las_noches.
        BlockPos centre = new BlockPos(0, HuecoMundoPlan.LEVEL_Y, 0);
        return Optional.of(new GenerationStub(centre, pieces -> pieces.addPiece(new SextaPalacePiece())));
    }

    @Override
    public StructureType<?> type() {
        return ModWorldgen.SEXTA_PALACE.get();
    }
}
