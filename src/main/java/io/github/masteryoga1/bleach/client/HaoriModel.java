package io.github.masteryoga1.bleach.client;

import com.google.common.collect.Iterables;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * A captain's haori: the wearer's body and arms a little larger than the garb's top, as a Bankai's coat is
 * ({@link BankaiCoatModel}), and a skirt to the knee with a back and two sides, open in front. Its nets are laid out for a
 * texture of 64x64, which has four pixels to each of these (see {@link GoteiLayer}). The head and legs are never drawn.
 */
final class HaoriModel<T extends LivingEntity> extends HumanoidModel<T> {
    /** How much larger than the body: over the 1.0 of the garb's top, and under a Bankai's coat, which takes its place. */
    private static final float GROWTH = 1.05F;
    /**
     * How much the skirt's cloth is, outside the haori's own body, and its lining, just within it. The lining is 3.04 behind
     * the hips' hinge, and the top of a leg in boots, which are 0.9 larger than the leg, comes no further round it.
     */
    private static final float CLOTH = 1.09F, LINING = 1.04F;
    private static final String SKIRT = "skirt";
    /** How far behind it the skirt lies on what its wearer sits on, just clear of thighs that are turned out. */
    private static final float SEATED = 1.1F;

    private final ModelPart skirt;

    HaoriModel(ModelPart root) {
        super(root);
        skirt = root.getChild(SKIRT);
        head.visible = false;
        hat.visible = false;
        rightLeg.visible = false;
        leftLeg.visible = false;
    }

    /** The mesh: the humanoid's, a little larger, and the skirt, its lining just inside its cloth, from the hips' hinge. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(GROWTH), 0.0F);
        mesh.getRoot().addOrReplaceChild(SKIRT, CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.0F, 1.0F, -2.0F, 8.0F, 6.0F, 4.0F, new CubeDeformation(CLOTH, 0.0F, CLOTH))
                .texOffs(24, 32).addBox(-4.0F, 1.0F, -2.0F, 8.0F, 6.0F, 4.0F, new CubeDeformation(LINING, 0.0F, LINING)),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Hangs the skirt from the hips, once the haori has been posed as the wearer's own model is this frame
     * ({@link HumanoidModel#copyPropertiesTo}). It turns on the legs' own hinge and lies on whichever leg is further back,
     * so neither goes through it however far they swing.
     */
    void hangSkirt() {
        skirt.y = rightLeg.y;
        skirt.z = rightLeg.z;
        skirt.xRot = riding ? SEATED : Math.max(0.0F, Math.max(rightLeg.xRot, leftLeg.xRot));
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return Iterables.concat(super.bodyParts(), List.of(skirt));
    }
}
