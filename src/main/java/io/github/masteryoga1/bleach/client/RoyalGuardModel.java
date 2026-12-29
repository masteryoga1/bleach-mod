package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.RoyalGuard;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One of the Royal Guard: a player's body, on a sheet of 128 by 96, with what sets each of them apart upon it. */
public final class RoyalGuardModel extends PlayerModel<RoyalGuard> {
    /** How many arms of gold Senjumaru Shutara has on her back, and how they are spread there, from the lowest up. */
    private static final int ARMS = 6;
    private static final float[] UPPER = {1.9F, 1.35F, 0.8F}, FORE = {-1.75F, -1.3F, -0.95F};
    /** How far Kirio Hikifune's arms stand out from a player's, as wide as she is. */
    private static final float WIDE = 3.0F;

    private final RoyalGuard.Person person;
    private final ModelPart[] arms = new ModelPart[ARMS];

    public RoyalGuardModel(ModelPart root, RoyalGuard.Person person) {
        super(root, false);
        this.person = person;
        if (person == RoyalGuard.Person.SENJUMARU) {
            for (int arm = 0; arm < ARMS; arm++) {
                arms[arm] = body.getChild("arm" + arm);
            }
        }
    }

    public static LayerDefinition layer(RoyalGuard.Person person) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition head = mesh.getRoot().getChild("head"), body = mesh.getRoot().getChild("body");
        switch (person) {
            case KIRINJI -> kirinji(head);
            case HIKIFUNE -> hikifune(head, body);
            case NIMAIYA -> nimaiya(head, body);
            case SENJUMARU -> senjumaru(head, body);
            case ICHIBE -> ichibe(head, body);
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create();
    }

    /** A pompadour that juts out as far as his arm is long, its tail behind, and a stick in the corner of his mouth. */
    private static void kirinji(PartDefinition head) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -9.5F, -4.5F, 9.0F, 4.0F, 9.0F)
                .texOffs(64, 16).addBox(-3.5F, -11.5F, -14.0F, 7.0F, 6.0F, 11.0F)
                .texOffs(64, 34).addBox(-4.0F, -6.0F, 3.5F, 8.0F, 5.0F, 2.0F)
                .texOffs(100, 0).addBox(1.5F, -1.5F, -7.5F, 0.5F, 0.5F, 3.5F), PartPose.ZERO);
    }

    /** She is as round as she is tall, under an apron, with a bun on her head. */
    private static void hikifune(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 28).addBox(-4.5F, -4.0F, -4.4F, 9.0F, 4.0F, 8.0F)
                .texOffs(64, 42).addBox(-2.5F, -12.5F, -1.5F, 5.0F, 5.0F, 5.0F)
                .texOffs(88, 42).addBox(-5.0F, -11.0F, 0.5F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("belly", cubes().texOffs(64, 0).addBox(-7.5F, 0.5F, -6.5F, 15.0F, 13.0F, 13.0F)
                .texOffs(0, 64).addBox(-7.0F, 13.5F, -6.0F, 14.0F, 8.0F, 12.0F), PartPose.ZERO);
    }

    /** Dark glasses, hair on end, and a long quilted coat with a collar of fur. */
    private static void nimaiya(PartDefinition head, PartDefinition body) {
        CubeListBuilder hair = cubes().texOffs(64, 0).addBox(-4.25F, -5.0F, -4.6F, 8.5F, 2.0F, 1.0F).texOffs(64, 4);
        for (int row = 0; row < 4; row++) {
            hair.addBox(-3.75F + 2.0F * row, row % 3 == 0 ? -10.0F : -11.0F, -4.0F, 1.5F, 3.0F, 8.0F);
        }
        head.addOrReplaceChild("hair", hair, PartPose.ZERO);
        body.addOrReplaceChild("coat", cubes().texOffs(64, 16).addBox(-5.0F, -0.5F, -3.0F, 10.0F, 18.0F, 6.0F)
                .texOffs(64, 42).addBox(-5.5F, -2.0F, -3.5F, 11.0F, 3.0F, 7.0F), PartPose.ZERO);
    }

    /** Her long hair with a crescent of gold on it, a wide white robe, and six arms of golden bone on her back. */
    private static void senjumaru(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.5F, 2.5F, 9.0F, 20.0F, 2.0F)
                .texOffs(88, 0).addBox(-5.0F, -8.0F, -3.0F, 1.0F, 13.0F, 5.0F).addBox(4.0F, -8.0F, -3.0F, 1.0F, 13.0F, 5.0F)
                .texOffs(102, 0).addBox(-2.5F, -10.0F, -1.0F, 5.0F, 1.5F, 1.0F)
                .texOffs(102, 4).addBox(-4.5F, -12.5F, -1.0F, 2.0F, 3.5F, 1.0F).addBox(2.5F, -12.5F, -1.0F, 2.0F, 3.5F, 1.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("robe", cubes().texOffs(0, 64).addBox(-6.0F, 9.0F, -4.0F, 12.0F, 14.5F, 8.0F)
                .texOffs(64, 24).addBox(-5.0F, -1.0F, -3.0F, 10.0F, 4.0F, 6.0F), PartPose.ZERO);
        for (int arm = 0; arm < ARMS; arm++) {
            int side = arm % 2 == 0 ? -1 : 1, row = arm / 2;
            body.addOrReplaceChild("arm" + arm, cubes().texOffs(100, 20).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.0F, 7.0F - 2.5F * row, 2.5F, -0.25F, 0.0F, side * UPPER[row]))
                    .addOrReplaceChild("fore", cubes().texOffs(106, 20).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F)
                            .texOffs(112, 20).addBox(-1.0F, -11.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                            PartPose.offsetAndRotation(0.0F, -8.5F, 0.0F, 0.7F, 0.0F, side * FORE[row]));
        }
    }

    /** A black beard over a string of great red beads, a belly, and his brush, as long as he is tall, on his back. */
    private static void ichibe(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("beard", cubes().texOffs(64, 0).addBox(-5.0F, -3.5F, -5.5F, 10.0F, 8.0F, 4.0F), PartPose.ZERO);
        CubeListBuilder beads = cubes().texOffs(64, 14);
        for (int bead = 0; bead < 14; bead++) {
            float turn = Mth.TWO_PI * bead / 14.0F, before = Math.max(0.0F, Mth.cos(turn));
            beads.addBox(5.2F * Mth.sin(turn) - 1.0F, -0.5F + 8.5F * before * before, -4.2F * Mth.cos(turn) - 1.0F - 0.6F * before,
                    2.0F, 2.0F, 2.0F);
        }
        body.addOrReplaceChild("beads", beads, PartPose.ZERO);
        body.addOrReplaceChild("belly", cubes().texOffs(64, 20).addBox(-5.0F, 0.0F, -3.5F, 10.0F, 13.0F, 7.0F), PartPose.ZERO);
        body.addOrReplaceChild("brush", cubes().texOffs(110, 0).addBox(-0.5F, -14.0F, -0.5F, 1.0F, 26.0F, 1.0F)
                .texOffs(100, 40).addBox(-1.0F, -16.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(100, 46).addBox(-1.5F, 12.0F, -1.5F, 3.0F, 6.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 3.0F, 5.0F, 0.0F, 0.0F, 0.7F));
    }

    @Override
    public void setupAnim(RoyalGuard guard, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(guard, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (guard.telling()) {
            // An art is on its way: one arm up, the other held out before it.
            rightArm.xRot = -2.7F + 0.08F * Mth.sin(ageInTicks * 0.9F);
            leftArm.xRot = -1.2F;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
        if (person == RoyalGuard.Person.HIKIFUNE) {
            rightArm.x -= WIDE;
            leftArm.x += WIDE;
            rightArm.zRot += 0.25F;
            leftArm.zRot -= 0.25F;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
        if (person == RoyalGuard.Person.SENJUMARU) {
            for (int arm = 0; arm < ARMS; arm++) {
                int side = arm % 2 == 0 ? -1 : 1;
                arms[arm].zRot = side * (UPPER[arm / 2] + 0.06F * Mth.sin(ageInTicks * 0.07F + arm));
                arms[arm].getChild("fore").zRot = side * (FORE[arm / 2] + 0.12F * Mth.sin(ageInTicks * 0.09F + 1.7F * arm));
            }
        }
    }
}
