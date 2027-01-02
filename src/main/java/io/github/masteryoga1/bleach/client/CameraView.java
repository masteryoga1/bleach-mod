package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.item.CameraItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * What is seen through a camera while its pages are open ({@link CameraScreen}, {@link PictureScreen}): what its holder sees, nearer or further, or the holder
 * itself from in front. Nothing of the screen is drawn then, no names over heads and no hand; and a picture is taken of the world alone, before anything else of a frame is
 * drawn over it, so that no chat, page or name can get into one.
 */
public final class CameraView {
    /** How near the picture can be brought, and how far it is from its holder when that one is in it, in blocks. */
    private static final float MOST_ZOOM = 8.0F, NEAREST = 1.2F, FARTHEST = 12.0F, FIRST_FAR = 3.4F, NOTCH = 1.2F;
    /** How much of the world is in the picture of its holder, from top to bottom, in degrees; and how high up that one it looks, as a share of its height. */
    private static final double SELF_FOV = 52.0;
    private static final float AIM = 0.62F;
    /** How high most of them are, in blocks: from a greater one it stays as much further off. */
    private static final float PERSON = 1.8F;
    /** So far off a wall or the ground it stays. */
    private static final double SHORT = 0.15;
    /** How far its holder turns as the mouse is drawn by a pixel of the page, in the game's own measure. */
    private static final double QUICK = 4.0;
    /** How steeply it may look at its holder, in degrees. */
    private static final float STEEPEST = 80.0F;
    /** How long a line for the middle of the screen is shown, in ticks. */
    private static final int SAID_TICKS = 60;

    private static boolean up;
    /** As the game's own options had it before. */
    private static boolean hidBefore;
    private static CameraType typeBefore = CameraType.FIRST_PERSON;

    /** Whether its holder is in the picture, and whether the picture stands. Both stay as they were for the next. */
    private static boolean self, tall;
    private static float zoom = 1.0F, far = FIRST_FAR;
    /** How far round its holder, and above, it has been turned from straight in front of that one, in degrees. */
    private static float round, above;
    /** How many pictures the album has, and holds, as the server last said. */
    private static int have, most = Integer.MAX_VALUE;

    /** Who gets what the next frame shows of the world, and what part of the screen, from 0 to 1: left, top, width and height. */
    @Nullable
    private static Consumer<Picture> waits;
    private static float[] part = {0.0F, 0.0F, 1.0F, 1.0F};
    /** What the server last said over the hotbar, which is hidden now. */
    @Nullable
    private static Component said;
    private static int saidFor;
    /** A picture that was sent to be kept as its page was taken away, until the server has said how that went, or null. */
    @Nullable
    private static byte[] left;

    private CameraView() {
    }

    // ---- Up and down ----

    static boolean isUp() {
        return up;
    }

    /** One of its pages is open. */
    static void raise() {
        Minecraft minecraft = Minecraft.getInstance();
        if (up || minecraft.player == null) {
            return;
        }
        up = true;
        hidBefore = minecraft.options.hideGui;
        // A pose or dance may have put the view outside already, and forgets that once it is over.
        typeBefore = ClientEmotes.isOutside() ? CameraType.FIRST_PERSON : minecraft.options.getCameraType();
        round = above = 0.0F;
        zoom = 1.0F;
        said = null;
        apply(minecraft);
    }

    /** None of its pages is open any more: all is as it was, and its holder stands as it stood. */
    private static void lower(Minecraft minecraft) {
        up = false;
        waits = null;
        minecraft.options.hideGui = hidBefore;
        minecraft.options.setCameraType(typeBefore);
        if (minecraft.player != null && ClientEmotes.of(minecraft.player) != null) {
            BleachNetwork.requestEmote(Optional.empty());
        }
    }

    private static void apply(Minecraft minecraft) {
        minecraft.options.hideGui = true;
        minecraft.options.setCameraType(self ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
    }

    static void tick(Minecraft minecraft) {
        if (!up) {
            return;
        }
        if (minecraft.player == null || !(minecraft.screen instanceof CameraScreen) && !(minecraft.screen instanceof PictureScreen)) {
            lower(minecraft);
            return;
        }
        // The game's own keys for both work on any page.
        apply(minecraft);
        if (saidFor > 0 && --saidFor == 0) {
            said = null;
        }
    }

    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        if (up) {
            lower(Minecraft.getInstance());
        }
        have = 0;
        most = Integer.MAX_VALUE;
        left = null;
        PictureBook.clear();
        SquadBook.clear();
    }

    // ---- How it is set ----

    static void know(int had, int holds) {
        have = had;
        most = holds;
    }

    static int have() {
        return have;
    }

    static int most() {
        return most;
    }

    static boolean isFull() {
        return have >= most;
    }

    static boolean isSelf() {
        return self;
    }

    static boolean isTall() {
        return tall;
    }

    static void setTall(boolean stands) {
        tall = stands;
    }

    /** Has its holder in the picture, who looks up into it, or what that one sees. */
    static void setSelf(boolean in) {
        Minecraft minecraft = Minecraft.getInstance();
        self = in;
        round = above = 0.0F;
        if (in && minecraft.player != null) {
            minecraft.player.setXRot(-4.0F);
            minecraft.player.xRotO = -4.0F;
        }
        if (up) {
            apply(minecraft);
        }
    }

    /** Nearer by so many notches of the wheel, or further off below 0. */
    static void nearer(double notches) {
        float by = (float) Math.pow(NOTCH, notches);
        if (self) {
            far = Mth.clamp(far / by, NEAREST, FARTHEST);
        } else {
            zoom = Mth.clamp(zoom * by, 1.0F, MOST_ZOOM);
        }
    }

    /** Turns its holder, who looks through it, or into it; what is seen moves as it does when the mouse turns a player, and slower where it is brought near. */
    static void turn(double across, double down) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            double quick = self ? QUICK : QUICK / zoom;
            player.turn(across * quick, (self ? -down : down) * quick);
        }
    }

    /** Goes round its holder with it. */
    static void goRound(double across, double down) {
        round = Mth.wrapDegrees(round + (float) across * 0.8F);
        above = Mth.clamp(above + (float) down * 0.6F, -STEEPEST, STEEPEST);
    }

    /** What the server says over the hotbar, such as why one can't pose now, is shown by the camera's page, as the hotbar is not there. */
    static void onSaid(ClientChatReceivedEvent.System event) {
        if (up && event.isOverlay()) {
            said = event.getMessage();
            saidFor = SAID_TICKS;
        }
    }

    @Nullable
    static Component said() {
        return said;
    }

    // ---- A picture whose page is gone ----

    /** Has this picture kept, whose player had no time to. */
    static void keepLeft(byte[] picture, String name) {
        awaitLeft(picture);
        BleachNetwork.requestPictureKept(picture, name);
    }

    /** This one was sent just before its page went. */
    static void awaitLeft(byte[] picture) {
        left = picture;
    }

    /** Tells in the chat how it went with such a picture, if that is what the server answers; whether it was. No page opens over what its player does now. */
    static boolean tellLeft(AlbumPage.Board board) {
        byte[] picture = left;
        if (picture == null || board.shown().isEmpty() && board.said().isEmpty()) {
            return false;
        }
        left = null;
        board.shown().ifPresent(id -> PictureBook.have(id, picture));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(board.said().orElseGet(() -> Component.translatable("message.bleach.camera.kept_for_you")).copy().withStyle(ChatFormatting.AQUA), false);
        }
        return true;
    }

    // ---- What is seen ----

    /** After the game has put its eye where it goes: when its holder is to be in the picture, before that one, as far off as is asked for or a wall lets it. Gives where, and how it is turned, or null to leave it. */
    @Nullable
    public static Placed place(Entity seen, boolean detached, float partialTick) {
        if (!up || !self || !detached || seen != Minecraft.getInstance().player) {
            return null;
        }
        float turn = seen.getViewYRot(partialTick) + round, down = Mth.clamp(seen.getViewXRot(partialTick) + above, -STEEPEST, STEEPEST);
        Vec3 body = seen.getPosition(partialTick).add(0.0, seen.getBbHeight() * AIM, 0.0), way = Vec3.directionFromRotation(down, turn);
        double wanted = far * Math.max(1.0F, seen.getBbHeight() / PERSON);
        // Like the game's own view from outside, it asks for each corner of a small box about the eye, not for the eye alone: low along the ground that one would come so near to it that it looked through.
        double off = wanted;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 from = body.add((corner & 1) == 0 ? SHORT : -SHORT, (corner & 2) == 0 ? SHORT : -SHORT, (corner & 4) == 0 ? SHORT : -SHORT);
            ClipContext look = new ClipContext(from, from.add(way.scale(wanted)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, seen);
            HitResult wall = seen.level().clip(look);
            if (wall.getType() != HitResult.Type.MISS) {
                off = Math.min(off, wall.getLocation().distanceTo(from));
            }
        }
        return new Placed(body.add(way.scale(Math.max(0.4, off))), turn + 180.0F, -down);
    }

    /** Where the eye is, and how it is turned. */
    public record Placed(Vec3 at, float turn, float down) {
    }

    static void onFov(ViewportEvent.ComputeFov event) {
        if (up && event.usedConfiguredFov()) {
            event.setFOV(self ? SELF_FOV : Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(event.getFOV()) / 2.0) / zoom)));
        }
    }

    /** What its holder has in this hand as it is seen in a picture of itself: the camera is not in the picture it takes. */
    public static ItemStack inHand(LivingEntity holder, ItemStack held) {
        return up && self && holder == Minecraft.getInstance().player && held.getItem() instanceof CameraItem ? ItemStack.EMPTY : held;
    }

    // ---- The picture ----

    /** Takes what the next frame shows of the world in this part of the screen, each from 0 to 1. */
    static void snap(float left, float top, float wide, float high, Consumer<Picture> then) {
        part = new float[] {left, top, wide, high};
        waits = then;
    }

    /** The world is drawn, and nothing over it yet: this is when a picture is taken. Nothing of the rest is drawn. */
    static void onGui(RenderGuiEvent.Pre event) {
        if (!up) {
            return;
        }
        event.setCanceled(true);
        if (waits != null) {
            Consumer<Picture> then = waits;
            waits = null;
            Picture picture = take(Minecraft.getInstance().getMainRenderTarget());
            // Not while a frame is drawn: another page may open on it.
            Minecraft.getInstance().tell(() -> then.accept(picture));
        }
    }

    /** That part of what has been drawn so far, each of its points the mean of all it covers. */
    private static Picture take(RenderTarget drawn) {
        try (NativeImage all = Screenshot.takeScreenshot(drawn)) {
            int wide = Picture.width(tall), high = Picture.height(tall);
            int[] points = new int[wide * high];
            for (int y = 0; y < high; y++) {
                int top = at(part[1] + part[3] * y / high, all.getHeight()), bottom = Math.max(top + 1, at(part[1] + part[3] * (y + 1) / high, all.getHeight()));
                for (int x = 0; x < wide; x++) {
                    int left = at(part[0] + part[2] * x / wide, all.getWidth()), right = Math.max(left + 1, at(part[0] + part[2] * (x + 1) / wide, all.getWidth()));
                    int r = 0, g = 0, b = 0, count = 0;
                    for (int row = top; row < Math.min(bottom, all.getHeight()); row++) {
                        for (int column = left; column < Math.min(right, all.getWidth()); column++) {
                            int point = all.getPixelRGBA(column, row);
                            r += point & 0xFF;
                            g += point >> 8 & 0xFF;
                            b += point >> 16 & 0xFF;
                            count++;
                        }
                    }
                    points[y * wide + x] = r / count << 16 | g / count << 8 | b / count;
                }
            }
            return new Picture(tall, points);
        }
    }

    private static int at(float share, int whole) {
        return Mth.clamp(Math.round(share * whole), 0, whole - 1);
    }
}
