package io.github.masteryoga1.bleach.friends;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.story.Stories;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The teams players make with their friends, in the Overworld's saved data, so that a team holds while some of it are away. A
 * soul is on one team at most, and a team of one is none.
 *
 * <p>What a team is for is asked here: whether one spares another ({@link #spares}). Friends' blows, arts and companions do
 * nothing to each other, or to each other's companions. {@code Player.canHarmPlayer} and {@code Entity.isAlliedTo} ask it (see
 * the mixins), and by those so do vanilla's blows and nearly every art of this mod; what is no player is kept by
 * {@link FriendsEvents}. It is none of vanilla's teams, which stay the server owner's.
 */
public final class Friends extends SavedData {
    public static final String NAME = "bleach_friends";
    private static final String TEAMS = "teams", MEMBERS = "members", SOUL = "soul", CALLED = "name";

    /** Who is on each team, with the name each was last seen by, its leader first. */
    private final List<LinkedHashMap<UUID, String>> teams = new ArrayList<>();
    private final Map<UUID, LinkedHashMap<UUID, String>> byMember = new HashMap<>();

    public Friends() {
    }

    public static SavedData.Factory<Friends> factory() {
        return new SavedData.Factory<>(Friends::new, Friends::load, null);
    }

    public static Friends get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(factory(), NAME);
    }

    // ---- Who spares whom ----

    /** The soul behind this: a player's own, or that of the player whose companion it is, or null. */
    @Nullable
    public static UUID soulOf(@Nullable Entity body) {
        return body instanceof Player ? body.getUUID() : body instanceof OwnableEntity owned ? owned.getOwnerUUID() : null;
    }

    /**
     * Whether these two are on one team or play the story together, each itself or as a friend's companion. Not for two of one soul, who have rules of their
     * own, nor while the two duel. Server side: a client knows of no teams, and says no.
     */
    public static boolean spares(@Nullable Entity one, @Nullable Entity other) {
        if (one == null || other == null || one == other) {
            return false;
        }
        UUID first = soulOf(one), second = first == null ? null : soulOf(other);
        MinecraftServer server = second == null || first.equals(second) ? null : one.getServer();
        return server != null && (get(server).together(first, second) || Stories.together(server, first, second)) && !Duel.opposed(one, other);
    }

    /** Whether these two souls are on one team, here or away. */
    public boolean together(UUID one, UUID other) {
        LinkedHashMap<UUID, String> team = byMember.get(one);
        return team != null && team.containsKey(other);
    }

    // ---- The teams ----

    /** Who is on this soul's team, itself too, each with its name and the leader first; none for one on no team. */
    public Map<UUID, String> team(UUID soul) {
        LinkedHashMap<UUID, String> team = byMember.get(soul);
        return team == null ? Map.of() : new LinkedHashMap<>(team);
    }

    /** Whether this soul leads the team it is on. */
    public boolean leads(UUID soul) {
        LinkedHashMap<UUID, String> team = byMember.get(soul);
        return team != null && team.firstEntry().getKey().equals(soul);
    }

    /** The others on this player's team who are in the game now, wherever they are. */
    public static List<ServerPlayer> mates(ServerPlayer soul) {
        List<ServerPlayer> mates = new ArrayList<>();
        for (UUID each : get(soul.server).ids(soul.getUUID())) {
            ServerPlayer mate = each.equals(soul.getUUID()) ? null : soul.server.getPlayerList().getPlayer(each);
            if (mate != null) {
                mates.add(mate);
            }
        }
        return mates;
    }

    private Collection<UUID> ids(UUID soul) {
        LinkedHashMap<UUID, String> team = byMember.get(soul);
        return team == null ? List.of() : team.sequencedKeySet();
    }

    /** Whether one more may join the team this soul is on, or would begin. */
    public boolean hasRoom(UUID soul) {
        return Math.max(1, ids(soul).size()) < BleachConfig.get(BleachConfig.FRIENDS_MOST);
    }

    /** Takes the second into the first's team, which begins with it if there is none; whether it could: not one that is on a team. */
    public boolean join(UUID host, String hostName, UUID joiner, String joinerName) {
        if (host.equals(joiner) || byMember.containsKey(joiner) || !hasRoom(host)) {
            return false;
        }
        LinkedHashMap<UUID, String> team = byMember.get(host);
        if (team == null) {
            team = new LinkedHashMap<>();
            teams.add(team);
            put(team, host, hostName);
        }
        put(team, joiner, joinerName);
        setDirty();
        return true;
    }

    private void put(LinkedHashMap<UUID, String> team, UUID soul, String name) {
        team.put(soul, name);
        byMember.put(soul, team);
    }

    /** Takes this soul off its team; whether it was on one. The next in it leads if this one did, and the last one left is free too. */
    public boolean leave(UUID soul) {
        LinkedHashMap<UUID, String> team = byMember.remove(soul);
        if (team == null) {
            return false;
        }
        team.remove(soul);
        if (team.size() < 2) {
            team.keySet().forEach(byMember::remove);
            // By what it is, not by equals, which two teams of nobody share.
            teams.removeIf(each -> each == team);
        }
        setDirty();
        return true;
    }

    /** Notes the name a soul comes back by, for its friends to read while it is away. */
    public void called(UUID soul, String name) {
        LinkedHashMap<UUID, String> team = byMember.get(soul);
        if (team != null && !name.equals(team.get(soul))) {
            team.put(soul, name);
            setDirty();
        }
    }

    // ---- Reading and writing ----

    /** Reads the teams one by one: a soul met again, and a team of fewer than two, are left out. Never throws. */
    public static Friends load(CompoundTag tag, HolderLookup.Provider registries) {
        Friends loaded = new Friends();
        ListTag list = tag.getList(TEAMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            LinkedHashMap<UUID, String> team = new LinkedHashMap<>();
            ListTag members = list.getCompound(i).getList(MEMBERS, Tag.TAG_COMPOUND);
            for (int j = 0; j < members.size(); j++) {
                CompoundTag member = members.getCompound(j);
                if (member.hasUUID(SOUL) && !loaded.byMember.containsKey(member.getUUID(SOUL))) {
                    team.put(member.getUUID(SOUL), member.getString(CALLED));
                }
            }
            if (team.size() < 2) {
                BleachMod.LOGGER.warn("Left out a team of friends with fewer than two in it");
                continue;
            }
            loaded.teams.add(team);
            team.keySet().forEach(soul -> loaded.byMember.put(soul, team));
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (LinkedHashMap<UUID, String> team : teams) {
            ListTag members = new ListTag();
            team.forEach((soul, name) -> {
                CompoundTag member = new CompoundTag();
                member.putUUID(SOUL, soul);
                member.putString(CALLED, name);
                members.add(member);
            });
            CompoundTag saved = new CompoundTag();
            saved.put(MEMBERS, members);
            list.add(saved);
        }
        tag.put(TEAMS, list);
        return tag;
    }
}
