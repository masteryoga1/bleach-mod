package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Invader;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** An {@link Invader}: a picture of light, as flat as the screen it is from, a few layers deep, in its row's colour. */
public final class InvaderRenderer extends EntityRenderer<Invader> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/invader.png");
    private static final int[] COLOURS = {0xFF5CF29A, 0xFF54C8F0, 0xFFF06AD0};
    private static final int LAYERS = 5;
    private static final float HALF = 0.65F, DEEP = 0.05F;

    public InvaderRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4F;
    }

    /** It has two frames, arms up and arms down, as it steps. */
    @Override
    public void render(Invader invader, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float left = invader.tickCount / 8 % 2 == 0 ? 0.0F : 0.5F;
        int colour = COLOURS[Math.floorMod(invader.row(), COLOURS.length)];
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.translate(0.0F, 0.45F, 0.0F);
        PoseStack.Pose pose = poseStack.last();
        for (int layer = 0; layer < LAYERS; layer++) {
            float z = (layer - LAYERS / 2) * DEEP;
            corner(consumer, pose, -HALF, -HALF, z, left, 1.0F, colour);
            corner(consumer, pose, HALF, -HALF, z, left + 0.5F, 1.0F, colour);
            corner(consumer, pose, HALF, HALF, z, left + 0.5F, 0.0F, colour);
            corner(consumer, pose, -HALF, HALF, z, left, 0.0F, colour);
        }
        poseStack.popPose();
        super.render(invader, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int colour) {
        consumer.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(Invader invader) {
        return TEXTURE;
    }
}
