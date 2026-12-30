package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.XcutionMember;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One of Xcution: a player's body, on a sheet of 128 by 96, with what sets each of them apart upon it. */
public final class XcutionModel extends PlayerModel<XcutionMember> {
    private final XcutionMember.Person person;

    public XcutionModel(ModelPart root, XcutionMember.Person person) {
        super(root, false);
        this.person = person;
    }

    public static LayerDefinition layer(XcutionMember.Person person) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        switch (person) {
            case GINJO -> ginjo(head, body);
            case TSUKISHIMA -> tsukishima(head, root.getChild("left_arm"));
            case GIRIKO -> giriko(head, body);
            case RIRUKA -> riruka(head, body);
            case JACKIE -> jackie(root, head, body);
            case YUKIO -> yukio(head, body);
            case MOE -> moe(root, head);
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create();
    }

    /** Hair combed back, a long dark coat, open, and the cross on his chest. */
    private static void ginjo(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.8F, -3.6F, 9.0F, 4.0F, 9.0F)
                .texOffs(64, 14).addBox(-4.0F, -5.0F, 3.4F, 8.0F, 5.0F, 2.0F), PartPose.ZERO);
        body.addOrReplaceChild("coat", cubes().texOffs(64, 22).addBox(-5.0F, -0.3F, -3.0F, 10.0F, 19.0F, 6.0F)
                .texOffs(100, 0).addBox(-1.5F, 4.0F, -3.0F, 3.0F, 4.0F, 1.0F), PartPose.ZERO);
    }

    /** Smooth hair to his ears, and an open book in his left hand. */
    private static void tsukishima(PartDefinition head, PartDefinition leftArm) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 6.0F, 9.0F), PartPose.ZERO);
        leftArm.addOrReplaceChild("book", cubes().texOffs(64, 16).addBox(-3.0F, 6.5F, -3.5F, 7.0F, 6.0F, 1.0F), PartPose.ZERO);
    }

    /** Hair combed back, a moustache, a bow tie, and the skirt of a long black waistcoat. */
    private static void giriko(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.8F, -3.6F, 9.0F, 5.0F, 9.0F)
                .texOffs(64, 15).addBox(-2.5F, -2.7F, -4.7F, 5.0F, 1.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("tie", cubes().texOffs(76, 15).addBox(-1.5F, 0.3F, -2.8F, 3.0F, 2.0F, 1.0F)
                .texOffs(64, 20).addBox(-4.5F, 10.0F, -2.5F, 9.0F, 5.0F, 5.0F), PartPose.ZERO);
    }

    /** A white hat of fur, a long tail of hair to either side, and a skirt that stands out. */
    private static void riruka(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hat", cubes().texOffs(64, 0).addBox(-4.5F, -10.0F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(100, 0).addBox(1.5F, -9.5F, -5.2F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("tail0", cubes().texOffs(64, 14).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F),
                PartPose.offsetAndRotation(-5.0F, -6.0F, 1.0F, 0.0F, 0.0F, 0.35F));
        head.addOrReplaceChild("tail1", cubes().texOffs(64, 14).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F),
                PartPose.offsetAndRotation(5.0F, -6.0F, 1.0F, 0.0F, 0.0F, -0.35F));
        body.addOrReplaceChild("skirt", cubes().texOffs(0, 64).addBox(-5.0F, 8.0F, -4.0F, 10.0F, 3.0F, 8.0F)
                .texOffs(0, 76).addBox(-6.0F, 11.0F, -5.0F, 12.0F, 4.0F, 10.0F), PartPose.ZERO);
    }

    /** A knitted cap, a collar of fur, and boots that look too heavy for her. */
    private static void jackie(PartDefinition root, PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("cap", cubes().texOffs(64, 0).addBox(-4.5F, -9.2F, -4.5F, 9.0F, 4.0F, 9.0F), PartPose.ZERO);
        body.addOrReplaceChild("collar", cubes().texOffs(64, 14).addBox(-5.0F, -1.2F, -3.5F, 10.0F, 3.0F, 7.0F), PartPose.ZERO);
        for (String leg : new String[] {"right_leg", "left_leg"}) {
            root.getChild(leg).addOrReplaceChild("boot", cubes().texOffs(64, 26).addBox(-2.5F, 5.0F, -2.5F, 5.0F, 7.0F, 5.0F)
                    .texOffs(84, 26).addBox(-2.5F, 9.5F, -4.5F, 5.0F, 3.0F, 2.0F), PartPose.ZERO);
        }
    }

    /** A cap, hair over his left eye, the skirt of a dark coat, and the console he never puts down. */
    private static void yukio(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("cap", cubes().texOffs(64, 0).addBox(-4.5F, -9.2F, -4.5F, 9.0F, 4.0F, 9.0F)
                .texOffs(64, 14).addBox(0.0F, -5.5F, -4.7F, 5.0F, 5.0F, 1.0F)
                .texOffs(78, 14).addBox(-4.6F, -5.2F, -1.0F, 9.0F, 5.0F, 6.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        body.addOrReplaceChild("coat", cubes().texOffs(0, 64).addBox(-4.5F, 11.0F, -2.8F, 9.0F, 7.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("console", cubes().texOffs(64, 28).addBox(-3.5F, -1.0F, -1.5F, 7.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 5.5F, -9.0F, 0.5F, 0.0F, 0.0F));
    }

    /** Hair that stands up before and is tied behind, and rings of brass over his fists. */
    private static void moe(PartDefinition root, PartDefinition head) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.8F, -4.2F, 9.0F, 3.0F, 9.0F)
                .texOffs(64, 14).addBox(-3.5F, -11.0F, -5.5F, 7.0F, 4.0F, 7.0F)
                .texOffs(64, 26).addBox(-1.0F, -6.0F, 4.0F, 2.0F, 6.0F, 2.0F), PartPose.ZERO);
        root.getChild("right_arm").addOrReplaceChild("knuckle", cubes().texOffs(74, 26)
                .addBox(-3.5F, 8.0F, -2.5F, 5.0F, 2.0F, 5.0F), PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild("knuckle", cubes().texOffs(74, 26)
                .addBox(-1.5F, 8.0F, -2.5F, 5.0F, 2.0F, 5.0F), PartPose.ZERO);
    }

    /** At rest Tsukishima reads, Yukio plays and Giriko has a hand behind his back. */
    @Override
    public void setupAnim(XcutionMember member, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        super.setupAnim(member, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean rests = attackTime <= 0.0F && !member.isAggressive();
        switch (person) {
            case TSUKISHIMA -> {
                if (rests) {
                    leftArm.xRot = -1.25F;
                    leftArm.yRot = 0.35F;
                }
                leftArm.getChild("book").visible = rests;
            }
            case GIRIKO -> {
                if (rests) {
                    leftArm.xRot = 0.5F;
                    leftArm.zRot = 0.5F;
                }
            }
            case YUKIO -> {
                if (rests) {
                    // His thumbs, on the buttons.
                    rightArm.xRot = -1.05F + 0.05F * Mth.sin(ageInTicks * 0.9F);
                    leftArm.xRot = -1.05F + 0.05F * Mth.sin(ageInTicks * 1.3F);
                    rightArm.yRot = -0.45F;
                    leftArm.yRot = 0.45F;
                }
                body.getChild("console").visible = rests;
            }
            default -> {
            }
        }
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }
}
