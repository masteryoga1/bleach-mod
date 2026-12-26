package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who holds the posts of the Gotei 13, in the overworld's data like {@link ArrancarRoster}: one captain and one lieutenant
 * a division, and no soul in two posts. The seats below them are any number's, so they stand in the souls' own records and
 * not here. A holder's record names its post too, for its client and against the loss of this file; {@link Gotei#keep}
 * puts the two right once a second, and {@link Gotei#place} and {@link Gotei#leave} change both.
 *
 * <p>Times are the overworld's game time ({@link BossLedger#now}): it counts only while the server runs, and neither
 * {@code /time} nor sleep moves it.
 */
public final class DivisionPosts extends SavedData {
    public static final String NAME = "bleach_gotei";

    private static final String POSTS = "posts";
    private static final String DIVISION = "division";
    private static final String SEAT = "seat";
    private static final String ID = "id";
    private static final String HOLDER_NAME = "name";
    private static final String SERVED_AT = "served_at";

    /** Only the posts that are held. */
    private final Map<Post, Holder> rows = new LinkedHashMap<>();

    /** A division's captaincy or its lieutenancy, by the seat's number in a member's record ({@link Gotei#isPost}). */
    public record Post(Division division, int seat) {
    }

    /**
     * The soul in a post.
     *
     * @param name     its player's name when it took the post
     * @param servedAt when it took the post
     */
    public record Holder(UUID id, String name, long servedAt) {
    }

    public static SavedData.Factory<DivisionPosts> factory() {
        return new SavedData.Factory<>(DivisionPosts::new, DivisionPosts::load, null);
    }

    /**
     * The server's register; game tests make fresh ones. Never hold it past a call: each server, an integrated one too, has
     * its own.
     */
    public static DivisionPosts get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(factory(), NAME);
    }

    /**
     * Reads the posts one by one, leaving out (and logging) one of no such division or seat, one whose holder's id cannot
     * be read, and a second for a post or for a soul read already. Each is an empty post then, which its holder's own
     * record fills again. Never throws.
     */
    public static DivisionPosts load(CompoundTag tag, HolderLookup.Provider registries) {
        DivisionPosts loaded = new DivisionPosts();
        // Empty when the list is missing or not a list of compounds.
        ListTag list = tag.getList(POSTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag saved = list.getCompound(i);
            Post post = new Post(Division.of(saved.getInt(DIVISION)), saved.getInt(SEAT));
            UUID id = saved.hasUUID(ID) ? saved.getUUID(ID) : null;
            if (post.division() == null || !Gotei.isPost(post.seat()) || id == null || loaded.holder(post) != null
                    || loaded.postOf(id) != null) {
                BleachMod.LOGGER.warn("Left out a post of the Gotei 13 that is unreadable or there twice: {}", saved);
                continue;
            }
            loaded.rows.put(post, new Holder(id, saved.getString(HOLDER_NAME), saved.getLong(SERVED_AT)));
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        rows.forEach((post, holder) -> {
            CompoundTag saved = new CompoundTag();
            saved.putInt(DIVISION, post.division().number());
            saved.putInt(SEAT, post.seat());
            saved.putUUID(ID, holder.id());
            saved.putString(HOLDER_NAME, holder.name());
            saved.putLong(SERVED_AT, holder.servedAt());
            list.add(saved);
        });
        tag.put(POSTS, list);
        return tag;
    }

    /** The soul in this post, or null for none. */
    @Nullable
    public Holder holder(Post post) {
        return rows.get(post);
    }

    /** The post this soul holds, or null for none. */
    @Nullable
    public Post postOf(UUID id) {
        for (Map.Entry<Post, Holder> row : rows.entrySet()) {
            if (row.getValue().id().equals(id)) {
                return row.getKey();
            }
        }
        return null;
    }

    /** Gives this soul this post from now, over whoever held it, and takes it out of any other it held. */
    public void take(Post post, UUID id, String name, long now) {
        release(id);
        rows.put(post, new Holder(id, name, now));
        setDirty();
    }

    /** Takes this soul out of any post it held. */
    public void release(UUID id) {
        if (rows.values().removeIf(holder -> holder.id().equals(id))) {
            setDirty();
        }
    }
}
