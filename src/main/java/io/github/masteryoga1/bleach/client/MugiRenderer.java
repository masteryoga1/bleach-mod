package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.Mugi;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Little Mugi on its cloud, which float up and down, and are never quite in the dark. */
public final class MugiRenderer extends MobRenderer<Mugi, MugiModel> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/story/mugi.png"), CLOUD = BleachMod.id("textures/entity/story/cloud.png");
    private static final float SIZE = 1.25F;
    private static final int LEAST_LIGHT = 9;

    public MugiRenderer(EntityRendererProvider.Context context) {
        super(context, new MugiModel(context.bakeLayer(BleachModelLayers.MUGI)), 0.35F);
        addLayer(new Cloud(this, context.bakeLayer(BleachModelLayers.MUGI_CLOUD)));
    }

    /** Not while it flies through the one who looks, who would see nothing else. */
    @Override
    public boolean shouldRender(Mugi mugi, Frustum view, double x, double y, double z) {
        return !mugi.getBoundingBox().inflate(0.5).contains(x, y, z) && super.shouldRender(mugi, view, x, y, z);
    }

    @Override
    protected void scale(Mugi mugi, PoseStack pose, float partialTick) {
        pose.scale(SIZE, SIZE, SIZE);
        pose.translate(0.0F, -0.05F + 0.04F * Mth.sin((mugi.tickCount + partialTick) * 0.09F), 0.0F);
    }

    @Override
    protected int getBlockLightLevel(Mugi mugi, BlockPos at) {
        return Math.max(LEAST_LIGHT, super.getBlockLightLevel(mugi, at));
    }

    @Override
    public ResourceLocation getTextureLocation(Mugi mugi) {
        return SKIN;
    }

    private static final class Cloud extends RenderLayer<Mugi, MugiModel> {
        private final ModelPart cloud;

        private Cloud(RenderLayerParent<Mugi, MugiModel> parent, ModelPart cloud) {
            super(parent);
            this.cloud = cloud;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Mugi mugi, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
            if (mugi.isInvisible()) {
                return;
            }
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(CLOUD));
            int puff = 0;
            for (ModelPart part : cloud.getAllParts().skip(1).toList()) {
                float swell = 1.0F + 0.05F * Mth.sin(ageInTicks * 0.08F + puff++ * 1.7F);
                part.xScale = swell;
                part.yScale = swell;
                part.zScale = swell;
            }
            cloud.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        }
    }
}
