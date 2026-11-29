package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.NamedEspada;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Grimmjow's own look over an NPC's: what his mask left him, a jaw of bone across his right cheek below his eye, its
 * side running back along the cheek, with two teeth standing up from its top edge. Built in head space as
 * {@link HollowMaskModel}'s remnants are (the wearer's right is -x, his face at z -4, his eyes from y -4 to -3), each
 * box clear of the planes of the head (4 out) and of the hat (4.5 out), so none of its faces flickers against them.
 * Its 64 by 64 texture is clear but for the jaw's patch in the top corner, leaving the rest for the parts of his release.
 */
final class GrimmjowModel extends NamedEspadaRenderer.LookModel {
    private static final String JAW = "jaw";

    private final ModelPart jaw;

    GrimmjowModel(ModelPart root) {
        super(root);
        jaw = head.getChild(JAW);
    }

    /**
     * The jaw's plate standing out from his cheek, its side a tenth lower so that no two of their faces share a plane,
     * and the two teeth, which share one patch of the texture and stop short of his eye.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        mesh.getRoot().getChild("head").addOrReplaceChild(JAW, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.3F, -2.4F, -4.9F, 3.0F, 2.0F, 1.0F)
                .texOffs(0, 4).addBox(-4.9F, -2.3F, -4.1F, 1.0F, 2.0F, 3.0F)
                .texOffs(0, 10).addBox(-3.9F, -2.9F, -4.75F, 1.0F, 1.0F, 1.0F)
                .texOffs(0, 10).addBox(-2.4F, -2.9F, -4.75F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Anything worn on his head (a helmet or a skull given by command) sits where his jaw is, as on an NPC. */
    @Override
    protected void wear(NamedEspada npc) {
        jaw.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }
}
