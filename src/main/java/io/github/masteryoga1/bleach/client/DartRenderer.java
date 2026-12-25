package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Dart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A dart of Grimmjow's Garra de la Pantera: the white blade from his forearm, as long and as wide as his look draws it
 * there, two faces crossed along its flight so it shows from every side. It is drawn from his look's own sheet, the
 * blade's face ({@code GrimmjowModel}'s patch at 52, 12), lit as the world about it is. A dart of every kind is drawn
 * so, from its {@link Dart.Kind}'s sheet, face and size, but Hyōrinmaru's dragon ({@link IceDragonRenderer}).
 */
public final class DartRenderer extends EntityRenderer<Dart> {
    /** How many darts have been drawn since the game started, for the smoke test. */
    private static int drawn;

    public DartRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** How many darts have been drawn since the game started: the smoke test reads it to see one drawn. */
    public static int drawnFrames() {
        return drawn;
    }

    @Override
    public void render(Dart dart, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Dart.Kind kind = dart.kind();
        poseStack.pushPose();
        // Turned as vanilla turns a projectile by its motion, so local +z points along its flight.
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, dart.yRotO, dart.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, dart.xRotO, dart.getXRot())));
        if (kind == Dart.Kind.ICE_DRAGON) {
            IceDragonRenderer.draw(dart, partialTick, poseStack, buffer, packedLight);
            poseStack.popPose();
            return;
        }
        // A drop, as wide as it is long, has one face tipped, so that whom it comes straight at sees it.
        poseStack.mulPose(Axis.XP.rotationDegrees(kind.across() == kind.along() ? 45.0F : 0.0F));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(kind.texture()));
        for (int face = 0; face < 2; face++) {
            float x = face == 0 ? kind.halfWidth() : 0.0F, y = face == 0 ? 0.0F : kind.halfWidth();
            vertex(consumer, pose, -x, -y, kind.halfLength(), kind.u0(), kind.v0(), packedLight);
            vertex(consumer, pose, x, y, kind.halfLength(), kind.u1(), kind.v0(), packedLight);
            vertex(consumer, pose, x, y, -kind.halfLength(), kind.u1(), kind.v1(), packedLight);
            vertex(consumer, pose, -x, -y, -kind.halfLength(), kind.u0(), kind.v1(), packedLight);
        }
        poseStack.popPose();
        drawn++;
        super.render(dart, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** One corner, its normal pointing up, where the world's two lights both fall, so both faces are lit alike. */
    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u,
                               float v, int light) {
        consumer.addVertex(pose, x, y, z)
                .setColor(-1)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(Dart dart) {
        return dart.kind().texture();
    }
}
