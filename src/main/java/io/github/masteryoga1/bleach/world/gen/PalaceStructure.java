package io.github.masteryoga1.bleach.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.registry.ModWorldgen;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * {@code bleach:sexta_palace}, every palace's type: the palace its JSON names, one piece set out on its ground wherever
 * it is started; its set starts it in the centre's chunk, as the halls' does, and its step lays it after the halls.
 */
public final class PalaceStructure extends Structure {
    /** A palace by its id: one the table lacks is an error, so a structure naming it does not load. */
    private static final Codec<HuecoMundoPlan.Palace> PALACE = Codec.STRING.comapFlatMap(id -> {
        HuecoMundoPlan.Palace palace = HuecoMundoPlan.Palace.byId(id);
        return palace != null ? DataResult.success(palace) : DataResult.error(() -> "No palace " + id + " in Las Noches");
    }, HuecoMundoPlan.Palace::id);
    public static final MapCodec<PalaceStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), PALACE.fieldOf("palace").forGetter(structure -> structure.palace))
            .apply(instance, PalaceStructure::new));
    private final HuecoMundoPlan.Palace palace;

    public PalaceStructure(StructureSettings settings, HuecoMundoPlan.Palace palace) {
        super(settings);
        this.palace = palace;
    }

    /** The palace it sets out. */
    public HuecoMundoPlan.Palace palace() {
        return palace;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // The biome is read here, on the floor over the centre column, as the halls' is: las_noches.
        BlockPos centre = new BlockPos(0, HuecoMundoPlan.LEVEL_Y, 0);
        return Optional.of(new GenerationStub(centre, pieces -> pieces.addPiece(new PalacePiece(palace))));
    }

    @Override
    public StructureType<?> type() {
        return ModWorldgen.PALACE.get();
    }
}
