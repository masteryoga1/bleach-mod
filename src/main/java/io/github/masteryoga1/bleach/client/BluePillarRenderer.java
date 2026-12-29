package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.BluePillar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A pillar of blue flame: a Cero's beam stood on end, deep blue about a pale heart, running upwards and flickering. */
public final class BluePillarRenderer extends EntityRenderer<BluePillar> {
    private static final RenderType TYPE = RenderType.entityTranslucentEmissive(CeroBeamRenderer.BEAM_TEXTURE);
    private static final int OUTER = 0x1E5AFF, MIDDLE = 0x4FA8FF, CORE = 0xE4F6FF;
    /** Bazz-B's, the same way in. */
    private static final int RED_OUTER = 0xD8260C, RED_MIDDLE = 0xFF7A1E, RED_CORE = 0xFFF0B8;
    /** How many have been drawn, for the smoke test. */
    static int drawn;

    public BluePillarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BluePillar pillar, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        float half = pillar.halfWidth(partialTick);
        if (half > 0.0F) {
            float time = pillar.age() + partialTick, flicker = 1.0F + 0.06F * Mth.sin(time * 1.7F);
            float length = BluePillar.HEIGHT * Mth.clamp(time / BluePillar.RISE_TICKS, 0.0F, 1.0F);
            PoseStack.Pose pose = poseStack.last();
            VertexConsumer consumer = buffer.getBuffer(TYPE);
            CeroBeamRenderer.tube(consumer, pose, pose, length, half * flicker, time * 0.09F, pillar.red() ? RED_OUTER : OUTER, 0.4F);
            CeroBeamRenderer.tube(consumer, pose, pose, length, half * 0.7F, time * 0.13F, pillar.red() ? RED_MIDDLE : MIDDLE, 0.5F);
            CeroBeamRenderer.tube(consumer, pose, pose, length, half * 0.35F * flicker, time * 0.17F, pillar.red() ? RED_CORE : CORE, 0.8F);
            drawn++;
        }
        super.render(pillar, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BluePillar pillar) {
        return CeroBeamRenderer.BEAM_TEXTURE;
    }
}
