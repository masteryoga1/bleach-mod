package io.github.masteryoga1.bleach.ride;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.guide.FirstSteps;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SpawnSpots;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Has a wild beast to ride come by now and then near a soul that has none of a kind that lives there, and tells it which way
 * to look; soon, if that soul holds what the beast loves. No spawner, cap or biome knows of them.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class WildRides {
    private static final int LOOK_TICKS = 100;
    private static final double MINUTE = 1200.0;
    /** How many times as often one comes to a soul that has none yet, until it has heard of them at length, and to one that holds what it loves. */
    private static final double FOR_THE_LONELY = 3.0, FOR_A_SNACK = 5.0;
    /** How near the soul one shows itself, how far over or under it, and how long after it came into the game at the least. */
    private static final double NEAREST = 12.0, FURTHEST = 24.0;
    private static final int RISE = 6, TRIES = 20, SETTLED = 400;
    /** How near another wild one keeps the next away, and how near others are told of one. */
    private static final double APART = 64.0, TOLD = 32.0;

    /** What {@link FirstSteps} knows them by. */
    private static final String HEARD = "ride";

    private WildRides() {
    }

    /** Not on the game-test server, where a test lets them out itself. */
    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % LOOK_TICKS != 0 || event.getServer() instanceof GameTestServer) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.tickCount >= SETTLED && FirstSteps.played(player, lures(player) ? FirstSteps.FUN : FirstSteps.RIDES) && player.getRandom().nextDouble() < chance(player)) {
                come(player);
            }
        }
    }

    /** The chance that one comes to this soul at one look. */
    public static double chance(ServerPlayer player) {
        double minutes = BleachConfig.get(BleachConfig.RIDE_MINUTES);
        return minutes <= 0.0 ? 0.0 : Math.min(1.0, LOOK_TICKS / (minutes * MINUTE) * (Rides.record(player).kinds().isEmpty() && !FirstSteps.heard(player, HEARD) ? FOR_THE_LONELY : 1.0)
                * (lures(player) ? FOR_A_SNACK : 1.0));
    }

    /** Whether this player holds what one of them loves. */
    private static boolean lures(ServerPlayer player) {
        return Arrays.stream(RideKind.values()).anyMatch(kind -> holds(player, kind));
    }

    private static boolean holds(ServerPlayer player, RideKind kind) {
        return kind.eats(player.getMainHandItem()) || kind.eats(player.getOffhandItem());
    }

    /** The kinds that live where this soul is and that it has none of; if it holds what some of them love, those alone. */
    public static List<RideKind> strangers(ServerPlayer player) {
        RideRecord record = Rides.record(player);
        List<RideKind> kinds = Arrays.stream(RideKind.values()).filter(kind -> !record.has(kind) && kind.livesIn(player.level(), player.blockPosition())).toList();
        List<RideKind> lured = kinds.stream().filter(kind -> holds(player, kind)).toList();
        return lured.isEmpty() ? kinds : lured;
    }

    /** One comes by this soul, if any may and there is a place for it: that one, or null. */
    @Nullable
    public static RideBeast come(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<RideKind> kinds = strangers(player);
        if (kinds.isEmpty() || !Rides.mayBeWith(player) || WandenreichComing.busy(player)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.getEntitiesOfClass(RideBeast.class, player.getBoundingBox().inflate(APART), RideBeast::isWild).isEmpty()) {
            return null;
        }
        RideKind kind = kinds.get(player.getRandom().nextInt(kinds.size()));
        Vec3 spot = SpawnSpots.floorNear(level, player, Rides.type(kind), NEAREST, FURTHEST, TRIES, RISE);
        RideBeast beast = spot == null ? null : RideBeast.loose(level, kind, spot);
        if (beast != null) {
            level.players().stream().filter(soul -> soul == player || soul.distanceToSqr(spot) < TOLD * TOLD && Rides.mayBeWith(soul) && !Rides.record(soul).has(kind))
                    .forEach(soul -> tell(soul, kind, spot));
            beast.playAmbientSound();
        }
        return beast;
    }

    private static void tell(ServerPlayer soul, RideKind kind, Vec3 spot) {
        Component where = Component.translatable(ShinigamiLogic.compassKey(spot.x - soul.getX(), spot.z - soul.getZ()));
        if (FirstSteps.atLength(soul, HEARD)) {
            soul.sendSystemMessage(Rides.words("near", kind.title(), where, kind.snack().getDescription()).withStyle(ChatFormatting.GREEN));
        } else {
            Rides.say(soul, Rides.words("near.again", kind.title(), where).withStyle(ChatFormatting.GREEN));
        }
    }
}
