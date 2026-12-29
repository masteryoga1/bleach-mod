package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.BatHollow;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Bat Hollow: a round little body on two claws under a big masked head with taller ears, and two wings of membrane
 * on thin bone spars that beat fast, in time with the wingbeats the aware hear. In a dive the wings sweep back and the
 * jaw drops open; on the ground the wings hang folded. It never pitches its head, so the mask is drawn where a blow finds
 * it. A placeholder until the mod has real art.
 */
public final class BatHollowModel extends HierarchicalModel<BatHollow> {
    private static final float WING_LIFT = 0.1F;
    private static final float WING_BEAT = 0.9F;
    private static final float SWEEP = 0.95F;
    private static final float SWOOP_BEAT = 0.15F;
    private static final float FOLDED = -1.25F;
    private static final float TRAIL = 0.6F;
    private static final float JAW_OPEN = 0.7F;
    /** How far the ears stand apart, how far they lie back in a dive, and how they twitch. */
    private static final float EAR_SPLAY = 0.3F;
    private static final float EARS_BACK = -0.8F;
    private static final float TWITCH = 0.08F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BatHollowModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        ModelPart body = root.getChild("body");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightLeg = body.getChild("right_leg");
        this.leftLeg = body.getChild("left_leg");
    }

    /** The mesh on a 64 by 64 texture, standing at y = 24; 17 pixels to the crown, and seven more of ear. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The head's front, (6, 6) to (14, 13) on the texture, is where the mask is drawn.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -7.0F, -5.0F, 8.0F, 7.0F, 6.0F), PartPose.offset(0.0F, 14.0F, -1.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(38, 0)
                .addBox(-2.0F, 0.0F, -3.0F, 4.0F, 1.0F, 3.0F), PartPose.offset(0.0F, -0.5F, -1.8F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(28, 0)
                        .addBox(-2.0F, -7.0F, -0.5F, 4.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(-2.5F, -6.5F, -1.0F, 0.0F, 0.0F, -EAR_SPLAY));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(28, 0).mirror()
                        .addBox(-2.0F, -7.0F, -0.5F, 4.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(2.5F, -6.5F, -1.0F, 0.0F, 0.0F, EAR_SPLAY));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 13)
                .addBox(-3.0F, 0.0F, -2.5F, 6.0F, 7.0F, 5.0F), PartPose.offset(0.0F, 14.0F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-14.0F, -0.5F, -0.5F, 14.0F, 1.0F, 1.0F)
                .texOffs(0, 28).addBox(-14.0F, 0.0F, 0.0F, 14.0F, 0.0F, 11.0F), PartPose.offset(-2.5F, 1.5F, 0.0F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 26).addBox(0.0F, -0.5F, -0.5F, 14.0F, 1.0F, 1.0F)
                .texOffs(0, 28).addBox(0.0F, 0.0F, 0.0F, 14.0F, 0.0F, 11.0F), PartPose.offset(2.5F, 1.5F, 0.0F));
        body.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(22, 13)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(-1.8F, 7.0F, 0.0F));
        body.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(22, 13).mirror()
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(1.8F, 7.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BatHollow bat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean swooping = bat.isSwooping();
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        jaw.xRot = swooping || attackTime > 0.0F ? JAW_OPEN : 0.0F;
        float twitch = Mth.sin(ageInTicks * 0.9F) * TWITCH;
        rightEar.xRot = swooping ? EARS_BACK : twitch;
        leftEar.xRot = swooping ? EARS_BACK : -twitch;
        if (bat.onGround() && !swooping) {
            rightWing.zRot = FOLDED;
            leftWing.zRot = -FOLDED;
            return;
        }
        // The right wing reaches to -x, so a positive turn about z raises its tip; the left wing's is the other way.
        float lift = WING_LIFT + Mth.cos(bat.wingPhase(ageInTicks)) * (swooping ? SWOOP_BEAT : WING_BEAT);
        rightWing.zRot = lift;
        leftWing.zRot = -lift;
        if (swooping) {
            rightWing.yRot = SWEEP;
            leftWing.yRot = -SWEEP;
        }
        rightLeg.xRot = swooping ? -TRAIL : TRAIL;
        leftLeg.xRot = rightLeg.xRot;
    }
}
