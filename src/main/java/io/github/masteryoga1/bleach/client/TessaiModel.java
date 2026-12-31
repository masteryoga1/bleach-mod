package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Tessai;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Tessai Tsukabishi: a broad man with his hair in rows, their ends behind, a great moustache, glasses and a shop's apron. */
public final class TessaiModel extends PlayerModel<Tessai> {
    public TessaiModel(ModelPart root) {
        super(root, false);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.6F, -4.3F, 9.0F, 4.0F, 9.0F), PartPose.ZERO);
        head.addOrReplaceChild("ends", cubes().texOffs(64, 22).addBox(-3.5F, 0.0F, -0.5F, 7.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 4.3F, 0.16F, 0.0F, 0.0F));
        head.addOrReplaceChild("moustache", cubes().texOffs(64, 14).addBox(-3.5F, -2.9F, -4.9F, 7.0F, 2.0F, 1.0F)
                .texOffs(84, 14).addBox(-3.5F, -1.2F, -4.8F, 2.0F, 2.0F, 1.0F)
                .texOffs(84, 14).addBox(1.5F, -1.2F, -4.8F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("glasses", cubes().texOffs(64, 18).addBox(-4.0F, -4.9F, -4.6F, 8.0F, 2.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("chest", cubes().texOffs(64, 32).addBox(-5.0F, -0.2F, -3.0F, 10.0F, 12.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("apron", cubes().texOffs(0, 64).addBox(-4.5F, 0.0F, -0.5F, 9.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 11.4F, -2.7F, -0.06F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create();
    }

    /** He stands with his arms folded. */
    @Override
    public void setupAnim(Tessai him, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(him, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            arm.xRot = -0.95F;
            arm.yRot = arm == rightArm ? -0.75F : 0.75F;
            arm.zRot = 0.0F;
        }
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }
}
