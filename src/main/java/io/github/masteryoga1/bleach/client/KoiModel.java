package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Koi;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A koi: head, body and a tail in two parts, which bend one after the other. Its boxes are those of {@code tools/art/pond.py}. */
final class KoiModel extends HierarchicalModel<Koi> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    KoiModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 8.0F), PartPose.offset(0.0F, 21.5F, -0.5F));
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 0).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.1F, -4.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 13).addBox(-1.0F, -1.5F, 0.0F, 2.0F, 3.0F, 4.0F), PartPose.offset(0.0F, -0.3F, 4.0F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create().texOffs(24, 8).addBox(0.0F, -3.0F, 0.0F, 0.0F, 6.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 3.5F));
        body.addOrReplaceChild("top_fin", CubeListBuilder.create().texOffs(36, 8).addBox(0.0F, -2.0F, 0.0F, 0.0F, 2.0F, 6.0F), PartPose.offset(0.0F, -2.0F, -2.5F));
        body.addOrReplaceChild("right_fin", CubeListBuilder.create().texOffs(40, 0).addBox(-4.0F, 0.0F, 0.0F, 4.0F, 0.0F, 3.0F), PartPose.offset(-1.9F, 1.2F, -3.0F));
        body.addOrReplaceChild("left_fin", CubeListBuilder.create().texOffs(40, 0).mirror().addBox(0.0F, 0.0F, 0.0F, 4.0F, 0.0F, 3.0F), PartPose.offset(1.9F, 1.2F, -3.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Koi koi, float walk, float pace, float age, float headYaw, float headPitch) {
        // The faster it swims, the wider it bends; at rest it only fans with its fins.
        float wide = koi.isInWater() ? 0.12F + 0.4F * Math.min(1.0F, pace * 1.6F) : 0.6F;
        float beat = age * (koi.isInWater() ? 0.35F : 0.9F) + koi.getId();
        head.yRot = 0.35F * wide * Mth.sin(beat + 1.6F);
        tail.yRot = wide * Mth.sin(beat);
        tailFin.yRot = 1.5F * wide * Mth.sin(beat - 0.9F);
        float fan = 0.25F * Mth.sin(age * 0.16F + koi.getId());
        rightFin.zRot = -0.45F - fan;
        leftFin.zRot = 0.45F + fan;
        rightFin.yRot = 0.35F;
        leftFin.yRot = -0.35F;
    }
}
