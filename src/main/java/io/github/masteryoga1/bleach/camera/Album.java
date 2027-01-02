package io.github.masteryoga1.bleach.camera;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.item.CameraItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulForm;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Pictures as the server has them: whoever holds a camera sends it what it saw, and it is kept in that player's album ({@link PictureStore}). What a player's
 * game saw can't be looked up here, so what it sends is held to being a picture, of the one size there is, seldom enough and no more of them than an album holds;
 * and who wants to see one asks for it, and has them one after another.
 */
public final class Album {
    /** How long after one picture a player may send the next, and after one click or count of its camera may make another, in ticks. */
    private static final int PICTURE_REST = 30, SOUND_REST = 8;
    /** How many pictures a player may wait for at once, and how often it gets one, in ticks. */
    private static final int MOST_WANTED = 16, EACH = 2;
    /** How long after its album was sent to a player it may be sent again, in ticks: it is long, and a few bytes ask for it. */
    private static final int ALBUM_REST = 4;
    /** How near friends are told that they are in a picture soon, and are taken for being in it, in blocks. */
    private static final double TOLD = 16.0, WITH = 8.0;
    /** The most a camera counts down from. */
    public static final int LONGEST_COUNT = 10;

    /** What a player has asked for lately. Never saved. */
    public static final class Asked {
        private int picture = -PICTURE_REST, sound = -SOUND_REST, album = -ALBUM_REST;
        /** Whether its camera has clicked and it has not sent the picture yet: that one it may still keep, dead or with no camera in its hand any more. */
        private boolean clicked;
        private final Deque<UUID> wanted = new ArrayDeque<>();
        /** What waits to be told with its album, or null. */
        @Nullable
        private Answer answer;
    }

    /** What is told with an album: see {@link AlbumPage.Board}, and whether it opens by itself. */
    private record Answer(@Nullable UUID shown, @Nullable Component said, boolean opens) {
    }

    private Album() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Album::onTick);
        bus.addListener(Album::onClone);
    }

    /** One that died at once is another by the time its new picture comes. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal().hasData(SoulAttachments.PICTURES_ASKED)) {
            event.getEntity().setData(SoulAttachments.PICTURES_ASKED, event.getOriginal().getData(SoulAttachments.PICTURES_ASKED));
        }
    }

    private static Component words(String key, Object... more) {
        return Component.translatable("message.bleach.camera." + key, more);
    }

    private static PictureStore store(ServerPlayer player) {
        return PictureStore.get(player.server);
    }

    /** How many pictures one's album holds. */
    public static int most() {
        return BleachConfig.get(BleachConfig.ALBUM_PICTURES);
    }

    // ---- The camera ----

    /** Why this player can take no pictures now, or null. */
    @Nullable
    public static Component refusal(ServerPlayer player) {
        return !BleachConfig.get(BleachConfig.CAMERA) ? words("off") : SoulForm.isHeld(player) || player.isSleeping() ? words("held") : null;
    }

    /** Looks through the camera it holds. */
    public static void raise(ServerPlayer player) {
        Component not = refusal(player);
        if (not != null) {
            player.displayClientMessage(not, true);
            return;
        }
        BleachNetwork.openCamera(player, store(player).count(player.getUUID()), most());
    }

    private static boolean holdsCamera(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof CameraItem || player.getOffhandItem().getItem() instanceof CameraItem;
    }

    /** Its camera clicks, or with a count above 0 still counts down to that, for those near to hear, and to get ready. */
    public static void sound(ServerPlayer player, int count) {
        Asked asked = player.getData(SoulAttachments.PICTURES_ASKED);
        int now = player.server.getTickCount();
        if (refusal(player) != null || !holdsCamera(player)) {
            return;
        }
        asked.clicked |= count <= 0;
        if (asked.sound + SOUND_REST > now) {
            return;
        }
        asked.sound = now;
        List<ServerPlayer> near = player.serverLevel().players().stream().filter(other -> other != player && other.distanceToSqr(player) <= TOLD * TOLD && Emotes.sees(other, player)).toList();
        Vec3 eye = player.getEyePosition(), front = eye.add(player.getLookAngle().scale(0.6));
        for (ServerPlayer other : near) {
            other.connection.send(new ClientboundSoundPacket(count > 0 ? ModSounds.CAMERA_COUNT : ModSounds.CAMERA_CLICK, SoundSource.PLAYERS, eye.x, eye.y, eye.z, count > 0 ? 0.7F : 1.0F,
                    count == 1 ? 1.5F : 1.0F, player.getRandom().nextLong()));
            if (count > 0) {
                other.displayClientMessage(words("soon", player.getDisplayName(), Math.min(count, LONGEST_COUNT)), true);
            } else {
                player.serverLevel().sendParticles(other, ParticleTypes.FLASH, false, front.x, front.y, front.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    /** Puts what this player's camera saw into its album, and opens that there; or says why not. */
    public static void take(ServerPlayer player, byte[] bytes, String name) {
        Asked asked = player.getData(SoulAttachments.PICTURES_ASKED);
        PictureStore store = store(player);
        int now = player.server.getTickCount();
        // Whatever has befallen it since its camera clicked, the picture is there.
        Component not = !asked.clicked ? refusal(player) : !BleachConfig.get(BleachConfig.CAMERA) ? words("off") : null;
        if (not == null) {
            not = !asked.clicked && !holdsCamera(player) ? words("no_camera") : asked.picture + PICTURE_REST > now ? words("too_soon")
                    : store.count(player.getUUID()) >= most() ? words("full", most()) : store.count() >= BleachConfig.get(BleachConfig.WORLD_PICTURES) ? words("world_full")
                    : !PictureCode.isPicture(bytes) ? words("broken") : null;
        }
        // To look whether it is a picture takes some work, so that one that is none counts as well.
        asked.picture = asked.picture + PICTURE_REST > now ? asked.picture : now;
        if (not != null) {
            answer(player, new Answer(null, not, false));
            return;
        }
        Photo photo = new Photo(UUID.randomUUID(), name, player.getGameProfile().getName(), player.server.overworld().getDayTime() / 24_000L + 1L, PictureCode.isTall(bytes));
        store.add(photo, player.getUUID(), bytes);
        asked.clicked = false;
        Milestones.grant(player, Milestones.PICTURE);
        if (player.serverLevel().players().stream().anyMatch(other -> other != player && !other.isSpectator() && other.distanceToSqr(player) <= WITH * WITH && Emotes.sees(player, other))) {
            Milestones.grant(player, Milestones.PICTURE_FRIENDS);
        }
        answer(player, new Answer(photo.id(), null, true));
    }

    // ---- The album ----

    /** Sends this player its album as it is now, or if it was sent just before, in a moment. */
    private static void answer(ServerPlayer player, Answer answer) {
        Asked asked = player.getData(SoulAttachments.PICTURES_ASKED);
        int now = player.server.getTickCount();
        if (asked.album + ALBUM_REST > now) {
            asked.answer = answer;
            return;
        }
        asked.album = now;
        asked.answer = null;
        BleachNetwork.sendAlbum(player, new AlbumPage.Board(store(player).album(player.getUUID()), most(), Optional.ofNullable(answer.shown), Optional.ofNullable(answer.said)), answer.opens);
    }

    /** Opens its album for this player. */
    public static void open(ServerPlayer player) {
        answer(player, new Answer(null, null, true));
    }

    private static Component forget(ServerPlayer player, UUID id) {
        if (!store(player).forget(player.getUUID(), id)) {
            return words("gone");
        }
        if (store(player).photo(id) == null) {
            tellGone(player.server, id);
        }
        return words("thrown_away");
    }

    /** Takes this picture out of every album, and off every wall too. Returns whether there was such a picture. */
    public static boolean remove(MinecraftServer server, UUID id) {
        if (!PictureStore.get(server).remove(id)) {
            return false;
        }
        tellGone(server, id);
        return true;
    }

    /** Where this picture still hangs or lies, there is nothing on it from now on. */
    private static void tellGone(MinecraftServer server, UUID id) {
        server.getPlayerList().getPlayers().forEach(player -> BleachNetwork.sendPicture(player, id, new byte[0]));
    }

    /** Does what a player's album asks for, and sends it back as it is then. */
    public static void act(ServerPlayer player, AlbumPage.Act act, UUID id) {
        Component said = switch (act) {
            case LOOK -> null;
            case FORGET -> forget(player, id);
            case PRINT -> Prints.print(player, id);
        };
        answer(player, new Answer(null, said, false));
    }

    // ---- Looking at pictures ----

    /** This player's game needs this picture to draw it. */
    public static void want(ServerPlayer player, UUID id) {
        Deque<UUID> wanted = player.getData(SoulAttachments.PICTURES_ASKED).wanted;
        if (wanted.size() < MOST_WANTED && !wanted.contains(id)) {
            wanted.add(id);
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % EACH == 0) {
            Asked asked = player.getExistingData(SoulAttachments.PICTURES_ASKED).orElse(null);
            if (asked == null) {
                return;
            }
            UUID next = asked.wanted.poll();
            if (next != null) {
                store(player).read(player.server, next, bytes -> BleachNetwork.sendPicture(player, next, bytes));
            }
            if (asked.answer != null) {
                answer(player, asked.answer);
            }
        }
    }
}
