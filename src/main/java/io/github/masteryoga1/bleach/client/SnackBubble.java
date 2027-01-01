package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** What a little spirit or a beast would love to eat, in a bubble over its head that faces the eye. */
final class SnackBubble {
    private static final ResourceLocation PAPER = BleachMod.id("textures/entity/pet/bubble.png");
    /** How near the eye must be for it to be drawn. */
    private static final double RANGE = 24.0;

    private SnackBubble() {
    }

    static void draw(EntityRenderDispatcher dispatcher, ItemRenderer items, Entity thinker, Item snack, double high, float size, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        if (dispatcher.distanceToSqr(thinker) >= RANGE * RANGE) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0, high + Mth.sin((thinker.tickCount + partialTick) * 0.1F) * 0.03, 0.0);
        poseStack.mulPose(dispatcher.cameraOrientation());
        poseStack.scale(size, size, size);
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer paper = buffer.getBuffer(RenderType.entityCutoutNoCull(PAPER));
        corner(paper, pose, -0.34F, -0.36F, 0.0F, 1.0F);
        corner(paper, pose, 0.34F, -0.36F, 1.0F, 1.0F);
        corner(paper, pose, 0.34F, 0.32F, 1.0F, 0.0F);
        corner(paper, pose, -0.34F, 0.32F, 0.0F, 0.0F);
        poseStack.translate(0.0F, 0.06F, 0.02F);
        poseStack.scale(0.36F, 0.36F, 0.02F);
        items.renderStatic(new ItemStack(snack), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffer, thinker.level(), 0);
        poseStack.popPose();
    }

    private static void corner(VertexConsumer paper, PoseStack.Pose pose, float x, float y, float u, float v) {
        paper.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
