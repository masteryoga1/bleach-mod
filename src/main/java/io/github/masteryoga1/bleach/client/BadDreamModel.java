package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.story.BadDream;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A bad dream: a ball of smoke with a face, and a curl of smoke on top and behind. */
public final class BadDreamModel extends HierarchicalModel<BadDream> {
    private final ModelPart root, ball, curl, tail;

    public BadDreamModel(ModelPart root) {
        this.root = root;
        ball = root.getChild("ball");
        curl = ball.getChild("curl");
        tail = ball.getChild("tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition ball = mesh.getRoot().addOrReplaceChild("ball", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -4.0F, -5.0F, 10.0F, 8.0F, 10.0F)
                .texOffs(0, 18).addBox(-4.0F, -5.5F, -4.0F, 8.0F, 2.0F, 8.0F).texOffs(0, 28).addBox(-4.0F, 3.5F, -4.0F, 8.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 15.5F, 0.0F));
        PartDefinition curl = ball.addOrReplaceChild("curl", CubeListBuilder.create().texOffs(40, 0).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, -5.0F, 0.5F));
        curl.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(40, 7).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.5F, -2.6F, 0.5F));
        PartDefinition tail = ball.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(40, 12).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 2.0F, 4.0F));
        tail.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(40, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.8F, 3.4F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BadDream dream, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - Mth.floor(ageInTicks), swollen = dream.swollen(partial);
        ball.y += Mth.sin(ageInTicks * 0.14F) * 0.8F;
        ball.yRot = Mth.clamp(headYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        ball.xRot = Mth.clamp(headPitch, -45.0F, 45.0F) * Mth.DEG_TO_RAD;
        ball.zRot = dream.isDizzy() ? Mth.sin(ageInTicks * 0.5F) * 0.35F : Mth.sin(ageInTicks * 0.07F) * 0.08F + (swollen > 0.3F ? Mth.sin(ageInTicks * 2.4F) * 0.06F : 0.0F);
        ball.xScale = ball.zScale = 1.0F + 0.35F * swollen;
        ball.yScale = 1.0F + 0.25F * swollen;
        curl.zRot = Mth.sin(ageInTicks * 0.2F) * 0.3F;
        curl.xRot = -0.2F;
        curl.getChild("tip").zRot = Mth.sin(ageInTicks * 0.2F - 0.9F) * 0.5F;
        tail.yRot = Mth.sin(ageInTicks * 0.25F) * 0.4F;
        tail.xRot = 0.3F;
        tail.getChild("tip").yRot = Mth.sin(ageInTicks * 0.25F - 0.8F) * 0.5F;
    }
}
