package io.github.masteryoga1.bleach.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The shapes of what stands and lies about in the story adventure. All stand on the floor at 24, as a mob does. */
final class StoryThingModels {
    /** Half the width of the opening of a door, and from where to where it goes up, in the model's own measure. */
    static final float DOOR_HALF = 10.0F, DOOR_TOP = -14.0F, DOOR_FOOT = 22.0F;

    private StoryThingModels() {
    }

    /** A ball, as round as boxes may be. */
    static LayerDefinition yarn() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition ball = mesh.getRoot().addOrReplaceChild("ball", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 0).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 1.0F, 6.0F).texOffs(32, 0).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 1.0F, 6.0F), PartPose.offset(0.0F, 19.0F, 0.0F));
        for (int side = 0; side < 4; side++) {
            ball.addOrReplaceChild("side_" + side, CubeListBuilder.create().texOffs(32, 8).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 1.0F), PartPose.rotation(0.0F, side * Mth.HALF_PI, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition lamp() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("stand", CubeListBuilder.create().texOffs(28, 16).addBox(-4.0F, 22.0F, -4.0F, 8.0F, 2.0F, 8.0F).texOffs(0, 17).addBox(-1.0F, 8.0F, -1.0F, 2.0F, 14.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("light", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -2.0F, -3.5F, 7.0F, 10.0F, 7.0F).texOffs(28, 0).addBox(-4.5F, -3.0F, -4.5F, 9.0F, 1.0F, 9.0F)
                .texOffs(28, 10).addBox(-2.5F, -4.0F, -2.5F, 5.0F, 1.0F, 5.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 40);
    }

    static LayerDefinition wheel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder frame = CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, 20.0F, -2.0F, 16.0F, 1.0F, 4.0F);
        for (float x : new float[] {-7.5F, 6.5F}) {
            for (float z : new float[] {-2.0F, 1.0F}) {
                frame.texOffs(0, 6).addBox(x, 21.0F, z, 1.0F, 3.0F, 1.0F);
            }
        }
        frame.texOffs(6, 6).addBox(2.5F, 11.0F, -2.0F, 1.0F, 9.0F, 1.0F).texOffs(6, 6).addBox(2.5F, 11.0F, 1.0F, 1.0F, 9.0F, 1.0F).texOffs(6, 6).addBox(-6.5F, 13.0F, -0.5F, 1.0F, 7.0F, 1.0F);
        root.addOrReplaceChild("frame", frame, PartPose.ZERO);
        root.addOrReplaceChild("spindle", CubeListBuilder.create().texOffs(12, 6).addBox(-2.5F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F).texOffs(26, 6).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-6.0F, 12.5F, 0.0F));
        root.addOrReplaceChild("wheel", CubeListBuilder.create().texOffs(0, 20).addBox(-7.5F, -7.5F, 0.0F, 15.0F, 15.0F, 0.0F), PartPose.offset(3.0F, 11.5F, 0.0F));
        return LayerDefinition.create(mesh, 64, 40);
    }

    /** A soft one, thicker in the middle. */
    static LayerDefinition pillow() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("pillow", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -3.0F, -5.0F, 14.0F, 3.0F, 10.0F).texOffs(0, 14).addBox(-5.5F, -4.0F, -3.5F, 11.0F, 5.0F, 7.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** As long as a man is high, its point down. */
    static LayerDefinition feather() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("feather", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -26.0F, 0.0F, 8.0F, 26.0F, 0.0F).texOffs(18, 0).addBox(-0.5F, -25.0F, -0.5F, 1.0F, 27.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    /** The frame alone: what one sees in it is drawn by {@link StoryThingRenderer}. */
    static LayerDefinition door() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("frame", CubeListBuilder.create().texOffs(0, 0).addBox(-DOOR_HALF - 3.0F, DOOR_TOP, -1.5F, 3.0F, 38.0F, 3.0F).texOffs(0, 0).mirror().addBox(DOOR_HALF, DOOR_TOP, -1.5F, 3.0F, 38.0F, 3.0F).mirror(false)
                .texOffs(12, 0).addBox(-DOOR_HALF - 3.0F, DOOR_TOP - 4.0F, -2.0F, 26.0F, 4.0F, 4.0F).texOffs(12, 8).addBox(-9.0F, DOOR_TOP - 6.0F, -1.5F, 18.0F, 2.0F, 3.0F)
                .texOffs(12, 13).addBox(-DOOR_HALF - 3.0F, DOOR_FOOT, -3.0F, 26.0F, 2.0F, 6.0F).texOffs(12, 21).addBox(-4.0F, DOOR_TOP - 14.5F, -0.5F, 8.0F, 8.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 80, 44);
    }
}
