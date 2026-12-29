package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** The Soul King's body: a head, a trunk in a white wrap, and nothing where his arms and legs would be. */
public final class SoulKingModel extends Model {
    private static final float FARTHEST = 0.9F;
    private final ModelPart root, head;

    public SoulKingModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.head = root.getChild("head");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 0).addBox(-4.5F, -8.6F, -3.5F, 9.0F, 9.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("trunk", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                // What is left at each shoulder and hip, bound up.
                .texOffs(24, 18).addBox(-6.0F, 0.5F, -1.5F, 2.0F, 3.0F, 3.0F).addBox(4.0F, 0.5F, -1.5F, 2.0F, 3.0F, 3.0F)
                .texOffs(36, 18).addBox(-3.8F, 12.0F, -1.5F, 3.0F, 2.0F, 3.0F).addBox(0.8F, 12.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 72, 36);
    }

    /** Turns his head this way, in radians, as far as a neck goes. */
    public void look(float yaw, float pitch) {
        head.yRot = Mth.clamp(yaw, -FARTHEST, FARTHEST);
        head.xRot = Mth.clamp(pitch, -FARTHEST, FARTHEST);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int colour) {
        root.render(poseStack, consumer, light, overlay, colour);
    }
}
