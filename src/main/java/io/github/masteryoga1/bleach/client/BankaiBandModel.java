package io.github.masteryoga1.bleach.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tekken Tachikaze's bands: four about each arm, as armour is, and a thicker one that comes out from under both shoulders and
 * arches behind the wearer over his head (see {@link BankaiCoatLayer}). It reads a 32x16 texture: an arm's band at 0,0, and a
 * length of the arch at 0,8.
 */
final class BankaiBandModel<T extends LivingEntity> extends HumanoidModel<T> {
    /** How much larger than the arm a band is. */
    private static final float GROWTH = 0.7F;
    /** The arch: its lengths, how far round to either side it goes from its top, how wide and how high it is, and where. */
    private static final int LENGTHS = 13;
    private static final float ROUND = 2.45F, WIDE = 11.0F, HIGH = 13.0F, MIDDLE = 0.0F, BEHIND = 5.0F;

    BankaiBandModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String bare : new String[] {"head", "hat", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(bare, CubeListBuilder.create(), PartPose.ZERO);
        }
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < LENGTHS; i++) {
            float turn = Mth.lerp(i / (LENGTHS - 1.0F), -ROUND, ROUND);
            body.addOrReplaceChild("arch_" + i, CubeListBuilder.create().texOffs(0, 8)
                            .addBox(-2.5F, -1.5F, -1.0F, 5.0F, 3.0F, 2.0F, new CubeDeformation(0.3F)),
                    PartPose.offsetAndRotation(WIDE * Mth.sin(turn), MIDDLE - HIGH * Mth.cos(turn), BEHIND, 0.0F, 0.0F, turn));
        }
        root.addOrReplaceChild("right_arm", bands(-3.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", bands(-1.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    private static CubeListBuilder bands(float x) {
        CubeListBuilder bands = CubeListBuilder.create();
        for (int i = 0; i < 4; i++) {
            bands.texOffs(0, 0).addBox(x, -1.6F + 3.0F * i, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(GROWTH));
        }
        return bands;
    }
}
