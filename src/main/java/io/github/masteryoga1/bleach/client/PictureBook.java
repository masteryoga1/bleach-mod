package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The pictures this client has seen of late. Whatever draws one asks for it here ({@link #look}) each time it does; one that is not there yet is asked of the server, a
 * few at a time and what was drawn last first, and until it has come there is a blank to draw.
 */
final class PictureBook {
    /** How many are kept ready, and how many while all of them are being looked at; how many may be on their way. */
    private static final int KEPT = 128, MOST = 320, AT_ONCE = 4;
    /** How long one is waited for before it is asked for again, and how long after it was drawn last it may be let go, in milliseconds. */
    private static final long PATIENCE = 15_000L, UNSEEN = 2_000L;
    private static final int BLANK = 0xFF3A3A44, BLANK_EDGE = 0xFF5A5A66, LOST = 0xFF6A6660, LOST_CROSS = 0xFF8A867E;

    /** What is ready, and when it was drawn last; those drawn longest ago come first. */
    private static final Map<UUID, Ready> READY = new LinkedHashMap<>(16, 0.75F, true);
    /** Those that are on their way, with when they were asked for. */
    private static final Map<UUID, Long> ASKED = new LinkedHashMap<>();
    /** Those drawn since the last tick that are not there. */
    private static final Set<UUID> WANTED = new LinkedHashSet<>();
    /** Those of which there is nothing any more. */
    private static final Set<UUID> LOST_ONES = new HashSet<>();
    /** Goes up as a world is left, so that what was still on its way then is not taken for one of the next. */
    private static int world;

    private static final class Ready {
        private final ResourceLocation at;
        private long seen = Util.getMillis();

        private Ready(ResourceLocation at) {
            this.at = at;
        }
    }

    private PictureBook() {
    }

    /** What to draw this picture with, or null while it is not there. */
    @Nullable
    static ResourceLocation look(UUID id) {
        Ready ready = READY.get(id);
        if (ready != null) {
            ready.seen = Util.getMillis();
            return ready.at;
        }
        if (!LOST_ONES.contains(id)) {
            WANTED.add(id);
        }
        return null;
    }

    /** Whether there is no such picture any more. */
    static boolean isLost(UUID id) {
        return LOST_ONES.contains(id);
    }

    static void tick(Minecraft minecraft) {
        long now = Util.getMillis();
        // Those on a wall one looks at stay, however many they are: else one after another would go and be asked for again.
        while (READY.size() > KEPT && now - READY.values().iterator().next().seen > UNSEEN) {
            release(READY.keySet().iterator().next());
        }
        if (minecraft.level == null || WANTED.isEmpty() || READY.size() >= MOST) {
            WANTED.clear();
            return;
        }
        ASKED.values().removeIf(since -> now - since > PATIENCE);
        for (UUID id : List.copyOf(WANTED)) {
            if (ASKED.size() >= AT_ONCE) {
                break;
            }
            if (!ASKED.containsKey(id) && !READY.containsKey(id)) {
                ASKED.put(id, now);
                BleachNetwork.requestPicture(id);
            }
        }
        WANTED.clear();
    }

    /** One that was taken here, and is known to the server by this name now. */
    static void have(UUID id, byte[] bytes) {
        ASKED.put(id, Util.getMillis());
        put(id, bytes);
    }

    /** What the server sent of one. It is made ready beside the game, as that takes some milliseconds. No bytes, asked for or not, say that there is no such picture. */
    static void put(UUID id, byte[] bytes) {
        if (bytes.length == 0) {
            ASKED.remove(id);
            LOST_ONES.add(id);
            release(id);
            return;
        }
        int from = world;
        CompletableFuture.supplyAsync(() -> PictureCode.read(bytes), Util.backgroundExecutor()).thenAcceptAsync(read -> {
            if (from == world) {
                ASKED.remove(id);
                read.ifPresentOrElse(picture -> ready(id, picture), () -> LOST_ONES.add(id));
            }
        }, Minecraft.getInstance());
    }

    private static void ready(UUID id, Picture picture) {
        ResourceLocation at = BleachMod.id("picture/" + id);
        Minecraft.getInstance().getTextureManager().register(at, new PictureTexture(picture));
        READY.put(id, new Ready(at));
    }

    private static void release(UUID id) {
        Ready ready = READY.remove(id);
        if (ready != null) {
            Minecraft.getInstance().getTextureManager().release(ready.at);
        }
    }

    /** Out of the world: the next one has pictures of its own. */
    static void clear() {
        world++;
        List.copyOf(READY.keySet()).forEach(PictureBook::release);
        ASKED.clear();
        WANTED.clear();
        LOST_ONES.clear();
    }

    /** Draws it on a page, as large as fits in this and in its middle, and gives where: its left and top edge, its width and its height. */
    static int[] draw(GuiGraphics graphics, Photo photo, int left, int top, int wide, int high) {
        int[] at = fit(photo.tall(), left, top, wide, high);
        ResourceLocation look = look(photo.id());
        if (look == null) {
            blank(graphics, at, isLost(photo.id()));
        } else {
            draw(graphics, look, photo.tall(), at);
        }
        return at;
    }

    static void draw(GuiGraphics graphics, ResourceLocation look, boolean tall, int[] at) {
        graphics.blit(look, at[0], at[1], at[2], at[3], 0.0F, 0.0F, Picture.width(tall), Picture.height(tall), Picture.width(tall), Picture.height(tall));
    }

    /** The largest place for a picture within this one, in its middle: left, top, width and height. */
    static int[] fit(boolean tall, int left, int top, int wide, int high) {
        float size = Math.min(wide / (float) Picture.width(tall), high / (float) Picture.height(tall));
        int w = Math.round(Picture.width(tall) * size), h = Math.round(Picture.height(tall) * size);
        return new int[] {left + (wide - w) / 2, top + (high - h) / 2, w, h};
    }

    /** A grey sheet for one that is on its way, and a pale one with a cross for one that is gone. */
    private static void blank(GuiGraphics graphics, int[] at, boolean lost) {
        graphics.fill(at[0], at[1], at[0] + at[2], at[1] + at[3], lost ? LOST : BLANK);
        graphics.renderOutline(at[0], at[1], at[2], at[3], lost ? LOST_CROSS : BLANK_EDGE);
        int middleX = at[0] + at[2] / 2, middleY = at[1] + at[3] / 2;
        if (lost) {
            for (int step = -4; step <= 4; step++) {
                graphics.fill(middleX + step, middleY + step, middleX + step + 1, middleY + step + 1, LOST_CROSS);
                graphics.fill(middleX + step, middleY - step, middleX + step + 1, middleY - step + 1, LOST_CROSS);
            }
        } else {
            int dot = (int) (Util.getMillis() / 300L % 3L);
            for (int each = 0; each < 3; each++) {
                graphics.fill(middleX - 7 + each * 6, middleY - 1, middleX - 5 + each * 6, middleY + 1, each == dot ? 0xFFFFFFFF : BLANK_EDGE);
            }
        }
    }

    /** Of a picture a player has asked for, whether it has come, for the smoke test. */
    static Optional<ResourceLocation> ready(UUID id) {
        return Optional.ofNullable(READY.get(id)).map(ready -> ready.at);
    }
}
