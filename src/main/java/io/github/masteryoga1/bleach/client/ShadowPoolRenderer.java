package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A pool of shadow: two sheets of it just over the ground, turning against each other, as dark in any light. */
public final class ShadowPoolRenderer extends EntityRenderer<ShadowPool> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/shadow_pool.png");
    /** How many times one was drawn, for the smoke test. */
    static int drawn;

    public ShadowPoolRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ShadowPool pool, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float radius = pool.radius(partialTick);
        if (radius > 0.0F) {
            float turn = (pool.age() % 3600 + partialTick) * 1.2F;
            sheet(poseStack, buffer, 0.05F, radius * 1.1F, turn);
            sheet(poseStack, buffer, 0.08F, radius * 0.85F, -turn * 1.7F);
            drawn++;
        }
        super.render(pool, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void sheet(PoseStack poseStack, MultiBufferSource buffer, float up, float half, float turn) {
        poseStack.pushPose();
        poseStack.translate(0.0F, up, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        corner(consumer, pose, -half, half, 0.0F, 1.0F);
        corner(consumer, pose, half, half, 1.0F, 1.0F);
        corner(consumer, pose, half, -half, 1.0F, 0.0F);
        corner(consumer, pose, -half, -half, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, float x, float z, float u, float v) {
        consumer.addVertex(pose, x, 0.0F, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowPool pool) {
        return TEXTURE;
    }
}
