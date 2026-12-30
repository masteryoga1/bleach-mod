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
import net.minecraft.core.Direction;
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
 * One of the Sternritter at home in Silbern, in the chamber that is its own ({@link SilbernPlan#CHAMBERS}), as the ledger
 * lists it ({@link Boss}). Once a second, once every chunk of the chamber is loaded and ticks, its wait over and none of
 * its bodies about, one is made before its seat, with the one id the ledger keeps for it. That body is saved with its
 * chunk while it is in its chamber, with what its medallion holds. How it keeps to its chamber is its own affair ({@link Sternritter}). One that
 * comes with an invasion is no body of this one's: felled, it leaves the chamber as it is.
 */
public final class SternritterKeeper implements Boss {
    private static final List<SternritterKeeper> ALL = List.of(new SternritterKeeper("bazz_b", ModEntities.BAZZ_B, 0),
            new SternritterKeeper("bambietta", ModEntities.BAMBIETTA, 1), new SternritterKeeper("as_nodt", ModEntities.AS_NODT, 2),
            new SternritterKeeper("mask_de_masculine", ModEntities.MASK_DE_MASCULINE, 3),
            new SternritterKeeper("candice", ModEntities.CANDICE, 4),
            new SternritterKeeper("askin", ModEntities.ASKIN, 5),
            new SternritterKeeper("gremmy", ModEntities.GREMMY, 6));
    /** How far from a chamber's middle, away from its door, its knight stands. */
    private static final int BEFORE_SEAT = 11;

    private final String id;
    private final Supplier<? extends EntityType<? extends Sternritter>> type;
    private final SilbernPlan.Chamber chamber;

    private SternritterKeeper(String id, Supplier<? extends EntityType<? extends Sternritter>> type, int chamber) {
        this.id = id;
        this.type = type;
        this.chamber = SilbernPlan.CHAMBERS.get(chamber);
    }

    /** Every one with a chamber, in the order of the chambers. */
    public static List<SternritterKeeper> all() {
        return ALL;
    }

    /** The one whose body at home this is, or null for any other: one of an invasion's, or one an operator called. */
    @Nullable
    public static SternritterKeeper keeping(Sternritter body) {
        return body.level().dimension() != BleachWorlds.SCHATTEN_BEREICH ? null
                : ALL.stream().filter(keeper -> keeper.isBody(body)).findFirst().orElse(null);
    }

    /** Once a second, never on the game-test server, whose tests keep them by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel shadow = server.getLevel(BleachWorlds.SCHATTEN_BEREICH);
        if (shadow != null && server.getTickCount() % 20 == 0 && !(server instanceof GameTestServer)) {
            ALL.forEach(keeper -> keeper.keep(shadow));
        }
    }

    /** Makes its body in its chamber if one should stand there and none does: the body made, or null. */
    @Nullable
    public Sternritter keep(ServerLevel shadow) {
        return ready(shadow) && mayCome(shadow.getServer(), BossLedger.now(shadow.getServer())) ? make(shadow) : null;
    }

    /** Whether its chamber may hold it now: not in Peaceful, and each of its chunks loaded, creatures and all. Loads none. */
    private boolean ready(ServerLevel shadow) {
        return shadow.getDifficulty() != Difficulty.PEACEFUL && ChunkPos.rangeClosed(new ChunkPos(chamber.middle()
                        .offset(-SilbernPlan.CHAMBER, 0, -SilbernPlan.CHAMBER)),
                new ChunkPos(chamber.middle().offset(SilbernPlan.CHAMBER, 0, SilbernPlan.CHAMBER)))
                .allMatch(pos -> shadow.getChunkSource().getChunkNow(pos.x, pos.z) != null && shadow.areEntitiesLoaded(pos.toLong())
                        && shadow.isPositionEntityTicking(pos.getWorldPosition()));
    }

    @Nullable
    private Sternritter make(ServerLevel shadow) {
        Sternritter body = type.get().create(shadow);
        if (body == null) {
            return null;
        }
        Vec3 post = post();
        body.moveTo(post.x, post.y, post.z, chamber.door().toYRot(), 0.0F);
        body.setYHeadRot(body.getYRot());
        body.setYBodyRot(body.getYRot());
        body.finalizeSpawn(shadow, shadow.getCurrentDifficultyAt(body.blockPosition()), MobSpawnType.STRUCTURE, null);
        body.setUUID(BossLedger.get(shadow.getServer()).keptId(id));
        return shadow.addFreshEntity(body) ? body : null;
    }

    public SilbernPlan.Chamber chamber() {
        return chamber;
    }

    /** Where it stands: before its seat, which is opposite the door. */
    public Vec3 post() {
        Direction in = chamber.door().getOpposite();
        return Vec3.atBottomCenterOf(chamber.middle().relative(in, BEFORE_SEAT));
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

    /** Makes it in its chamber now, whatever its wait and wherever the player; refused while the chamber is not loaded. */
    @Override
    @Nullable
    public Component summon(MinecraftServer server, @Nullable ServerPlayer near) {
        ServerLevel shadow = server.getLevel(BleachWorlds.SCHATTEN_BEREICH);
        return shadow != null && ready(shadow) && make(shadow) != null ? null
                : Component.translatable("commands.bleach.boss.summon.silbern_unloaded", name());
    }

    @Override
    public Component summoned(@Nullable ServerPlayer near) {
        return Component.translatable("commands.bleach.boss.summon.silbern", name());
    }
}
