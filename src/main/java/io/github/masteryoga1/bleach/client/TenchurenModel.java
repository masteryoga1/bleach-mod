package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Tenchuren;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** The Tenchūren: a square white pillar with a red post at each corner, on a base and under a stepped golden cap. A placeholder. */
public final class TenchurenModel extends HierarchicalModel<Tenchuren> {
    private final ModelPart root;

    public TenchurenModel(ModelPart root) {
        this.root = root;
    }

    /** The mesh on a 128 by 128 texture, standing on its base at y = 24. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder pillar = CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -49.0F, -11.0F, 22.0F, 46.0F, 22.0F)
                .texOffs(0, 68).addBox(-13.0F, -3.0F, -13.0F, 26.0F, 3.0F, 26.0F)
                .texOffs(0, 68).addBox(-13.0F, -52.0F, -13.0F, 26.0F, 3.0F, 26.0F)
                .texOffs(0, 97).addBox(-8.0F, -57.0F, -8.0F, 16.0F, 5.0F, 16.0F)
                .texOffs(88, 0).addBox(-2.0F, -63.0F, -2.0F, 4.0F, 6.0F, 4.0F);
        for (float x : new float[] {-12.5F, 9.5F}) {
            for (float z : new float[] {-12.5F, 9.5F}) {
                pillar.texOffs(104, 0).addBox(x, -49.0F, z, 3.0F, 46.0F, 3.0F);
            }
        }
        mesh.getRoot().addOrReplaceChild("pillar", pillar, PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Tenchuren pillar, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }
}
