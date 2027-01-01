package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * When the Wandenreich comes by itself, for a soul worth its while ({@link #draws}): a patrol out of the shadows now and
 * then, whose leader carries a declaration of war, and seldom an invasion ({@link Invasion}). Each {@link #LOOK_TICKS}
 * each is drawn for each such soul on its own; after either that soul is left alone a while. Never on a game-test server.
 */
public final class WandenreichComing {
    static final int LOOK_TICKS = 600;
    /** How long after a patrol, and after an invasion, nothing more comes for that soul. */
    private static final int PATROL_REST = 12000, INVASION_REST = 36000;
    private static final double NEAREST = 20.0, FURTHEST = 36.0;
    private static final int TRIES = 24, RISE = 12, MINUTE = 1200, DAY = 24000;

    /** The world's time until which each soul is left alone. Not saved. */
    private static final Map<UUID, Long> RESTS = new ConcurrentHashMap<>();

    private WandenreichComing() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(WandenreichComing::onServerTick);
        bus.addListener((ServerStoppedEvent event) -> RESTS.clear());
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % LOOK_TICKS != 0 || server instanceof GameTestServer || leaderless(server)) {
            return;
        }
        for (ServerPlayer soul : server.getPlayerList().getPlayers()) {
            long now = soul.level().getGameTime();
            if (!draws(soul) || now < RESTS.getOrDefault(soul.getUUID(), 0L) || busy(soul)) {
                continue;
            }
            if (drawsInvasion(soul)
                    && soul.getRandom().nextDouble() < chance(BleachConfig.get(BleachConfig.INVASION_DAYS) * DAY)) {
                if (Invasion.begin(soul, Invasion.FIRST_TICKS) != null) {
                    RESTS.put(soul.getUUID(), now + INVASION_REST);
                }
            } else if (soul.getRandom().nextDouble() < chance(BleachConfig.get(BleachConfig.PATROL_MINUTES) * MINUTE)
                    && !patrol(soul, NEAREST, FURTHEST).isEmpty()) {
                RESTS.put(soul.getUUID(), now + PATROL_REST);
            }
        }
    }

    /** Whether the empire has no emperor now: from Yhwach's fall till he is on his throne again it marches on nobody. */
    public static boolean leaderless(MinecraftServer server) {
        return !SternritterKeeper.stands(server, "yhwach");
    }

    /**
     * Whether this soul has a fight like theirs about it already: an invasion, Grimmjow's raid, or the Exequias after it, or
     * the trouble or a story of Karakura Town; or whether it is at a festival there, which nobody disturbs.
     */
    public static boolean busy(ServerPlayer soul) {
        return Festival.near(soul) || TownStories.playing(soul) != null || TownTrouble.active() != null && KarakuraTown.contains(soul.level(), soul.blockPosition())
                || Invasion.at(soul.serverLevel(), soul.position(), Invasion.REACH * 2.0) != null
                || GrimmjowRaid.at(soul.serverLevel(), soul.position(), GrimmjowRaid.REACH * 2.0) != null || Exequias.of(soul) != null;
    }

    /** The chance of one look, for what comes about once in this many ticks; 0 for never. */
    public static double chance(double everyTicks) {
        return everyTicks <= 0.0 ? 0.0 : Math.min(1.0, LOOK_TICKS / everyTicks);
    }

    /**
     * Whether this soul is worth the empire's while here: alive, playing by survival's rules, seeing spirits, out of any
     * gigai, not taken for one of its own, with {@code [wandenreich] least_reiryoku} at the most it can hold, in one of
     * the three worlds it marches on, with mobs spawning there, not in Peaceful.
     */
    public static boolean draws(ServerPlayer soul) {
        ServerLevel level = soul.serverLevel();
        ResourceKey<Level> world = level.dimension();
        return (world == Level.OVERWORLD || world == BleachWorlds.SOUL_SOCIETY || world == BleachWorlds.HUECO_MUNDO)
                && level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                && soul.isAlive() && HollowPlayerLogic.survivalRules(soul) && SoulLogic.seesSpirits(soul)
                && SoulLogic.hasSoul(soul) && !SoulForm.hidden(SoulLogic.get(soul))
                && SoulLogic.get(soul).maxReiryoku() >= BleachConfig.get(BleachConfig.WANDENREICH_LEAST_REIRYOKU)
                && !WandenreichQuincy.passes(soul);
    }

    /** Whether one whom patrols come for is worth an invasion too: {@code invasion_least_reiryoku} at the most it can hold. */
    public static boolean drawsInvasion(ServerPlayer soul) {
        return SoulLogic.get(soul).maxReiryoku() >= BleachConfig.get(BleachConfig.INVASION_LEAST_REIRYOKU);
    }

    /**
     * A patrol steps out of the shadows on open ground between these distances from this soul: a leader with a blade and
     * the declaration of war in its other hand, and one or two archers beside it. Those that came: none without ground.
     */
    public static List<Soldat> patrol(ServerPlayer soul, double nearest, double furthest) {
        ServerLevel level = soul.serverLevel();
        List<Soldat> came = new ArrayList<>();
        Vec3 spot = SpawnSpots.openGround(level, soul, ModEntities.SOLDAT.get(), nearest, furthest, TRIES, RISE);
        if (spot == null) {
            return came;
        }
        Soldat leader = stepOut(level, soul, spot, Soldat.Kind.BLADE);
        leader.carryDeclaration();
        came.add(leader);
        for (int i = 1 + soul.getRandom().nextInt(2); i > 0; i--) {
            Vec3 beside = SpawnSpots.openGround(level, leader, ModEntities.SOLDAT.get(), 1.5, 4.0, TRIES, 4);
            if (beside != null) {
                came.add(stepOut(level, soul, beside, Soldat.Kind.ARCHER));
            }
        }
        return came;
    }

    private static Soldat stepOut(ServerLevel level, ServerPlayer soul, Vec3 spot, Soldat.Kind kind) {
        Soldat soldier = ModEntities.SOLDAT.get().create(level);
        soldier.become(kind);
        soldier.moveTo(spot.x, spot.y, spot.z, (float) (Mth.atan2(soul.getZ() - spot.z, soul.getX() - spot.x)
                * Mth.RAD_TO_DEG) - 90.0F, 0.0F);
        soldier.setYHeadRot(soldier.getYRot());
        level.addFreshEntity(soldier);
        level.sendParticles(ParticleTypes.SQUID_INK, spot.x, spot.y + 0.5, spot.z, 24, 0.3, 0.5, 0.3, 0.02);
        soldier.playSound(ModSounds.WANDENREICH_SHADOW.get(), 1.0F, 1.0F);
        return soldier;
    }
}
