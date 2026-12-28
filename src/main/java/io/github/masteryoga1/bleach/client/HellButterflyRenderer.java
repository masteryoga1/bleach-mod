package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellButterfly;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A Hell Butterfly, turned the way it flies. The unaware never see it, as with every spirit (see
 * {@code EntityRenderDispatcherMixin}).
 */
public final class HellButterflyRenderer extends EntityRenderer<HellButterfly> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/hell_butterfly.png");
    /** Its size: about half a block from wing tip to wing tip. */
    private static final float SCALE = 0.75F;
    /** How far each one's wings beat ahead of the last's, in ticks, so that no two keep time. */
    private static final float PHASE = 2.3F;

    private final HellButterflyModel model;

    public HellButterflyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HellButterflyModel(context.bakeLayer(BleachModelLayers.HELL_BUTTERFLY));
    }

    /** As a mob's model is drawn: turned to its yaw, flipped upright, and stood on its feet. */
    @Override
    public void render(HellButterfly butterfly, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, butterfly.yRotO, butterfly.getYRot())));
        poseStack.scale(-SCALE, -SCALE, SCALE);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        model.setupAnim(butterfly, 0.0F, 0.0F, butterfly.tickCount + partialTick + butterfly.getId() * PHASE, 0.0F, 0.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(model.renderType(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(butterfly, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(HellButterfly butterfly) {
        return TEXTURE;
    }
}
