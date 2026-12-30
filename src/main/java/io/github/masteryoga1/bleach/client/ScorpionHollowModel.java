package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ScorpionHollow;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Scorpion Hollow: a low plated body on six legs, two pincers held out before its mask, and a tail of three joints
 * that curls over its back to a hooked sting, which whips forward as it strikes. Buried, it sinks until only the sting
 * stands out of the sand. A placeholder until the mod has real art.
 */
public final class ScorpionHollowModel extends HierarchicalModel<ScorpionHollow> {
    private static final String[] LEGS = {"front", "middle", "back"};
    private static final float[] LEG_TURN = {0.55F, 0.0F, -0.55F};
    private static final float LEG_DROP = 0.75F;
    private static final float STRIDE = 1.1F;
    private static final float STEP = 0.35F;
    private static final float LIFT = 0.25F;
    /** How each joint of the tail bends on from the one before, at rest. */
    private static final float[] CURL = {0.7F, 0.85F, 0.8F, 0.75F};
    private static final float WHIP = 0.55F;
    private static final float PINCER_TURN = 0.45F;
    /** How far it sinks into the sand, in pixels. */
    private static final float DEPTH = 19.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart[] rightLegs = new ModelPart[3];
    private final ModelPart[] leftLegs = new ModelPart[3];
    private final ModelPart[] tail = new ModelPart[4];
    private final ModelPart rightPincer;
    private final ModelPart leftPincer;

    public ScorpionHollowModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        for (int i = 0; i < 3; i++) {
            rightLegs[i] = root.getChild("right_" + LEGS[i] + "_leg");
            leftLegs[i] = root.getChild("left_" + LEGS[i] + "_leg");
        }
        ModelPart joint = root.getChild("body");
        for (int i = 0; i < 4; i++) {
            joint = joint.getChild("tail_" + i);
            tail[i] = joint;
        }
        this.rightPincer = root.getChild("right_pincer");
        this.leftPincer = root.getChild("left_pincer");
    }

    /** The mesh on a 128 by 64 texture, standing at y = 24. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5.0F, -2.5F, -6.0F, 10.0F, 5.0F, 14.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        // The head's front, (52, 4) to (60, 9) on the texture, is where the mask is drawn.
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(48, 0)
                .addBox(-4.0F, -3.0F, -4.0F, 8.0F, 5.0F, 4.0F), PartPose.offset(0.0F, 16.0F, -5.5F));
        PartDefinition joint = body.addOrReplaceChild("tail_0", CubeListBuilder.create().texOffs(0, 19)
                .addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -0.5F, 7.0F, CURL[0], 0.0F, 0.0F));
        joint = joint.addOrReplaceChild("tail_1", CubeListBuilder.create().texOffs(24, 19)
                .addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, CURL[1], 0.0F, 0.0F));
        joint = joint.addOrReplaceChild("tail_2", CubeListBuilder.create().texOffs(24, 19)
                .addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, CURL[2], 0.0F, 0.0F));
        joint.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(44, 19).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(58, 19).addBox(-0.5F, -1.0F, 4.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, CURL[3], 0.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            float z = -4.0F + i * 5.0F;
            root.addOrReplaceChild("right_" + LEGS[i] + "_leg", CubeListBuilder.create().texOffs(0, 40)
                            .addBox(-9.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(-4.5F, 17.0F, z, 0.0F, -LEG_TURN[i], -LEG_DROP));
            root.addOrReplaceChild("left_" + LEGS[i] + "_leg", CubeListBuilder.create().texOffs(0, 40).mirror()
                            .addBox(0.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(4.5F, 17.0F, z, 0.0F, LEG_TURN[i], LEG_DROP));
        }
        pincer(root, "right_pincer", -1.0F);
        pincer(root, "left_pincer", 1.0F);
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void pincer(PartDefinition root, String name, float side) {
        CubeListBuilder arm = CubeListBuilder.create().texOffs(0, 30), claw = CubeListBuilder.create().texOffs(20, 30);
        if (side > 0.0F) {
            arm.mirror();
            claw.mirror();
        }
        PartDefinition upper = root.addOrReplaceChild(name, arm.addBox(-1.5F, -1.5F, -7.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(side * 4.5F, 17.5F, -5.0F, 0.0F, -side * PINCER_TURN * 1.6F, 0.0F));
        upper.addOrReplaceChild("claw", claw.addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 6.0F)
                        .texOffs(42, 30).addBox(-2.5F, -1.0F, -10.0F, 2.0F, 2.0F, 4.0F)
                        .texOffs(42, 30).addBox(0.5F, -1.0F, -10.0F, 2.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -6.5F, 0.0F, side * PINCER_TURN * 2.2F, 0.0F));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ScorpionHollow scorpion, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float sunk = scorpion.sunk(ageInTicks - scorpion.tickCount);
        root.y += DEPTH * sunk;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        for (int i = 0; i < 3; i++) {
            // Each leg steps opposite the one across and the one behind it.
            float phase = limbSwing * STRIDE + i * Mth.PI;
            float swing = Mth.cos(phase) * STEP * limbSwingAmount, lift = Math.max(0.0F, Mth.sin(phase)) * LIFT * limbSwingAmount;
            rightLegs[i].yRot += swing;
            rightLegs[i].zRot += lift;
            leftLegs[i].yRot += swing;
            leftLegs[i].zRot -= Math.max(0.0F, -Mth.sin(phase)) * LIFT * limbSwingAmount;
        }
        float whip = Mth.sin(attackTime * Mth.PI) * WHIP;
        float sway = Mth.sin(ageInTicks * 0.08F) * 0.04F;
        for (ModelPart joint : tail) {
            joint.xRot += sway;
        }
        tail[0].xRot += whip;
        tail[1].xRot += whip * 0.6F;
        tail[2].xRot -= whip;
        tail[3].xRot -= whip;
        float snap = Mth.sin(ageInTicks * 0.15F) * 0.08F;
        rightPincer.yRot += snap;
        leftPincer.yRot -= snap;
    }
}
