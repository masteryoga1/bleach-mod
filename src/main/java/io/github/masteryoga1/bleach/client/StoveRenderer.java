package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.block.StoveBlock;
import io.github.masteryoga1.bleach.block.StoveBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

/** Draws the dish that is done, turning slowly over the stove's pot until somebody takes it. */
public final class StoveRenderer implements BlockEntityRenderer<StoveBlockEntity> {
    private final ItemRenderer items;

    public StoveRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(StoveBlockEntity stove, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (stove.phase() != StoveBlock.Phase.READY || stove.dish().isEmpty() || stove.getLevel() == null) {
            return;
        }
        float time = stove.getLevel().getGameTime() % 24_000L + partialTick;
        pose.pushPose();
        pose.translate(0.5F, 1.3F + 0.05F * Mth.sin(time * 0.1F), 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(time * 3.0F));
        pose.scale(1.1F, 1.1F, 1.1F);
        items.renderStatic(stove.dish(), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, overlay, pose, buffers, stove.getLevel(), 0);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(StoveBlockEntity stove) {
        return new AABB(stove.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }
}
