package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.soul.SafeLanding;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;

/**
 * Hell: black rock in three steps over a sea of lava, under a red dark with no sky, hung with great black chains and strewn
 * with the bones of what died there. This is where a soul that comes into it is set down.
 */
public final class Hell {
    /** The world's top, out of which the chains hang. */
    public static final int TOP = 256;
    /** The lava's level: its highest block is the one below. */
    public static final int SEA_LEVEL = 40;
    /** How far over the lava a soul is set down at the least, so that it does not wake with its feet in it. */
    private static final int DRY = 4;
    /** How far over the bare ground the top of a column may lie: a rib, but not a link of a chain. */
    private static final int CLIMB = 12;
    /** The rings of columns looked at about the wanted one: so many blocks from one to the next, and so many of them. */
    private static final int RING = 12, RINGS = 24;
    /** How many columns that look dry are loaded and tried, each a chunk to make, before the look is given up. */
    private static final int LANDINGS = 8;

    private Hell() {
    }

    /**
     * Where a soul from this x and z is set down in Hell: on the ground of the nearest column that is dry, not on fire and
     * holds it, looked for in rings about its own; null if none near is. The columns are read off the generator, so that
     * only those that look dry have their chunks made.
     */
    @Nullable
    public static Vec3 landing(Entity soul, ServerLevel hell, double x, double z) {
        ChunkGenerator generator = hell.getChunkSource().getGenerator();
        RandomState noise = hell.getChunkSource().randomState();
        int tried = 0;
        for (int ring = 0; ring < RINGS; ring++) {
            int around = Math.max(1, ring * 6);
            for (int i = 0; i < around; i++) {
                double angle = Math.PI * 2.0 * i / around;
                int column = Mth.floor(x + Math.cos(angle) * ring * RING);
                int row = Mth.floor(z + Math.sin(angle) * ring * RING);
                int ground = generator.getBaseHeight(column, row, Heightmap.Types.OCEAN_FLOOR_WG, hell, noise);
                if (ground < SEA_LEVEL + DRY) {
                    continue;
                }
                hell.getChunk(column >> 4, row >> 4);
                int top = hell.getHeight(Heightmap.Types.MOTION_BLOCKING, column, row);
                Vec3 spot = top < SEA_LEVEL + DRY || top > ground + CLIMB || !hell.getFluidState(new BlockPos(column, top - 1, row)).isEmpty() ? null
                        : SafeLanding.landingSpot(soul, hell, new Vec3(column + 0.5, top, row + 0.5));
                if (spot != null) {
                    return spot;
                }
                if (++tried >= LANDINGS) {
                    return null;
                }
            }
        }
        return null;
    }
}
