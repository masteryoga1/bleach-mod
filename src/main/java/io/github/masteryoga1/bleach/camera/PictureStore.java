package io.github.masteryoga1.bleach.camera;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.BleachMod;
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.IOUtilities;

/**
 * Every picture of this world, and in whose albums each is. A picture is kept as long as one album has it, so that what there is of them stays within what
 * albums hold. Here is only what is told of them; what they show is a small file each in {@code data/bleach_pictures}, written and read beside the game, and a
 * picture that hangs on a wall or lies in a chest is but a sign to one of these.
 */
public final class PictureStore extends SavedData {
    public static final String NAME = "bleach_pictures";
    private static final String PICTURES = "pictures", ENDING = ".pic";
    /** How many that were asked for last are at hand. */
    private static final int AT_HAND = 48;

    /** One picture, and who has it in an album. */
    private record Kept(Photo photo, Set<UUID> holders) {
        static final Codec<Kept> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Photo.CODEC.fieldOf("photo").forGetter(Kept::photo),
                UUIDUtil.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, List::copyOf).fieldOf("holders").forGetter(Kept::holders)).apply(instance, Kept::new));
    }

    /** In the order they were taken. */
    private final Map<UUID, Kept> pictures = new LinkedHashMap<>();
    private final Map<UUID, byte[]> atHand = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, byte[]> eldest) {
            return size() > AT_HAND;
        }
    };
    /** Those nobody has any more, whose files go once this is saved without them. */
    private final List<UUID> gone = new ArrayList<>();
    /** What was saved and could not be read, which is kept as it is. While there is any, a file that nothing here names may still be somebody's. */
    private final List<Tag> unread = new ArrayList<>();
    @Nullable
    private Path folder;

    public static PictureStore get(MinecraftServer server) {
        PictureStore store = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(PictureStore::new, PictureStore::load, null), NAME);
        if (store.folder == null) {
            store.folder = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(NAME);
            store.sweep();
        }
        return store;
    }

    // ---- What there is ----

    public int count() {
        return pictures.size();
    }

    /** What is told of this one, or null if there is no such picture any more. */
    @Nullable
    public Photo photo(UUID id) {
        Kept kept = pictures.get(id);
        return kept == null ? null : kept.photo;
    }

    public boolean has(UUID holder, UUID id) {
        return pictures.containsKey(id) && pictures.get(id).holders.contains(holder);
    }

    /** All in this one's album, the newest first. */
    public List<Photo> album(UUID holder) {
        List<Photo> album = new ArrayList<>();
        pictures.values().stream().filter(kept -> kept.holders.contains(holder)).forEach(kept -> album.addFirst(kept.photo));
        return album;
    }

    public int count(UUID holder) {
        return (int) pictures.values().stream().filter(kept -> kept.holders.contains(holder)).count();
    }

    // ---- In and out of albums ----

    /** A new one, for this one's album; the bytes are a picture, which has been looked at. */
    public void add(Photo photo, UUID holder, byte[] bytes) {
        pictures.put(photo.id(), new Kept(photo, new HashSet<>(Set.of(holder))));
        atHand.put(photo.id(), bytes);
        setDirty();
        Path file = file(photo.id()), draft = file.resolveSibling(file.getFileName() + ".new");
        work("write", photo.id(), () -> {
            Files.createDirectories(file.getParent());
            Files.write(draft, bytes);
            Files.move(draft, file, StandardCopyOption.REPLACE_EXISTING);
        });
    }

    /** Has it in this one's album too. Returns whether there is such a picture. */
    public boolean keep(UUID holder, UUID id) {
        Kept kept = pictures.get(id);
        if (kept != null && kept.holders.add(holder)) {
            setDirty();
        }
        return kept != null;
    }

    /** Takes it out of this one's album; once no album has it, it is gone. Returns whether it was in there. */
    public boolean forget(UUID holder, UUID id) {
        Kept kept = pictures.get(id);
        if (kept == null || !kept.holders.remove(holder)) {
            return false;
        }
        if (kept.holders.isEmpty()) {
            drop(id);
        }
        setDirty();
        return true;
    }

    /** Takes it out of every album. Returns whether there was such a picture. */
    public boolean remove(UUID id) {
        if (!pictures.containsKey(id)) {
            return false;
        }
        drop(id);
        setDirty();
        return true;
    }

    private void drop(UUID id) {
        pictures.remove(id);
        atHand.remove(id);
        gone.add(id);
    }

    // ---- Their files ----

    private Path file(UUID id) {
        return folder.resolve(id + ENDING);
    }

    private interface Work {
        void run() throws IOException;
    }

    /** Does this beside the game, after all that was asked for before it. It must not throw there, or nothing after it would be done. */
    private static void work(String what, UUID id, Work work) {
        IOUtilities.withIOWorker(() -> {
            try {
                work.run();
            } catch (IOException | RuntimeException why) {
                BleachMod.LOGGER.warn("Could not {} picture {}", what, id, why);
            }
        });
    }

    /** Gives the bytes of this picture, at once if they are at hand, else on the server's thread a little later; none if there is no such picture. */
    public void read(MinecraftServer server, UUID id, Consumer<byte[]> then) {
        byte[] near = atHand.get(id);
        if (near != null || !pictures.containsKey(id)) {
            then.accept(near != null ? near : new byte[0]);
            return;
        }
        Path file = file(id);
        work("read", id, () -> {
            byte[] bytes = new byte[0];
            try {
                // A file put there by hand may be anything, and of any size.
                byte[] found = Files.size(file) > PictureCode.MOST_BYTES ? bytes : Files.readAllBytes(file);
                if (PictureCode.isPicture(found)) {
                    bytes = found;
                }
            } catch (NoSuchFileException lost) {
                BleachMod.LOGGER.warn("There is no file of picture {}", id);
            } finally {
                byte[] read = bytes;
                server.execute(() -> {
                    if (read.length > 0 && pictures.containsKey(id)) {
                        atHand.put(id, read);
                    }
                    then.accept(read);
                });
            }
        });
    }

    /** The files of those that are gone go after this has been saved without them: should the game stop before, nothing is lost that is still told of. */
    @Override
    public void save(File file, HolderLookup.Provider registries) {
        super.save(file, registries);
        gone.forEach(id -> {
            Path old = file(id);
            work("delete", id, () -> Files.deleteIfExists(old));
        });
        gone.clear();
    }

    /** Deletes the files nothing here tells of, as the game leaves one that stops before it has saved. */
    private void sweep() {
        if (!unread.isEmpty() || pictures.isEmpty()) {
            return;
        }
        Path all = folder;
        Set<String> known = new HashSet<>();
        pictures.keySet().forEach(id -> known.add(id + ENDING));
        work("look for left over files of", new UUID(0L, 0L), () -> {
            if (!Files.isDirectory(all)) {
                return;
            }
            try (DirectoryStream<Path> files = Files.newDirectoryStream(all, "*" + ENDING + "*")) {
                for (Path each : files) {
                    if (!known.contains(each.getFileName().toString())) {
                        Files.deleteIfExists(each);
                    }
                }
            }
        });
    }

    // ---- What is saved ----

    /** Never throws: what can't be read is left out. */
    public static PictureStore load(CompoundTag tag, HolderLookup.Provider registries) {
        PictureStore store = new PictureStore();
        for (Tag each : tag.getList(PICTURES, Tag.TAG_COMPOUND)) {
            Kept.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(why -> {
                store.unread.add(each);
                BleachMod.LOGGER.warn("Left out a picture: {}", why);
            }).filter(kept -> !kept.holders.isEmpty()).ifPresent(kept -> store.pictures.put(kept.photo.id(), kept));
        }
        return store;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag all = new ListTag();
        pictures.values().forEach(kept -> all.add(Kept.CODEC.encodeStart(NbtOps.INSTANCE, kept).getOrThrow()));
        all.addAll(unread);
        tag.put(PICTURES, all);
        return tag;
    }
}
