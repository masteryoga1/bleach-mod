package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.SealEngine;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The Sealing Engine in vanilla's blocks, no art of its own: a foot of polished deepslate, a body of its tiles and a
 * beacon's core on top, lit, or unlit obsidian once it is dark. The unaware never see it, as with every spirit (see
 * {@code EntityRenderDispatcherMixin}).
 */
public final class SealEngineRenderer extends EntityRenderer<SealEngine> {
    private static int lastDrawn = -1;
    private final BlockRenderDispatcher blocks;

    public SealEngineRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        shadowRadius = 0.7F;
    }

    @Override
    public void render(SealEngine engine, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        int overlay = LivingEntityRenderer.getOverlayCoords(engine, 0.0F);
        draw(Blocks.POLISHED_DEEPSLATE, 1.3F, 0.4F, 0.0F, poseStack, buffer, packedLight, overlay);
        draw(Blocks.DEEPSLATE_TILES, 0.9F, 1.1F, 0.4F, poseStack, buffer, packedLight, overlay);
        boolean dark = engine.isDark();
        draw(dark ? Blocks.OBSIDIAN : Blocks.BEACON, 0.9F, 0.9F, 1.5F, poseStack, buffer,
                dark ? packedLight : LightTexture.FULL_BRIGHT, overlay);
        super.render(engine, entityYaw, partialTick, poseStack, buffer, packedLight);
        lastDrawn = engine.getId();
    }

    /** The id of the engine last drawn, or -1: the smoke test reads it. */
    static int lastDrawn() {
        return lastDrawn;
    }

    /** One block of it, this wide and tall and with its foot this far up. */
    private void draw(Block block, float width, float height, float up, PoseStack poseStack, MultiBufferSource buffer,
                      int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(-width / 2.0F, up, -width / 2.0F);
        poseStack.scale(width, height, width);
        blocks.renderSingleBlock(block.defaultBlockState(), poseStack, buffer, light, overlay);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SealEngine engine) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
