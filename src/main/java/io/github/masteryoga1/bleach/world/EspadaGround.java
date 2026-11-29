package io.github.masteryoga1.bleach.world;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * A named Espada's ground in Las Noches, the columns of his palace under the dome, and his post on it. In Hueco Mundo he
 * fights only souls on it, keeps to it, lands his Sonído only on it, takes no soul's own blow struck from beyond it and
 * shows his bar only to souls on it, and no resident walks, lands or fights on any Espada's ground ({@link #onAny}).
 * Out of Hueco Mundo none of it is asked. The box's upper corners past the dome are the shell's, never his ground: a
 * cell counts only where it is enclosed.
 */
public record EspadaGround(BoundingBox box, Vec3 post, float yaw) {
    /** The Sexta's: his palace's dais and all on it, his post before his hall's north door, facing north. */
    public static final EspadaGround SEXTA = new EspadaGround(HuecoMundoPlan.SEXTA_GROUND, HuecoMundoPlan.SEXTA_POST,
            HuecoMundoPlan.SEXTA_YAW);
    /** How far from his post his bound's circle reaches: past every column of his ground, so the ground bounds him. */
    public static final int BOUND = 24;
    /** Every Espada's ground. */
    private static final List<EspadaGround> ALL = List.of(SEXTA);

    /** Whether this cell is on it: in Hueco Mundo, in its columns, from the floor up and under the dome. */
    public boolean holds(Level level, BlockPos cell) {
        return level.dimension() == BleachWorlds.HUECO_MUNDO && cell.getX() >= box.minX() && cell.getX() <= box.maxX()
                && cell.getZ() >= box.minZ() && cell.getZ() <= box.maxZ()
                && HuecoMundoPlan.enclosed(cell.getX(), cell.getY(), cell.getZ());
    }

    /** Whether this cell is on any Espada's ground. */
    public static boolean onAny(Level level, BlockPos cell) {
        return ALL.stream().anyMatch(ground -> ground.holds(level, cell));
    }
}
