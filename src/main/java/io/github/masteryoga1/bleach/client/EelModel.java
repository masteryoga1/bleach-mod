package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.RideEel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** A dune eel in pieces, each about its own middle on the ground: its head, one length of its body, its tail, the cloth over a length, and the bow ({@code tools/art/rides.py} draws them). */
public final class EelModel {
    public final ModelPart head, length, ridge, tail, cloth, bow;

    public EelModel(ModelPart root) {
        head = root.getChild("head");
        length = root.getChild("length");
        ridge = length.getChild("ridge");
        tail = root.getChild("tail");
        cloth = root.getChild(RideModel.CLOTH);
        bow = root.getChild("tie");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartPose ground = PartPose.offset(0.0F, 24.0F, 0.0F);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -14.0F, -9.0F, 16.0F, 14.0F, 17.0F)
                .texOffs(66, 0).addBox(-6.0F, -8.0F, -13.0F, 12.0F, 7.0F, 4.0F), ground);
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(66, 12).addBox(-0.5F, -5.0F, 0.0F, 1.0F, 6.0F, 12.0F), PartPose.offsetAndRotation(0.0F, -13.5F, -5.0F, 0.12F, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            head.addOrReplaceChild(name + "_eye", CubeListBuilder.create().texOffs(100, 0).mirror(side > 0).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(side * 7.0F, -11.5F, -6.0F, 0.0F, side * -0.3F, 0.0F));
            head.addOrReplaceChild(name + "_whisker", CubeListBuilder.create().texOffs(120, 0).mirror(side > 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(side * 5.5F, -4.5F, -12.5F, -0.5F, 0.0F, side * -0.8F));
            head.addOrReplaceChild(name + "_fin", CubeListBuilder.create().texOffs(94, 12).mirror(side > 0).addBox(side < 0 ? -7.0F : 0.0F, -0.5F, -2.5F, 7.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(side * 7.5F, -4.0F, 3.0F, 0.0F, side * -0.5F, side * 0.35F));
        }
        root.addOrReplaceChild("length", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-7.0F, -12.0F, -8.5F, 14.0F, 12.0F, 17.0F), ground)
                .addOrReplaceChild("ridge", CubeListBuilder.create().texOffs(66, 32).addBox(-0.5F, -3.0F, -6.0F, 1.0F, 4.0F, 12.0F), PartPose.offset(0.0F, -12.5F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-4.0F, -9.0F, -8.0F, 8.0F, 8.0F, 16.0F)
                .texOffs(50, 62).addBox(-0.5F, -14.0F, 4.0F, 1.0F, 14.0F, 12.0F), ground);
        root.addOrReplaceChild(RideModel.CLOTH, CubeListBuilder.create().texOffs(78, 62).addBox(-7.5F, -12.5F, -4.5F, 15.0F, 9.0F, 9.0F), ground);
        RideModel.bow(root.addOrReplaceChild("tie", CubeListBuilder.create(), ground), PartPose.offset(0.0F, -12.5F, 0.0F), 84, 50, 66, 50, 98, 50);
        return LayerDefinition.create(mesh, 128, 96);
    }

    /** Its whiskers wave, and the fins beside its head row as it swims. */
    void move(RideEel eel, float age, float pace) {
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            ModelPart whisker = head.getChild(name + "_whisker"), fin = head.getChild(name + "_fin");
            whisker.resetPose();
            fin.resetPose();
            whisker.xRot += (float) Math.sin(age * 0.13F + side) * 0.18F - pace * 0.5F;
            fin.yRot += side * (float) Math.sin(age * (0.10F + 0.35F * pace)) * (0.15F + 0.3F * pace);
        }
    }
}
