package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Captain;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * One who leads a division: a player's body, on a sheet of 128 by 96, with what sets each of them apart upon it. The
 * Shihakushō and the haori are drawn over it, so what hangs on a body here is further out than a haori's 5.05 to each side
 * and 3.05 before and behind.
 */
public final class CaptainModel extends PlayerModel<Captain> {
    private final Captain.Person person;

    public CaptainModel(ModelPart root, Captain.Person person) {
        super(root, false);
        this.person = person;
    }

    public static LayerDefinition layer(Captain.Person person) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        switch (person) {
            case YAMAMOTO -> yamamoto(head);
            case SOI_FON -> soiFon(head);
            case KIRA -> kira(head);
            case UNOHANA -> unohana(head, body);
            case HINAMORI -> hinamori(head);
            case BYAKUYA -> byakuya(head, body);
            case KOMAMURA -> komamura(root, head, body);
            case KYORAKU -> kyoraku(head, body);
            case HISAGI -> spikes(head, 1.8F, 3.4F);
            case HITSUGAYA -> spikes(head, 2.4F, 4.4F);
            case ZARAKI -> zaraki(head);
            case MAYURI -> mayuri(head);
            case UKITAKE -> ukitake(head);
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create();
    }

    /** Hair over the whole crown, this deep from the top of the head. */
    private static void hair(PartDefinition head, float deep) {
        head.addOrReplaceChild("hair", cubes().texOffs(64, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, deep, 9.0F), PartPose.ZERO);
    }

    /** Long hair down the back, this long from the nape. */
    private static void mane(PartDefinition head, float length) {
        head.addOrReplaceChild("mane", cubes().texOffs(64, 16).addBox(-4.5F, -5.0F, 3.4F, 9.0F, length, 2.0F), PartPose.ZERO);
    }

    /** A white beard, three locks one under another. */
    private static void yamamoto(PartDefinition head) {
        head.addOrReplaceChild("beard", cubes().texOffs(64, 0).addBox(-3.0F, -2.0F, -4.4F, 6.0F, 4.0F, 1.0F)
                .texOffs(64, 5).addBox(-2.0F, 2.0F, -4.4F, 4.0F, 4.0F, 1.0F)
                .texOffs(64, 10).addBox(-1.0F, 6.0F, -4.4F, 2.0F, 3.0F, 1.0F), PartPose.ZERO);
    }

    /** Short hair, and two long plaits wrapped in white, each with a ring at its end. */
    private static void soiFon(PartDefinition head) {
        hair(head, 4.0F);
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "plait0" : "plait1", cubes().texOffs(64, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 14.0F, 1.0F)
                            .texOffs(70, 16).addBox(-1.5F, 14.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(2.0F * side, -3.0F, 4.6F, 0.12F, 0.0F, -0.12F * side));
        }
    }

    /** Fair hair, a long lock of it over one eye. */
    private static void kira(PartDefinition head) {
        hair(head, 4.0F);
        head.addOrReplaceChild("lock", cubes().texOffs(64, 16).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, -8.2F, -4.8F, -0.06F, 0.0F, -0.12F));
    }

    /** Hair drawn forward past both her cheeks into one thick plait down her front. */
    private static void unohana(PartDefinition head, PartDefinition body) {
        hair(head, 4.0F);
        head.addOrReplaceChild("sides", cubes().texOffs(64, 16).addBox(-5.0F, -4.0F, -4.0F, 10.0F, 5.0F, 7.0F), PartPose.ZERO);
        body.addOrReplaceChild("plait", cubes().texOffs(64, 30).addBox(-1.5F, 0.3F, -5.2F, 3.0F, 11.0F, 2.0F), PartPose.ZERO);
    }

    /** A bun, wrapped in cloth. */
    private static void hinamori(PartDefinition head) {
        hair(head, 4.0F);
        head.addOrReplaceChild("bun", cubes().texOffs(64, 16).addBox(-2.0F, -8.0F, 4.3F, 4.0F, 4.0F, 3.0F), PartPose.ZERO);
    }

    /** Long hair, the white Kenseikan on it, over his brow and at his temple, and his house's scarf. */
    private static void byakuya(PartDefinition head, PartDefinition body) {
        hair(head, 4.0F);
        mane(head, 9.0F);
        head.addOrReplaceChild("kenseikan", cubes().texOffs(64, 30).addBox(-4.0F, -9.7F, -5.2F, 1.0F, 2.0F, 7.0F)
                .texOffs(64, 30).addBox(-2.0F, -9.7F, -5.2F, 1.0F, 2.0F, 7.0F)
                .texOffs(64, 30).addBox(0.0F, -9.7F, -5.2F, 1.0F, 2.0F, 7.0F)
                .texOffs(80, 30).addBox(4.3F, -7.5F, -4.8F, 1.0F, 5.0F, 2.0F), PartPose.ZERO);
        body.addOrReplaceChild("scarf", cubes().texOffs(64, 42).addBox(-5.5F, -1.6F, -3.6F, 11.0F, 3.0F, 7.0F)
                .texOffs(100, 42).addBox(0.5F, 0.0F, 3.4F, 4.0F, 12.0F, 1.0F), PartPose.ZERO);
    }

    /** A wolf's muzzle, ears, ruff and tail, and plates of iron on his shoulders. */
    private static void komamura(PartDefinition root, PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("muzzle", cubes().texOffs(64, 0).addBox(-2.0F, -4.4F, -7.6F, 4.0F, 3.0F, 4.0F)
                .texOffs(82, 0).addBox(-1.5F, -1.4F, -6.8F, 3.0F, 1.0F, 3.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "ear0" : "ear1", cubes().texOffs(64, 8).addBox(-1.5F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(3.0F * side, -7.8F, -0.5F, 0.0F, 0.0F, 0.35F * side));
        }
        head.addOrReplaceChild("ruff", cubes().texOffs(64, 16).addBox(-5.0F, -7.5F, -1.0F, 10.0F, 9.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("tail", cubes().texOffs(64, 32).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 3.0F, -0.9F, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            root.getChild(side < 0 ? "right_arm" : "left_arm").addOrReplaceChild("plate", cubes().texOffs(64, 46)
                    .addBox(side < 0 ? -4.4F : -2.6F, -3.6F, -3.5F, 7.0F, 4.0F, 7.0F), PartPose.ZERO);
        }
    }

    /** A wide straw hat, a tail of hair, and a woman's flowered kimono round his shoulders. */
    private static void kyoraku(PartDefinition head, PartDefinition body) {
        head.addOrReplaceChild("hat", cubes().texOffs(64, 0).addBox(-7.0F, -7.6F, -7.0F, 14.0F, 1.0F, 14.0F)
                .texOffs(64, 16).addBox(-3.5F, -10.4F, -3.5F, 7.0F, 3.0F, 7.0F), PartPose.rotation(-0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("tail", cubes().texOffs(64, 28).addBox(-1.0F, -5.5F, 3.8F, 2.0F, 8.0F, 2.0F), PartPose.ZERO);
        body.addOrReplaceChild("kimono", cubes().texOffs(0, 64).addBox(-5.5F, -1.3F, -3.5F, 11.0F, 18.0F, 7.0F), PartPose.ZERO);
    }

    /** Hair on end: three rows of points this thick and tall, the middle ones the tallest, leaning out from the crown. */
    private static void spikes(PartDefinition head, float thick, float tall) {
        hair(head, 4.0F);
        CubeListBuilder point = cubes().texOffs(64, 14).addBox(-thick / 2.0F, -tall, -thick / 2.0F, thick, tall, thick);
        for (int row = -1; row <= 1; row++) {
            for (int i = -2; i <= 2; i++) {
                // The outer two of a row lean furthest, and every other one a little to the front.
                head.addOrReplaceChild("point" + row + "_" + i, point, PartPose.offsetAndRotation(1.8F * i,
                        -7.4F + 0.5F * Math.abs(i), 2.9F * row, -0.45F * row + (i % 2 == 0 ? 0.0F : 0.22F), 0.0F, 0.32F * i));
            }
        }
    }

    /** Eleven long spikes of hair with a bell at the end of each. */
    private static void zaraki(PartDefinition head) {
        hair(head, 3.0F);
        CubeListBuilder spike = cubes().texOffs(64, 14).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(74, 14).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.1F));
        for (int i = 0; i < 6; i++) {
            head.addOrReplaceChild("front" + i, spike, PartPose.offsetAndRotation(0.0F, -5.0F, -1.0F, 0.12F, 0.0F, (i - 2.5F) * 0.55F));
        }
        for (int i = 0; i < 5; i++) {
            head.addOrReplaceChild("back" + i, spike, PartPose.offsetAndRotation(0.0F, -5.0F, 1.5F, -0.95F, 0.0F, (i - 2.0F) * 0.6F));
        }
    }

    /** A headdress with a flap over each ear, and a golden stick of a beard. */
    private static void mayuri(PartDefinition head) {
        head.addOrReplaceChild("headdress", cubes().texOffs(64, 0).addBox(-5.0F, -9.2F, -4.8F, 10.0F, 4.0F, 10.0F)
                .texOffs(64, 28).addBox(-1.0F, 0.0F, -4.4F, 2.0F, 4.0F, 1.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "flap0" : "flap1", cubes().texOffs(64, 14).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 8.0F, 5.0F),
                    PartPose.offsetAndRotation(5.0F * side, -8.6F, 0.0F, 0.0F, 0.0F, -0.35F * side));
        }
    }

    /** White hair to the middle of his back. */
    private static void ukitake(PartDefinition head) {
        hair(head, 4.0F);
        mane(head, 14.0F);
    }

    /**
     * At rest Soi Fon and Byakuya have their hands behind them, Unohana, Hinamori and Ukitake theirs folded, Hitsugaya and
     * Komamura their arms crossed, Kyōraku a hand to his hat, and Mayuri a finger raised.
     */
    @Override
    public void setupAnim(Captain captain, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        super.setupAnim(captain, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (attackTime <= 0.0F && !captain.isAggressive() && !captain.telling() && captain.getMainHandItem().isEmpty()) {
            switch (person) {
                case SOI_FON, BYAKUYA -> both(0.45F, 0.0F, -0.12F);
                case UNOHANA, HINAMORI, UKITAKE -> both(-0.75F, -0.6F, 0.0F);
                case HITSUGAYA, KOMAMURA -> both(-0.95F, -0.75F, 0.0F);
                case KYORAKU -> arms(rightArm, -2.5F, -0.35F, 0.0F);
                case MAYURI -> arms(rightArm, -1.7F, -0.2F, 0.0F);
                case ZARAKI -> both(0.0F, 0.0F, 0.22F);
                default -> {
                }
            }
        }
        if (captain.telling()) {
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
