package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.NelFriend;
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
 * The three who play Endless Tag, each a mesh of its own on the same six parts, so that all move alike: Nel, a child in a
 * torn hooded smock with the skull of her mask on her head like a cap; Pesche, long and thin, his head all beetle's mask;
 * and Dondochakka, a spotted barrel under a mask as wide as he is.
 */
public final class NelFriendModel extends HierarchicalModel<NelFriend> {
    /** What Pesche or Dondochakka fights with, in its right hand. */
    private static final String ARMS = "arms";

    private final ModelPart root, head, body, rightArm, leftArm, rightLeg, leftLeg;
    /** How far the hips are over the ground, which is how far one that sits comes down. */
    private final float hips;

    public NelFriendModel(ModelPart root) {
        super();
        this.root = root;
        head = root.getChild("head");
        body = root.getChild("body");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        hips = 24.0F - rightLeg.getInitialPose().y;
    }

    static LayerDefinition nel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -6.0F, -3.0F, 7.0F, 6.0F, 6.0F)
                .texOffs(0, 12).addBox(-4.0F, -6.5F, -3.5F, 8.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 13.5F, 0.0F));
        // The skull, whose teeth come down over her brow; a chip is out of its left side.
        head.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-3.5F, -3.6F, -4.2F, 7.0F, 4.0F, 7.0F)
                .texOffs(30, 11).addBox(-2.5F, 0.4F, -4.2F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.6F, 0.6F, -0.14F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 5.0F, 3.0F)
                .texOffs(16, 27).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 9.0F, 4.0F, new CubeDeformation(0.15F)), PartPose.offset(0.0F, 13.5F, 0.0F));
        body.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(36, 27).addBox(-3.0F, -0.6F, 0.0F, 6.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.3F, 0.0F, 0.0F));
        limbs(root, 3.5F, 14.0F, 2, 6, 1.5F, 19.0F, 2, 5, 0, 40);
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition pesche() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 8.0F, 7.0F)
                .texOffs(28, 0).addBox(-2.5F, -3.0F, -5.5F, 5.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -3.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", CubeListBuilder.create()
                    .texOffs(42, 0).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.2F, -7.6F, -1.5F, -0.7F, 0.0F, side * 0.3F));
            head.addOrReplaceChild(side < 0 ? "right_jaw" : "left_jaw", CubeListBuilder.create()
                    .texOffs(46, 0).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 2.4F, -0.8F, -5.0F, 0.2F, side * 0.3F, 0.0F));
        }
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 13.0F, 4.0F)
                .texOffs(22, 16).addBox(-4.0F, 10.5F, -2.5F, 8.0F, 3.0F, 5.0F), PartPose.offset(0.0F, -3.0F, 0.0F));
        for (int back = 0; back < 2; back++) {
            body.addOrReplaceChild(back == 0 ? "cloth" : "back_cloth", CubeListBuilder.create()
                    .texOffs(48, 16).addBox(-2.5F, 0.0F, -0.5F, 5.0F, 8.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, 13.0F, back == 0 ? -2.4F : 2.4F, back == 0 ? -0.08F : 0.08F, 0.0F, 0.0F));
        }
        limbs(root, 5.0F, -2.0F, 3, 13, 2.0F, 10.0F, 3, 14, 0, 34);
        root.getChild("right_arm").addOrReplaceChild(ARMS, CubeListBuilder.create()
                .texOffs(56, 28).addBox(-0.5F, -20.0F, -0.5F, 1.0F, 18.0F, 1.0F)
                .texOffs(48, 28).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, -1.0F, Mth.HALF_PI, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            root.getChild(side < 0 ? "right_arm" : "left_arm").addOrReplaceChild("guard", CubeListBuilder.create()
                    .texOffs(28, 5).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, side * 0.25F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition dondochakka() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -6.0F, 16.0F, 13.0F, 11.0F)
                .texOffs(54, 0).addBox(-7.0F, -6.0F, -8.0F, 14.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 1.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "right_ear" : "left_ear", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(54, 7).addBox(-1.0F, -5.0F, -1.5F, 2.0F, 8.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 8.6F, -7.0F, 0.0F, 0.0F, 0.0F, side * 0.35F));
        }
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-8.0F, 0.0F, -6.0F, 16.0F, 16.0F, 12.0F)
                .texOffs(56, 24).addBox(-7.0F, 3.0F, -7.5F, 14.0F, 11.0F, 2.0F), PartPose.offset(0.0F, 1.0F, 0.0F));
        limbs(root, 10.0F, 3.0F, 5, 13, 4.0F, 16.0F, 5, 8, 0, 52);
        root.getChild("right_arm").addOrReplaceChild(ARMS, CubeListBuilder.create()
                .texOffs(48, 52).addBox(-2.5F, -20.0F, -2.5F, 5.0F, 12.0F, 5.0F)
                .texOffs(68, 52).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 11.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 10.0F, -2.0F, Mth.HALF_PI, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Arms and legs, square, hung this far out and at this height, their nets side by side from here. */
    private static void limbs(PartDefinition root, float out, float high, int arm, int reach, float apart, float hips, int leg,
                              int length, int u, int v) {
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            root.addOrReplaceChild(left ? "left_arm" : "right_arm", CubeListBuilder.create().mirror(left).texOffs(u, v)
                    .addBox(-arm * 0.5F, -1.0F, -arm * 0.5F, arm, reach, arm), PartPose.offset(side * out, high, 0.0F));
            root.addOrReplaceChild(left ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(left).texOffs(u + 4 * arm, v)
                    .addBox(-leg * 0.5F, 0.0F, -leg * 0.5F, leg, length, leg), PartPose.offset(side * apart, hips, 0.0F));
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(NelFriend friend, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float step = limbSwing * (friend.who() == NelFriend.Who.PESCHE ? 0.7F : 1.0F), much = Math.min(1.0F, limbSwingAmount);
        head.setRotation(headPitch * Mth.DEG_TO_RAD, headYaw * Mth.DEG_TO_RAD, 0.0F);
        rightLeg.xRot = Mth.cos(step) * 1.3F * much;
        leftLeg.xRot = -rightLeg.xRot;
        rightArm.xRot = -rightLeg.xRot;
        leftArm.xRot = rightLeg.xRot;
        rightArm.zRot = 0.08F + Mth.cos(age * 0.09F) * 0.04F;
        leftArm.zRot = -rightArm.zRot;
        if (much > 0.7F) {
            // At a run: the arms thrown up, and all of it leaning into it.
            body.xRot = 0.18F;
        }
        if (friend.who() != NelFriend.Who.NEL) {
            rightArm.getChild(ARMS).visible = friend.isArmed();
        }
        if (friend.isArmed()) {
            float blow = Mth.sin(Mth.sqrt(attackTime) * Mth.PI);
            rightArm.setRotation(-0.9F - 1.6F * (attackTime > 0.0F ? 1.0F - attackTime : 0.0F) + blow * 0.6F, -blow * 0.4F, 0.0F);
        } else if (much > 0.7F) {
            rightArm.setRotation(-2.7F, 0.0F, -0.35F + Mth.cos(age * 0.9F) * 0.3F);
            leftArm.setRotation(-2.7F, 0.0F, 0.35F - Mth.cos(age * 0.9F) * 0.3F);
        }
        switch (friend.isPassenger() ? NelFriend.Mood.CAUGHT : friend.mood()) {
            case TRIPPED -> {
                rightArm.setRotation(Mth.PI, 0.0F, 0.4F);
                leftArm.setRotation(Mth.PI, 0.0F, -0.4F);
                rightLeg.xRot = Math.max(0.0F, Mth.sin(age * 0.6F)) * 0.5F;
                leftLeg.xRot = Math.max(0.0F, -Mth.sin(age * 0.6F)) * 0.5F;
                head.setRotation(-0.5F, 0.0F, 0.0F);
            }
            case CAUGHT -> {
                float down = hips - 1.5F;
                for (ModelPart part : new ModelPart[] {head, body, rightArm, leftArm, rightLeg, leftLeg}) {
                    part.y += down;
                }
                rightLeg.setRotation(-Mth.HALF_PI, 0.3F, 0.0F);
                leftLeg.setRotation(-Mth.HALF_PI, -0.3F, 0.0F);
                head.zRot = Mth.sin(age * 0.2F) * 0.12F;
                if (friend.isPassenger()) {
                    // On Bawabawa's back, its arms in the air.
                    rightArm.setRotation(-2.7F, 0.0F, -0.35F + Mth.cos(age * 0.5F) * 0.2F);
                    leftArm.setRotation(-2.7F, 0.0F, 0.35F - Mth.cos(age * 0.5F) * 0.2F);
                }
            }
            case CRIES -> {
                rightArm.setRotation(-2.1F, -0.5F, 0.0F);
                leftArm.setRotation(-2.1F, 0.5F, 0.0F);
                head.xRot = -0.35F + Mth.sin(age * 0.8F) * 0.08F;
            }
            case DROOLS -> {
                rightArm.setRotation(-2.4F, 0.2F, 0.0F);
                leftArm.setRotation(-2.4F, -0.2F, 0.0F);
                head.xRot = -0.45F + Mth.sin(age * 0.35F) * 0.15F;
            }
            default -> { }
        }
    }
}
