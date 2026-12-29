package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.BruteHollow;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Brute Hollow: a wall of a body on short legs, its horned head sunk between its shoulders, and arms as thick as its
 * legs that hang to the ground and end in great fists. It leans into its stride on its knuckles, and heaves both arms up
 * over its head before it slams. A placeholder until the mod has real art.
 */
public final class BruteHollowModel extends HierarchicalModel<BruteHollow> {
    private static final float STRIDE = 0.5F;
    private static final float LEG_SWING = 0.9F;
    private static final float ARM_SWING = 0.5F;
    private static final float RAISED = -2.9F;
    /** How far the raised arms lean in to one another, and how far it rears back under them. */
    private static final float LEAN_IN = 0.25F;
    private static final float REAR = -0.18F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BruteHollowModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    /** The mesh on a 128 by 64 texture, standing at y = 24; 34 pixels to the crown, drawn a quarter bigger. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-10.0F, -20.0F, -6.0F, 20.0F, 20.0F, 12.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
        // The head's front, (73, 9) to (83, 19) on the texture, is where the mask is drawn.
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-5.0F, -7.0F, -6.0F, 10.0F, 10.0F, 9.0F), PartPose.offset(0.0F, -18.0F, -6.0F));
        head.addOrReplaceChild("right_horn", CubeListBuilder.create().texOffs(102, 0)
                        .addBox(-1.5F, -8.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(-4.5F, -5.0F, -2.0F, 0.3F, 0.0F, -0.7F));
        head.addOrReplaceChild("left_horn", CubeListBuilder.create().texOffs(102, 0).mirror()
                        .addBox(-1.5F, -8.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(4.5F, -5.0F, -2.0F, 0.3F, 0.0F, 0.7F));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-7.0F, -3.0F, -4.0F, 8.0F, 24.0F, 8.0F)
                .texOffs(62, 32).addBox(-8.0F, 18.0F, -5.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(-11.0F, -17.0F, -1.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(0, 32).addBox(-1.0F, -3.0F, -4.0F, 8.0F, 24.0F, 8.0F)
                .texOffs(62, 32).addBox(-2.0F, 18.0F, -5.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(11.0F, -17.0F, -1.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(32, 32)
                .addBox(-3.5F, 0.0F, -4.0F, 7.0F, 10.0F, 8.0F), PartPose.offset(-5.5F, 14.0F, 1.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32, 32).mirror()
                .addBox(-3.5F, 0.0F, -4.0F, 7.0F, 10.0F, 8.0F), PartPose.offset(5.5F, 14.0F, 1.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BruteHollow brute, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
        float stride = Mth.cos(limbSwing * STRIDE) * limbSwingAmount;
        rightLeg.xRot = stride * LEG_SWING;
        leftLeg.xRot = -stride * LEG_SWING;
        float up = brute.armsUp(ageInTicks - brute.tickCount);
        float blow = Mth.sin(attackTime * Mth.PI) * 1.4F;
        float breath = Mth.sin(ageInTicks * 0.06F) * 0.03F;
        body.xRot = up * REAR;
        rightArm.xRot = Mth.lerp(up, -stride * ARM_SWING - blow, RAISED);
        leftArm.xRot = Mth.lerp(up, stride * ARM_SWING - blow, RAISED);
        rightArm.zRot = 0.08F + breath + up * LEAN_IN;
        leftArm.zRot = -rightArm.zRot;
    }
}
