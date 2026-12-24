package io.github.masteryoga1.bleach.world.gen;

import io.github.masteryoga1.bleach.registry.ModWorldgen;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * {@code bleach:sexta_palace}'s one piece, every palace's: the palace it names over its box, laid cell by cell from
 * {@link HuecoMundoPlan.Palace#at} within each chunk's part of it, in the halls' blocks, so worldgen, a command and
 * the stamp lay the same.
 */
public final class PalacePiece extends StructurePiece {
    /** The version of the palace's table this piece lays, saved with it, so a later table can tell the chunks it laid. */
    public static final int PLAN = 1;
    /** Clients hear of each block; no neighbour's shape is updated, as the halls' piece lays. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final HuecoMundoPlan.Palace palace;
    private final int plan;

    public PalacePiece(HuecoMundoPlan.Palace palace) {
        // A copy, as a piece may move its own box.
        super(ModWorldgen.PALACE_PIECE.get(), 0, palace.box().moved(0, 0, 0));
        setOrientation(null);
        this.palace = palace;
        plan = PLAN;
    }

    /**
     * As saved in a chunk: its box, its palace, the Sexta's if it names none, as none did while his stood alone, and its
     * plan's version, the first if it names none; the plan gives every cell. A palace the table lacks drops the piece.
     */
    public PalacePiece(CompoundTag tag) {
        super(ModWorldgen.PALACE_PIECE.get(), tag);
        String id = tag.contains("Palace") ? tag.getString("Palace") : HuecoMundoPlan.Palace.SEXTA.id();
        palace = HuecoMundoPlan.Palace.byId(id);
        if (palace == null) {
            throw new IllegalArgumentException("No palace " + id + " in Las Noches");
        }
        plan = tag.contains("Plan") ? tag.getInt("Plan") : PLAN;
    }

    /** The palace this piece lays. */
    public HuecoMundoPlan.Palace palace() {
        return palace;
    }

    /** The version of the palace's table this piece was set out by. */
    public int plan() {
        return plan;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Palace", palace.id());
        tag.putInt("Plan", plan);
    }

    /** Lays the palace in this chunk's part of its ground and way, and leaves every other cell. */
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos pos, BlockPos pivot) {
        BoundingBox ground = getBoundingBox();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(chunk.minX(), ground.minX()); x <= Math.min(chunk.maxX(), ground.maxX()); x++) {
            for (int z = Math.max(chunk.minZ(), ground.minZ()); z <= Math.min(chunk.maxZ(), ground.maxZ()); z++) {
                for (int y = Math.max(chunk.minY(), ground.minY()); y <= Math.min(chunk.maxY(), ground.maxY()); y++) {
                    HuecoMundoPlan.Hall kind = palace.at(x, y, z);
                    if (kind != null) {
                        level.setBlock(at.set(x, y, z), LasNochesHallsPiece.state(kind), FLAGS);
                    }
                }
            }
        }
    }
}
