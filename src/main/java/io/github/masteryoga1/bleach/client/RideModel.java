package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.RideBeast;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The body of a beast to ride. Its cloth and its bow are a part by themselves, drawn in the colour they were dyed, and only on one that is somebody's. */
abstract class RideModel extends HierarchicalModel<RideBeast> {
    static final String CLOTH = "cloth";

    private final ModelPart root, cloth;

    RideModel(ModelPart root, ModelPart cloth) {
        this.root = root;
        this.cloth = cloth;
    }

    /** Ties a great bow there, its boxes at these places of the sheet. */
    static void bow(PartDefinition cloth, PartPose where, int knotX, int knotY, int loopX, int loopY, int endX, int endY) {
        PartDefinition bow = cloth.addOrReplaceChild("bow", CubeListBuilder.create().texOffs(knotX, knotY).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F), where);
        for (int side = -1; side <= 1; side += 2) {
            bow.addOrReplaceChild(side < 0 ? "right_loop" : "left_loop", CubeListBuilder.create().texOffs(loopX, loopY).mirror(side > 0).addBox(side < 0 ? -6.0F : 0.0F, -2.5F, -1.0F, 6.0F, 5.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 1.0F, -0.8F, 0.0F, 0.0F, side * 0.2F, side * -0.35F));
            bow.addOrReplaceChild(side < 0 ? "right_end" : "left_end", CubeListBuilder.create().texOffs(endX, endY).mirror(side > 0).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 1.3F, 0.4F, 1.2F, 0.55F, 0.0F, side * -0.3F));
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** All but the cloth, or the cloth alone. */
    void show(boolean dyed) {
        root.getAllParts().forEach(part -> part.skipDraw = dyed);
        cloth.getAllParts().forEach(part -> part.skipDraw = !dyed);
    }
}
