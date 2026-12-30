package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.XcutionMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;

/**
 * The house Xcution lives in, {@code bleach:xcution_house}: a block of flats with a bar below and a library above, one in each
 * Overworld ({@link RingHouse}). Its ring is wider than the Urahara Shop's and turned the same way by the same seed, so it lies
 * past the shop, some 260 to 500 blocks on.
 */
public final class XcutionHouse {
    /** The template before its turn: 17 wide, 17 high and 15 deep, its door at the low z. */
    public static final Vec3i SIZE = new Vec3i(17, 17, 15);
    /** Before the door, outside the template. */
    public static final BlockPos DOOR = new BlockPos(8, 0, -1);
    public static final RingHouse HOUSE = new RingHouse("xcution_house", "Xcution's house", SIZE, DOOR,
            living -> living instanceof XcutionMember);

    private XcutionHouse() {
    }
}
