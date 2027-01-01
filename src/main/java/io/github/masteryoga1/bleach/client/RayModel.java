package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.RideBeast;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A sky ray: a flat body that hangs in the air on two great wings of three joints, two horns beside its mouth, and a long tail ({@code tools/art/rides.py} draws it). */
public final class RayModel extends RideModel {
    private static final int JOINTS = 3;

    private final ModelPart body;
    private final ModelPart[] right = new ModelPart[JOINTS], left = new ModelPart[JOINTS], tail = new ModelPart[JOINTS];

    public RayModel(ModelPart root) {
        super(root, root.getChild("body").getChild(CLOTH));
        body = root.getChild("body");
        for (int i = 0; i < JOINTS; i++) {
            right[i] = (i == 0 ? body : right[i - 1]).getChild("right_wing_" + i);
            left[i] = (i == 0 ? body : left[i - 1]).getChild("left_wing_" + i);
            tail[i] = (i == 0 ? body : tail[i - 1]).getChild("tail_" + i);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, -2.5F, -10.0F, 18.0F, 5.0F, 20.0F), PartPose.offset(0.0F, 14.5F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            body.addOrReplaceChild(name + "_horn", CubeListBuilder.create().texOffs(78, 0).mirror(side > 0).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F),
                    PartPose.offsetAndRotation(side * 7.0F, 0.6F, -9.5F, 0.15F, side * 0.25F, 0.0F));
            body.addOrReplaceChild(name + "_eye", CubeListBuilder.create().texOffs(98, 0).mirror(side > 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(side * 8.0F, -2.4F, -7.2F, 0.0F, side * -0.25F, 0.0F));
            PartDefinition inner = body.addOrReplaceChild(name + "_wing_0", CubeListBuilder.create().texOffs(0, 26).mirror(side > 0).addBox(side < 0 ? -12.0F : 0.0F, -1.5F, -8.0F, 12.0F, 3.0F, 16.0F), PartPose.offset(side * 8.5F, 0.0F, 0.0F));
            PartDefinition outer = inner.addOrReplaceChild(name + "_wing_1", CubeListBuilder.create().texOffs(58, 26).mirror(side > 0).addBox(side < 0 ? -11.0F : 0.0F, -1.0F, -5.5F, 11.0F, 2.0F, 11.0F), PartPose.offset(side * 11.5F, 0.0F, 1.0F));
            outer.addOrReplaceChild(name + "_wing_2", CubeListBuilder.create().texOffs(58, 40).mirror(side > 0).addBox(side < 0 ? -7.0F : 0.0F, -0.5F, -3.0F, 7.0F, 1.0F, 6.0F), PartPose.offset(side * 10.5F, 0.0F, 1.5F));
        }
        PartDefinition root = body.addOrReplaceChild("tail_0", CubeListBuilder.create().texOffs(0, 46).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 10.0F), PartPose.offset(0.0F, -0.4F, 9.5F));
        PartDefinition thin = root.addOrReplaceChild("tail_1", CubeListBuilder.create().texOffs(28, 48).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 9.5F));
        thin.addOrReplaceChild("tail_2", CubeListBuilder.create().texOffs(58, 48).addBox(-0.5F, -2.5F, 0.0F, 1.0F, 5.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 11.0F));

        PartDefinition cloth = body.addOrReplaceChild(CLOTH, CubeListBuilder.create().texOffs(0, 62).addBox(-9.5F, -3.0F, -2.5F, 19.0F, 6.0F, 8.0F), PartPose.ZERO);
        bow(cloth, PartPose.offset(0.0F, -2.9F, 8.0F), 76, 62, 58, 62, 90, 62);
        return LayerDefinition.create(mesh, 128, 80);
    }

    @Override
    public void setupAnim(RideBeast ray, float walked, float pace, float age, float headYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        boolean high = !ray.onGround();
        // In the air it beats its wings, slowly as it glides along, and on the ground they hang and ripple.
        float beat = age * (high ? 0.20F : 0.11F), wide = high ? 0.42F : 0.16F;
        body.y += Mth.sin(beat) * (high ? 1.4F : 0.7F);
        body.xRot = pace * 0.10F + Mth.clamp((float) (ray.yo - ray.getY()) * 0.9F, -0.45F, 0.45F);
        body.zRot = Mth.clamp(Mth.wrapDegrees(ray.getYRot() - ray.yRotO) * 0.05F, -0.5F, 0.5F);
        if (ray.bucks()) {
            body.xRot += Mth.sin(age * 0.7F) * 0.3F;
            body.zRot += Mth.sin(age * 0.5F) * 0.25F;
        }
        for (int i = 0; i < JOINTS; i++) {
            float bend = Mth.sin(beat - i * 0.75F) * wide * (1.0F + i * 0.25F) - (high ? 0.0F : 0.06F);
            right[i].zRot = bend;
            left[i].zRot = -bend;
            tail[i].yRot = Mth.sin(age * 0.09F - i * 0.8F) * 0.16F;
            tail[i].xRot = Mth.sin(beat - 1.2F - i * 0.7F) * 0.10F;
        }
    }
}
