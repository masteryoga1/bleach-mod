package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Nelliel;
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
 * Nelliel grown up: long wavy hair to her waist, the ram's skull of her mask whole on her head, white uniform and a blade.
 * Released she is an ibex below the waist, with plates on her shoulders, larger horns and a lance pointed at both ends.
 */
public final class NellielModel extends HierarchicalModel<Nelliel> {
    /** How much higher her waist is on four legs, in sixteenths. */
    private static final float RISE = 7.0F;

    private final ModelPart root, upper, head, rightArm, leftArm, hair, rightLeg, leftLeg, skirt, beast, blade, lance;
    private final ModelPart[] hooves = new ModelPart[4];

    public NellielModel(ModelPart root) {
        this.root = root;
        upper = root.getChild("upper");
        head = upper.getChild("head");
        rightArm = upper.getChild("right_arm");
        leftArm = upper.getChild("left_arm");
        hair = upper.getChild("hair");
        skirt = upper.getChild("skirt");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        beast = root.getChild("beast");
        blade = rightArm.getChild("blade");
        lance = rightArm.getChild("lance");
        for (int i = 0; i < 4; i++) {
            hooves[i] = beast.getChild("hoof_" + i);
        }
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                .texOffs(40, 32).addBox(-3.5F, -10.5F, -3.2F, 7.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition head = upper.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition skull = head.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(88, 0).addBox(-2.0F, -1.0F, -5.6F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -8.2F, -0.4F, -0.1F, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            // A ram's horn: up and back, down behind the ear, and forward to a point.
            PartDefinition horn = skull.addOrReplaceChild(left ? "left_horn" : "right_horn", CubeListBuilder.create().mirror(left)
                    .texOffs(64, 9).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(side * 3.6F, -0.6F, -1.0F, 0.35F, side * 0.5F, 0.0F));
            PartDefinition down = horn.addOrReplaceChild("down", CubeListBuilder.create().mirror(left)
                    .texOffs(80, 9).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.05F)), PartPose.offsetAndRotation(0.0F, -1.8F, 4.4F, 0.15F, 0.0F, 0.0F));
            down.addOrReplaceChild("tip", CubeListBuilder.create().mirror(left)
                    .texOffs(88, 9).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 5.4F, 0.4F, -0.4F, 0.0F, 0.0F));
            PartDefinition arm = upper.addOrReplaceChild(left ? "left_arm" : "right_arm", CubeListBuilder.create().mirror(left)
                    .texOffs(40, 16).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F), PartPose.offset(side * 5.5F, -10.0F, 0.0F));
            arm.addOrReplaceChild("plate", CubeListBuilder.create().mirror(left).texOffs(64, 18).addBox(-2.5F, -2.8F, -2.8F, 5.0F, 4.0F, 5.6F),
                    PartPose.rotation(0.0F, 0.0F, side * 0.2F));
            root.addOrReplaceChild(left ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(left)
                    .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(side * 1.9F, 12.0F, 0.0F));
        }
        upper.addOrReplaceChild("hair", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 9.0F, 2.0F)
                .texOffs(22, 34).addBox(-4.0F, 9.0F, 0.3F, 8.0F, 6.0F, 1.0F), PartPose.offset(0.0F, -14.0F, 2.6F));
        upper.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(0, 48).addBox(-4.5F, -1.0F, -2.5F, 9.0F, 7.0F, 5.0F), PartPose.ZERO);
        PartDefinition arm = upper.getChild("right_arm");
        arm.addOrReplaceChild("blade", CubeListBuilder.create()
                .texOffs(120, 0).addBox(-0.5F, -19.0F, -0.5F, 1.0F, 16.0F, 1.0F)
                .texOffs(112, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 1.0F, 2.0F)
                .texOffs(112, 4).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -1.0F, Mth.HALF_PI, 0.0F, 0.0F));
        PartDefinition lance = arm.addOrReplaceChild("lance", CubeListBuilder.create().texOffs(120, 20).addBox(-0.5F, -14.0F, -0.5F, 1.0F, 28.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.0F));
        for (int end = 0; end < 2; end++) {
            lance.addOrReplaceChild("end_" + end, CubeListBuilder.create()
                    .texOffs(100, 20).addBox(-2.0F, -20.0F, -2.0F, 4.0F, 7.0F, 4.0F)
                    .texOffs(100, 31).addBox(-1.0F, -27.0F, -1.0F, 2.0F, 7.0F, 2.0F), PartPose.rotation(end * Mth.PI, 0.0F, 0.0F));
        }
        PartDefinition beast = root.addOrReplaceChild("beast", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-4.5F, -4.5F, -3.0F, 9.0F, 9.0F, 19.0F), PartPose.offset(0.0F, 9.5F, 0.0F));
        for (int i = 0; i < 4; i++) {
            beast.addOrReplaceChild("hoof_" + i, CubeListBuilder.create().mirror(i % 2 == 1)
                    .texOffs(56, 64).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                    .texOffs(70, 64).addBox(-1.0F, 7.0F, -1.0F, 2.0F, 5.5F, 2.0F), PartPose.offset(i % 2 == 0 ? -3.2F : 3.2F, 2.0F, i < 2 ? -1.2F : 14.2F));
        }
        beast.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(78, 64).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 15.5F, 0.6F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Nelliel her, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean released = her.isReleased();
        beast.visible = released;
        rightLeg.visible = leftLeg.visible = skirt.visible = !released;
        rightArm.getChild("plate").visible = leftArm.getChild("plate").visible = released;
        float much = Math.min(1.0F, limbSwingAmount), partial = age - her.tickCount;
        head.setRotation(headPitch * Mth.DEG_TO_RAD, headYaw * Mth.DEG_TO_RAD, 0.0F);
        hair.xRot = 0.08F + much * 0.35F + Mth.sin(age * 0.08F) * 0.03F;
        float grown = released ? 1.35F : 1.0F;
        ModelPart skull = head.getChild("skull");
        for (ModelPart horn : new ModelPart[] {skull.getChild("left_horn"), skull.getChild("right_horn")}) {
            horn.xScale = horn.yScale = horn.zScale = grown;
        }
        rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.3F * much;
        leftLeg.xRot = -rightLeg.xRot;
        rightArm.xRot = -rightLeg.xRot * 0.8F;
        leftArm.xRot = rightLeg.xRot * 0.8F;
        rightArm.zRot = 0.08F + Mth.cos(age * 0.09F) * 0.04F;
        leftArm.zRot = -rightArm.zRot;
        if (released) {
            upper.y -= RISE;
            upper.xRot = 0.1F * much;
            for (int i = 0; i < 4; i++) {
                // A gallop: the fore legs one after the other, then the hind.
                hooves[i].xRot = Mth.cos(limbSwing * 0.5F + (i < 2 ? 0.0F : Mth.PI) + (i % 2) * 0.7F) * 1.1F * much;
            }
            beast.xRot = Mth.sin(limbSwing * 0.5F) * 0.06F * much;
            leftArm.xRot = -0.3F;
        }
        Nelliel.Act act = her.act();
        float since = her.actAge(partial);
        boolean away = act == Nelliel.Act.THROWS && since >= Nelliel.TELL_TICKS;
        blade.visible = !released && her.isArmed();
        lance.visible = released && !away;
        if (her.isArmed()) {
            float blow = Mth.sin(Mth.sqrt(attackTime) * Mth.PI);
            rightArm.setRotation(-0.8F - 1.5F * (attackTime > 0.0F ? 1.0F - attackTime : 0.0F) + blow * 0.5F, -blow * 0.5F, 0.0F);
        }
        if (act == Nelliel.Act.THROWS) {
            float told = Mth.clamp(since / 10.0F, 0.0F, 1.0F);
            if (away) {
                rightArm.setRotation(-1.5F, -0.3F, 0.0F);
                upper.yRot = -0.4F;
            } else {
                rightArm.setRotation(-2.7F * told, 0.0F, 0.3F * told);
                lance.setRotation(Mth.HALF_PI + 1.15F * told + Mth.PI, 0.0F, 0.0F);
                lance.yRot = age * 0.9F * told; // It spins faster and faster in her hand.
                leftArm.setRotation(-1.5F * told, 0.3F, 0.0F);
                upper.yRot = 0.5F * told;
            }
        } else if (act == Nelliel.Act.SWALLOWS) {
            leftArm.setRotation(-1.5F, 0.35F, 0.0F);
            head.xRot += since < 8.0F ? 0.25F : -0.15F;
        }
    }
}
