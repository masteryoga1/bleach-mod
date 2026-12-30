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
    /** The sword arm raised to strike, waiting over a wielder's own, and where its blow ends; and at the whole giant's side. */
    private static final float RAISED = -2.9F, READY = -2.1F, STRUCK = -1.1F, AT_SIDE = -0.5F, STRAIGHT = -Mth.HALF_PI;
    /** When its sword is all the way up, and when it is down, in shares of a blow. */
    private static final float UP = 0.3F, DOWN = (float) Myoo.LANDS / Myoo.BLOW;
    /** How far its lone fist flies out, in the model's pixels, how much lower than the shoulder, and how far towards the middle. */
    private static final float FLIES = 36.0F, LOW = 11.0F, INWARD = 5.0F;
    /** How far the whole giant steps into a blow of its hand, in those pixels; how it leans into one, or stoops, in radians. */
    private static final float LUNGES = 14.0F, LEANS = 0.45F, STOOPS = 1.2F;
    /** How far to each side its body turns as the sword sweeps. */
    private static final float SWEEPS = 1.4F;
    /** In shares of the grip: when the hand is shut, when it is up, and when it beats the ground. */
    private static final float SHUT = 10.0F / 36.0F, LIFTED = 26.0F / 36.0F, BEATEN = 32.0F / 36.0F;

    private final ModelPart root, body, skirt, head, helmet, swordArm, fistArm, swordPlate, fistPlate, sword, rightLeg, leftLeg;

    public MyooModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        skirt = body.getChild("skirt");
        head = body.getChild("head");
        helmet = head.getChild("helmet");
        swordArm = body.getChild("sword_arm");
        fistArm = body.getChild("fist_arm");
        swordPlate = swordArm.getChild("plate");
        fistPlate = fistArm.getChild("plate");
        sword = swordArm.getChild("sword");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-5.0F, -12.0F, -3.0F, 10.0F, 13.0F, 6.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        body.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(32, 16)
                .addBox(-6.0F, -1.0F, -4.0F, 12.0F, 7.0F, 8.0F), PartPose.ZERO);
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition helmet = head.addOrReplaceChild("helmet", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-5.0F, -10.0F, -5.0F, 10.0F, 5.0F, 10.0F).texOffs(72, 0)
                .addBox(-6.0F, -5.0F, -3.0F, 12.0F, 4.0F, 9.0F), PartPose.ZERO);
        helmet.addOrReplaceChild("horns", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-7.0F, -8.0F, 0.0F, 14.0F, 8.0F, 0.0F), PartPose.offsetAndRotation(0.0F, -7.0F, -5.1F, 0.1F, 0.0F, 0.0F));
        PartDefinition right = body.addOrReplaceChild("sword_arm", CubeListBuilder.create().texOffs(72, 16)
                .addBox(-3.0F, -2.0F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.offset(-7.0F, -10.0F, 0.0F));
        right.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(0, 36)
                .addBox(-5.0F, -3.0F, -3.5F, 2.0F, 9.0F, 7.0F), PartPose.ZERO);
        right.addOrReplaceChild("sword", CubeListBuilder.create().texOffs(20, 36)
                .addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 1.0F).texOffs(40, 40)
                .addBox(-1.0F, -2.0F, -36.0F, 2.0F, 4.0F, 40.0F), PartPose.offset(-0.5F, 11.0F, 0.0F));
        PartDefinition left = body.addOrReplaceChild("fist_arm", CubeListBuilder.create().mirror().texOffs(72, 16)
                .addBox(-2.0F, -2.0F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.offset(7.0F, -10.0F, 0.0F));
        left.addOrReplaceChild("plate", CubeListBuilder.create().mirror().texOffs(0, 36)
                .addBox(3.0F, -3.0F, -3.5F, 2.0F, 9.0F, 7.0F), PartPose.ZERO);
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

    /** So far into its blow, walking so fast; or only the arm that strikes, whole as it is, if {@code armsOnly} is not 0. */
    @Override
    public void setupAnim(Myoo giant, float blow, float walks, float ageInTicks, float armsOnly, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        Myoo.Form form = giant.form();
        Myoo.Blow way = giant.way();
        boolean arm = form == Myoo.Form.ARM, plated = form != Myoo.Form.BARE, seen = !arm && armsOnly == 0.0F;
        body.skipDraw = !seen;
        head.visible = seen;
        rightLeg.visible = seen;
        leftLeg.visible = seen;
        skirt.visible = seen && plated;
        helmet.visible = plated;
        swordPlate.visible = plated;
        fistPlate.visible = plated;
        boolean hand = way == Myoo.Blow.FIST || way == Myoo.Blow.GRIP, waits = !arm && blow >= 1.0F;
        swordArm.visible = seen || !hand && !waits;
        fistArm.visible = seen || hand && !waits;
        float nod = headPitch * Mth.DEG_TO_RAD, rest = arm ? READY : AT_SIDE;
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.03F;
        swordArm.xRot = rest + breath;
        fistArm.xRot = -breath;
        fistArm.zRot = -0.1F;
        float step = Mth.sin(ageInTicks * 0.35F) * Math.min(1.0F, walks * 4.0F) * 0.6F;
        rightLeg.xRot = step;
        leftLeg.xRot = -step;
        switch (way) {
            case SWORD -> {
                float down = Mth.clamp((blow - UP) / (DOWN - UP), 0.0F, 1.0F) * Mth.clamp((1.0F - blow) * 4.0F, 0.0F, 1.0F);
                swordArm.xRot = swing(blow, rest) + (blow < 1.0F ? nod : 0.0F);
                sword.xRot = Mth.HALF_PI * 0.85F * down;
                body.xRot = arm ? 0.0F : LEANS * 0.5F * down;
            }
            case FIST -> {
                float out = blow < DOWN ? blow / DOWN : 2.0F * (1.0F - blow);
                fistArm.xRot = Mth.lerp(Math.min(1.0F, 3.0F * out), 0.4F * Math.min(1.0F, 4.0F * (1.0F - blow)), STRAIGHT + nod);
                if (arm) {
                    fistArm.z -= FLIES * out * Mth.cos(nod);
                    fistArm.x -= INWARD * out;
                    fistArm.y += LOW + FLIES * out * Mth.sin(nod);
                } else {
                    steps(out);
                    fistArm.xRot -= LEANS * out;
                }
            }
            case SWEEP -> {
                float there = Mth.clamp(blow / UP, 0.0F, 1.0F) * Mth.clamp((1.0F - blow) * 4.0F, 0.0F, 1.0F);
                body.yRot = there * Mth.lerp(Mth.clamp((blow - UP) / 0.4F, 0.0F, 1.0F), SWEEPS, -SWEEPS);
                body.xRot = there * LEANS * 0.5F;
                swordArm.xRot = Mth.lerp(there, rest, -1.15F);
                sword.xRot = Mth.HALF_PI * there;
            }
            case GRIP -> {
                float low = blow < SHUT ? blow / SHUT : blow < LIFTED ? 1.0F - (blow - SHUT) / (LIFTED - SHUT)
                        : blow < BEATEN ? (blow - LIFTED) / (BEATEN - LIFTED) : 1.0F;
                float out = blow < BEATEN ? Math.min(1.0F, blow / SHUT) : (1.0F - blow) / (1.0F - BEATEN);
                steps(out);
                body.xRot = Mth.lerp(low, LEANS, STOOPS) * out;
                fistArm.xRot = Mth.lerp(low, -1.4F, -1.6F) * out;
            }
        }
    }

    /** The whole giant steps and leans into a blow by so much. */
    private void steps(float out) {
        root.z -= LUNGES * out;
        body.xRot = LEANS * out;
        rightLeg.xRot = 0.6F * out;
        leftLeg.xRot = -0.6F * out;
    }

    /** How the sword arm is turned so far into a blow: up from where it rests, down, and back to rest. */
    private static float swing(float blow, float rest) {
        if (blow < UP) {
            return Mth.lerp(blow / UP, rest, RAISED);
        }
        return blow < DOWN ? Mth.lerp((blow - UP) / (DOWN - UP), RAISED, STRUCK)
                : Mth.lerp(Mth.clamp((blow - 0.7F) / 0.3F, 0.0F, 1.0F), STRUCK, rest);
    }
}
