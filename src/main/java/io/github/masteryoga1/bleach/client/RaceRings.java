package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.race.RaceView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;

/**
 * What one who races sees of its race in the world. The rings as they hang in the air, for one who is in it: the next one in gold, with a light that runs round it and a
 * beam over it that is seen from far off, the one after that in blue, and a few more faintly, so that one sees where the way goes.
 */
final class RaceRings {
    static final int NEXT = 0xFFC83A, THEN = 0x49C8FF, LATER = 0x3A6FC8;
    private static final int AHEAD = 5, AROUND = 40, SIDES = 8;
    private static final double THICK = 0.17, GLOW = 0.9, BEAM = 40.0, BEAM_WIDE = 0.5;
    /** How near to another racer's body the eye has to be to see nothing of it. */
    private static final double NEAR = 0.35;

    private RaceRings() {
    }

    /** Another racer whom this one runs through, as all may there, does not fill the whole view with the inside of its head. */
    static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (RaceHud.view() != null && event.getEntity() != camera.getEntity() && event.getEntity().getBoundingBox().inflate(NEAR).contains(camera.getPosition())) {
            event.setCanceled(true);
        }
    }

    static void onRenderStage(RenderLevelStageEvent event) {
        RaceView view = RaceHud.view();
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || view == null || view.done() || level == null) {
            return;
        }
        float time = (level.getGameTime() % 24_000L) + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        // At this stage the way the camera looks is already turned into what all is drawn with.
        Matrix4f pose = new Matrix4f();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        int last = Math.min(view.passed() + AHEAD, view.track().length());
        // The farthest first, each solid and then its light over it.
        for (int which = last - 1; which >= view.passed(); which--) {
            RaceTrack.Ring ring = view.track().next(which);
            int off = which - view.passed(), colour = off == 0 ? NEXT : off == 1 ? THEN : LATER;
            float alpha = off == 0 ? 1.0F : off == 1 ? 0.85F : 0.45F;
            Frame frame = new Frame(pose, ring, eye);
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            BufferBuilder solid = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            hoop(solid, frame, ring.wide(), off == 0 ? THICK * 1.4 : THICK, colour, alpha, off == 0 ? time : Float.NaN);
            BufferUploader.drawWithShader(solid.buildOrThrow());
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.depthMask(false);
            BufferBuilder light = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            glow(light, frame, ring.wide(), colour, (off == 0 ? 0.55F + 0.15F * Mth.sin(time * 0.25F) : 0.3F) * alpha, off == 0 ? 0.1F : 0.03F);
            if (off == 0) {
                beam(light, pose, ring.middle().subtract(eye).add(0.0, ring.wide(), 0.0), colour);
            }
            BufferUploader.drawWithShader(light.buildOrThrow());
        }
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** A ring's place as the camera sees it: its middle, and the two ways that lie in its plane. */
    private record Frame(Matrix4f pose, Vec3 middle, Vec3 way, Vec3 right, Vec3 up) {
        private Frame(Matrix4f pose, RaceTrack.Ring ring, Vec3 eye) {
            this(pose, ring.middle().subtract(eye), ring.way(), new Vec3(-ring.way().z, 0.0, ring.way().x).normalize(), ring.way().cross(new Vec3(-ring.way().z, 0.0, ring.way().x).normalize()));
        }

        private Vec3 out(double turn) {
            return right.scale(Math.cos(turn)).add(up.scale(Math.sin(turn)));
        }

        private void corner(BufferBuilder buffer, Vec3 off, int colour, float alpha) {
            vertex(buffer, pose, middle.add(off), colour, alpha);
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose, Vec3 at, int colour, float alpha) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(FastColor.ARGB32.color((int) (255.0F * Mth.clamp(alpha, 0.0F, 1.0F)), colour));
    }

    /** The ring itself, round like a hoop, lighter on the side that faces up; a light runs round it if it has a time. */
    private static void hoop(BufferBuilder buffer, Frame frame, double wide, double thick, int colour, float alpha, float time) {
        for (int i = 0; i < AROUND; i++) {
            double from = Math.PI * 2.0 * i / AROUND, to = Math.PI * 2.0 * (i + 1) / AROUND;
            for (int side = 0; side < SIDES; side++) {
                double first = Math.PI * 2.0 * side / SIDES, second = Math.PI * 2.0 * (side + 1) / SIDES;
                bead(buffer, frame, wide, thick, from, first, colour, alpha, time);
                bead(buffer, frame, wide, thick, to, first, colour, alpha, time);
                bead(buffer, frame, wide, thick, to, second, colour, alpha, time);
                bead(buffer, frame, wide, thick, from, second, colour, alpha, time);
            }
        }
    }

    private static void bead(BufferBuilder buffer, Frame frame, double wide, double thick, double turn, double side, int colour, float alpha, float time) {
        Vec3 out = frame.out(turn), face = out.scale(Math.cos(side)).add(frame.way.scale(Math.sin(side)));
        float shade = 0.72F + 0.28F * (float) face.y, runs = Float.isNaN(time) ? 0.0F : (float) Math.pow(0.5 + 0.5 * Math.cos(turn * 2.0 - time * 0.3), 6.0);
        int lit = FastColor.ARGB32.lerp(0.85F * runs, FastColor.ARGB32.multiply(0xFF000000 | colour, FastColor.ARGB32.colorFromFloat(1.0F, shade, shade, shade)), 0xFFFFFFFF);
        frame.corner(buffer, out.scale(wide).add(face.scale(thick)), lit & 0xFFFFFF, alpha);
    }

    /** The light about the ring, which fades to both sides, and a breath of it in the middle. */
    private static void glow(BufferBuilder buffer, Frame frame, double wide, int colour, float strong, float inside) {
        for (int i = 0; i < AROUND; i++) {
            Vec3 from = frame.out(Math.PI * 2.0 * i / AROUND), to = frame.out(Math.PI * 2.0 * (i + 1) / AROUND);
            band(buffer, frame, from, to, wide, strong, wide + GLOW, 0.0F, colour);
            band(buffer, frame, from, to, wide - GLOW, inside, wide, strong, colour);
            band(buffer, frame, from, to, 0.0, inside, wide - GLOW, inside, colour);
        }
    }

    private static void band(BufferBuilder buffer, Frame frame, Vec3 from, Vec3 to, double near, float nearAlpha, double far, float farAlpha, int colour) {
        frame.corner(buffer, from.scale(near), colour, nearAlpha);
        frame.corner(buffer, to.scale(near), colour, nearAlpha);
        frame.corner(buffer, to.scale(far), colour, farAlpha);
        frame.corner(buffer, from.scale(far), colour, farAlpha);
    }

    /** A beam that stands on this place and fades on its way up, always broad side on. */
    private static void beam(BufferBuilder buffer, Matrix4f pose, Vec3 foot, int colour) {
        Vec3 across = new Vec3(-foot.z, 0.0, foot.x);
        across = across.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : across.normalize();
        // No thinner to the eye from far off than it is from near by.
        across = across.scale(BEAM_WIDE * Math.max(1.0, foot.length() / 40.0));
        Vec3 top = foot.add(0.0, BEAM, 0.0);
        for (int side = -1; side <= 1; side += 2) {
            vertex(buffer, pose, foot, colour, 0.5F);
            vertex(buffer, pose, foot.add(across.scale(side)), colour, 0.0F);
            vertex(buffer, pose, top.add(across.scale(side)), colour, 0.0F);
            vertex(buffer, pose, top, colour, 0.0F);
        }
    }
}
