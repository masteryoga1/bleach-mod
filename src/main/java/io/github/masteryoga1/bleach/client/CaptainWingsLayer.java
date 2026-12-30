package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.Captain;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** The wings and tail of ice on Hitsugaya's back once he is in his Bankai in a fight, the same as a player's ({@link IceWingsLayer}). */
final class CaptainWingsLayer extends RenderLayer<Captain, CaptainModel> {
    CaptainWingsLayer(RenderLayerParent<Captain, CaptainModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Captain captain, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (captain.person() == Captain.Person.HITSUGAYA && captain.released() && !captain.isInvisible()) {
            IceWingsLayer.draw(poseStack, buffer, packedLight, getParentModel().body, 0.0F, limbSwingAmount, ageInTicks);
        }
    }
}
