package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.HellButterfly;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A Hell Butterfly: a thin black body with two feelers, between two swallowtail wings that beat as it flies and, once it
 * has settled, open and close slowly over its back. A placeholder until the mod has real art.
 */
public final class HellButterflyModel extends HierarchicalModel<HellButterfly> {
    /** How fast its wings beat as it flies, how far either way, and about what lift, in radians. */
    private static final float BEAT_RATE = 0.9F;
    private static final float BEAT = 0.85F;
    private static final float BEAT_LIFT = 0.35F;
    /** The same once it has settled: slowly, from nearly closed over its back to half open. */
    private static final float REST_RATE = 0.09F;
    private static final float REST = 0.45F;
    private static final float REST_LIFT = 0.9F;
    /** How far its body bobs as it flies, in pixels: down as the wings come up. */
    private static final float BOB = 0.8F;

    /**
     * The one face drawn of a wing or the feelers, seen from both sides: a flat box's two lie in one place and flicker
     * through each other. A model hangs upside down until it is drawn, so its lower face is the one on top.
     */
    private static final Set<Direction> TOP = EnumSet.of(Direction.DOWN);

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;

    public HellButterflyModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
    }

    /** The mesh on a 32 by 16 texture, its body lying on its feet at y = 24. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.5F, -0.5F, -2.5F, 1.0F, 1.0F, 5.0F)
                .texOffs(14, 0).addBox(-1.5F, -0.5F, -4.5F, 3.0F, 0.0F, 2.0F, TOP), PartPose.offset(0.0F, 23.5F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-5.0F, 0.0F, -3.0F, 5.0F, 0.0F, 7.0F, TOP), PartPose.offset(-0.5F, -0.5F, 0.0F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 8).mirror()
                .addBox(0.0F, 0.0F, -3.0F, 5.0F, 0.0F, 7.0F, TOP), PartPose.offset(0.5F, -0.5F, 0.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HellButterfly butterfly, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float lift;
        if (butterfly.isSettled()) {
            lift = REST_LIFT + Mth.cos(ageInTicks * REST_RATE) * REST;
        } else {
            float beat = Mth.cos(ageInTicks * BEAT_RATE);
            lift = BEAT_LIFT + beat * BEAT;
            body.y += beat * BOB - BOB;
        }
        // The right wing reaches to -x, so a positive turn about z raises its tip; the left wing's is the other way.
        rightWing.zRot = lift;
        leftWing.zRot = -lift;
    }
}
