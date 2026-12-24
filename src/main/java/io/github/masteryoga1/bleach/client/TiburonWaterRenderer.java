package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Harribel's water where it lies: one flat, clear blue sheet, 3 blocks across and paler at its edge, as bright by night as
 * by day. This kind of draw leaves no depth behind it, so a pool never flickers with another over it, nor hides it.
 */
public final class TiburonWaterRenderer extends EntityRenderer<TiburonWater> {
    private static final ResourceLocation SHEET = BleachMod.id("textures/entity/tiburon_water.png");
    /** The id of the water last drawn, or -1, for the smoke test. */
    static int lastDrawn = -1;

    public TiburonWaterRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TiburonWater water, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        VertexConsumer sheet = buffer.getBuffer(RenderType.entityTranslucentEmissive(SHEET));
        for (int corner = 0; corner < 4; corner++) {
            int u = corner / 2, v = (corner + 1) / 2 % 2;
            sheet.addVertex(poseStack.last(), u * 3.0F - 1.5F, 0.0F, v * 3.0F - 1.5F).setColor(-1).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(poseStack.last(), 0.0F, 1.0F, 0.0F);
        }
        lastDrawn = water.getId();
    }

    @Override
    public ResourceLocation getTextureLocation(TiburonWater water) {
        return SHEET;
    }
}
