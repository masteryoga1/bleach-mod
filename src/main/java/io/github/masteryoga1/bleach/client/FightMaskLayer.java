package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** The mask one of the Visored wears in a fight, of its own shape: the same as a player's of that shape ({@link SoulLayer}). */
final class FightMaskLayer extends RenderLayer<VisoredMember, VisoredModel> {
    /** How much larger than a player's it is, to go over their hair. */
    private static final float LARGER = 1.12F;

    private final VisoredMaskModel mask;

    FightMaskLayer(RenderLayerParent<VisoredMember, VisoredModel> parent, EntityModelSet models) {
        super(parent);
        mask = new VisoredMaskModel(models.bakeLayer(BleachModelLayers.VISORED_MASK));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, VisoredMember member, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!member.masked() || member.isInvisible()) {
            return;
        }
        poseStack.pushPose();
        getParentModel().getHead().translateAndRotate(poseStack);
        poseStack.scale(LARGER, LARGER, LARGER);
        mask.setup(member.person().mask(), false);
        mask.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(SoulLayer.visoredMask(member.person().mask()))), light,
                LivingEntityRenderer.getOverlayCoords(member, 0.0F), -1);
        poseStack.popPose();
    }
}
