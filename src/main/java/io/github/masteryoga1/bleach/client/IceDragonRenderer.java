package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Dart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Hyōrinmaru's dragon, for {@link DartRenderer}: a horned head of clear ice, and segments that wind after it over the way it
 * has flown, thinner towards the tail. That way begins where this client first saw it, so whether it is new or a client comes
 * to it late, it grows out of that place.
 */
final class IceDragonRenderer {
    static final RenderType ICE = RenderType.entityTranslucentEmissive(Dart.Kind.ICE_DRAGON.texture());
    /** Skull, muzzle, hanging jaw and two horns: the middle of each, half its width, height and length, and its tilt down. */
    private static final float[][] HEAD = {{0.0F, 0.0F, 0.0F, 0.3F, 0.24F, 0.3F, 0.0F},
            {0.0F, -0.02F, 0.5F, 0.19F, 0.1F, 0.26F, 0.0F}, {0.0F, -0.22F, 0.42F, 0.15F, 0.05F, 0.28F, 14.0F},
            {0.17F, 0.34F, -0.32F, 0.04F, 0.04F, 0.3F, 30.0F}, {-0.17F, 0.34F, -0.32F, 0.04F, 0.04F, 0.3F, 30.0F}};
    static final int SEGMENTS = 9;
    /** Blocks between two segments, how far to a side the body winds, and how sharply, in radians a block. */
    private static final float SPACING = 0.5F, WINDS = 0.35F, TURNS = 1.6F;
    /** The most segments any has been drawn with at once, for the smoke test. */
    static int longest;

    private IceDragonRenderer() {
    }

    /** His head round the pose's origin, along local +z. */
    static void head(VertexConsumer ice, PoseStack poseStack, int light) {
        for (float[] box : HEAD) {
            poseStack.pushPose();
            poseStack.translate(box[0], box[1], box[2]);
            poseStack.mulPose(Axis.XP.rotationDegrees(box[6]));
            ZabimaruLashRenderer.segment(ice, poseStack.last(), light, box[3], box[4], box[5]);
            poseStack.popPose();
        }
    }

    /** Draws it at the pose's origin, where its head is, its flight along local +z. */
    static void draw(Dart dragon, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        VertexConsumer ice = buffer.getBuffer(ICE);
        head(ice, poseStack, light);
        float flown = Math.max(0.0F, dragon.tickCount - 1 + partialTick) * dragon.kind().flight().speed();
        for (int i = 1; i <= SEGMENTS && i * SPACING <= flown; i++) {
            // By its place on the way, not by time: the curve hangs still in the air and the body runs along it.
            float back = i * SPACING, on = (flown - back) * TURNS, aside = WINDS * Math.min(1.0F, back / 2.0F);
            poseStack.pushPose();
            poseStack.translate(aside * Mth.sin(on), aside * 0.5F * Mth.cos(on), -back);
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(aside * TURNS * Mth.cos(on), 1.0)));
            float size = 1.0F - 0.08F * i;
            ZabimaruLashRenderer.segment(ice, poseStack.last(), light, 0.27F * size, 0.23F * size, 0.3F);
            poseStack.popPose();
            longest = Math.max(longest, i);
        }
    }
}
