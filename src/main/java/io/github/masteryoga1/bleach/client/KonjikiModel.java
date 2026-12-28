package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Konjiki;
import java.util.EnumSet;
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
 * Konjiki Ashisogi Jizō: a baby's head with a halo behind it over a raised chest in a red cape, and behind that a
 * caterpillar's body, segment after segment on short legs. It reads a 128x72 texture: the head at 0,0, the halo at 56,0,
 * the chest at 0,28, a segment at 50,28, the last two at 0,50 and 34,50, a leg at 62,50 and a blade of its chest at 62,58.
 */
public final class KonjikiModel extends HierarchicalModel<Konjiki> {
    private static final int SEGMENTS = 5;
    /** How much later each segment does what the one before it does, in radians, and how it sways and humps. */
    private static final float LAG = 0.9F, SWAY = 0.09F, SWAY_SPEED = 0.12F, HUMP = 1.6F, HUMP_SPEED = 3.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart blades;
    private final ModelPart[] body = new ModelPart[SEGMENTS];

    public KonjikiModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        blades = root.getChild("chest").getChild("blades");
        ModelPart segment = root;
        for (int i = 0; i < SEGMENTS; i++) {
            segment = segment.getChild("segment" + i);
            body[i] = segment;
        }
    }

    /** The mesh, with its feet at the box's floor and its front towards negative z, as every model has. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-7.0F, -13.0F, -9.0F, 14.0F, 14.0F, 13.0F), PartPose.offset(0.0F, 5.0F, -5.0F));
        // One face alone, which is seen from both sides.
        head.addOrReplaceChild("halo", CubeListBuilder.create().texOffs(56, 0)
                .addBox(-13.0F, -13.0F, 0.0F, 26.0F, 26.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.offset(0.0F, -7.0F, 5.0F));
        PartDefinition chest = root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 28)
                .addBox(-8.0F, -7.0F, -5.0F, 16.0F, 13.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 12.0F, -3.0F, -0.3F, 0.0F, 0.0F));
        chest.addOrReplaceChild("blades", CubeListBuilder.create().texOffs(62, 58)
                .addBox(-5.0F, -3.0F, -15.0F, 1.0F, 1.0F, 10.0F).texOffs(62, 58).addBox(-0.5F, 1.0F, -15.0F, 1.0F, 1.0F, 10.0F)
                .texOffs(62, 58).addBox(4.0F, -3.0F, -15.0F, 1.0F, 1.0F, 10.0F), PartPose.ZERO);
        PartDefinition segment = root;
        for (int i = 0; i < SEGMENTS; i++) {
            CubeListBuilder box = CubeListBuilder.create();
            float half = i < 3 ? 6.0F : i == 3 ? 5.0F : 3.5F, low = i < 3 ? 5.5F : i == 3 ? 4.5F : 3.5F;
            if (i < 3) {
                box.texOffs(50, 28).addBox(-6.0F, -5.5F, 0.0F, 12.0F, 11.0F, 8.0F);
            } else if (i == 3) {
                box.texOffs(0, 50).addBox(-5.0F, -4.5F, 0.0F, 10.0F, 9.0F, 7.0F);
            } else {
                box.texOffs(34, 50).addBox(-3.5F, -3.5F, 0.0F, 7.0F, 7.0F, 7.0F);
            }
            box.texOffs(62, 50).addBox(-half, low, 2.5F, 3.0F, 4.0F, 3.0F).texOffs(62, 50).addBox(half - 3.0F, low, 2.5F, 3.0F, 4.0F, 3.0F);
            segment = segment.addOrReplaceChild("segment" + i, box, i == 0 ? PartPose.offset(0.0F, 14.5F, 0.0F)
                    : PartPose.offset(0.0F, i > 2 ? 1.0F : 0.0F, i == 4 ? 6.5F : 7.5F));
        }
        return LayerDefinition.create(mesh, 128, 72);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** It sways where it stands, humps along as it crawls so far, and nods; its blades are out only as it stabs. */
    @Override
    public void setupAnim(Konjiki konjiki, float crawled, float unused, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        blades.visible = konjiki.bladesOut();
        head.xRot = Mth.sin(ageInTicks * SWAY_SPEED * 0.6F) * 0.06F;
        head.zRot = Mth.sin(ageInTicks * SWAY_SPEED * 0.4F) * 0.08F;
        float before = 0.0F;
        for (int i = 0; i < SEGMENTS; i++) {
            body[i].yRot = Mth.sin(ageInTicks * SWAY_SPEED - i * LAG) * SWAY;
            // Each hangs on the one before it, so it is moved only by what it is higher or lower than that.
            float lift = Math.max(0.0F, Mth.sin(crawled * HUMP_SPEED - i * LAG)) * HUMP;
            body[i].y -= lift - before;
            before = lift;
        }
    }
}
