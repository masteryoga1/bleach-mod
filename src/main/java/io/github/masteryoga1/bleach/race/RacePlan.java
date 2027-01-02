package io.github.masteryoga1.bleach.race;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.List;

/**
 * Every block of a race track, chunk by chunk, each at its place from the middle of it. It is laid anew before each race, so a
 * track is whole whatever was done to it, and is there in a world that is older than it; what is right already is left alone.
 */
public final class RacePlan {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final BlockPos middle;
    private final Long2ObjectMap<Long2ObjectMap<BlockState>> chunks = new Long2ObjectLinkedOpenHashMap<>();

    public RacePlan(BlockPos middle) {
        this.middle = middle;
    }

    public void set(int x, int y, int z, BlockState state) {
        int atX = middle.getX() + x, atZ = middle.getZ() + z;
        chunks.computeIfAbsent(ChunkPos.asLong(atX >> 4, atZ >> 4), key -> new Long2ObjectOpenHashMap<>())
                .put(BlockPos.asLong(atX, middle.getY() + y, atZ), state);
    }

    /** All of this box, both its corners too. */
    public void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, BlockState state) {
        for (int x = fromX; x <= toX; x++) {
            for (int y = fromY; y <= toY; y++) {
                for (int z = fromZ; z <= toZ; z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    /** The chunks it has anything in. */
    public List<ChunkPos> chunks() {
        return chunks.keySet().longStream().mapToObj(ChunkPos::new).toList();
    }

    /** What is to be at this place, air where nothing is. */
    public BlockState at(BlockPos at) {
        Long2ObjectMap<BlockState> here = chunks.get(ChunkPos.asLong(at));
        return here == null ? AIR : here.getOrDefault(at.asLong(), AIR);
    }

    /** Makes this chunk what it is to be: all of the plan, and nothing else. */
    public void lay(ServerLevel level, LevelChunk chunk) {
        Long2ObjectMap<BlockState> here = chunks.get(chunk.getPos().toLong());
        if (here == null) {
            return;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        for (int index = 0; index < sections.length; index++) {
            if (sections[index].hasOnlyAir()) {
                continue;
            }
            int bottom = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int place = 0; place < 4096; place++) {
                at.set(chunk.getPos().getMinBlockX() + (place & 15), bottom + (place >> 8), chunk.getPos().getMinBlockZ() + (place >> 4 & 15));
                if (!sections[index].getBlockState(place & 15, place >> 8, place >> 4 & 15).isAir() && !here.containsKey(at.asLong())) {
                    level.setBlock(at, AIR, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        here.long2ObjectEntrySet().forEach(each -> {
            at.set(each.getLongKey());
            if (chunk.getBlockState(at) != each.getValue()) {
                level.setBlock(at, each.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
    }
}
