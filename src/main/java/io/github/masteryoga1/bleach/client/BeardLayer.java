package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Yamamoto's long beard, from his mouth down over his chest: a skin has it on his face alone, as the Shihakushō lies over
 * the rest. It hangs before his haori, whose front is 3.05 out from the middle of him, however he turns or nods.
 */
final class BeardLayer extends RenderLayer<DivisionOfficer, PlayerModel<DivisionOfficer>> {
    static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/yamamoto_beard.png");
    /** How far his chin is out from his neck, on which his head nods. */
    private static final float CHIN = 4.0F;
    /** The furthest it turns to either side, in radians; how far its back hangs before his middle, and half its breadth. */
    private static final float MOST_TURN = 0.3F, BACK = 3.4F, HALF = 3.0F;

    private final ModelPart beard;

    BeardLayer(RenderLayerParent<DivisionOfficer, PlayerModel<DivisionOfficer>> parent, EntityModelSet models) {
        super(parent);
        beard = models.bakeLayer(BleachModelLayers.YAMAMOTO_BEARD);
    }

    /** The mesh, from the neck: three flat locks, each narrower than the one above, the first over the mouth and chin. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("beard", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -2.0F, -4.4F, 6.0F, 4.0F, 1.0F)
                .texOffs(0, 5).addBox(-2.0F, 2.0F, -4.4F, 4.0F, 4.0F, 1.0F)
                .texOffs(0, 10).addBox(-1.0F, 6.0F, -4.4F, 2.0F, 3.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    /**
     * It rises and falls with his chin but hangs straight, and turns half as far as his head, a little way at most, or it
     * would swing off him. As it turns it is set forward, so that neither side of it swings back into the haori.
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, DivisionOfficer officer,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
                       float headPitch) {
        if (officer.person() != DivisionOfficer.Person.YAMAMOTO || officer.isInvisible()) {
            return;
        }
        ModelPart head = getParentModel().head;
        beard.y = head.y + CHIN * Mth.sin(head.xRot);
        beard.yRot = Mth.clamp(head.yRot / 2.0F, -MOST_TURN, MOST_TURN);
        beard.z = BACK * (Mth.cos(beard.yRot) - 1.0F) - HALF * Mth.sin(Math.abs(beard.yRot));
        beard.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY);
    }
}
