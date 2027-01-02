package io.github.masteryoga1.bleach.client;

import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * From where a player looks at itself while it poses or dances: from in front, and where others do so beside it, from where it sees as many of them as it can,
 * with none of them in the way; never from under water. The mouse still turns it all. It only has a say while {@link ClientEmotes} has the camera out.
 */
final class DanceCamera {
    /** How far it may swing round from in front, in degrees, the least first. */
    private static final float[] SWINGS = {0.0F, 30.0F, -30.0F, 60.0F, -60.0F, 90.0F, -90.0F, 120.0F, -120.0F};
    /** How far off it is for one alone, for how much of the way to the farthest friend it goes further back, and how far at most, in blocks. */
    private static final double ALONE = 4.0, WITH = 0.55, MOST = 8.0;
    /** How near a friend counts, how wide one is to the eye and how far from the middle of the picture one is still seen, in blocks and in degrees. */
    private static final double FRIENDS = 9.0, BODY = 0.9, SEEN = 38.0;
    /** Nearer to the eye than this share of the way to the player a friend takes up too much of the picture. */
    private static final double CLOSE = 0.8;
    /** What swinging round by one degree, and a wall in the way, cost against seeing one friend more. */
    private static final double TURNED = 0.004, WALLED = 2.5;
    private static final float GOES = 0.12F;
    /** It is raised by so many degrees at a time until it is out of the water, this far over it, and no higher than that over level. */
    private static final float RAISED = 10.0F, HIGHEST = -30.0F;
    private static final double OVER_WATER = 0.4;
    /** So far short of what is in its way it stays. */
    private static final double SHORT = 0.2;

    private static boolean on;
    private static float swing, swingBefore, far, farBefore;
    private static float lift, liftBefore;
    private static float wantedSwing;
    private static double wantedFar;

    private DanceCamera() {
    }

    /** Once a tick; out is whether the camera was sent out for it. */
    static void tick(Minecraft minecraft, LocalPlayer player, boolean out, List<AbstractClientPlayer> others) {
        if (!out || CameraView.isUp() || minecraft.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
            on = false;
            return;
        }
        if (!on || player.tickCount % 10 == 0) {
            choose(player, others.stream().filter(each -> each.distanceToSqr(player) <= FRIENDS * FRIENDS).toList());
        }
        swingBefore = on ? swing : wantedSwing;
        farBefore = on ? far : (float) wantedFar;
        swing = swingBefore + (wantedSwing - swingBefore) * GOES;
        float wantedLift = outOfWater(player);
        liftBefore = on ? lift : wantedLift;
        lift = liftBefore + (wantedLift - liftBefore) * 2.0F * GOES;
        far = farBefore + ((float) wantedFar - farBefore) * GOES;
        on = true;
    }

    /** By how many degrees it has to look from further up than its player's look takes it, as of one that looks down into the pond it dances at. */
    private static float outOfWater(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        float down = player.getViewXRot(1.0F), turn = player.getViewYRot(1.0F) + wantedSwing;
        if (player.isEyeInFluidType(NeoForgeMod.WATER_TYPE.value())) {
            return 0.0F;
        }
        float up = 0.0F;
        while (down - up > HIGHEST && isWet(player, eye, Vec3.directionFromRotation(down - up, turn))) {
            up += RAISED;
        }
        return up;
    }

    /** Whether it would be in a fluid or right over one this way, as far out as walls and the ground let it: in a shallow pond that is on the floor. */
    private static boolean isWet(LocalPlayer player, Vec3 eye, Vec3 way) {
        Vec3 at = reach(player, eye, eye.add(way.scale(wantedFar * player.getScale()))).getLocation().subtract(way.scale(SHORT));
        return !player.level().getFluidState(BlockPos.containing(at)).isEmpty() || !player.level().getFluidState(BlockPos.containing(at.subtract(0.0, OVER_WATER, 0.0))).isEmpty();
    }

    /** How far it gets from the player's eye. (For the eye of a camera, so not by way of SpiritClip.) */
    private static HitResult reach(LocalPlayer player, Vec3 eye, Vec3 at) {
        ClipContext look = new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player);
        return player.level().clip(look);
    }

    private static void choose(LocalPlayer player, List<AbstractClientPlayer> friends) {
        double most = friends.stream().mapToDouble(player::distanceTo).max().orElse(0.0), best = Double.NEGATIVE_INFINITY;
        wantedFar = Math.min(MOST, ALONE + WITH * most);
        Vec3 eye = player.getEyePosition();
        for (float each : SWINGS) {
            Vec3 way = Vec3.directionFromRotation(player.getViewXRot(1.0F), player.getViewYRot(1.0F) + each), at = eye.add(way.scale(wantedFar * player.getScale()));
            double good = -TURNED * Math.abs(each);
            // A wall brings the camera nearer, so that less is seen.
            HitResult wall = reach(player, eye, at);
            if (wall.getType() != HitResult.Type.MISS) {
                good -= WALLED * (1.0 - wall.getLocation().distanceTo(eye) / at.distanceTo(eye));
            }
            for (AbstractClientPlayer friend : friends) {
                Vec3 there = friend.getBoundingBox().getCenter().subtract(at).multiply(1.0, 0.0, 1.0), looks = way.multiply(-1.0, 0.0, -1.0).normalize();
                double ahead = there.dot(looks), aside = Math.sqrt(Math.max(0.0, there.lengthSqr() - ahead * ahead));
                if (there.length() < 1.5 * BODY || ahead > 0.0 && ahead < at.distanceTo(eye) && aside < BODY) {
                    // In its head, or behind its back.
                    good -= 3.0;
                } else if (ahead > 0.0 && Math.toDegrees(Math.atan2(aside, ahead)) < SEEN) {
                    // Not with its back right before the eye, and the player small behind it.
                    good += (ahead < CLOSE * at.distanceTo(eye) ? 0.6 : 1.0) / friends.size();
                }
            }
            if (good > best) {
                best = good;
                wantedSwing = each;
            }
        }
    }

    static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (on && event.getCamera().getEntity() == Minecraft.getInstance().player && event.getCamera().isDetached()) {
            event.setYaw(event.getYaw() + Mth.lerp((float) event.getPartialTick(), swingBefore, swing));
            // While it still comes down from a lift, a quick look up must not take it over its player's head.
            float own = event.getPitch();
            event.setPitch(Math.max(own - Mth.lerp((float) event.getPartialTick(), liftBefore, lift), Math.min(own, HIGHEST - RAISED)));
        }
    }

    static void onDistance(CalculateDetachedCameraDistanceEvent event) {
        if (on && event.isCameraFlipped() && event.getCamera().getEntity() == Minecraft.getInstance().player) {
            event.setDistance(event.getDistance() - (float) ALONE + Mth.lerp(event.getCamera().getPartialTickTime(), farBefore, far));
        }
    }
}
