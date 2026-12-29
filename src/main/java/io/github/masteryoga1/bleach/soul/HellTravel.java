package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.Hell;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The ways into Hell and out of it: where each sets a soul down, and what is remembered as it goes. */
public final class HellTravel {
    private HellTravel() {
    }

    /** Sets this soul down in Hell, at its own x and z or as near as it can stand; whether it was moved. */
    public static boolean enter(ServerPlayer soul) {
        ServerLevel hell = BleachWorlds.level(soul.server, BleachWorlds.HELL);
        return hell != null && soul.level() != hell && move(soul, hell, Hell.landing(soul, hell, soul.getX(), soul.getZ()));
    }

    /** Lets this soul out of Hell, to where it last left the Human World by a gate or as near as it can; whether it was. */
    public static boolean leave(ServerPlayer soul) {
        ServerLevel home = BleachWorlds.level(soul.server, Level.OVERWORLD);
        return home != null && soul.level() == BleachWorlds.level(soul.server, BleachWorlds.HELL)
                && move(soul, home, TravelEvents.gargantaHomeward(soul, home));
    }

    private static boolean move(ServerPlayer soul, ServerLevel to, @Nullable Vec3 spot) {
        if (spot == null || !soul.isAlive()) {
            return false;
        }
        GlobalPos left = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        soul.ejectPassengers();
        soul.teleportTo(to, spot.x, spot.y, spot.z, Set.of(), soul.getYRot(), soul.getXRot());
        // Another mod may refuse the change of world.
        if (soul.level() != to) {
            return false;
        }
        soul.resetFallDistance();
        TravelEvents.arrived(soul, left);
        return true;
    }
}
