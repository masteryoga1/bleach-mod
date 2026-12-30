package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** The armour of a Complete Fullbring that Ginjō has taken, on him ({@link XcutionMember#clad}): the same its owner wears ({@link CompleteFullbringLayer}). */
final class TakenFullbringLayer extends RenderLayer<XcutionMember, XcutionModel> {
    private final CompleteFullbringModel<XcutionMember> model;

    TakenFullbringLayer(RenderLayerParent<XcutionMember, XcutionModel> parent, EntityModelSet models) {
        super(parent);
        model = new CompleteFullbringModel<>(models.bakeLayer(BleachModelLayers.COMPLETE_FULLBRING));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, XcutionMember member, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!member.clad() || member.isInvisible()) {
            return;
        }
        getParentModel().copyPropertiesTo(model);
        model.ready(FullbringKind.WEAPON, member.getMainArm(), false, ageInTicks);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(CompleteFullbringLayer.BONE)), light,
                LivingEntityRenderer.getOverlayCoords(member, 0.0F));
        CompleteFullbringLayer.glow(model, poseStack, buffer, ageInTicks);
    }
}
