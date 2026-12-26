package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who holds the posts of the Gotei 13, in the overworld's data like {@link ArrancarRoster}: one captain and one lieutenant
 * a division, and no soul in two posts. The seats below them are any number's, so they stand in the souls' own records and
 * not here. A holder's record names its post too, for its client and against the loss of this file; {@link Gotei#keep}
 * puts the two right once a second, and {@link Gotei#place}, {@link Gotei#leave} and a bout that is won ({@link Bout})
 * change both.
 *
 * <p>A holder put out of its post may be away, its record naming the post still. It is struck: its next look takes the post
 * from that record, even if nobody holds it by then.
 *
 * <p>A post is kept by serving, not by coming ({@link #served}). One unserved too long is open to another ({@link #open}),
 * and is its holder's until that other takes it. Times are the overworld's game time ({@link BossLedger#now}): it counts
 * only while the server runs, and neither {@code /time} nor sleep moves it.
 */
public final class DivisionPosts extends SavedData {
    public static final String NAME = "bleach_gotei";

    private static final String POSTS = "posts";
    private static final String DIVISION = "division";
    private static final String SEAT = "seat";
    private static final String ID = "id";
    private static final String HOLDER_NAME = "name";
    private static final String SERVED_AT = "served_at";
    private static final String STRUCK = "struck";

    /** Only the posts that are held. */
    private final Map<Post, Holder> rows = new LinkedHashMap<>();
    /** The souls put out of a post and not looked at since. */
    private final Set<UUID> struck = new LinkedHashSet<>();

    /** A division's captaincy or its lieutenancy, by the seat's number in a member's record ({@link Gotei#isPost}). */
    public record Post(Division division, int seat) {
    }

    /**
     * The soul in a post.
     *
     * @param name     its player's name when last seen
     * @param servedAt when it last served there, or took the post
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
     * record fills again. A strike that cannot be read is left out too. Never throws.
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
        for (Tag saved : tag.getList(STRUCK, Tag.TAG_INT_ARRAY)) {
            try {
                loaded.struck.add(NbtUtils.loadUUID(saved));
            } catch (IllegalArgumentException e) {
                BleachMod.LOGGER.warn("Left out a soul struck from a post that could not be read: {}", e.getMessage());
            }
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
        ListTag souls = new ListTag();
        struck.forEach(id -> souls.add(NbtUtils.createUUID(id)));
        tag.put(STRUCK, souls);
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

    /**
     * Whether this post is open to one who is fit for it and asks: nobody holds it, or its holder has not served for
     * {@code [gotei] post_hours} (0 opens none). It changes nothing by itself. A time as far ahead of the clock as that came
     * from another world's, as in a file copied into a younger one, and is over too.
     */
    public boolean open(Post post, long now) {
        Holder holder = holder(post);
        long hours = BleachConfig.get(BleachConfig.POST_HOURS) * ArrancarRoster.TICKS_PER_HOUR;
        // Never now - servedAt, which a time read from a damaged file could overflow.
        return holder == null || hours > 0L && (holder.servedAt() < now - hours || holder.servedAt() - hours > now);
    }

    /** Gives this soul this post from now, over whoever held it, who is struck, and takes it out of any other it held. */
    public void take(Post post, UUID id, String name, long now) {
        release(id);
        vacate(post);
        rows.put(post, new Holder(id, name, now));
        setDirty();
    }

    /** Empties this post and strikes the soul that held it, which it gives back, or null if none did. */
    @Nullable
    public Holder vacate(Post post) {
        Holder holder = rows.remove(post);
        if (holder != null) {
            struck.add(holder.id());
            setDirty();
        }
        return holder;
    }

    /** Takes this soul out of any post it held and forgets that it was struck, returning whether there was either. */
    public boolean release(UUID id) {
        boolean changed = rows.values().removeIf(holder -> holder.id().equals(id)) | struck.remove(id);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    /** Notes that this soul served its division now, which keeps any post it holds its own. */
    public void served(UUID id, long now) {
        Post post = postOf(id);
        if (post != null) {
            rows.put(post, new Holder(id, holder(post).name(), now));
            setDirty();
        }
    }

    /** Notes the name this soul goes by now, the one its post is listed under while it is away. */
    public void rename(UUID id, String name) {
        Post post = postOf(id);
        if (post != null && !holder(post).name().equals(name)) {
            rows.put(post, new Holder(id, name, holder(post).servedAt()));
            setDirty();
        }
    }
}
