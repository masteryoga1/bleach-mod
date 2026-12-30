package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Boss;
import io.github.masteryoga1.bleach.soul.BossLedger;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * One of the Sternritter at home in the room that is its own ({@link SilbernPlan#CHAMBERS} in Silbern, the keep's own for
 * the emperor's guard, and in Wahrwelt his right hand's and his own, {@link WahrweltPlan#THRONE_HALL}), as the ledger lists it ({@link Boss}).
 * Once a second, once every chunk of the room is loaded and ticks, its wait over and none of its bodies about, one is made at
 * its post, with the one id the ledger keeps for it. That body is saved with its chunk while it is in its room, with what its
 * medallion holds. How it keeps to its room is its own affair ({@link Sternritter}). One that comes with an invasion is no
 * body of this one's: felled, it leaves the room as it is.
 */
public final class SternritterKeeper implements Boss {
    private static final List<SternritterKeeper> ALL = List.of(new SternritterKeeper("bazz_b", ModEntities.BAZZ_B, 0),
            new SternritterKeeper("bambietta", ModEntities.BAMBIETTA, 1), new SternritterKeeper("as_nodt", ModEntities.AS_NODT, 2),
            new SternritterKeeper("mask_de_masculine", ModEntities.MASK_DE_MASCULINE, 3),
            new SternritterKeeper("candice", ModEntities.CANDICE, 4),
            new SternritterKeeper("askin", ModEntities.ASKIN, 5),
            new SternritterKeeper("gremmy", ModEntities.GREMMY, 6),
            new SternritterKeeper("lille_barro", ModEntities.LILLE_BARRO, SilbernPlan.TOP_FLOOR),
            new SternritterKeeper("pernida", ModEntities.PERNIDA, 7),
            new SternritterKeeper("gerard", ModEntities.GERARD, SilbernPlan.THRONE_HALL),
            new SternritterKeeper("haschwalth", ModEntities.HASCHWALTH, WahrweltPlan.SCALES),
            new SternritterKeeper("yhwach", ModEntities.YHWACH, WahrweltPlan.THRONE_HALL));

    private final String id;
    private final Supplier<? extends EntityType<? extends Sternritter>> type;
    private final SilbernPlan.Home home;

    private SternritterKeeper(String id, Supplier<? extends EntityType<? extends Sternritter>> type, int chamber) {
        this(id, type, SilbernPlan.CHAMBERS.get(chamber));
    }

    private SternritterKeeper(String id, Supplier<? extends EntityType<? extends Sternritter>> type, SilbernPlan.Home home) {
        this.id = id;
        this.type = type;
        this.home = home;
    }

    /** Every one with a room, in the order of the chambers, the emperor's guard and those of Wahrwelt after them. */
    public static List<SternritterKeeper> all() {
        return ALL;
    }

    /** Whether this one of them stands in its room, or would as soon as anyone came there: it is not lately felled. */
    public static boolean stands(MinecraftServer server, String id) {
        return BossLedger.get(server).mayCome(id, BossLedger.now(server));
    }

    /** The one whose body at home this is, or null for any other: one of an invasion's, or one an operator called. */
    @Nullable
    public static SternritterKeeper keeping(Sternritter body) {
        return ALL.stream().filter(keeper -> keeper.home.world() == body.level().dimension() && keeper.isBody(body)).findFirst().orElse(null);
    }

    /** Once a second, never on the game-test server, whose tests keep them by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 == 0 && !(server instanceof GameTestServer)) {
            for (SternritterKeeper keeper : ALL) {
                ServerLevel level = server.getLevel(keeper.home.world());
                if (level != null) {
                    keeper.keep(level);
                }
            }
        }
    }

    /** Makes its body in its room if one should stand there and none does: the body made, or null. */
    @Nullable
    public Sternritter keep(ServerLevel level) {
        return ready(level) && mayCome(level.getServer(), BossLedger.now(level.getServer())) ? make(level) : null;
    }

    /** Whether its room may hold it now: not in Peaceful, and each of its chunks loaded, creatures and all. Loads none. */
    private boolean ready(ServerLevel level) {
        int reach = home.reach();
        return level.getDifficulty() != Difficulty.PEACEFUL && ChunkPos.rangeClosed(
                new ChunkPos(home.middle().offset(-reach, 0, -reach)), new ChunkPos(home.middle().offset(reach, 0, reach)))
                .allMatch(pos -> level.getChunkSource().getChunkNow(pos.x, pos.z) != null && level.areEntitiesLoaded(pos.toLong())
                        && level.isPositionEntityTicking(pos.getWorldPosition()));
    }

    @Nullable
    private Sternritter make(ServerLevel level) {
        Sternritter body = type.get().create(level);
        if (body == null) {
            return null;
        }
        Vec3 post = post();
        body.moveTo(post.x, post.y, post.z, home.door().toYRot(), 0.0F);
        body.setYHeadRot(body.getYRot());
        body.setYBodyRot(body.getYRot());
        body.finalizeSpawn(level, level.getCurrentDifficultyAt(body.blockPosition()), MobSpawnType.STRUCTURE, null);
        body.setUUID(BossLedger.get(level.getServer()).keptId(id));
        return level.addFreshEntity(body) ? body : null;
    }

    /** The room it is at home in. */
    public SilbernPlan.Home home() {
        return home;
    }

    /** Where it stands there. */
    public Vec3 post() {
        return home.post();
    }

    // ---- The boss ----

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean isBody(LivingEntity entity) {
        return entity.getType() == type.get() && entity.level() instanceof ServerLevel level
                && entity.getUUID().equals(BossLedger.get(level.getServer()).kept(id));
    }

    @Override
    public int returnDays() {
        return BleachConfig.get(BleachConfig.STERNRITTER_RETURN_DAYS);
    }

    @Override
    public int present(MinecraftServer server) {
        UUID kept = BossLedger.get(server).kept(id);
        if (kept != null) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity body = level.getEntity(kept);
                if (body != null && body.isAlive()) {
                    return 1;
                }
            }
        }
        return 0;
    }

    /** Makes it in its room now, whatever its wait and wherever the player; refused while the room is not loaded. */
    @Override
    @Nullable
    public Component summon(MinecraftServer server, @Nullable ServerPlayer near) {
        ServerLevel level = server.getLevel(home.world());
        return level != null && ready(level) && make(level) != null ? null : Component.translatable(said() + "_unloaded", name());
    }

    @Override
    public Component summoned(@Nullable ServerPlayer near) {
        return Component.translatable(said(), name());
    }

    private String said() {
        return "commands.bleach.boss.summon." + (home.world() == BleachWorlds.WAHRWELT ? "wahrwelt" : "silbern");
    }
}
