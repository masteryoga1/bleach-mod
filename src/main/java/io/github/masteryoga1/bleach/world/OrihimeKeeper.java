package io.github.masteryoga1.bleach.world;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import io.github.masteryoga1.bleach.entity.Orihime;
import io.github.masteryoga1.bleach.entity.Warden;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Keeps Orihime in her cell ({@link HuecoMundoPlan#ORIHIME_POST}) as {@link RoyalKeeper} keeps the Royal Guard: never saved, she
 * goes with her chunk and is there again as that comes back.
 */
public final class OrihimeKeeper {
    private static final UUID ID = UUID.nameUUIDFromBytes("bleach:orihime".getBytes(StandardCharsets.UTF_8));

    private OrihimeKeeper() {
    }

    /** Once a second, never on the game-test server, whose tests keep her by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel hueco = event.getServer().getLevel(BleachWorlds.HUECO_MUNDO);
        if (hueco != null && event.getServer().getTickCount() % 20 == 0 && !(event.getServer() instanceof GameTestServer)) {
            keep(hueco, HuecoMundoPlan.ORIHIME_POST);
        }
    }

    /**
     * One look at this place: she who stands there after it, or null while its chunk is not ready, or where there is no
     * floor under it, as before her tower stands. Loads no chunk.
     */
    @Nullable
    public static Orihime keep(ServerLevel hueco, Vec3 post) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(post));
        if (hueco.getChunkSource().getChunkNow(chunk.x, chunk.z) == null || !hueco.areEntitiesLoaded(chunk.toLong())
                || !hueco.isPositionEntityTicking(chunk.getWorldPosition())) {
            return null;
        }
        Orihime standing = hueco.getEntity(ID) instanceof Orihime her ? her : null;
        if (!hueco.getBlockState(BlockPos.containing(post).below()).blocksMotion()) {
            if (standing != null) {
                standing.discard();
            }
            return null;
        }
        Orihime her = standing != null ? standing : ModEntities.ORIHIME.get().create(hueco);
        if (her == null) {
            return null;
        }
        if (!her.position().equals(post)) {
            her.moveTo(post.x, post.y, post.z, HuecoMundoPlan.ORIHIME_YAW, 0.0F);
        }
        if (standing != null) {
            return standing;
        }
        her.setUUID(ID);
        return hueco.tryAddFreshEntityWithPassengers(her) ? her : null;
    }

    /** Whether Loly or Menoly stands at her post in this world, not beaten. */
    public static boolean watched(ServerLevel level) {
        return List.of(EspadaKeeper.LOLY, EspadaKeeper.MENOLY).stream()
                .anyMatch(keeper -> level.getEntity(BossLedger.get(level.getServer()).keptId(keeper.id())) instanceof Warden warden
                        && warden.isAlive() && !warden.isBeaten());
    }
}
