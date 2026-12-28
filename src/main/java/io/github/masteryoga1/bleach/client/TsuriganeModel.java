package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Tsurigane;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Tsurigane: a bell in four rings, lip, waist, shoulder and crown, on two short legs, with long arms from its shoulder and
 * its striking-log across its right hand. It has no head to turn. The bell sways as it walks, as one does on its beam,
 * and its right arm comes over and down with the log at a blow. A placeholder until the mod has real art.
 */
public final class TsuriganeModel extends HierarchicalModel<Tsurigane> {
    private static final float STRIDE = 0.4F, LEG_SWING = 0.9F, ARM_SWING = 0.35F;
    /** How far the bell sways as it walks, and as it stands. */
    private static final float SWAY = 0.10F, BREATH = 0.015F;
    private static final float OVERHEAD = -2.6F;

    private final ModelPart root;
    private final ModelPart bell;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public TsuriganeModel(ModelPart root) {
        this.root = root;
        this.bell = root.getChild("bell");
        this.rightArm = bell.getChild("right_arm");
        this.leftArm = bell.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    /** The mesh on a 128 by 128 texture: 49 pixels to the crown, drawn larger by its renderer. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition bell = root.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -25.0F, -11.0F, 22.0F, 20.0F, 22.0F)
                .texOffs(0, 42).addBox(-13.0F, -5.0F, -13.0F, 26.0F, 5.0F, 26.0F)
                .texOffs(0, 73).addBox(-9.0F, -31.0F, -9.0F, 18.0F, 6.0F, 18.0F)
                .texOffs(72, 73).addBox(-5.0F, -35.0F, -5.0F, 10.0F, 4.0F, 10.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        bell.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(24, 97).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 22.0F, 6.0F)
                .texOffs(48, 97).addBox(-2.5F, 17.0F, -19.0F, 5.0F, 5.0F, 26.0F), PartPose.offset(-14.5F, -22.0F, 0.0F));
        bell.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(24, 97).mirror().addBox(-3.0F, -2.0F, -3.0F, 6.0F, 22.0F, 6.0F), PartPose.offset(14.5F, -22.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 97)
                .addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offset(-5.5F, 10.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 97).mirror()
                .addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offset(5.5F, 10.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Tsurigane tsurigane, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float stride = Mth.cos(limbSwing * STRIDE) * limbSwingAmount;
        rightLeg.xRot = stride * LEG_SWING;
        leftLeg.xRot = -stride * LEG_SWING;
        bell.zRot = Mth.sin(limbSwing * STRIDE) * limbSwingAmount * SWAY + Mth.sin(ageInTicks * 0.05F) * BREATH;
        leftArm.xRot = stride * ARM_SWING;
        rightArm.xRot = attackTime > 0.0F ? OVERHEAD * Mth.sin((1.0F - attackTime) * Mth.PI) : -stride * ARM_SWING;
    }
}
