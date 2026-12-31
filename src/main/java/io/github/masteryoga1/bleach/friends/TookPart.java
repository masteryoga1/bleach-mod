package io.github.masteryoga1.bleach.friends;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * Who had a part in bringing a spirit down, so that not only the one who struck last has the credit. Whoever struck or bound it
 * itself, or by its companion, in the last minutes had one, friend or stranger; and so did a friend of theirs who stood in its
 * blows or healed one of them. What each has of it is said where it is given: the ones who bring others down ask {@link #others}.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class TookPart {
    /** How long a blow, given or taken, is remembered, and how long a friend's healing. */
    private static final int BLOWS_TICKS = 5 * 60 * 20, HEALS_TICKS = 60 * 20;
    /** How far off one may be as it falls, in blocks. */
    private static final double REACH = 96.0;

    /** What a creature remembers of the souls about it, each by when it last did so: never saved. */
    public static final class Memory {
        private final Map<UUID, Long> struckBy = new HashMap<>(), struck = new HashMap<>(), healedBy = new HashMap<>();
    }

    private TookPart() {
    }

    // ---- What is remembered ----

    /** This soul, or the soul this belongs to, has struck or bound this creature. */
    public static void struck(LivingEntity body, @Nullable Entity by) {
        UUID soul = body instanceof Player || by instanceof FakePlayer || by instanceof Player player && !HollowPlayerLogic.survivalRules(player) ? null
                : Friends.soulOf(by);
        if (soul != null && !body.level().isClientSide()) {
            memory(body).struckBy.put(soul, body.level().getGameTime());
        }
    }

    /** This soul has given another some of its health back. */
    public static void healed(LivingEntity patient, Player healer) {
        if (patient instanceof ServerPlayer && patient != healer && HollowPlayerLogic.survivalRules(healer)) {
            memory(patient).healedBy.put(healer.getUUID(), patient.level().getGameTime());
        }
    }

    /** Its fight begins anew: whoever took part in the last one has none in this. */
    public static void forget(LivingEntity body) {
        body.removeData(SoulAttachments.TOOK_PART);
    }

    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity body = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (by == null || by == body || event.getNewDamage() <= 0.0F) {
            return;
        }
        struck(body, by);
        stood(body, by);
    }

    /** A blow that a shield took whole was stood in too. */
    @SubscribeEvent
    static void onBlocked(LivingShieldBlockEvent event) {
        if (event.getBlocked()) {
            stood(event.getEntity(), event.getDamageSource().getEntity());
        }
    }

    private static void stood(LivingEntity body, @Nullable Entity by) {
        if (body instanceof ServerPlayer soul && by instanceof LivingEntity foe && !(by instanceof Player)) {
            memory(foe).struck.put(soul.getUUID(), foe.level().getGameTime());
        }
    }

    private static Memory memory(LivingEntity body) {
        return body.getData(SoulAttachments.TOOK_PART);
    }

    private static boolean lately(@Nullable Long at, long now, int ticks) {
        return at != null && at <= now && now - at <= ticks;
    }

    // ---- Who had a part ----

    /**
     * Who else had a part in it, now that this one has brought it down: each in the game, near, alive, with a soul and by
     * survival's rules. None while {@code [friends] shared_deeds} is off.
     */
    public static List<ServerPlayer> others(LivingEntity fallen, @Nullable Entity killer) {
        return others(fallen, killer, List.of());
    }

    /** As {@link #others(LivingEntity, Entity)}, of one who keeps a count of its own of who struck it: these. */
    public static List<ServerPlayer> others(LivingEntity fallen, @Nullable Entity killer, Collection<UUID> known) {
        if (!BleachConfig.get(BleachConfig.FRIENDS_SHARED_DEEDS)) {
            return List.of();
        }
        long now = fallen.level().getGameTime();
        Set<UUID> strikers = new HashSet<>(known);
        if (killer instanceof ServerPlayer) {
            strikers.add(killer.getUUID());
        }
        memory(fallen).struckBy.forEach((soul, at) -> {
            if (lately(at, now, BLOWS_TICKS)) {
                strikers.add(soul);
            }
        });
        List<ServerPlayer> others = new ArrayList<>();
        for (Player each : fallen.level().players()) {
            if (each != killer && each instanceof ServerPlayer soul && mayShare(soul, fallen)
                    && (strikers.contains(soul.getUUID()) || stoodBy(soul, fallen, strikers, now))) {
                others.add(soul);
            }
        }
        return others;
    }

    private static boolean mayShare(ServerPlayer soul, LivingEntity fallen) {
        return soul.isAlive() && !(soul instanceof FakePlayer) && HollowPlayerLogic.survivalRules(soul) && SoulLogic.hasSoul(soul)
                && soul.distanceToSqr(fallen) <= REACH * REACH;
    }

    /** Whether this soul is a friend of one who struck it, and stood in its blows too, or healed one of them. */
    private static boolean stoodBy(ServerPlayer soul, LivingEntity fallen, Collection<UUID> strikers, long now) {
        Friends friends = Friends.get(soul.server);
        boolean stood = lately(memory(fallen).struck.get(soul.getUUID()), now, BLOWS_TICKS);
        for (UUID striker : strikers) {
            if (friends.together(soul.getUUID(), striker) && (stood || soul.server.getPlayerList().getPlayer(striker) instanceof ServerPlayer friend
                    && lately(memory(friend).healedBy.get(soul.getUUID()), now, HEALS_TICKS))) {
                return true;
            }
        }
        return false;
    }

    // ---- What all of them have alike ----

    /** Gives this advancement to whoever's blow brought it down, if a player's did, and to all who had a part. */
    public static void grant(LivingEntity fallen, DamageSource source, String milestone) {
        if (source.getEntity() instanceof ServerPlayer killer) {
            Milestones.grant(killer, milestone);
            others(fallen, killer).forEach(soul -> Milestones.grant(soul, milestone));
        }
    }

    /** Tells one who had a part that it counts for it too. */
    public static void tell(ServerPlayer soul, LivingEntity fallen) {
        soul.displayClientMessage(FriendsEvents.words("helped", fallen.getDisplayName()), true);
    }
}
