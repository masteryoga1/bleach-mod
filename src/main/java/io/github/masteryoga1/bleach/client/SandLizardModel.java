package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.SandLizard;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Sand Lizard Hollow: a flat little body on four splayed legs, a masked head, and a long tail that whips from side to
 * side as it runs. Buried, only its back and the top of its mask are out of the sand. A placeholder until the mod has real
 * art.
 */
public final class SandLizardModel extends HierarchicalModel<SandLizard> {
    private static final float LEG_DROP = 0.6F;
    private static final float STRIDE = 1.6F;
    private static final float STEP = 0.7F;
    private static final float WHIP = 0.5F;
    /** How far it sinks into the sand, in pixels. */
    private static final float DEPTH = 2.6F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart rightFront;
    private final ModelPart leftFront;
    private final ModelPart rightBack;
    private final ModelPart leftBack;

    public SandLizardModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.tailTip = tail.getChild("tip");
        this.rightFront = root.getChild("right_front_leg");
        this.leftFront = root.getChild("left_front_leg");
        this.rightBack = root.getChild("right_back_leg");
        this.leftBack = root.getChild("left_back_leg");
    }

    /** The mesh on a 32 by 32 texture, standing at y = 24. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.0F, -1.0F, -3.5F, 4.0F, 2.0F, 7.0F), PartPose.offset(0.0F, 21.7F, 0.0F));
        // The head's front, (4, 13) to (7, 15) on the texture, is where the mask is drawn.
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 9)
                .addBox(-1.5F, -1.2F, -4.0F, 3.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 21.5F, -3.2F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 15)
                .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 21.7F, 3.2F));
        tail.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(14, 15)
                .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.3F, 4.7F));
        for (boolean front : new boolean[] {true, false}) {
            float z = front ? -2.5F : 2.5F;
            String end = front ? "_front_leg" : "_back_leg";
            root.addOrReplaceChild("right" + end, CubeListBuilder.create().texOffs(22, 0)
                            .addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(-1.8F, 22.2F, z, 0.0F, 0.0F, -LEG_DROP));
            root.addOrReplaceChild("left" + end, CubeListBuilder.create().texOffs(22, 0).mirror()
                            .addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(1.8F, 22.2F, z, 0.0F, 0.0F, LEG_DROP));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SandLizard lizard, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        root.y += DEPTH * lizard.sunk(ageInTicks - lizard.tickCount);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        float swing = Mth.cos(limbSwing * STRIDE) * STEP * limbSwingAmount;
        rightFront.yRot = swing;
        leftBack.yRot = swing;
        leftFront.yRot = swing;
        rightBack.yRot = swing;
        float whip = Mth.sin(limbSwing * STRIDE) * WHIP * limbSwingAmount + Mth.sin(ageInTicks * 0.1F) * 0.12F;
        tail.yRot = whip;
        tailTip.yRot = whip * 1.3F;
    }
}
