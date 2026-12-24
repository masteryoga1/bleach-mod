package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.NamedEspada;
import java.util.EnumSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Szayelaporro's own look over an NPC's: hair to his shoulders, the spectacle frame his mask left him, a high collar and
 * his coat's tails. Built in head, body and leg space as {@link GrimmjowModel}'s parts are, no face of theirs in the plane
 * of one it lies over, on him or on his uniform's shells, so none flickers.
 */
final class SzayelaporroModel extends NamedEspadaRenderer.LookModel {
    static final String HAIR = "hair", FRAME = "frame", COLLAR = "collar", TAILS = "tails";

    SzayelaporroModel(ModelPart root) {
        super(root);
    }

    /**
     * The hair down the back of his head to 2 pixels under his shoulders, behind the jacket's shell, and down each side
     * into it, the left mirrored, a fifth of a pixel off his head and each back a tenth from the next; the frame one plane
     * before his eyes, clear where a lens would be, its arms lost under the hair; the collar three planes standing from the
     * jacket about his chin, open at the back, where the hair falls. Each half of his coat's tails hangs from its own leg,
     * two planes outside the boot's shell, so that he strides through no cloth and the coat parts in front and behind.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(16, 0).addBox(-4.5F, -8.0F, 4.2F, 9.0F, 10.0F, 1.0F)
                .texOffs(36, 0).addBox(-5.2F, -7.9F, -3.9F, 1.0F, 7.0F, 9.0F)
                .mirror().addBox(4.2F, -7.9F, -3.9F, 1.0F, 7.0F, 9.0F), PartPose.ZERO);
        head.addOrReplaceChild(FRAME, CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -5.0F, -4.3F, 8.0F, 3.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 16)
                .addBox(-5.5F, -2.0F, -5.0F, 11.0F, 2.0F, 10.0F,
                        EnumSet.of(Direction.NORTH, Direction.EAST, Direction.WEST)), PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild(TAILS, CubeListBuilder.create().texOffs(42, 16)
                .addBox(-3.2F, 0.0F, -2.8F, 5.0F, 8.0F, 6.0F, EnumSet.of(Direction.WEST, Direction.SOUTH)), PartPose.ZERO);
        root.getChild("left_leg").addOrReplaceChild(TAILS, CubeListBuilder.create().texOffs(42, 16)
                .addBox(-1.8F, 0.0F, -2.8F, 5.0F, 8.0F, 6.0F, EnumSet.of(Direction.EAST, Direction.SOUTH)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides his hair and his frame, as Grimmjow's jaw. */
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
