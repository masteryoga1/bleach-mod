package io.github.masteryoga1.bleach.registry;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.gen.DangaiLaneFeature;
import io.github.masteryoga1.bleach.world.gen.HellBonesFeature;
import io.github.masteryoga1.bleach.world.gen.HellChainFeature;
import io.github.masteryoga1.bleach.world.gen.LasNochesHallsPiece;
import io.github.masteryoga1.bleach.world.gen.LasNochesHallsStructure;
import io.github.masteryoga1.bleach.world.gen.LasNochesPiece;
import io.github.masteryoga1.bleach.world.gen.LasNochesStructure;
import io.github.masteryoga1.bleach.world.gen.PalacePiece;
import io.github.masteryoga1.bleach.world.gen.PalaceStructure;
import io.github.masteryoga1.bleach.world.gen.RadialDensity;
import io.github.masteryoga1.bleach.world.gen.PondFeature;
import io.github.masteryoga1.bleach.world.gen.ReiokyuFeature;
import io.github.masteryoga1.bleach.world.gen.SchattenCityFeature;
import io.github.masteryoga1.bleach.world.gen.WahrweltFeature;
import io.github.masteryoga1.bleach.world.gen.SeireihekiFeature;
import io.github.masteryoga1.bleach.world.gen.SeireiteiStreetsFeature;
import io.github.masteryoga1.bleach.world.gen.SitePiece;
import io.github.masteryoga1.bleach.world.gen.SitePlacement;
import io.github.masteryoga1.bleach.world.gen.SiteStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's world-generation types: its density function, its features, the planned sites' placement, structure and
 * piece, and the structures and pieces of Las Noches' shell, halls and palaces.
 */
public final class ModWorldgen {
    public static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTION_TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, BleachMod.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, BleachMod.MODID);
    public static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, BleachMod.MODID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, BleachMod.MODID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, BleachMod.MODID);

    /** {@code bleach:radial}, which Soul Society's and Hueco Mundo's noise settings read. */
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<RadialDensity>> RADIAL =
            DENSITY_FUNCTION_TYPES.register("radial", () -> RadialDensity.DATA_CODEC);
    /** {@code bleach:seireiheki}, which the wall's biome places. */
    public static final DeferredHolder<Feature<?>, SeireihekiFeature> SEIREIHEKI =
            FEATURES.register("seireiheki", SeireihekiFeature::new);
    /** {@code bleach:seireitei_streets}, which Seireitei's biomes place after the Seireiheki. */
    public static final DeferredHolder<Feature<?>, SeireiteiStreetsFeature> SEIREITEI_STREETS =
            FEATURES.register("seireitei_streets", SeireiteiStreetsFeature::new);
    /** {@code bleach:dangai_lane}, which the Dangai's biome places. */
    public static final DeferredHolder<Feature<?>, DangaiLaneFeature> DANGAI_LANE =
            FEATURES.register("dangai_lane", DangaiLaneFeature::new);
    /** {@code bleach:pond}, which the Rukongai's biomes place. */
    public static final DeferredHolder<Feature<?>, PondFeature> POND = FEATURES.register("pond", PondFeature::new);

    /** {@code bleach:hell_chain} and {@code bleach:hell_bones}, which Hell's biome places. */
    public static final DeferredHolder<Feature<?>, HellChainFeature> HELL_CHAIN =
            FEATURES.register("hell_chain", HellChainFeature::new);
    public static final DeferredHolder<Feature<?>, HellBonesFeature> HELL_BONES =
            FEATURES.register("hell_bones", HellBonesFeature::new);
    /** {@code bleach:schatten_city}, which the Schatten Bereich's biome places. */
    public static final DeferredHolder<Feature<?>, SchattenCityFeature> SCHATTEN_CITY =
            FEATURES.register("schatten_city", SchattenCityFeature::new);
    /** {@code bleach:reiokyu}, which the Soul King Palace's biome places. */
    public static final DeferredHolder<Feature<?>, ReiokyuFeature> REIOKYU = FEATURES.register("reiokyu", ReiokyuFeature::new);
    /** {@code bleach:wahrwelt}, which Wahrwelt's biome places. */
    public static final DeferredHolder<Feature<?>, WahrweltFeature> WAHRWELT = FEATURES.register("wahrwelt", WahrweltFeature::new);
    /** {@code bleach:site}, where Soul Society's planned sites start. Saved in no chunk; registered for good all the same. */
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<SitePlacement>> SITE_PLACEMENT =
            STRUCTURE_PLACEMENTS.register("site", () -> (StructurePlacementType<SitePlacement>) () -> SitePlacement.CODEC);
    /** {@code bleach:site}, a planned building. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructureType<?>, StructureType<SiteStructure>> SITE =
            STRUCTURE_TYPES.register("site", () -> (StructureType<SiteStructure>) () -> SiteStructure.CODEC);
    /** {@code bleach:site}'s piece. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SITE_PIECE =
            STRUCTURE_PIECES.register("site", () -> (StructurePieceType.StructureTemplateType) SitePiece::new);
    /** {@code bleach:las_noches}, Las Noches' shell. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructureType<?>, StructureType<LasNochesStructure>> LAS_NOCHES =
            STRUCTURE_TYPES.register("las_noches", () -> (StructureType<LasNochesStructure>) () -> LasNochesStructure.CODEC);
    /** {@code bleach:las_noches}'s piece. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> LAS_NOCHES_PIECE =
            STRUCTURE_PIECES.register("las_noches", () -> (StructurePieceType.ContextlessType) LasNochesPiece::new);
    /** {@code bleach:las_noches_halls}, Las Noches' halls. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructureType<?>, StructureType<LasNochesHallsStructure>> LAS_NOCHES_HALLS =
            STRUCTURE_TYPES.register("las_noches_halls",
                    () -> (StructureType<LasNochesHallsStructure>) () -> LasNochesHallsStructure.CODEC);
    /** {@code bleach:las_noches_halls}'s piece. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> LAS_NOCHES_HALLS_PIECE =
            STRUCTURE_PIECES.register("las_noches_halls",
                    () -> (StructurePieceType.ContextlessType) LasNochesHallsPiece::new);
    /** {@code bleach:sexta_palace}, every palace's type: each one's JSON names it, so it is registered for good. */
    public static final DeferredHolder<StructureType<?>, StructureType<PalaceStructure>> PALACE =
            STRUCTURE_TYPES.register("sexta_palace", () -> (StructureType<PalaceStructure>) () -> PalaceStructure.CODEC);
    /** {@code bleach:sexta_palace}'s piece. Its id is saved in chunks, so it is registered for good. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PALACE_PIECE =
            STRUCTURE_PIECES.register("sexta_palace", () -> (StructurePieceType.ContextlessType) PalacePiece::new);

    private ModWorldgen() {
    }
}
