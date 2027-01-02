package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.story.Mugi;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Little Mugi the baku: round, with a short trunk, as those who eat dreams are drawn in old books. Its parts are named as those of the
 * little spirits are ({@link SpiritPetModel}). {@code tools/art/story.py} draws its sheet, and the cloud it lies on.
 */
public final class MugiModel extends HierarchicalModel<Mugi> {
    private static final String[] LEGS = {"right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};

    private final ModelPart root, head, trunk, tail;
    private final ModelPart[] legs = new ModelPart[LEGS.length];

    public MugiModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        trunk = head.getChild("trunk");
        tail = root.getChild("body").getChild("tail");
        for (int leg = 0; leg < LEGS.length; leg++) {
            legs[leg] = root.getChild(LEGS[leg]);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        baku(mesh.getRoot());
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A baku on its four feet. */
    static void baku(PartDefinition root) {
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -2.5F, -3.5F, 6.0F, 5.0F, 7.0F), PartPose.offset(0.0F, 19.0F, 1.5F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.5F, -4.0F, 6.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 17.5F, -2.0F));
        PartDefinition trunk = head.addOrReplaceChild("trunk", CubeListBuilder.create().texOffs(22, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        trunk.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(22, 5).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 1.6F, 0.0F, -0.5F, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "right_ear" : "left_ear", CubeListBuilder.create().texOffs(30, 0).mirror(side > 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.3F, -3.0F, -0.5F, 0.0F, 0.0F, side * 0.35F));
            head.addOrReplaceChild(side < 0 ? "right_tusk" : "left_tusk", CubeListBuilder.create().texOffs(30, 3).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(side * 1.7F, 0.9F, -3.9F, -0.3F, 0.0F, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(26, 16).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -1.5F, 3.3F, 0.6F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tuft", CubeListBuilder.create().texOffs(26, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 2.5F));
        for (int leg = 0; leg < LEGS.length; leg++) {
            root.addOrReplaceChild(LEGS[leg], CubeListBuilder.create().texOffs(26, 11).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                    PartPose.offset(leg % 2 == 0 ? -1.8F : 1.8F, 21.0F, leg < 2 ? -0.7F : 3.7F));
        }
    }

    public static LayerDefinition createCloud() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, 0.0F, -5.0F, 12.0F, 4.0F, 10.0F), PartPose.offset(0.0F, 21.5F, 1.0F));
        root.addOrReplaceChild("puff_right", CubeListBuilder.create().texOffs(0, 14).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.offset(-5.5F, 23.5F, -1.5F));
        root.addOrReplaceChild("puff_left", CubeListBuilder.create().texOffs(0, 14).mirror().addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.offset(5.8F, 23.2F, 2.5F));
        root.addOrReplaceChild("puff_back", CubeListBuilder.create().texOffs(24, 14).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(-2.5F, 22.6F, 6.3F));
        root.addOrReplaceChild("puff_front", CubeListBuilder.create().texOffs(24, 14).mirror().addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(2.6F, 24.4F, -4.4F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Mugi mugi, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = Mth.clamp(headYaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(headPitch, -35.0F, 35.0F) * Mth.DEG_TO_RAD;
        head.zRot = Mth.sin(ageInTicks * 0.05F) * 0.06F;
        trunk.xRot = -0.1F + Mth.sin(ageInTicks * 0.13F) * 0.14F;
        trunk.zRot = Mth.sin(ageInTicks * 0.09F) * 0.1F;
        tail.yRot = Mth.sin(ageInTicks * 0.3F) * 0.5F;
        // It lies on its belly on the cloud, with its feet to all sides.
        for (int leg = 0; leg < legs.length; leg++) {
            legs[leg].xRot = (leg < 2 ? -0.9F : 0.9F) + Mth.sin(ageInTicks * 0.1F + leg) * 0.06F;
            legs[leg].zRot = leg % 2 == 0 ? 0.35F : -0.35F;
            legs[leg].y -= 0.6F;
        }
        float bite = mugi.bite(ageInTicks - Mth.floor(ageInTicks));
        if (bite < 1.0F) {
            // The trunk goes up, and down with what it has caught.
            trunk.xRot -= Mth.sin(bite * Mth.PI) * 1.6F;
            head.xRot -= Mth.sin(bite * Mth.PI) * 0.35F;
        }
    }
}
