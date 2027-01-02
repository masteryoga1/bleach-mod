package io.github.masteryoga1.bleach.snow;

import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;

/** What a client has been told of the snowball fight that is on ({@link SnowBattle}): who is on which side, and whether it has begun. Never anything on a server of its own. */
public final class SnowSides {
    private static volatile Map<UUID, SnowSide> sides = Map.of();
    private static volatile boolean begun;

    private SnowSides() {
    }

    /** What the server says. Only for a client. */
    public static void tell(Map<UUID, SnowSide> now, boolean has) {
        sides = Map.copyOf(now);
        begun = has;
    }

    @Nullable
    public static SnowSide of(Entity one) {
        return sides.get(one.getUUID());
    }

    /** Whether nobody may join any more until it is over. */
    public static boolean begun() {
        return begun;
    }
}
