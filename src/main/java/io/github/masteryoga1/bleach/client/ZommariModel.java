package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.NamedEspada;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Zommari's own look over an NPC's: the low row of short points his mask left over the crown of his shaved head, the lines
 * on his brow and the marks at his jaw, small white earrings, a string of white beads, and his loose jacket's high collar
 * and wide sleeves. Built in head, body and arm space as {@link GrimmjowModel}'s parts are, no face of theirs in the plane
 * of one it lies over, on him or on his uniform's shells, so none flickers.
 */
final class ZommariModel extends NamedEspadaRenderer.LookModel {
    static final String FINE = "fine", COLLAR = "collar", SLEEVE = "sleeve";
    /** The size his fine parts are drawn at, so that a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** Where his mask's points stand from front to back, and where the beads hang, from the lowest up each side: fine. */
    private static final float[] POINTS = {-6.4F, -3.2F, 0.0F, 3.2F, 6.4F};
    private static final float[][] BEADS = {{0.0F, 9.0F}, {2.1F, 8.4F}, {4.2F, 7.0F}, {5.8F, 4.9F}, {6.8F, 2.7F}};

    ZommariModel(ModelPart root) {
        super(root);
        for (ModelPart fine : List.of(head.getChild(FINE), body.getChild(FINE))) {
            fine.xScale = fine.yScale = fine.zScale = FINE_SCALE;
        }
    }

    /**
     * Fine, on his head: each point a foot sunk a quarter of a pixel into his crown and a thinner tip; a plane before his
     * whole face, clear but for its lines and marks; an earring under each ear. Fine, on his chest: the beads, sunk into
     * the jacket. The collar's four planes stand about his neck, past the corners of a turned head but for a sliver, open
     * before his throat; each sleeve hangs over the jacket's own from above the elbow to the wrist, open at the hand.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), body = root.getChild("body");
        CubeListBuilder fine = CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH));
        for (float z : POINTS) {
            fine.texOffs(32, 16).addBox(-1.0F, -17.5F, z - 1.0F, 2.0F, 2.0F, 2.0F)
                    .texOffs(40, 16).addBox(-0.5F, -19.0F, z - 0.5F, 1.0F, 2.0F, 1.0F);
        }
        fine.addBox(-8.9F, -7.8F, -0.5F, 1.0F, 2.0F, 1.0F).addBox(7.9F, -7.8F, -0.5F, 1.0F, 2.0F, 1.0F);
        root.getChild("head").addOrReplaceChild(FINE, fine, PartPose.ZERO);
        CubeListBuilder beads = CubeListBuilder.create().texOffs(32, 20);
        for (float[] bead : BEADS) {
            beads.addBox(bead[0] - 1.0F, bead[1], -7.4F, 2.0F, 2.0F, 2.0F);
            if (bead[0] > 0.0F) {
                beads.addBox(-bead[0] - 1.0F, bead[1], -7.4F, 2.0F, 2.0F, 2.0F);
            }
        }
        body.addOrReplaceChild(FINE, beads, PartPose.ZERO);
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(16, 0)
                .addBox(-6.0F, -2.7F, -5.5F, 12.0F, 3.0F, 11.0F, EnumSet.of(Direction.NORTH, Direction.EAST,
                        Direction.SOUTH, Direction.WEST)), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        root.getChild("right_arm").addOrReplaceChild(SLEEVE, CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4.7F, 3.0F, -3.5F, 7.0F, 5.0F, 7.0F, open), PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild(SLEEVE, CubeListBuilder.create().texOffs(0, 16).mirror()
                .addBox(-2.3F, 3.0F, -3.5F, 7.0F, 5.0F, 7.0F, open), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    /** No part of a release: he has none to show. */
    @Override
    protected int shown() {
        return 0;
    }
}
