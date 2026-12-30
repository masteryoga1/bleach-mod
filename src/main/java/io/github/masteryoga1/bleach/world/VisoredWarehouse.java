package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.VisoredMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;

/**
 * The hideout of the Visored, {@code bleach:visored_warehouse}: an old warehouse, one in each Overworld ({@link RingHouse}). Its
 * ring is wider than that of Xcution's house and turned the same way by the same seed, so it lies past that, some 180 to 340
 * blocks on.
 */
public final class VisoredWarehouse {
    /** The template before its turn: 21 wide, 13 high and 19 deep, its gateway at the low z. */
    public static final Vec3i SIZE = new Vec3i(21, 13, 19);
    /** Before the gateway, outside the template. */
    public static final BlockPos DOOR = new BlockPos(10, 0, -1);
    public static final RingHouse HOUSE = new RingHouse("visored_warehouse", "The Visored's warehouse", SIZE, DOOR,
            living -> living instanceof VisoredMember);

    private VisoredWarehouse() {
    }
}
