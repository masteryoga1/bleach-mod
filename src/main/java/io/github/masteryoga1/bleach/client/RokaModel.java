package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Roka;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Roka: black hair to her shoulders, half a skull over the right of her face, a long ribbed dress closed up to her chin, and
 * black boots. Her hands hang folded before her, and draw at a thread, one after the other, while she mends.
 */
public final class RokaModel extends HierarchicalModel<Roka> {
    private final ModelPart root, head, hair, rightArm, leftArm, skirt;

    public RokaModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        hair = head.getChild("hair");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        skirt = root.getChild("skirt");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F))
                .texOffs(88, 0).addBox(-5.0F, -8.2F, -5.0F, 5.0F, 8.0F, 1.0F)
                .texOffs(100, 0).addBox(-5.0F, -8.2F, -4.0F, 1.0F, 6.0F, 5.0F), PartPose.ZERO);
        head.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 7.0F, 2.0F),
                PartPose.offset(0.0F, -4.0F, 2.8F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                .texOffs(64, 12).addBox(-2.5F, -1.5F, -2.5F, 5.0F, 2.0F, 5.0F), PartPose.ZERO);
        root.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5F, 0.0F, -2.5F, 9.0F, 9.0F, 5.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            root.addOrReplaceChild(left ? "left_arm" : "right_arm", CubeListBuilder.create().mirror(left)
                    .texOffs(40, 16).addBox(side * 0.5F - 1.5F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F), PartPose.offset(side * 5.0F, 2.0F, 0.0F));
            root.addOrReplaceChild(left ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(left)
                    .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(side * 1.9F, 12.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Roka her, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.setRotation(headPitch * Mth.DEG_TO_RAD, headYaw * Mth.DEG_TO_RAD, 0.0F);
        hair.xRot = Math.max(0.0F, 0.04F - head.xRot * 0.8F);
        if (her.mends()) {
            float draws = Mth.sin(age * 0.25F) * 0.3F;
            rightArm.setRotation(-1.25F + draws, -0.35F, 0.0F);
            leftArm.setRotation(-1.25F - draws, 0.35F, 0.0F);
        } else {
            float breath = Mth.cos(age * 0.07F) * 0.015F;
            rightArm.setRotation(-0.55F + breath, -0.45F, 0.0F);
            leftArm.setRotation(-0.55F + breath, 0.45F, 0.0F);
        }
        skirt.zRot = Mth.sin(age * 0.05F) * 0.008F;
    }
}
