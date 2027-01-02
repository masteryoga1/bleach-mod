package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.friends.Friends;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every squad of this world, one for each player who has made one, in the Overworld's saved data. A squad is no second kind of team: a team of friends
 * ({@link Friends}) flies the flag of its leader, or of the first on it who has one, and a player on no team its own.
 */
public final class Squads extends SavedData {
    public static final String NAME = "bleach_squads";
    private static final String SQUADS = "squads";

    private final Map<UUID, Squad> squads = new LinkedHashMap<>();
    /** What was saved and could not be read, which is kept as it is. */
    private final List<Tag> unread = new ArrayList<>();
    /** Whose squad changed since the clients were told last. */
    private final Set<UUID> changed = new LinkedHashSet<>();

    public static SavedData.Factory<Squads> factory() {
        return new SavedData.Factory<>(Squads::new, Squads::load, null);
    }

    public static Squads get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(factory(), NAME);
    }

    // ---- Whose flag flies ----

    /** The squad this soul goes with now: its team's, or on no team its own; or null where there is none. */
    @Nullable
    public Squad flownBy(Friends friends, UUID soul) {
        Map<UUID, String> team = friends.team(soul);
        return team.isEmpty() ? squads.get(soul) : team.keySet().stream().map(squads::get).filter(each -> each != null).findFirst().orElse(null);
    }

    /** The same for a player. */
    @Nullable
    public static Squad flownBy(ServerPlayer player) {
        return get(player.server).flownBy(Friends.get(player.server), player.getUUID());
    }

    /** The squad this player made, whether or not it goes with it now, or null. */
    @Nullable
    public Squad of(UUID owner) {
        return squads.get(owner);
    }

    public Collection<Squad> all() {
        return Collections.unmodifiableCollection(squads.values());
    }

    // ---- Making and changing ----

    /** Gives this player's squad this look, and makes the squad if there is none yet. Returns whether that changed anything. */
    public boolean put(UUID owner, String by, SquadLook look) {
        Squad before = squads.get(owner);
        return keep(before == null ? new Squad(owner, by, look) : new Squad(owner, by, look, before.style(), before.stars()));
    }

    /** Gives a squad that is there this style, as far as it has the stars for it. */
    public boolean style(UUID owner, FlagStyle style) {
        Squad squad = squads.get(owner);
        return squad != null && keep(squad.styled(style.allowed(squad.stars())));
    }

    /** Gives a squad so many stars more. Returns how many it has then. */
    public int earn(UUID owner, int stars) {
        Squad squad = squads.get(owner);
        if (squad == null) {
            return 0;
        }
        int now = (int) Math.min(Integer.MAX_VALUE, (long) squad.stars() + stars);
        keep(new Squad(owner, squad.by(), squad.look(), squad.style(), now));
        return now;
    }

    private boolean keep(Squad fresh) {
        if (fresh.equals(squads.put(fresh.owner(), fresh))) {
            return false;
        }
        changed.add(fresh.owner());
        setDirty();
        return true;
    }

    /** There is no such squad any more. Returns whether there was. */
    public boolean remove(UUID owner) {
        boolean was = squads.remove(owner) != null;
        if (was) {
            changed.add(owner);
            setDirty();
        }
        return was;
    }

    /** Notes the name its maker comes back by. */
    public void called(UUID owner, String by) {
        Squad squad = squads.get(owner);
        if (squad != null) {
            put(owner, by, squad.look());
        }
    }

    /** Whose squad changed since this was asked last. */
    Set<UUID> news() {
        Set<UUID> news = Set.copyOf(changed);
        changed.clear();
        return news;
    }

    // ---- Reading and writing ----

    static Squads load(CompoundTag tag, HolderLookup.Provider registries) {
        Squads loaded = new Squads();
        for (Tag each : tag.getList(SQUADS, Tag.TAG_COMPOUND)) {
            Squad.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(problem -> {
                BleachMod.LOGGER.warn("Could not read a squad: {}", problem);
                loaded.unread.add(each);
            }).ifPresent(squad -> loaded.squads.put(squad.owner(), squad));
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        squads.values().forEach(squad -> Squad.CODEC.encodeStart(NbtOps.INSTANCE, squad).resultOrPartial(BleachMod.LOGGER::error).ifPresent(list::add));
        list.addAll(unread);
        tag.put(SQUADS, list);
        return tag;
    }
}
