package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Tsurigane;
import io.github.masteryoga1.bleach.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** Tsurigane's row in {@link BossLedger}: one at a time, brought by {@code /bleach boss tsurigane summon} for now. */
public final class TsuriganeComing implements Boss {
    public static final String ID = "tsurigane";
    public static final TsuriganeComing BOSS = new TsuriganeComing();
    /** How near and how far from the soul it is set down, how many spots are tried and how far up or down. */
    private static final double NEAREST = 10.0, FURTHEST = 18.0;
    private static final int TRIES = 24, RISE = 8;

    private TsuriganeComing() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isBody(LivingEntity entity) {
        return entity instanceof Tsurigane;
    }

    @Override
    public int returnDays() {
        return BleachConfig.get(BleachConfig.TSURIGANE_RETURN_DAYS);
    }

    @Override
    public int present(MinecraftServer server) {
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            count += level.getEntities(ModEntities.TSURIGANE.get(), Tsurigane::isAlive).size();
        }
        return count;
    }

    /** It is set down on open ground near the player, facing the player. */
    @Nullable
    @Override
    public Component summon(MinecraftServer server, @Nullable ServerPlayer near) {
        if (near == null) {
            return Component.translatable("commands.bleach.boss.summon.no_player", name());
        }
        return comeNear(near) != null ? null
                : Component.translatable("commands.bleach.boss.summon.no_ground", near.getDisplayName(), name());
    }

    /** Sets it down near this soul; null if there is no open ground or the world would not take it. */
    @Nullable
    public static Tsurigane comeNear(ServerPlayer soul) {
        ServerLevel level = soul.serverLevel();
        Vec3 spot = SpawnSpots.openGround(level, soul, ModEntities.TSURIGANE.get(), NEAREST, FURTHEST, TRIES, RISE);
        Tsurigane body = spot == null ? null : ModEntities.TSURIGANE.get().create(level);
        if (body == null) {
            return null;
        }
        body.moveTo(spot);
        body.lookAt(EntityAnchorArgument.Anchor.EYES, soul.getEyePosition());
        body.setYHeadRot(body.getYRot());
        EventHooks.finalizeMobSpawn(body, level, level.getCurrentDifficultyAt(BlockPos.containing(spot)),
                MobSpawnType.EVENT, null);
        return level.addFreshEntity(body) ? body : null;
    }
}
