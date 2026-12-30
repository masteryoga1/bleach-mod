package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Myoo;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Tenken's giant: a warrior in black plate laced with red, a mask under his helmet, a long sword in his right hand. It reads
 * a 128x128 texture: the head at 0,0, the helmet at 32,0 and its skirt at 72,0, the horns at 0,56, the body at 0,16, its skirt
 * at 32,16, an arm at 72,16, a leg at 92,16, a shoulder plate at 0,36, the sword's guard at 20,36 and its blade at 40,40.
 */
public final class MyooModel extends HierarchicalModel<Myoo> {
    private static final float RAISED = -2.9F, READY = -2.1F, STRUCK = -1.1F, STRAIGHT = -Mth.HALF_PI;
    /** When its sword is all the way up, and when it is down, in shares of a blow. */
    private static final float UP = 0.3F, DOWN = (float) Myoo.LANDS / Myoo.BLOW;
    /** How far the fist flies out, in the model's pixels, how much lower than the shoulder, and how far towards the middle. */
    private static final float FLIES = 36.0F, LOW = 11.0F, INWARD = 5.0F;

    private final ModelPart root, body, head, swordArm, fistArm, sword, rightLeg, leftLeg;

    public MyooModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        swordArm = body.getChild("sword_arm");
        fistArm = body.getChild("fist_arm");
        sword = swordArm.getChild("sword");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-5.0F, -12.0F, -3.0F, 10.0F, 13.0F, 6.0F).texOffs(32, 16)
                .addBox(-6.0F, -1.0F, -4.0F, 12.0F, 7.0F, 8.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F).texOffs(32, 0)
                .addBox(-5.0F, -10.0F, -5.0F, 10.0F, 5.0F, 10.0F).texOffs(72, 0)
                .addBox(-6.0F, -5.0F, -3.0F, 12.0F, 4.0F, 9.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
        head.addOrReplaceChild("horns", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-7.0F, -8.0F, 0.0F, 14.0F, 8.0F, 0.0F), PartPose.offsetAndRotation(0.0F, -7.0F, -5.1F, 0.1F, 0.0F, 0.0F));
        PartDefinition right = body.addOrReplaceChild("sword_arm", CubeListBuilder.create().texOffs(72, 16)
                .addBox(-3.0F, -2.0F, -2.5F, 5.0F, 15.0F, 5.0F).texOffs(0, 36)
                .addBox(-5.0F, -3.0F, -3.5F, 2.0F, 9.0F, 7.0F), PartPose.offset(-7.0F, -10.0F, 0.0F));
        right.addOrReplaceChild("sword", CubeListBuilder.create().texOffs(20, 36)
                .addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 1.0F).texOffs(40, 40)
                .addBox(-1.0F, -2.0F, -36.0F, 2.0F, 4.0F, 40.0F), PartPose.offset(-0.5F, 11.0F, 0.0F));
        body.addOrReplaceChild("fist_arm", CubeListBuilder.create().mirror().texOffs(72, 16)
                .addBox(-2.0F, -2.0F, -2.5F, 5.0F, 15.0F, 5.0F).texOffs(0, 36)
                .addBox(3.0F, -3.0F, -3.5F, 2.0F, 9.0F, 7.0F), PartPose.offset(7.0F, -10.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(92, 16)
                .addBox(-2.5F, 0.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(-3.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror().texOffs(92, 16)
                .addBox(-2.5F, 0.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(3.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Only the arm that strikes. It nods with the look it follows. */
    @Override
    public void setupAnim(Myoo giant, float blow, float unused, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean fist = giant.isFist();
        body.skipDraw = true;
        head.visible = false;
        rightLeg.visible = false;
        leftLeg.visible = false;
        swordArm.visible = !fist;
        fistArm.visible = fist;
        float nod = headPitch * Mth.DEG_TO_RAD;
        swordArm.xRot = swing(blow) + nod;
        sword.xRot = blow < UP ? 0.0F : Mth.HALF_PI * 0.85F * Mth.clamp((blow - UP) / (DOWN - UP), 0.0F, 1.0F)
                * Mth.clamp((1.0F - blow) * 4.0F, 0.0F, 1.0F);
        float out = blow < DOWN ? blow / DOWN : 2.0F * (1.0F - blow);
        fistArm.xRot = Mth.lerp(Math.min(1.0F, 3.0F * out), 0.4F, STRAIGHT + nod);
        fistArm.z -= FLIES * out * Mth.cos(nod);
        fistArm.x -= INWARD * out;
        fistArm.y += LOW + FLIES * out * Mth.sin(nod);
    }

    /** How the sword arm is turned so far into a blow: up from where it waits, down, and up again to wait. */
    private static float swing(float blow) {
        if (blow < UP) {
            return Mth.lerp(blow / UP, READY, RAISED);
        }
        return blow < DOWN ? Mth.lerp((blow - UP) / (DOWN - UP), RAISED, STRUCK)
                : Mth.lerp(Mth.clamp((blow - 0.7F) / 0.3F, 0.0F, 1.0F), STRUCK, READY);
    }
}
