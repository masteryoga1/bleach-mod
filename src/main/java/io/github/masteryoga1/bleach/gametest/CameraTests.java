package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.github.masteryoga1.bleach.camera.PictureStore;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.PicturePayload;
import io.github.masteryoga1.bleach.network.PictureTakePayload;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.IntBinaryOperator;
import java.util.zip.Deflater;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the camera ({@link Album}): what may be sent as a picture, whose album it goes into, and that no more of them stay with the world than somebody keeps. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CameraTests {
    private CameraTests() {
    }

    private static Picture picture(boolean tall, IntBinaryOperator colour) {
        int wide = tall ? Picture.SHORT : Picture.LONG, high = tall ? Picture.LONG : Picture.SHORT;
        int[] points = new int[wide * high];
        for (int i = 0; i < points.length; i++) {
            points[i] = colour.applyAsInt(i % wide, i / wide) & 0xFFFFFF;
        }
        return new Picture(tall, points);
    }

    /** A sky over a hill, in which every picture differs a little. */
    private static byte[] view(int which) {
        return PictureCode.write(picture(false, (x, y) -> y < 120 + 30 * Math.sin((x + which) / 40.0) ? 0x3060C0 + y : 0x207030 + which % 64));
    }

    private static ServerPlayer holder(GameTestHelper helper, double x, double z) {
        ServerPlayer player = FriendsTests.soul(helper, x, z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAMERA.get()));
        return player;
    }

    private static PictureStore store(GameTestHelper helper) {
        return PictureStore.get(helper.getLevel().getServer());
    }

    private static Path file(MinecraftServer server, UUID id) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(PictureStore.NAME).resolve(id + ".pic");
    }

    /** Lets it send the next picture at once. */
    private static void rested(ServerPlayer player) {
        player.removeData(SoulAttachments.PICTURES_ASKED);
    }

    private static void clear(PictureStore store, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            store.album(player.getUUID()).forEach(photo -> store.remove(photo.id()));
        }
    }

    // ---- What a picture is ----

    /** Whatever it shows fits into what may be sent, and looks like it did. */
    @GameTest(template = "empty")
    public static void everyPictureFits(GameTestHelper helper) {
        Random dice = new Random(83L);
        for (boolean tall : new boolean[]{false, true}) {
            List<Picture> all = List.of(picture(tall, (x, y) -> 0), picture(tall, (x, y) -> 0xFFFFFF), picture(tall, (x, y) -> x * 255 / 320 << 16 | y * 255 / 320 << 8 | 0x40),
                    picture(tall, (x, y) -> (x / 16 + y / 16) % 2 == 0 ? 0xE02020 : 0x2020E0), picture(tall, (x, y) -> (x + y) % 2 == 0 ? 0xFFFFFF : 0), picture(tall, (x, y) -> dice.nextInt()));
            for (int i = 0; i < all.size(); i++) {
                Picture meant = all.get(i);
                byte[] bytes = PictureCode.write(meant);
                helper.assertTrue(bytes.length <= PictureCode.MOST_BYTES, "picture " + i + " takes " + bytes.length + " bytes");
                helper.assertTrue(PictureCode.isPicture(bytes) && PictureCode.isTall(bytes) == tall, "picture " + i + " is none, or lies down");
                Picture seen = PictureCode.read(bytes).orElseThrow();
                helper.assertTrue(seen.tall() == tall && seen.points().length == meant.points().length, "picture " + i + " has another shape");
                double off = 0.0;
                for (int point = 0; point < seen.points().length; point++) {
                    for (int part = 0; part < 24; part += 8) {
                        off += Math.abs((seen.points()[point] >> part & 255) - (meant.points()[point] >> part & 255));
                    }
                }
                off /= seen.points().length * 3.0;
                // Nobody knows one noise from another: only the first four are things one would know again.
                helper.assertTrue(i > 3 || off < (i < 3 ? 3.0 : 12.0), "picture " + i + " is off by " + off);
            }
        }
        helper.succeed();
    }

    /** A game that has been changed may send anything: what is no picture is never taken for one, and is found out without much work. */
    @GameTest(template = "empty")
    public static void whatIsNoPictureIsFoundOut(GameTestHelper helper) {
        byte[] good = view(1);
        List<byte[]> bad = new ArrayList<>(List.of(new byte[0], new byte[1], new byte[3], new byte[PictureCode.MOST_BYTES], Arrays.copyOf(good, good.length / 2), Arrays.copyOf(good, good.length - 1),
                Arrays.copyOf(good, good.length + 1), new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}));
        for (int head = 0; head < 3; head++) {
            byte[] changed = good.clone();
            changed[head] = (byte) (head == 2 ? 0 : 200);
            bad.add(changed);
        }
        // Few bytes that swell into many.
        for (int size : new int[]{115_199, 115_201, 20_000_000}) {
            Deflater press = new Deflater(Deflater.BEST_COMPRESSION);
            press.setInput(new byte[size]);
            press.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(good, 0, 3);
            byte[] part = new byte[4096];
            while (!press.finished()) {
                out.write(part, 0, press.deflate(part));
            }
            press.end();
            bad.add(out.toByteArray());
        }
        for (int i = 0; i < bad.size(); i++) {
            helper.assertTrue(!PictureCode.isPicture(bad.get(i)) && PictureCode.read(bad.get(i)).isEmpty(), "bad bytes " + i + " were taken for a picture");
        }
        Random dice = new Random(5L);
        for (int i = 0; i < 300; i++) {
            byte[] changed = good.clone();
            for (int times = dice.nextInt(4); times >= 0; times--) {
                changed[dice.nextInt(changed.length)] = (byte) dice.nextInt();
            }
            // Some still are pictures, of something else. None may throw, nor have another size.
            PictureCode.read(changed).ifPresent(read -> helper.assertTrue(read.points().length == Picture.LONG * Picture.SHORT, "it has another size"));
        }
        helper.succeed();
    }

    /** More bytes than a picture has are not even read, on neither side. */
    @GameTest(template = "empty")
    public static void tooMuchIsNotRead(GameTestHelper helper) {
        byte[] good = view(2);
        ByteBuf wire = Unpooled.buffer();
        PictureTakePayload.STREAM_CODEC.encode(wire, new PictureTakePayload(good, "Me"));
        PictureTakePayload got = PictureTakePayload.STREAM_CODEC.decode(wire);
        helper.assertTrue(Arrays.equals(got.picture(), good) && got.name().equals("Me") && !wire.isReadable(), "a picture came over otherwise");
        PicturePayload.STREAM_CODEC.encode(wire, new PicturePayload(new UUID(1L, 2L), new byte[0]));
        helper.assertTrue(PicturePayload.STREAM_CODEC.decode(wire).bytes().length == 0, "that there is none came over otherwise");
        wire.clear();
        wire.writeBytes(new byte[]{(byte) 0xFF, (byte) 0xFF, 0x7F}).writeZero(0x1FFFFF);
        try {
            PictureTakePayload.STREAM_CODEC.decode(wire);
        } catch (RuntimeException refused) {
            helper.succeed();
            return;
        }
        helper.fail("two million bytes were read as a picture");
    }

    /** What may be written by anyone stays short and on one line. */
    @GameTest(template = "empty")
    public static void namesAreKeptShort(GameTestHelper helper) {
        String smile = Character.toString(0x1F600);
        helper.assertTrue(Photo.clean("  My\n\u00a7cBest Day\u0007 ").equals("MycBest Day"), "it is called " + Photo.clean("  My\n\u00a7cBest Day\u0007 "));
        helper.assertTrue(Photo.clean("x".repeat(500)).length() == Photo.NAME_LENGTH, "a name may be as long as one likes");
        String faces = Photo.clean(smile.repeat(40));
        helper.assertTrue(faces.length() <= Photo.NAME_LENGTH && !Character.isHighSurrogate(faces.charAt(faces.length() - 1)), "a face was cut in two");
        for (Photo photo : List.of(new Photo(UUID.randomUUID(), "", "Me", 3L, false), new Photo(UUID.randomUUID(), "y".repeat(99), "z".repeat(999), Long.MAX_VALUE, true))) {
            ByteBuf wire = Unpooled.buffer();
            Photo.STREAM_CODEC.encode(wire, photo);
            helper.assertTrue(Photo.STREAM_CODEC.decode(wire).equals(photo), photo + " came over otherwise");
            helper.assertTrue(photo.line().getContents() instanceof TranslatableContents line && Language.getInstance().has(line.getKey()), "no words for who took it");
        }
        helper.succeed();
    }

    // ---- Taking them ----

    /** A picture goes into its taker's album, with its name; and who has no camera, is too quick or has a full album is turned down. */
    @GameTest(template = "empty")
    public static void aPictureGoesIntoTheAlbum(GameTestHelper helper) {
        PictureStore store = store(helper);
        ServerPlayer taker = holder(helper, 4.0, 4.0), other = FriendsTests.soul(helper, 7.0, 4.0);
        try {
            Album.take(other, view(1), "No camera");
            helper.assertTrue(store.count(other.getUUID()) == 0, "a picture was taken without a camera");
            Album.take(taker, new byte[500], "Nonsense");
            Album.take(taker, view(1), "Right after nonsense");
            helper.assertTrue(store.count(taker.getUUID()) == 0, "nonsense was taken for a picture, or may be sent as often as one likes");
            rested(taker);
            Album.take(taker, view(1), " Us two ");
            List<Photo> album = store.album(taker.getUUID());
            helper.assertTrue(album.size() == 1 && album.getFirst().name().equals("Us two") && album.getFirst().by().equals(taker.getGameProfile().getName()) && !album.getFirst().tall() && album.getFirst().day() > 0,
                    "the album has " + album);
            helper.assertTrue(DangaiTests.earned(taker, Milestones.PICTURE) && DangaiTests.earned(taker, Milestones.PICTURE_FRIENDS), "nothing came of a first picture with a friend");
            Album.take(taker, view(2), "Too soon");
            helper.assertTrue(store.count(taker.getUUID()) == 1, "two pictures came at once");
            rested(taker);
            Album.take(taker, view(2), "");
            helper.assertTrue(store.count(taker.getUUID()) == 2 && store.album(taker.getUUID()).getFirst().name().isEmpty(), "the newest is not the first");
            rested(taker);
            KidoTests.withConfig(BleachConfig.ALBUM_PICTURES, 2, () -> Album.take(taker, view(3), ""));
            rested(taker);
            KidoTests.withConfig(BleachConfig.WORLD_PICTURES, store.count(), () -> Album.take(taker, view(3), ""));
            rested(taker);
            KidoTests.withConfig(BleachConfig.CAMERA, false, () -> Album.take(taker, view(3), ""));
            helper.assertTrue(store.count(taker.getUUID()) == 2, "a full album, a full world or one without cameras took a picture");
            rested(taker);
            Album.take(taker, view(3), "");
            helper.assertTrue(store.count(taker.getUUID()) == 3, "with room again it takes none");
            // Its match may begin, or it may fall, before it has kept what its camera saw.
            rested(taker);
            Album.sound(taker, 3);
            taker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Album.take(taker, view(4), "");
            helper.assertTrue(store.count(taker.getUUID()) == 3, "a camera that only counted down took a picture");
            rested(taker);
            taker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAMERA.get()));
            Album.sound(taker, 1);
            Album.sound(taker, 0);
            taker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            taker.setHealth(0.0F);
            Album.take(taker, view(4), "");
            taker.setHealth(20.0F);
            helper.assertTrue(store.count(taker.getUUID()) == 4, "what the camera saw is lost with the camera, or with its holder");
            // And it may be another already, back from the dead.
            rested(taker);
            taker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAMERA.get()));
            Album.sound(taker, 0);
            NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(other, taker, true));
            Album.take(other, view(5), "");
            helper.assertTrue(store.count(other.getUUID()) == 1, "what the camera saw is lost when its holder wakes again");
        } finally {
            clear(store, taker, other);
        }
        other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(40, () -> {
            Album.take(other, view(6), "");
            int more = store.count(other.getUUID());
            clear(store, other);
            helper.assertTrue(more == 0, "one click gave two pictures");
            helper.succeed();
        });
    }

    /** One may throw away only what is in one's own album; and what two have stays until both have thrown it away. */
    @GameTest(template = "empty")
    public static void aPictureStaysWhileSomebodyHasIt(GameTestHelper helper) {
        PictureStore store = store(helper);
        ServerPlayer taker = holder(helper, 4.0, 4.0), friend = holder(helper, 7.0, 4.0);
        try {
            Album.take(taker, view(4), "Ours");
            UUID id = store.album(taker.getUUID()).getFirst().id();
            Album.act(friend, AlbumPage.Act.FORGET, id);
            helper.assertTrue(store.has(taker.getUUID(), id), "somebody else threw it away");
            helper.assertTrue(store.keep(friend.getUUID(), id) && store.keep(friend.getUUID(), id) && store.count(friend.getUUID()) == 1, "the friend has it " + store.count(friend.getUUID()) + " times");
            Album.act(taker, AlbumPage.Act.FORGET, id);
            helper.assertTrue(!store.has(taker.getUUID(), id) && store.has(friend.getUUID(), id) && store.photo(id) != null, "it went from both, or from none");
            Album.act(friend, AlbumPage.Act.FORGET, id);
            helper.assertTrue(store.photo(id) == null && !store.keep(taker.getUUID(), id), "nobody has it, and it is still there");
        } finally {
            clear(store, taker, friend);
        }
        helper.succeed();
    }

    // ---- Keeping them ----

    /** They lie beside the world's own files, are read again from there, and go once the world is saved without them. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void picturesAreFilesOfTheWorld(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        PictureStore store = store(helper);
        UUID holder = UUID.randomUUID();
        List<UUID> all = new ArrayList<>();
        // More than are kept at hand, so that the first has to be read.
        for (int i = 0; i < 52; i++) {
            Photo photo = new Photo(UUID.randomUUID(), "", "Me", 1L, false);
            store.add(photo, holder, view(i));
            all.add(photo.id());
        }
        UUID first = all.getFirst();
        List<byte[]> read = new ArrayList<>();
        store.read(server, first, read::add);
        store.read(server, UUID.randomUUID(), read::add);
        helper.assertTrue(read.size() == 1 && read.getFirst().length == 0, "one that never was has bytes, or the first was still at hand");
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(read.size() == 2, "the picture is still not read"))
                .thenExecute(() -> {
                    helper.assertTrue(Arrays.equals(read.get(1), view(0)) && Files.exists(file(server, first)), "another was read");
                    all.forEach(store::remove);
                    helper.assertTrue(Files.exists(file(server, first)), "its file went before the world was saved");
                    Path saved = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("picture_test.dat");
                    store.save(saved.toFile(), helper.getLevel().registryAccess());
                })
                .thenWaitUntil(() -> helper.assertTrue(all.stream().noneMatch(id -> Files.exists(file(server, id))), "files of thrown away pictures stay"))
                .thenExecute(store::setDirty)
                .thenSucceed();
    }

    /** What is saved comes back; a world without it has none; and one that can't be read takes no other with it. */
    @GameTest(template = "empty")
    public static void whatIsKnownOfThemIsSaved(GameTestHelper helper) {
        PictureStore old = PictureStore.load(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(old.count() == 0, "an old world has pictures");
        ListTag pictures = new ListTag();
        UUID holder = new UUID(8L, 3L);
        for (int i = 0; i < 3; i++) {
            CompoundTag photo = new CompoundTag(), kept = new CompoundTag();
            photo.putUUID("id", new UUID(1L, i));
            photo.putString("name", "Nr. " + i);
            photo.putString("by", "Me");
            kept.put("photo", photo);
            ListTag holders = new ListTag();
            CompoundTag one = new CompoundTag();
            one.putUUID("id", holder);
            holders.add(one.get("id"));
            kept.put("holders", i == 1 ? new ListTag() : holders);
            pictures.add(kept);
        }
        CompoundTag nonsense = new CompoundTag();
        nonsense.putString("photo", "?");
        pictures.add(1, nonsense);
        CompoundTag tag = new CompoundTag();
        tag.put("pictures", pictures);
        PictureStore store = PictureStore.load(tag, helper.getLevel().registryAccess());
        helper.assertTrue(store.count() == 2 && store.album(holder).stream().map(Photo::name).toList().equals(List.of("Nr. 2", "Nr. 0")), "it has " + store.album(holder));
        CompoundTag again = store.save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(again.getList("pictures", Tag.TAG_COMPOUND).size() == 3 && again.getList("pictures", Tag.TAG_COMPOUND).contains(nonsense) && PictureStore.load(again, helper.getLevel().registryAccess()).album(holder).equals(store.album(holder)), "it came back otherwise, or what could not be read was forgotten");
        helper.succeed();
    }
}
