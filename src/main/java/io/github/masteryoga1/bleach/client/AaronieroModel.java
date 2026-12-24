package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Aaroniero's own look over an NPC's: a frilled collar about his neck, and the head he shows ({@link Aaroniero#head}): a
 * tall white mask over all his own, a narrower crown on it, its eight holes in two columns down its face; the face
 * painted on his skin, bare; or, in its place, a glass capsule with two small round heads in it, one over the other.
 * Built in head and body space as {@link GrimmjowModel}'s parts are, each box clear of the head, the hat and the jacket's
 * shell, so no face flickers.
 */
final class AaronieroModel extends NamedEspadaRenderer.LookModel {
    static final String MASK = "mask", CAPSULE = "capsule", COLLAR = "collar";

    private final ModelPart mask, capsule;

    AaronieroModel(ModelPart root) {
        super(root);
        mask = head.getChild(MASK);
        capsule = head.getChild(CAPSULE);
    }

    /**
     * The mask 4.7 pixels out from his head's middle, past the hat's 4.5 and short of the jacket's 5, from a fifth of a
     * pixel under his chin to 6 over his head, and its crown 2 more; the collar 6 out all round, past the mask. The capsule
     * stands in the collar from just over his neck, 4 over where his head was, a head in each half of it.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        mesh.getRoot().getChild("head").addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -14.0F, -4.5F, 9.0F, 14.0F, 9.0F, new CubeDeformation(0.2F))
                .texOffs(36, 0).addBox(-3.5F, -16.0F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.ZERO);
        mesh.getRoot().getChild("head").addOrReplaceChild(CAPSULE, CubeListBuilder.create()
                .texOffs(0, 38).addBox(-3.5F, -12.3F, -3.5F, 7.0F, 12.0F, 7.0F)
                .texOffs(28, 38).addBox(-1.9F, -10.8F, -1.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(40, 38).addBox(-1.1F, -5.9F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.ZERO);
        mesh.getRoot().getChild("body").addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 24)
                .addBox(-6.0F, -1.6F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Anything worn on his head (a helmet or a skull given by command) takes his mask's place, as Grimmjow's jaw's. */
    private static byte headOf(NamedEspada npc) {
        return npc instanceof Aaroniero his && npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? his.head()
                : Aaroniero.FACE;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        mask.visible = headOf(npc) == Aaroniero.MASK;
        capsule.visible = headOf(npc) == Aaroniero.CAPSULE;
    }

    /** The capsule stands in his head's place, so the head and its hat layer are not drawn. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.head.visible = his.hat.visible = headOf(npc) != Aaroniero.CAPSULE;
    }

    /** No part of a release: he has none to show. */
    @Override
    protected int shown() {
        return 0;
    }
}
