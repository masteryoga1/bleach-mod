package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Togabito;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A sinner of Hell: a person's shape, bent, with an iron collar, a mask, a hood and a ragged cloak, and lengths of chain
 * at the wrists and down the back. A brute goes without the cloak.
 */
public final class TogabitoModel extends HumanoidModel<Togabito> {
    private final ModelPart cloak, tail, rightChain, leftChain;

    public TogabitoModel(ModelPart root) {
        super(root);
        cloak = body.getChild("cloak");
        tail = body.getChild("tail");
        rightChain = rightArm.getChild("chain");
        leftChain = leftArm.getChild("chain");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild("mask", CubeListBuilder.create().texOffs(28, 64)
                .addBox(-4.0F, -8.0F, -4.9F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.15F)), PartPose.ZERO);
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 64)
                .addBox(-4.5F, -1.0F, -2.5F, 9.0F, 2.0F, 5.0F, new CubeDeformation(0.35F)), PartPose.ZERO);
        body.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(0, 73)
                .addBox(-5.0F, 0.3F, -3.0F, 10.0F, 16.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(52, 64)
                .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 22.0F, 1.0F, new CubeDeformation(0.4F, 0.0F, 0.4F)),
                PartPose.offset(0.0F, 1.0F, 3.4F));
        for (String arm : new String[] {"right_arm", "left_arm"}) {
            root.getChild(arm).addOrReplaceChild("chain", CubeListBuilder.create().texOffs(48, 64)
                    .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.4F, 0.0F, 0.4F)),
                    PartPose.offset(arm.startsWith("right") ? -1.0F : 1.0F, 9.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 96);
    }

    @Override
    public void setupAnim(Togabito sinner, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        super.setupAnim(sinner, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        Togabito.Kind kind = sinner.kind();
        cloak.visible = kind != Togabito.Kind.BRUTE;
        // A wretch reaches out before it, its fingers never still.
        if (kind == Togabito.Kind.WRETCH && attackTime <= 0.0F) {
            rightArm.xRot = rightArm.xRot * 0.5F - 0.7F + Mth.cos(ageInTicks * 0.21F) * 0.08F;
            leftArm.xRot = leftArm.xRot * 0.5F - 0.7F + Mth.sin(ageInTicks * 0.19F) * 0.08F;
        }
        if (sinner.winds()) {
            float shake = Mth.sin(ageInTicks * 1.3F) * 0.05F;
            rightArm.xRot = -2.7F + shake;
            rightArm.zRot = kind == Togabito.Kind.BRUTE ? 0.25F : -0.5F;
            if (kind == Togabito.Kind.BRUTE) {
                leftArm.xRot = -2.7F - shake;
                leftArm.zRot = -0.25F;
            }
        } else if (sinner.lash() != null) {
            rightArm.xRot = -1.5F;
            rightArm.zRot = 0.0F;
        }
        // The chains hang straight down, however the arms and the back are held.
        rightChain.xRot = -rightArm.xRot + Mth.sin(ageInTicks * 0.11F) * 0.1F;
        rightChain.visible = sinner.lash() == null;
        leftChain.xRot = -leftArm.xRot + Mth.cos(ageInTicks * 0.13F) * 0.1F;
        tail.xRot = 0.12F + limbSwingAmount * 0.5F;
        hat.copyFrom(head);
    }
}
