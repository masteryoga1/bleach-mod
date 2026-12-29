package io.github.masteryoga1.bleach.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * A named Espada's ground in Las Noches, his palace's ground and region, read from the palace, and his post on it. In
 * Hueco Mundo he fights only souls on it, keeps to it, lands his Sonído only on it, takes no soul's own blow struck from
 * beyond it and shows his bar only to souls on it, and no resident walks, lands or fights on any Espada's ground
 * ({@link #onAny}). Out of Hueco Mundo none of it is asked. A cell counts only in the box's columns, from its floor up,
 * and in the region: the box's upper corners past the dome are the shell's, never his ground.
 */
public record EspadaGround(HuecoMundoPlan.Palace palace, Vec3 post, float yaw) {
    /** The Sexta's: his palace's dais and all on it, his post before his hall's north door, facing north. */
    public static final EspadaGround SEXTA = new EspadaGround(HuecoMundoPlan.Palace.SEXTA, HuecoMundoPlan.SEXTA_POST,
            HuecoMundoPlan.SEXTA_YAW);
    /** Aaroniero's: his hall and all on its dais, his post at its dark end, facing its door, south. */
    public static final EspadaGround AARONIERO = new EspadaGround(HuecoMundoPlan.Palace.AARONIERO,
            HuecoMundoPlan.AARONIERO_POST, HuecoMundoPlan.AARONIERO_YAW);
    /**
     * Szayelaporro's: his room under the halls' floor and its doorway, but not the stair down to it, his post among its
     * tanks, facing the door, east.
     */
    public static final EspadaGround SZAYELAPORRO = new EspadaGround(HuecoMundoPlan.Palace.LABORATORY,
            HuecoMundoPlan.SZAYELAPORRO_POST, HuecoMundoPlan.SZAYELAPORRO_YAW);
    /** Zommari's: his hall, open to the corridor, his post at the middle of its eight pillars, facing the corridor, north. */
    public static final EspadaGround ZOMMARI = new EspadaGround(HuecoMundoPlan.Palace.ZOMMARI,
            HuecoMundoPlan.ZOMMARI_POST, HuecoMundoPlan.ZOMMARI_YAW);
    /** Nnoitra's: the halls' bare floor, open on every side, his post at its middle, facing the south corridor, west. */
    public static final EspadaGround NNOITRA = new EspadaGround(HuecoMundoPlan.Palace.NNOITRA,
            HuecoMundoPlan.NNOITRA_POST, HuecoMundoPlan.NNOITRA_YAW);
    /** Ulquiorra's: the terrace on the dome and its two stairs, not the door, his post before that, facing it, south. */
    public static final EspadaGround ULQUIORRA = new EspadaGround(HuecoMundoPlan.Palace.CROWN,
            HuecoMundoPlan.ULQUIORRA_POST, HuecoMundoPlan.ULQUIORRA_YAW);
    /** Yammy's: the halls' bare floor, open on every side, his post where the dome is higher, facing south. */
    public static final EspadaGround YAMMY = new EspadaGround(HuecoMundoPlan.Palace.YAMMY,
            HuecoMundoPlan.YAMMY_POST, HuecoMundoPlan.YAMMY_YAW);
    /** Harribel's: her court by the great tower, outside the dome, her post at its middle, facing west. */
    public static final EspadaGround HARRIBEL = new EspadaGround(HuecoMundoPlan.Palace.HARRIBEL,
            HuecoMundoPlan.HARRIBEL_POST, HuecoMundoPlan.HARRIBEL_YAW);
    /** Baraggan's: his open hall by the great tower, outside the dome, his post on his throne, facing west. */
    public static final EspadaGround BARAGGAN = new EspadaGround(HuecoMundoPlan.Palace.BARAGGAN,
            HuecoMundoPlan.BARAGGAN_POST, HuecoMundoPlan.BARAGGAN_YAW);
    /** Starrk's: the mound and its ribs by the great tower, outside the dome, his post on the bed, facing east. */
    public static final EspadaGround STARRK = new EspadaGround(HuecoMundoPlan.Palace.STARRK,
            HuecoMundoPlan.STARRK_POST, HuecoMundoPlan.STARRK_YAW);
    /** Dordoni's: his hall in Tres Cifras, outside the dome, his post at its middle, facing east. */
    public static final EspadaGround DORDONI = new EspadaGround(HuecoMundoPlan.Palace.DORDONI,
            HuecoMundoPlan.DORDONI_POST, HuecoMundoPlan.DORDONI_YAW);
    /** Cirucci's: her hall in Tres Cifras, her post at its middle, facing east. */
    public static final EspadaGround CIRUCCI = new EspadaGround(HuecoMundoPlan.Palace.CIRUCCI,
            HuecoMundoPlan.CIRUCCI_POST, HuecoMundoPlan.CIRUCCI_YAW);
    /** Gantenbainne's: his hall in Tres Cifras, his post at its middle, facing east. */
    public static final EspadaGround GANTENBAINNE = new EspadaGround(HuecoMundoPlan.Palace.GANTENBAINNE,
            HuecoMundoPlan.GANTENBAINNE_POST, HuecoMundoPlan.GANTENBAINNE_YAW);
    /** Loly's and Menoly's: the one ground of Orihime's cell, with a post for each at the foot of its stair, facing south. */
    public static final EspadaGround LOLY = new EspadaGround(HuecoMundoPlan.Palace.CELL, HuecoMundoPlan.LOLY_POST,
            HuecoMundoPlan.WARDENS_YAW), MENOLY = new EspadaGround(HuecoMundoPlan.Palace.CELL, HuecoMundoPlan.MENOLY_POST,
            HuecoMundoPlan.WARDENS_YAW);
    /** Wonderweiss's: Tōsen's control room, his post at its middle, facing the door, east. */
    public static final EspadaGround WONDERWEISS = new EspadaGround(HuecoMundoPlan.Palace.TOSEN,
            HuecoMundoPlan.WONDERWEISS_POST, HuecoMundoPlan.WONDERWEISS_YAW);
    /** How far past his ground's farthest corner from his post his bound's circle reaches. */
    private static final int BOUND_PAST = 2;

    /** His palace's ground: its columns, from its floor up, hold every cell of his. */
    public BoundingBox box() {
        return palace.ground();
    }

    /** The region his palace lays in, which holds every cell of his ground. */
    public HuecoMundoPlan.Region region() {
        return palace.region();
    }

    /**
     * How far from his post his bound's circle reaches: past every column of his ground, the farthest corner of its box
     * rounded up and 2 more, so the ground bounds him; the Sexta's is 24.
     */
    public int bound() {
        BoundingBox box = box();
        double dx = Math.max(post.x - box.minX(), box.maxX() + 1 - post.x);
        double dz = Math.max(post.z - box.minZ(), box.maxZ() + 1 - post.z);
        return (int) Math.ceil(Math.sqrt(dx * dx + dz * dz)) + BOUND_PAST;
    }

    /** Whether this cell is on it: in Hueco Mundo, in the box's columns, from its floor up, and in the region. */
    public boolean holds(Level level, BlockPos cell) {
        return level.dimension() == BleachWorlds.HUECO_MUNDO && palace.holds(cell.getX(), cell.getY(), cell.getZ());
    }

    /** Whether this cell is on any Espada's ground: each kept Espada's, as EspadaKeeper's list holds them. */
    public static boolean onAny(Level level, BlockPos cell) {
        return EspadaKeeper.kept().stream().anyMatch(keeper -> keeper.ground().holds(level, cell));
    }
}
