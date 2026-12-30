package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.VisoredMember;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One of the Visored: a player's body, on a sheet of 128 by 96, with what sets each of them apart upon it. */
public final class VisoredModel extends PlayerModel<VisoredMember> {
    private static final String BOOK = "book";
    private final VisoredMember.Person person;

    public VisoredModel(ModelPart root, VisoredMember.Person person) {
        super(root, false);
        this.person = person;
    }

    public static LayerDefinition layer(VisoredMember.Person person) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        switch (person) {
            case SHINJI -> shinji(head, body);
            case HIYORI -> hiyori(head);
            case LOVE -> love(root, head);
            case ROSE -> rose(head, body);
            case LISA -> lisa(root, head, body);
            case KENSEI -> kensei(head);
            case MASHIRO -> mashiro(head, body);
            case HACHIGEN -> hachigen(head, body);
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create();
    }

    /** A flat cap, hair cut level at the jaw, and a long coat, open. */
    private static void shinji(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("cap", cubes().texOffs(64, 0).addBox(-5.0F, -9.8F, -4.8F, 10.0F, 3.0F, 10.0F)
                .texOffs(64, 28).addBox(-4.0F, -7.8F, -7.2F, 8.0F, 1.0F, 3.0F), PartPose.ZERO);
        head.addOrReplaceChild("hair", cubes().texOffs(64, 14).addBox(-4.5F, -7.2F, -1.4F, 9.0F, 7.0F, 6.0F), PartPose.ZERO);
        coat(body);
    }

    private static void coat(PartDefinition body) {
        body.addOrReplaceChild("coat", cubes().texOffs(0, 64).addBox(-5.0F, -0.3F, -3.0F, 10.0F, 17.0F, 6.0F), PartPose.ZERO);
    }

    /** Hair over her brow, and a spiky tail of it to either side. */
    private static void hiyori(PartDefinition head) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "tail0" : "tail1", cubes().texOffs(64, 14).addBox(-1.5F, -6.0F, -2.5F, 3.0F, 6.0F, 5.0F),
                    PartPose.offsetAndRotation(4.0F * side, -6.0F, 0.5F, 0.0F, 0.0F, 1.25F * side));
        }
    }

    /** Hair on end all round, like a star, and a comic. */
    private static void love(PartDefinition root, PartDefinition head) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-6.0F, -13.7F, -4.7F, 12.0F, 8.0F, 12.0F), PartPose.ZERO);
        for (int point = 0; point < 5; point++) {
            // Five points in a fan, from ear over crown to ear.
            float turn = (point - 2) * 0.95F;
            head.addOrReplaceChild("point" + point, cubes().texOffs(64, 22).addBox(-2.0F, -10.5F, -2.0F, 4.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(0.0F, -8.0F, 1.3F, 0.0F, 0.0F, turn));
        }
        head.addOrReplaceChild("behind", cubes().texOffs(64, 22).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -8.5F, 6.0F, 0.0F, 0.0F, Mth.PI / 4.0F));
        book(root);
    }

    private static void book(PartDefinition root) {
        root.getChild("left_arm").addOrReplaceChild(BOOK, cubes().texOffs(100, 0).addBox(-3.0F, 6.5F, -3.5F, 7.0F, 5.0F, 1.0F),
                PartPose.ZERO);
    }

    /** Long hair, a shirt all ruffles, and a long coat, open. */
    private static void rose(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 4.0F, 9.0F)
                .texOffs(64, 14).addBox(-5.0F, -6.5F, 2.0F, 10.0F, 12.0F, 3.0F), PartPose.ZERO);
        body.addOrReplaceChild("ruffle", cubes().texOffs(64, 30).addBox(-2.0F, 0.2F, -3.2F, 4.0F, 7.0F, 1.0F), PartPose.ZERO);
        coat(body);
    }

    /** Hair to her chin, one long plait, a short skirt that stands out, and a magazine. */
    private static void lisa(PartDefinition root, PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 7.0F, 9.0F), PartPose.ZERO);
        head.addOrReplaceChild("plait", cubes().texOffs(64, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 14.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 4.6F, 0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("skirt", cubes().texOffs(0, 64).addBox(-5.0F, 9.5F, -3.0F, 10.0F, 6.0F, 6.0F), PartPose.ZERO);
        book(root);
    }

    /** Short hair, brushed up. */
    private static void kensei(PartDefinition head) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(64, 12).addBox(-3.5F, -10.2F, -4.0F, 7.0F, 2.0F, 6.0F), PartPose.ZERO);
    }

    /** Hair to her chin, goggles pushed up on it, and a scarf with a long tail. */
    private static void mashiro(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 7.0F, 9.0F)
                .texOffs(64, 18).addBox(-5.0F, -8.2F, -5.2F, 10.0F, 2.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("scarf", cubes().texOffs(64, 26).addBox(-4.5F, -0.9F, -2.6F, 9.0F, 2.0F, 5.0F), PartPose.ZERO);
        body.addOrReplaceChild("scarf_tail", cubes().texOffs(64, 38).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.2F, 0.3F, 0.0F, 0.0F));
    }

    /** Cropped hair, a moustache, a bow tie, a great belly and the tails of his coat. */
    private static void hachigen(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.7F, -4.4F, 9.0F, 4.0F, 9.0F)
                .texOffs(64, 14).addBox(-3.5F, -2.9F, -4.7F, 7.0F, 2.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("belly", cubes().texOffs(64, 20).addBox(-5.0F, 1.5F, -4.4F, 10.0F, 10.0F, 7.0F)
                .texOffs(100, 0).addBox(-1.5F, 0.2F, -3.0F, 3.0F, 2.0F, 1.0F)
                .texOffs(0, 64).addBox(-4.5F, 11.0F, 1.8F, 9.0F, 8.0F, 1.0F), PartPose.ZERO);
    }

    /**
     * At rest Love and Lisa read, Shinji has his hands in his pockets, Hiyori hers on her hips and Kensei his arms crossed,
     * Mashiro cannot stand still, and Hachigen has his hands folded.
     */
    @Override
    public void setupAnim(VisoredMember member, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        super.setupAnim(member, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean rests = attackTime <= 0.0F && !member.isAggressive() && !member.masked() && !member.telling() && member.getMainHandItem().isEmpty();
        if (person == VisoredMember.Person.LOVE || person == VisoredMember.Person.LISA) {
            leftArm.getChild(BOOK).visible = rests;
        }
        if (rests) {
            switch (person) {
                case LOVE, LISA -> arms(leftArm, -1.25F, 0.35F, 0.0F);
                case SHINJI -> both(-0.35F, 0.0F, 0.12F);
                case HIYORI -> both(0.35F, 0.0F, 0.75F);
                case KENSEI -> both(-0.95F, -0.75F, 0.0F);
                case HACHIGEN -> both(-0.75F, -0.55F, 0.0F);
                case MASHIRO -> {
                    float swing = Mth.sin(ageInTicks * 0.35F);
                    both(-0.25F, 0.0F, 0.9F + 0.35F * swing);
                }
                case ROSE -> arms(rightArm, -0.95F, -0.6F, 0.0F);
            }
        }
        if (member.telling()) {
            // An art is on its way: one arm up, the other held out before it.
            rightArm.xRot = -2.7F + 0.08F * Mth.sin(ageInTicks * 0.9F);
            leftArm.xRot = -1.2F;
        }
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }

    private static void arms(ModelPart arm, float xRot, float yRot, float zRot) {
        arm.xRot = xRot;
        arm.yRot = yRot;
        arm.zRot = zRot;
    }

    /** Both arms alike: raised before it by the first, turned in for a negative second, and out from its sides by the third. */
    private void both(float xRot, float yRot, float zRot) {
        arms(rightArm, xRot, yRot, zRot);
        arms(leftArm, xRot, -yRot, -zRot);
    }
}
