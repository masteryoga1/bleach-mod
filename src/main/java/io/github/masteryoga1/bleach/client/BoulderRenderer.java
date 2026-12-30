package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Boulder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Draws a {@link Boulder} as three lumps of the ground it was torn from, one through the other, turning over as they fly. */
public final class BoulderRenderer extends EntityRenderer<Boulder> {
    /** Degrees it turns in a tick. */
    private static final float TURNS = 11.0F;
    private final BlockRenderDispatcher blocks;

    public BoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        shadowRadius = 0.9F;
    }

    @Override
    public void render(Boulder boulder, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float turned = Math.max(0.0F, boulder.tickCount + partialTick - Boulder.RISES) * TURNS;
        poseStack.pushPose();
        poseStack.scale(boulder.size(), boulder.size(), boulder.size());
        poseStack.mulPose(Axis.YP.rotationDegrees(boulder.getId() * 37.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(turned));
        for (int lump = 0; lump < 3; lump++) {
            float wide = 0.92F - lump * 0.08F;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(lump * 33.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(lump * 41.0F));
            poseStack.scale(wide, wide, wide);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(boulder.ground(), poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(boulder, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Boulder boulder) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
