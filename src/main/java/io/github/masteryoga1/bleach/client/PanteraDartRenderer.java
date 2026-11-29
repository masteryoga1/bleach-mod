package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.PanteraDart;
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
 * blade's face ({@code GrimmjowModel}'s patch at 52, 12), lit as the world about it is.
 */
public final class PanteraDartRenderer extends EntityRenderer<PanteraDart> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/grimmjow_look.png");
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    /** The blade's face on the sheet: two texels across and seven along, from 53, 13, its top end leading. */
    private static final float U0 = 53.0F / 64.0F, U1 = 55.0F / 64.0F, V0 = 13.0F / 64.0F, V1 = 20.0F / 64.0F;
    /** Half its length and half its width, in blocks, as his look's blade box is long and wide. */
    private static final float HALF_LENGTH = 3.5F / 16.0F, HALF_WIDTH = 1.0F / 16.0F;
    /** How many darts have been drawn since the game started, for the smoke test. */
    private static int drawn;

    public PanteraDartRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** How many darts have been drawn since the game started: the smoke test reads it to see one drawn. */
    public static int drawnFrames() {
        return drawn;
    }

    @Override
    public void render(PanteraDart dart, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // Turned as vanilla turns a projectile by its motion, so local +z points along its flight.
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, dart.yRotO, dart.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, dart.xRotO, dart.getXRot())));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffer.getBuffer(TYPE);
        for (int face = 0; face < 2; face++) {
            float x = face == 0 ? HALF_WIDTH : 0.0F, y = face == 0 ? 0.0F : HALF_WIDTH;
            vertex(consumer, pose, -x, -y, HALF_LENGTH, U0, V0, packedLight);
            vertex(consumer, pose, x, y, HALF_LENGTH, U1, V0, packedLight);
            vertex(consumer, pose, x, y, -HALF_LENGTH, U1, V1, packedLight);
            vertex(consumer, pose, -x, -y, -HALF_LENGTH, U0, V1, packedLight);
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
    public ResourceLocation getTextureLocation(PanteraDart dart) {
        return TEXTURE;
    }
}
