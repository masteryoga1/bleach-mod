package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.RideBeast;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A great boar: high at the shoulder, with a mane, a long head and four tusks ({@code tools/art/rides.py} draws it). Its cloth
 * and the bow on its back are parts by themselves, drawn in the colour it was dyed, and only on one that is somebody's.
 */
public final class BoarModel extends HierarchicalModel<RideBeast> {
    /** The steps of its legs over the ground it covers, and how far they swing. */
    private static final float STRIDE = 0.62F, SWING = 0.95F;
    /** The pace from which it gallops: both legs of a pair go together then. */
    private static final float GALLOPS = 0.75F;
    private static final String CLOTH = "cloth";

    private final ModelPart root, body, head, mane, tail, cloth, rightEar, leftEar, rightFront, leftFront, rightHind, leftHind;

    public BoarModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        mane = body.getChild("mane");
        tail = body.getChild("tail");
        cloth = body.getChild(CLOTH);
        rightEar = head.getChild("right_ear");
        leftEar = head.getChild("left_ear");
        rightFront = root.getChild("right_front_leg");
        leftFront = root.getChild("left_front_leg");
        rightHind = root.getChild("right_hind_leg");
        leftHind = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -11.0F, -12.0F, 18.0F, 17.0F, 13.0F)
                .texOffs(62, 0).addBox(-7.5F, -8.5F, 1.0F, 15.0F, 14.0F, 12.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
        body.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(48, 30).addBox(-1.0F, -3.0F, -10.0F, 2.0F, 4.0F, 20.0F),
                PartPose.offsetAndRotation(0.0F, -10.6F, -2.0F, -0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(104, 44).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 13.0F, 0.5F, 0.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-6.0F, -5.0F, -11.0F, 12.0F, 11.0F, 12.0F)
                .texOffs(0, 53).addBox(-3.5F, -1.0F, -17.0F, 7.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.2F, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            head.addOrReplaceChild(name + "_ear", CubeListBuilder.create().texOffs(92, 44).mirror(side > 0).addBox(-2.0F, -5.0F, -0.5F, 4.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 4.5F, -4.4F, -2.5F, 0.15F, 0.0F, side * 0.5F));
            // The great tusks, out of its lower jaw and up; and the small ones behind them.
            PartDefinition tusk = head.addOrReplaceChild(name + "_tusk", CubeListBuilder.create().texOffs(112, 37).mirror(side > 0).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 4.0F, 3.6F, -13.5F, 0.0F, side * -0.5F, 0.0F));
            tusk.addOrReplaceChild("point", CubeListBuilder.create().texOffs(112, 30).mirror(side > 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, 0.6F, -1.4F, -0.35F, 0.0F, side * 0.25F));
            head.addOrReplaceChild(name + "_small_tusk", CubeListBuilder.create().texOffs(120, 30).mirror(side > 0).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 3.9F, 2.6F, -11.6F, -0.2F, 0.0F, side * 0.4F));
        }

        // A cloth over its back, and on its rump the great bow.
        PartDefinition cloth = body.addOrReplaceChild(CLOTH, CubeListBuilder.create().texOffs(26, 54).addBox(-8.0F, -9.0F, 1.0F, 16.0F, 9.0F, 7.0F), PartPose.ZERO);
        PartDefinition bow = cloth.addOrReplaceChild("bow", CubeListBuilder.create().texOffs(96, 54).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, -8.9F, 10.5F));
        for (int side = -1; side <= 1; side += 2) {
            bow.addOrReplaceChild(side < 0 ? "right_loop" : "left_loop", CubeListBuilder.create().texOffs(74, 54).mirror(side > 0).addBox(side < 0 ? -6.0F : 0.0F, -2.5F, -1.0F, 6.0F, 5.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 1.0F, -0.8F, 0.0F, 0.0F, side * 0.2F, side * -0.35F));
            bow.addOrReplaceChild(side < 0 ? "right_end" : "left_end", CubeListBuilder.create().texOffs(110, 54).mirror(side > 0).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 1.3F, 0.4F, 1.2F, 0.55F, 0.0F, side * -0.3F));
        }

        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            root.addOrReplaceChild(name + "_front_leg", CubeListBuilder.create().texOffs(92, 30).mirror(side > 0).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(side * 5.6F, 16.0F, -7.0F));
            root.addOrReplaceChild(name + "_hind_leg", CubeListBuilder.create().texOffs(92, 30).mirror(side > 0).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(side * 4.6F, 16.0F, 9.0F));
        }
        return LayerDefinition.create(mesh, 128, 80);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** All but the cloth, or the cloth alone. */
    void show(boolean dyed) {
        root.getAllParts().forEach(part -> part.skipDraw = dyed);
        cloth.getAllParts().forEach(part -> part.skipDraw = !dyed);
    }

    @Override
    public void setupAnim(RideBeast boar, float walked, float pace, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float step = walked * STRIDE, gallop = Mth.clamp((pace - GALLOPS) * 5.0F, 0.0F, 1.0F);
        // At a trot the legs go crosswise, at a gallop the front ones together and the hind ones after them.
        rightFront.xRot = swing(step, 0.0F, 0.25F, gallop) * pace;
        leftFront.xRot = swing(step, Mth.PI, -0.25F, gallop) * pace;
        rightHind.xRot = swing(step, Mth.PI, Mth.PI - 0.5F, gallop) * pace;
        leftHind.xRot = swing(step, 0.0F, Mth.PI - 0.9F, gallop) * pace;
        float leap = Mth.sin(step + 0.6F) * gallop;
        body.xRot = leap * 0.09F;
        body.y += Mth.cos(step) * 0.7F * gallop + Mth.sin(age * 0.07F) * 0.12F;
        if (boar.bucks()) {
            body.xRot += Mth.sin(age * 0.8F) * 0.3F;
            body.zRot = Mth.sin(age * 0.55F) * 0.14F;
            head.zRot = Mth.sin(age * 0.9F) * 0.25F;
        }
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F - leap * 0.12F + Mth.sin(step * 2.0F) * 0.05F * pace;
        head.yRot = Mth.clamp(headYaw, -50.0F, 50.0F) * Mth.DEG_TO_RAD;
        // An ear twitches now and then, and both flap as it runs.
        float twitch = Mth.sin(age * 0.05F) > 0.97F ? Mth.sin(age * 1.9F) * 0.3F : 0.0F;
        rightEar.zRot -= twitch + Math.abs(Mth.sin(step)) * 0.35F * pace;
        leftEar.zRot += Math.abs(Mth.sin(step)) * 0.35F * pace;
        tail.zRot = Mth.sin(age * 0.12F) * 0.35F;
        tail.xRot += pace * 0.9F;
        mane.xRot += Mth.sin(step * 2.0F) * 0.02F * pace;
    }

    private static float swing(float step, float trot, float gallop, float share) {
        return Mth.lerp(share, Mth.cos(step + trot), Mth.cos(step + gallop) * 1.15F) * SWING;
    }
}
