package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.registry.PowerTint;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Getsuga Tenshō: a crescent moon of reiatsu lying across its path, its middle leading and its horns swept back and down, as
 * wide and tall as the charge made it (the same size the server cuts with). It has a keen edge in front, white, and two sheets
 * of flame that run back from it above and below in the blade's colour and fray at their ends, so it has a shape from
 * behind, from before and from the side. It glows as brightly in the dark as at noon, leaps out of the blade and goes out as
 * its flight ends. The black one, a masked Visored's or one loosed in Bankai, is black between an edge and ends of red.
 */
public final class GetsugaTenshoRenderer extends EntityRenderer<GetsugaTensho> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/getsuga_tensho.png");
    private static final RenderType TYPE = RenderType.entityTranslucentEmissive(TEXTURE);
    private static final int EDGE = 0xFFFFFF;
    private static final int BLACK_EDGE = 0xFF5A62;
    /** Pieces along the arc. */
    private static final int SEGMENTS = 16;
    /** The arc runs this far either side of straight ahead. */
    private static final float ARC = 82.0F * Mth.DEG_TO_RAD;
    /** How far the middle of the arc leads, as a share of the half-width. */
    private static final float BOW = 0.75F;
    /** How far the middle rises and the horns fall, as a share of the half-height. */
    private static final float RISE = 0.7F;
    /** How thick the horns are at their tips, as a share of the middle. */
    private static final float TIP = 0.06F;
    /** Which way it lies over, in degrees: to the one side or the other, as the swing went. */
    private static final float SLANT = 17.0F;
    /** Each sheet's rows, from the edge back: how far up, and how far back, in half-heights, and how far down the picture. */
    private static final float[] UP = {0.0F, 0.26F, 0.64F, 1.0F};
    private static final float[] BACK = {-0.6F, -0.15F, 0.75F, 2.2F};
    private static final float[] DOWN = {0.0F, 0.2F, 0.55F, 1.0F};
    /** The picture is this many of the same flame, one under the other, each shown for so many ticks. */
    private static final int FRAMES = 4;
    private static final float FRAME_TICKS = 1.5F;
    private static final float FADE_IN_TICKS = 1.5F;
    private static final float FADE_OUT_TICKS = 5.0F;
    /** From this near to the eye, in blocks, it is seen whole. Nearer it is thinner, and the light about it goes out. */
    private static final float WHOLE_FROM = 4.5F;
    /** What is left to see of its flames right at the eye. */
    private static final float LEFT_NEAR = 0.25F;

    public GetsugaTenshoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GetsugaTensho crescent, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = crescent.age() + partialTick;
        float alpha = Mth.clamp(age / FADE_IN_TICKS, 0.0F, 1.0F)
                * Mth.clamp((crescent.lifeTicks() - age) / FADE_OUT_TICKS, 0.0F, 1.0F);
        if (alpha > 0.0F) {
            float halfWidth = GetsugaTensho.halfWidthFor(crescent.charge());
            float halfHeight = GetsugaTensho.halfHeightFor(crescent.charge());
            PowerTint tint = crescent.tint();
            float near = (float) Math.min(1.0, crescent.getPosition(partialTick).distanceTo(entityRenderDispatcher.camera.getPosition()) / WHOLE_FROM);
            float shine = alpha * near * near;
            alpha *= LEFT_NEAR + (1.0F - LEFT_NEAR) * near;
            poseStack.pushPose();
            // Turned the way it was launched, so local +z points along its flight.
            poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, crescent.yRotO, crescent.getYRot())));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, crescent.xRotO, crescent.getXRot())));
            poseStack.mulPose(Axis.ZP.rotationDegrees((crescent.getId() & 1) == 0 ? SLANT : -SLANT));
            PoseStack.Pose pose = poseStack.last();
            VertexConsumer light = buffer.getBuffer(PowerLight.type(PowerLight.BALL));
            // The light it throws about itself, wide and low, behind the edge.
            PowerLight.flat(light, pose, new Vector3f(0.0F, 0.1F * halfHeight, 0.2F * halfWidth), new Vector3f(1.45F * halfWidth, 0.0F, 0.0F),
                    new Vector3f(0.0F, 2.3F * halfHeight, 0.0F), tint.colour(), 0.5F * shine);
            PowerLight.flat(light, pose, new Vector3f(0.0F, 0.0F, 0.2F * halfWidth), new Vector3f(1.45F * halfWidth, 0.0F, 0.0F),
                    new Vector3f(0.0F, 0.0F, 1.3F * halfWidth), tint.colour(), 0.4F * shine);
            boolean black = crescent.isBlack();
            int[] colours = {black ? BLACK_EDGE : EDGE, tint.core(), black ? tint.core() : tint.colour(), tint.colour()};
            float[] alphas = {alpha, alpha, 0.92F * alpha, 0.55F * alpha};
            VertexConsumer consumer = buffer.getBuffer(TYPE);
            int frame = Math.floorMod((int) (age / FRAME_TICKS), FRAMES);
            sheet(consumer, pose, halfWidth, halfHeight, 1.0F, age, frame, colours, alphas);
            sheet(consumer, pose, halfWidth, halfHeight, -1.0F, age, (frame + 2) % FRAMES, colours, alphas);
            poseStack.popPose();
        }
        super.render(crescent, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** The upper sheet of flame, or the lower one, from the edge back. */
    private static void sheet(VertexConsumer consumer, PoseStack.Pose pose, float halfWidth, float halfHeight, float side, float age,
                              int frame, int[] colours, float[] alphas) {
        for (int row = 0; row + 1 < UP.length; row++) {
            for (int i = 0; i < SEGMENTS; i++) {
                point(consumer, pose, halfWidth, halfHeight, side, age, frame, i, row, colours, alphas);
                point(consumer, pose, halfWidth, halfHeight, side, age, frame, i + 1, row, colours, alphas);
                point(consumer, pose, halfWidth, halfHeight, side, age, frame, i + 1, row + 1, colours, alphas);
                point(consumer, pose, halfWidth, halfHeight, side, age, frame, i, row + 1, colours, alphas);
            }
        }
    }

    private static void point(VertexConsumer consumer, PoseStack.Pose pose, float halfWidth, float halfHeight, float side, float age,
                              int frame, int segment, int row, int[] colours, float[] alphas) {
        float along = (float) segment / SEGMENTS, turn = (along * 2.0F - 1.0F) * ARC, cos = Mth.cos(turn);
        float thick = halfHeight * (TIP + (1.0F - TIP) * cos);
        // The ends of the flame beat as it flies.
        float beat = 1.0F + 0.22F * DOWN[row] * Mth.sin(age * 1.7F + segment * 1.3F + side);
        float x = halfWidth * Mth.sin(turn) / Mth.sin(ARC);
        float y = halfHeight * RISE * (cos - 0.55F) + side * thick * UP[row] * beat;
        float z = BOW * halfWidth * cos - thick * BACK[row] * beat;
        PowerLight.corner(consumer, pose, x, y, z, along, (frame + 0.02F + 0.96F * DOWN[row]) / FRAMES,
                Math.round(alphas[row] * 255.0F) << 24 | colours[row]);
    }

    @Override
    public ResourceLocation getTextureLocation(GetsugaTensho crescent) {
        return TEXTURE;
    }
}
