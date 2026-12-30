package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A Cero. While it gathers, a white-hot ball of light grows at the caster's mouth inside a pulsing glow of the beam's colour,
 * with two rings turning about it, and streaks of light fall in to it from all round, whitening as they come. Once it fires, a
 * round beam of the same colour runs from the mouth to where it stopped, about a white-hot core, with light streaming out
 * and rings running along it and a flare at either end; it leaps out wide, and narrows and fades over its last ticks. It
 * glows as brightly in the dark as at noon, and is seen from inside as well as out. A Cero Oscuras, or Ira's, is black at heart
 * ({@link CeroBeam#core}), and nearly all heart: its colour is only an edge about it. The entity gives the box it is
 * culled by, which holds the whole beam, or the orb with its motes, and is drawn from up to 128 blocks away; the unaware never
 * see it, as with every spirit (see {@code mixin.client}). A caster looking out through its own eyes does not see its own
 * orb, which would sit in the camera (a player's HUD shows the gathering instead), and sees the fired beam
 * start a few blocks out, with a smaller light at its mouth, so the shot does not cover the screen.
 */
public final class CeroBeamRenderer extends EntityRenderer<CeroBeam> {
    public static final ResourceLocation BEAM_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    static final RenderType TYPE = RenderType.entityTranslucentEmissive(BEAM_TEXTURE);
    /** Streaks of light, which run along a fired beam. */
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/cero.png");
    private static final RenderType BEAM_TYPE = RenderType.entityTranslucentEmissive(TEXTURE);
    /**
     * A black core's own type, the same look but a different type, so that asking for it draws all before it first: in
     * one type the near side of the edge about it is drawn over the core, which would show green.
     */
    private static final RenderType BLACK_BEAM_TYPE = RenderType.entityTranslucentEmissive(TEXTURE, false);
    private static final RenderType BLACK_ORB_TYPE = RenderType.entityTranslucentEmissive(PowerLight.BALL, false);
    private static final int PIPE_SIDES = 8;

    /** Motes streaming in to a gathering orb, one along each of {@link #MOTE_DIRECTIONS}. */
    private static final int MOTES = 12;
    /** Ticks a mote takes to come in; they are spread evenly through it. */
    private static final float MOTE_PERIOD = 10.0F;
    /** How far out a mote starts, in blocks: this, and this many beam half-widths more. */
    private static final float MOTE_START = 1.2F;
    private static final float MOTE_START_PER_RADIUS = 2.5F;
    /** A mote's half-size, in blocks: this, and this share of the beam's half-width more. */
    private static final float MOTE_SIZE = 0.08F;
    private static final float MOTE_SIZE_PER_RADIUS = 0.06F;
    /** A mote's alpha as it starts out; it is fully bright when it arrives. */
    private static final float MOTE_ALPHA = 0.3F;
    /** How long the tail behind a mote is as it starts out, as a share of how far out that is. */
    private static final float MOTE_TAIL = 0.3F;
    /** The orb's white core at the full charge, as a share of the beam's half-width. */
    private static final float ORB_CORE = 0.6F;
    /** How much bigger than the core its halo is. */
    private static final float ORB_HALO = 3.4F;
    /** The size of the smaller of the two rings that turn about it, in cores. */
    private static final float ORB_RING = 2.1F;
    /** The share of its full size the orb starts at; it grows the rest as the charge gathers. */
    private static final float ORB_START = 0.2F;
    private static final float ORB_CORE_ALPHA = 0.9F;
    /** The halo's alpha, and how much of it, and how fast, it pulses. */
    private static final float HALO_ALPHA = 0.7F;
    private static final float HALO_PULSE = 0.15F;
    private static final float HALO_PULSE_SPEED = 0.8F;
    /** The fired beam's white core, as a share of its half-width. */
    private static final float CORE_SHARE = 0.55F;
    /** A black core's share, of the width as it narrows, so that the edge outlasts it. */
    private static final float BLACK_CORE_SHARE = 0.75F;
    /** The share of its half-width the outer tube loses as it fades. */
    private static final float BEAM_NARROWING = 0.4F;
    private static final float BEAM_ALPHA = 0.85F;
    /** The light about the beam, in beam half-widths. */
    private static final float BEAM_LIGHT = 1.5F;
    private static final float CORE_ALPHA = 0.9F;
    /** How fast the texture streams out along the beam, in texture lengths a tick. */
    private static final float SCROLL_PER_TICK = 0.22F;
    /** The rings that run out along the beam: how far apart they are, in blocks, how fast they go and how many at most. */
    private static final float RING_GAP = 1.6F;
    private static final float RING_GAP_PER_RADIUS = 4.0F;
    private static final float RING_SPEED = 1.4F;
    private static final int MOST_RINGS = 14;
    /** The flares' half-sizes, in beam half-widths: a wide one where it strikes, a smaller one at the mouth. */
    private static final float END_FLARE = 4.0F;
    private static final float MUZZLE_FLARE = 3.2F;
    private static final float FLARE_ALPHA = 0.8F;
    /** Shorter than this, a fired beam has no tube to draw, only its flares. */
    private static final double MIN_LENGTH = 1.0E-3;
    /**
     * Seen through the eyes of the one who fired it, the beam starts this far past the mouth (plus so much
     * per block of half-width), so the shot does not cover the screen.
     */
    private static final double OWN_VIEW_GAP = 3.0;
    private static final double OWN_VIEW_GAP_PER_RADIUS = 3.0;
    /** How much smaller the light at its mouth is then. */
    private static final float OWN_VIEW_FLARE = 0.6F;
    /** The light where it strikes stands this far back from there, or half of it would be inside the wall. */
    private static final double END_CLEARANCE = 0.35;
    /** Twelve fixed directions spread evenly over a sphere on a golden spiral, for the motes. */
    private static final Vec3[] MOTE_DIRECTIONS = spiral(MOTES);

    public CeroBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CeroBeam beam, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (beam.isFired()) {
            renderBeam(beam, partialTick, poseStack, buffer);
        } else if (!seenFromItsMouth(beam)) {
            renderCharge(beam, partialTick, poseStack, buffer);
        }
        super.render(beam, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** Whether the camera looks out through the eyes of the one who gathers or fired this Cero, in first person. */
    private static boolean seenFromItsMouth(CeroBeam beam) {
        Minecraft minecraft = Minecraft.getInstance();
        LivingEntity owner = beam.owner();
        return owner != null && owner == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    /** The gathering orb and the motes coming in to it. */
    private void renderCharge(CeroBeam beam, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        float progress = beam.chargeProgress(partialTick);
        float time = beam.tickCount + partialTick;
        float radius = beam.radius();
        int colour = beam.colour();
        // Drawn at the mouth as it is this frame: the orb only catches up with a turning head on its own tick.
        Vec3 at = Vec3.ZERO;
        LivingEntity owner = beam.owner();
        if (owner != null) {
            at = CeroBeam.muzzleOf(owner, partialTick).subtract(Mth.lerp(partialTick, beam.xOld, beam.getX()),
                    Mth.lerp(partialTick, beam.yOld, beam.getY()), Mth.lerp(partialTick, beam.zOld, beam.getZ()));
        }
        PoseStack.Pose pose = poseStack.last();
        Quaternionf camera = entityRenderDispatcher.cameraOrientation();
        Vector3f middle = at.toVector3f();
        Vector3f eye = entityRenderDispatcher.camera.getPosition().subtract(beam.getPosition(partialTick)).toVector3f();
        float core = radius * (ORB_START + (1.0F - ORB_START) * progress) * ORB_CORE;
        float pulse = 1.0F - HALO_PULSE + HALO_PULSE * Mth.sin(time * HALO_PULSE_SPEED);
        boolean black = CeroBeam.core(colour) != CeroBeam.HOT_CORE;
        VertexConsumer light = buffer.getBuffer(PowerLight.type(PowerLight.BALL));
        PowerLight.ball(light, pose, middle, core * ORB_HALO * pulse, camera, colour, HALO_ALPHA * pulse);
        PowerLight.ball(light, pose, middle, core * ORB_HALO * 0.6F, camera, colour, HALO_ALPHA);

        VertexConsumer streaks = buffer.getBuffer(PowerLight.type(PowerLight.STREAK));
        float start = MOTE_START + MOTE_START_PER_RADIUS * radius;
        float size = MOTE_SIZE + MOTE_SIZE_PER_RADIUS * radius;
        for (int i = 0; i < MOTES; i++) {
            float come = Mth.frac(time / MOTE_PERIOD + (float) i / MOTES);
            Vec3 way = MOTE_DIRECTIONS[i];
            Vector3f head = at.add(way.scale(start * (1.0F - come))).toVector3f();
            // Longer the faster it falls in, and it falls faster the nearer it comes.
            Vector3f tail = at.add(way.scale(start * (1.0F - come) + MOTE_TAIL * (0.4F + come) * start)).toVector3f();
            PowerLight.streak(streaks, pose, head, tail, eye, size, black ? colour : mix(colour, CeroBeam.HOT_CORE, come),
                    MOTE_ALPHA + (1.0F - MOTE_ALPHA) * come);
        }

        VertexConsumer rings = buffer.getBuffer(PowerLight.type(PowerLight.RING));
        for (int i = 0; i < 2; i++) {
            // Two rings that turn about the orb, each its own way.
            Quaternionf turn = new Quaternionf().rotationYXZ(time * (i == 0 ? 0.31F : -0.23F), 1.1F + i * 0.9F, time * 0.17F);
            float wide = core * (ORB_RING + 0.5F * i) * (1.3F - 0.3F * progress);
            PowerLight.flat(rings, pose, middle, new Vector3f(wide, 0.0F, 0.0F).rotate(turn), new Vector3f(0.0F, wide, 0.0F).rotate(turn),
                    colour, 0.35F + 0.6F * progress);
        }
        // Last, over all of that: white-hot, or black.
        if (black) {
            PowerLight.ball(buffer.getBuffer(BLACK_ORB_TYPE), pose, middle, core * 1.5F, camera, CeroBeam.core(colour), 1.0F);
        } else {
            light = buffer.getBuffer(PowerLight.type(PowerLight.BALL));
            PowerLight.ball(light, pose, middle, core * 1.7F, camera, CeroBeam.HOT_CORE, ORB_CORE_ALPHA);
            PowerLight.ball(light, pose, middle, core * 1.1F, camera, CeroBeam.HOT_CORE, ORB_CORE_ALPHA);
        }
    }

    /**
     * The fired beam, from the entity (where the mouth was) along its reach, with a flare at either end. Seen
     * through the eyes of the one who fired it, it starts a little way out instead.
     */
    private void renderBeam(CeroBeam beam, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        float fade = beam.fade(partialTick);
        if (fade <= 0.0F) {
            return;
        }
        Vec3 reach = beam.reach();
        double length = reach.length();
        float radius = beam.radius();
        int colour = beam.colour();
        boolean fromItsMouth = seenFromItsMouth(beam);
        double gap = fromItsMouth ? Math.min(length, OWN_VIEW_GAP + OWN_VIEW_GAP_PER_RADIUS * radius) : 0.0;
        boolean black = CeroBeam.core(colour) != CeroBeam.HOT_CORE;
        PoseStack.Pose upright = poseStack.last();
        if (length - gap > MIN_LENGTH) {
            float age = beam.firedAge(partialTick), scroll = -age * SCROLL_PER_TICK;
            poseStack.pushPose();
            // Turned so +y runs along the beam: first about y towards it, then down from straight up.
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(reach.x, reach.z)));
            poseStack.mulPose(Axis.XP.rotation((float) Math.acos(Mth.clamp(reach.y / length, -1.0, 1.0))));
            poseStack.translate(0.0, gap, 0.0);
            PoseStack.Pose along = poseStack.last();
            float tubeLength = (float) (length - gap);
            // It leaps out wider than it is, and narrows as it fades.
            float wide = radius * (1.0F - BEAM_NARROWING + BEAM_NARROWING * fade) * (1.0F + 0.35F * Math.max(0.0F, 1.0F - age / 2.0F));
            wide *= 1.0F + 0.05F * Mth.sin(age * 2.3F);
            pipe(buffer.getBuffer(PowerLight.type(TEXTURE)), along, tubeLength, wide * BEAM_LIGHT, scroll * 1.6F, 0.7F, colour, 0.32F * fade);
            pipe(buffer.getBuffer(BEAM_TYPE), along, tubeLength, wide, scroll, -0.5F, colour, BEAM_ALPHA * fade);
            if (black) {
                pipe(buffer.getBuffer(BLACK_BEAM_TYPE), along, tubeLength, wide * BLACK_CORE_SHARE, scroll, 0.5F, CeroBeam.core(colour),
                        CORE_ALPHA * fade);
            } else {
                pipe(buffer.getBuffer(PowerLight.type(TEXTURE)), along, tubeLength, wide * CORE_SHARE, scroll * 1.3F, 0.5F, CeroBeam.core(colour),
                        CORE_ALPHA * fade);
            }
            VertexConsumer rings = buffer.getBuffer(PowerLight.type(PowerLight.RING));
            float apart = RING_GAP + RING_GAP_PER_RADIUS * radius;
            int count = Math.min(MOST_RINGS, Mth.ceil(tubeLength / apart));
            for (int i = 0; i < count; i++) {
                // They run out along it, and wrap round to its start.
                float on = Mth.frac((i + age * RING_SPEED / apart) / count) * tubeLength, half = wide * (1.55F + 0.25F * Mth.sin(i * 2.4F));
                PowerLight.flat(rings, along, new Vector3f(0.0F, on, 0.0F), new Vector3f(half, 0.0F, 0.0F), new Vector3f(0.0F, 0.0F, half),
                        colour, 0.75F * fade);
            }
            poseStack.popPose();
        }
        Quaternionf camera = entityRenderDispatcher.cameraOrientation();
        VertexConsumer light = buffer.getBuffer(PowerLight.type(PowerLight.BALL));
        int heart = black ? colour : CeroBeam.HOT_CORE;
        Vec3 along = length > MIN_LENGTH ? reach.scale(1.0 / length) : Vec3.ZERO;
        flare(light, upright, along.scale(gap), MUZZLE_FLARE * (fromItsMouth ? OWN_VIEW_FLARE : 1.0F) * radius * fade, camera, colour,
                heart, FLARE_ALPHA * fade);
        flare(light, upright, reach.subtract(along.scale(Math.min(END_CLEARANCE, length * 0.5))), END_FLARE * radius * fade, camera,
                colour, heart, FLARE_ALPHA * fade);
    }

    /** A ball of light of this colour about another of its heart's. */
    private static void flare(VertexConsumer light, PoseStack.Pose pose, Vec3 at, float size, Quaternionf camera, int colour, int heart,
                              float alpha) {
        PowerLight.ball(light, pose, at.toVector3f(), size, camera, colour, alpha);
        PowerLight.ball(light, pose, at.toVector3f(), 0.55F * size, camera, heart, alpha);
    }

    /**
     * An eight-sided pipe of this radius from 0 to {@code length} along the pose's +y, with streaks of light running along it
     * from {@code scroll}, which wind about it by {@code twist} rounds each eight of its widths. Its ends are open.
     */
    private static void pipe(VertexConsumer consumer, PoseStack.Pose pose, float length, float radius, float scroll, float twist, int rgb,
                             float alpha) {
        int shade = Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb;
        float run = length / (8.0F * radius), v1 = scroll + run, wound = run * twist;
        for (int side = 0; side < PIPE_SIDES; side++) {
            float a0 = Mth.TWO_PI * side / PIPE_SIDES, a1 = Mth.TWO_PI * (side + 1) / PIPE_SIDES;
            float x0 = Mth.cos(a0) * radius, z0 = Mth.sin(a0) * radius, x1 = Mth.cos(a1) * radius, z1 = Mth.sin(a1) * radius;
            float u0 = (float) side / PIPE_SIDES, u1 = (float) (side + 1) / PIPE_SIDES;
            PowerLight.corner(consumer, pose, x0, 0.0F, z0, u0, scroll, shade);
            PowerLight.corner(consumer, pose, x0, length, z0, u0 + wound, v1, shade);
            PowerLight.corner(consumer, pose, x1, length, z1, u1 + wound, v1, shade);
            PowerLight.corner(consumer, pose, x1, 0.0F, z1, u1, scroll, shade);
        }
    }

    /**
     * A square tube of this half-width from 0 to {@code length} along the pose's +y, its texture wrapped
     * once round each side and repeating along it once every width, starting at {@code scroll}. Its ends
     * are open. Negación's column is drawn with it, and other pillars of light are.
     */
    static void tube(VertexConsumer consumer, PoseStack.Pose pose, PoseStack.Pose normal, float length,
                     float halfWidth, float scroll, int rgb, float alpha) {
        float v1 = scroll + length / (2.0F * halfWidth);
        // The corners in turn round the beam; each side runs from one to the next.
        float[] xs = {-halfWidth, halfWidth, halfWidth, -halfWidth};
        float[] zs = {-halfWidth, -halfWidth, halfWidth, halfWidth};
        for (int side = 0; side < 4; side++) {
            int next = (side + 1) % 4;
            vertex(consumer, pose, normal, xs[side], 0.0F, zs[side], 0.0F, scroll, rgb, alpha);
            vertex(consumer, pose, normal, xs[side], length, zs[side], 0.0F, v1, rgb, alpha);
            vertex(consumer, pose, normal, xs[next], length, zs[next], 1.0F, v1, rgb, alpha);
            vertex(consumer, pose, normal, xs[next], 0.0F, zs[next], 1.0F, scroll, rgb, alpha);
        }
    }

    /** A cube of this half-size about {@code centre}, lined up with the world, its texture starting at {@code v0}. */
    static void cube(VertexConsumer consumer, PoseStack.Pose pose, Vec3 centre, float half, float v0, int rgb, float alpha) {
        float x0 = (float) centre.x - half;
        float x1 = (float) centre.x + half;
        float y0 = (float) centre.y - half;
        float y1 = (float) centre.y + half;
        float z0 = (float) centre.z - half;
        float z1 = (float) centre.z + half;
        float v1 = v0 + 1.0F;
        // Down, up, north, south, west and east, each corner listed round the face.
        float[][] faces = {
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}};
        float[] us = {0.0F, 0.0F, 1.0F, 1.0F};
        float[] vs = {v0, v1, v1, v0};
        for (float[] face : faces) {
            for (int corner = 0; corner < 4; corner++) {
                vertex(consumer, pose, pose, face[corner * 3], face[corner * 3 + 1], face[corner * 3 + 2],
                        us[corner], vs[corner], rgb, alpha);
            }
        }
    }

    /**
     * One corner, full-bright, placed by {@code pose}. The emissive shader still shades by the normal, so
     * every corner gets one pointing straight up in {@code normal}, where the world's two lights both fall.
     */
    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, PoseStack.Pose normal, float x, float y,
                               float z, float u, float v, int rgb, float alpha) {
        consumer.addVertex(pose, x, y, z)
                .setColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(normal, 0.0F, 1.0F, 0.0F);
    }

    /** The colour {@code share} of the way from {@code from} to {@code to}, each as {@code 0xRRGGBB}. */
    private static int mix(int from, int to, float share) {
        int r = Math.round(Mth.lerp(share, from >> 16 & 0xFF, to >> 16 & 0xFF));
        int g = Math.round(Mth.lerp(share, from >> 8 & 0xFF, to >> 8 & 0xFF));
        int b = Math.round(Mth.lerp(share, from & 0xFF, to & 0xFF));
        return r << 16 | g << 8 | b;
    }

    /** {@code count} unit vectors spread evenly over a sphere, turning by the golden angle from pole to pole. */
    private static Vec3[] spiral(int count) {
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        Vec3[] directions = new Vec3[count];
        for (int i = 0; i < count; i++) {
            double y = 1.0 - 2.0 * (i + 0.5) / count;
            double ring = Math.sqrt(1.0 - y * y);
            double angle = goldenAngle * i;
            directions[i] = new Vec3(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
        }
        return directions;
    }

    @Override
    public ResourceLocation getTextureLocation(CeroBeam beam) {
        return BEAM_TEXTURE;
    }
}
