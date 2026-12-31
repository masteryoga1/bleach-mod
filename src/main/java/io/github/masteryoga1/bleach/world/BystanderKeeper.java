package io.github.masteryoga1.bleach.world;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import io.github.masteryoga1.bleach.entity.Bystander;
import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import io.github.masteryoga1.bleach.entity.Roka;
import io.github.masteryoga1.bleach.entity.Tessai;
import io.github.masteryoga1.bleach.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Keeps those who fight nobody where they belong, Orihime in her cell and Roka in the medical wing of Las Noches, and Tessai
 * in the Urahara Shop, as {@link RoyalKeeper} keeps the Royal Guard: never saved, each goes with her chunk and is there again as that comes back.
 */
public final class BystanderKeeper {
    /** How far to Kisuke Urahara's right Tessai stands, in blocks. */
    private static final int TESSAI_ASIDE = 5;

    private BystanderKeeper() {
    }

    /** Once a second, never on the game-test server, whose tests keep them by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel hueco = event.getServer().getLevel(BleachWorlds.HUECO_MUNDO);
        if (hueco != null && event.getServer().getTickCount() % 20 == 0 && !(event.getServer() instanceof GameTestServer)) {
            OrihimeKeeper.keep(hueco, HuecoMundoPlan.ORIHIME_POST);
            roka(hueco, HuecoMundoPlan.ROKA_POST);
        }
    }

    /** One look at this place for Roka ({@link #keep}). */
    @Nullable
    public static Roka roka(ServerLevel hueco, Vec3 post) {
        return keep(hueco, post, HuecoMundoPlan.ROKA_YAW, ModEntities.ROKA.get(), Roka.class);
    }

    /**
     * One look at this place: she who stands there after it, or null while its chunk is not ready, or where there is no
     * floor under it, as before her walls stand. There is one of each. Loads no chunk.
     */
    @Nullable
    static <T extends Bystander> T keep(ServerLevel hueco, Vec3 post, float yaw, EntityType<T> type, Class<T> kind) {
        return keep(hueco, post, yaw, type, kind, EntityType.getKey(type).toString());
    }

    /**
     * One look for Tessai beside Kisuke Urahara, behind the counter of the shop he keeps, as far to his right as its open end:
     * so every shop has him, however long it has stood. Null for a Kisuke who keeps none.
     */
    @Nullable
    public static Tessai tessai(KisukeUrahara host, ServerLevel level) {
        if (!host.keepsShop()) {
            return null;
        }
        Direction faces = Direction.fromYRot(host.getYRot()), right = faces.getClockWise();
        Vec3 post = Vec3.atBottomCenterOf(host.blockPosition().relative(right, TESSAI_ASIDE));
        Tessai him = keep(level, post, faces.toYRot(), ModEntities.TESSAI.get(), Tessai.class, "tessai@" + host.getUUID());
        if (him != null) {
            him.worksFor(host);
        }
        return him;
    }

    /** The same for one of several, whom this name of its own tells from the rest. */
    @Nullable
    private static <T extends Bystander> T keep(ServerLevel hueco, Vec3 post, float yaw, EntityType<T> type, Class<T> kind,
                                                String name) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(post));
        if (hueco.getChunkSource().getChunkNow(chunk.x, chunk.z) == null || !hueco.areEntitiesLoaded(chunk.toLong())
                || !hueco.isPositionEntityTicking(chunk.getWorldPosition())) {
            return null;
        }
        UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
        T standing = kind.isInstance(hueco.getEntity(id)) ? kind.cast(hueco.getEntity(id)) : null;
        if (!hueco.getBlockState(BlockPos.containing(post).below()).blocksMotion()) {
            if (standing != null) {
                standing.discard();
            }
            return null;
        }
        T her = standing != null ? standing : type.create(hueco);
        if (her == null) {
            return null;
        }
        if (!her.position().equals(post)) {
            her.moveTo(post.x, post.y, post.z, yaw, 0.0F);
        }
        if (standing != null) {
            return standing;
        }
        her.setUUID(id);
        return hueco.tryAddFreshEntityWithPassengers(her) ? her : null;
    }
}
