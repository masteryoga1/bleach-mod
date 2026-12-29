package io.github.masteryoga1.bleach.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Bawabawa in three pieces, each about its own middle on the ground: the horned head, one length of the body, and the tail. */
public final class BawabawaModel {
    public final ModelPart head, length, tail;

    public BawabawaModel(ModelPart root) {
        head = root.getChild("head");
        length = root.getChild("length");
        tail = root.getChild("tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(104, 0).addBox(-14.0F, -26.0F, -14.0F, 28.0F, 26.0F, 28.0F)
                .texOffs(0, 50).addBox(-12.0F, -25.0F, -16.0F, 24.0F, 16.0F, 2.0F)
                .texOffs(52, 50).addBox(-10.0F, -8.5F, -19.0F, 20.0F, 7.0F, 6.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = head.addOrReplaceChild(side > 0 ? "left_horn" : "right_horn", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(216, 0).addBox(-2.5F, -12.0F, -2.5F, 5.0F, 12.0F, 5.0F),
                    PartPose.offsetAndRotation(side * 11.0F, -23.0F, -11.0F, 0.35F, 0.0F, side * 0.7F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(216, 17).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 10.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, -11.0F, 0.0F, 0.2F, 0.0F, side * -0.8F));
        }
        root.addOrReplaceChild("length", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-13.0F, -24.0F, -13.0F, 26.0F, 24.0F, 26.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-8.0F, -16.0F, -13.0F, 16.0F, 16.0F, 26.0F)
                .texOffs(84, 68).addBox(-1.0F, -20.0F, 7.0F, 2.0F, 20.0F, 16.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}
