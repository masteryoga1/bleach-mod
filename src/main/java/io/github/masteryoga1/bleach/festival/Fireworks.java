package io.github.masteryoga1.bleach.festival;

import io.github.masteryoga1.bleach.network.FireworkPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sends rockets up. The server says where each one goes up, where it bursts and into what, once, to whoever is near enough to
 * see it; each client flies it, bursts it and sounds it by itself ({@code client.FireworkSky}), so a whole show costs the server next
 * to nothing, and nothing of one is ever in the world.
 */
public final class Fireworks {
    /** How far off a player is still told of one. */
    public static final double SEEN = 192.0;
    /** How high one from a tube goes at least and at most, and the ticks it takes. */
    private static final int LEAST_HIGH = 26, MOST_HIGH = 34, RISES = 26;

    private Fireworks() {
    }

    /** Whether nothing is over this block but the sky. */
    public static boolean open(ServerLevel level, BlockPos from) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, from.getX(), from.getZ()) <= from.getY() + 1;
    }

    /** One straight up from here, as out of a tube. */
    public static void launch(ServerLevel level, Vec3 from, Firework kind) {
        RandomSource random = level.getRandom();
        Vec3 to = from.add(random.nextDouble() * 6.0 - 3.0, LEAST_HIGH + random.nextInt(MOST_HIGH - LEAST_HIGH + 1), random.nextDouble() * 6.0 - 3.0);
        launch(level, from, to, kind, RISES, 1.0F);
    }

    /** One from here that bursts there after so many ticks, so many times as big as most are. */
    public static void launch(ServerLevel level, Vec3 from, Vec3 to, Firework kind, int ticks, float size) {
        FireworkPayload told = new FireworkPayload(from.toVector3f(), to.toVector3f(), kind, ticks, size, level.getRandom().nextInt());
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(from) < SEEN * SEEN) {
                PacketDistributor.sendToPlayer(player, told);
            }
        }
    }
}
