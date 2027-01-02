package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.network.SquadWantPayload;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.squad.Squad;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** How the squads look whose flags this client has seen. What is not known yet is asked of the server, and the server tells of each that changes. */
public final class SquadBook {
    /** How long an answer is waited for before it is asked for again, in milliseconds. */
    private static final long PATIENCE = 10_000L;
    private static final Map<UUID, Optional<Squad>> KNOWN = new HashMap<>();
    private static final Map<UUID, Long> ASKED = new HashMap<>();
    private static final Set<UUID> WANTED = new LinkedHashSet<>();
    /** What badges each player in the game wears. */
    private static final Map<UUID, Badges.Worn> WORN = new HashMap<>();

    private SquadBook() {
    }

    /** This player's squad, or null while it is not known, or where there is none. */
    @Nullable
    static Squad look(UUID owner) {
        Optional<Squad> known = KNOWN.get(owner);
        if (known == null) {
            WANTED.add(owner);
            return null;
        }
        return known.orElse(null);
    }

    static void tick(Minecraft minecraft) {
        if (minecraft.getConnection() == null || WANTED.isEmpty()) {
            return;
        }
        long now = Util.getMillis();
        List<UUID> ask = new ArrayList<>();
        for (UUID owner : WANTED) {
            if (ask.size() < SquadWantPayload.MOST && now - ASKED.getOrDefault(owner, -PATIENCE) >= PATIENCE) {
                ASKED.put(owner, now);
                ask.add(owner);
            }
        }
        WANTED.clear();
        if (!ask.isEmpty()) {
            BleachNetwork.requestSquadLooks(ask);
        }
    }

    /** What the server tells of one: an answer, or news of it. News of a squad never seen here are none. */
    static void put(UUID owner, Optional<Squad> squad) {
        if (ASKED.containsKey(owner)) {
            KNOWN.put(owner, squad);
        }
    }

    static void wears(UUID player, Badges.Worn worn) {
        WORN.put(player, worn);
    }

    /** What badges this player wears, and whose. */
    static Badges.Worn worn(UUID player) {
        return WORN.getOrDefault(player, Badges.Worn.NONE);
    }

    /** The squad this player goes with, or null where there is none or it is not known yet. */
    @Nullable
    static Squad flies(UUID player) {
        return worn(player).squad().map(SquadBook::look).orElse(null);
    }

    /** What is written over this player's head, under its name, or null for nothing. */
    @Nullable
    public static Component over(UUID player) {
        Squad squad = worn(player).on(Badges.NAME) ? flies(player) : null;
        return squad == null ? null : Component.literal(squad.look().name()).withStyle(ChatFormatting.GOLD);
    }

    static void clear() {
        WORN.clear();
        KNOWN.clear();
        ASKED.clear();
        WANTED.clear();
    }
}
