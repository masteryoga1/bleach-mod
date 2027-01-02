package io.github.masteryoga1.bleach.pet;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.guide.FirstSteps;
import io.github.masteryoga1.bleach.registry.ModEntities;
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
 * Has wild little spirits show themselves now and then near a soul that sees them and has no friend of a kind that lives
 * there, and tells it which way to look. They are no mobs: no spawner, cap or biome knows of them.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class WildPets {
    private static final int LOOK_TICKS = 100;
    private static final double MINUTE = 1200.0;
    /** How many times as often one comes to a soul that has no such friend yet, until it has heard of them at length. */
    private static final double FOR_THE_LONELY = 3.0;
    /** How near the soul one shows itself, how far over or under it, and how long after it came into the game at the least. */
    private static final double NEAREST = 8.0, FURTHEST = 16.0;
    private static final int RISE = 5, TRIES = 12, SETTLED = 600;
    /** How near another wild one keeps the next away, and how near others are told of one. */
    private static final double APART = 64.0, TOLD = 32.0;

    /** What {@link FirstSteps} knows them by. */
    private static final String HEARD = "pet";

    private WildPets() {
    }

    /** Not on the game-test server, where a test lets them out itself. */
    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % LOOK_TICKS != 0 || event.getServer() instanceof GameTestServer) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.tickCount >= SETTLED && FirstSteps.played(player, FirstSteps.PETS) && player.getRandom().nextDouble() < chance(player)) {
                come(player);
            }
        }
    }

    /** The chance that one comes to this soul at one look. */
    public static double chance(ServerPlayer player) {
        double minutes = BleachConfig.get(BleachConfig.PET_MINUTES);
        return minutes <= 0.0 ? 0.0 : Math.min(1.0, LOOK_TICKS / (minutes * MINUTE) * (Pets.record(player).kinds().isEmpty() && !FirstSteps.heard(player, HEARD) ? FOR_THE_LONELY : 1.0));
    }

    /** The kinds that live where this soul is, now, and that it has no friend of. */
    public static List<PetKind> strangers(ServerPlayer player) {
        PetRecord record = Pets.record(player);
        return Arrays.stream(PetKind.values()).filter(kind -> !record.has(kind) && kind.livesIn(player.level(), player.blockPosition())).toList();
    }

    /** One comes to this soul, if any may and there is a place for it: that one, or null. */
    @Nullable
    public static SpiritPet come(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<PetKind> kinds = strangers(player);
        if (kinds.isEmpty() || !Pets.mayBeWith(player) || WandenreichComing.busy(player)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.getEntities(ModEntities.SPIRIT_PET.get(), player.getBoundingBox().inflate(APART), SpiritPet::isWild).isEmpty()) {
            return null;
        }
        Vec3 spot = SpawnSpots.floorNear(level, player, ModEntities.SPIRIT_PET.get(), NEAREST, FURTHEST, TRIES, RISE);
        PetKind kind = kinds.get(player.getRandom().nextInt(kinds.size()));
        SpiritPet pet = spot == null ? null : SpiritPet.loose(level, kind, spot);
        if (pet != null) {
            // Whoever is with that soul may make friends with it as well.
            level.players().stream().filter(soul -> soul == player || soul.distanceToSqr(spot) < TOLD * TOLD && Pets.mayBeWith(soul) && !Pets.record(soul).has(kind))
                    .forEach(soul -> tell(soul, kind, spot));
        }
        return pet;
    }

    private static void tell(ServerPlayer soul, PetKind kind, Vec3 spot) {
        Component where = Component.translatable(ShinigamiLogic.compassKey(spot.x - soul.getX(), spot.z - soul.getZ()));
        if (Pets.record(soul).kinds().isEmpty() && FirstSteps.atLength(soul, HEARD)) {
            soul.sendSystemMessage(Pets.words("near", kind.title(), where, kind.snack().getDescription()).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            Pets.say(soul, Pets.words("near.again", kind.title(), where).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
