package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Grimmjow;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Grimmjow's own look over an NPC's: what his mask left him, a jaw of bone across his right cheek below his eye, its
 * side running back along the cheek, with two teeth standing up from its top edge. Built in head space as
 * {@link HollowMaskModel}'s remnants are (the wearer's right is -x, his face at z -4, his eyes from y -4 to -3), each
 * box clear of the planes of the head (4 out) and of the hat (4.5 out), so none of its faces flickers against them.
 * Released, he has a cat's ears, marks by his eyes, hair down his back, a tail, claws on his hands and feet and a
 * blade on each forearm, likewise in body and limb space, clear of his uniform's shells and the 6, all on its texture.
 */
final class GrimmjowModel extends NamedEspadaRenderer.LookModel {
    /** The parts' names; each arm has its claws and its blade, each leg its toes, by the same names. */
    static final String JAW = "jaw", EARS = "ears", MARKS = "marks", MANE = "mane", FALL = "fall", TAIL = "tail",
            TAIL_TIP = "tail_tip", CLAWS = "claws", BLADE = "blade", TOES = "toes";
    /** How far his fall of hair leans in from behind his neck, his tail droops and its tip curls up, in radians. */
    private static final float FALL_LEAN = -0.24F, TAIL_DROOP = -1.0F, TIP_CURL = 1.4F;
    /** How fast his tail sways a tick, how far each way, how far its tip and how far behind the tail it comes. */
    private static final float TAIL_PACE = 0.1F, TAIL_SWAY = 0.3F, TIP_SWAY = 0.4F, TIP_LAG = 1.0F;

    /** The parts he wears only released: the tail's tip goes with the tail. */
    private final List<ModelPart> released;
    private final ModelPart tail, tailTip, rightBlade, leftBlade;

    GrimmjowModel(ModelPart root) {
        super(root);
        tail = body.getChild(TAIL);
        tailTip = tail.getChild(TAIL_TIP);
        rightBlade = rightArm.getChild(BLADE);
        leftBlade = leftArm.getChild(BLADE);
        released = List.of(head.getChild(EARS), head.getChild(MARKS), head.getChild(MANE), body.getChild(FALL), tail,
                rightArm.getChild(CLAWS), leftArm.getChild(CLAWS), rightBlade, leftBlade,
                rightLeg.getChild(TOES), leftLeg.getChild(TOES));
    }

    /**
     * The jaw's plate standing out from his cheek, its side a tenth lower so that no two of their faces share a plane,
     * and the two teeth, which share one patch of the texture and stop short of his eye. Released: the ears sunk half a
     * pixel into his head, the left mirrored; the marks a plane a fifth of a pixel before his face; the mane outside
     * the hat; the fall behind his neck, narrower than his back, leaning in to end above the 6, its top over a tenth of
     * a pixel behind the mane; the tail drooping from beside the 6, its tip curling up; claws sunk half a pixel into
     * each hand; a blade a pixel thick a tenth of a pixel off each forearm's plate; toes a tenth into the ground.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(JAW, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.3F, -2.4F, -4.9F, 3.0F, 2.0F, 1.0F)
                .texOffs(0, 4).addBox(-4.9F, -2.3F, -4.1F, 1.0F, 2.0F, 3.0F)
                .texOffs(0, 10).addBox(-3.9F, -2.9F, -4.75F, 1.0F, 1.0F, 1.0F)
                .texOffs(0, 10).addBox(-2.4F, -2.9F, -4.75F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild(EARS, CubeListBuilder.create().texOffs(8, 0)
                .addBox(-3.5F, -10.5F, -1.0F, 2.0F, 3.0F, 1.0F).mirror()
                .addBox(1.5F, -10.5F, -1.0F, 2.0F, 3.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild(MARKS, CubeListBuilder.create().texOffs(16, 0)
                .addBox(-4.0F, -5.0F, -4.2F, 8.0F, 2.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        head.addOrReplaceChild(MANE, CubeListBuilder.create().texOffs(24, 0)
                .addBox(-4.0F, -8.0F, 4.6F, 8.0F, 8.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild(FALL, CubeListBuilder.create().texOffs(42, 0)
                .addBox(-2.5F, 0.0F, -0.5F, 5.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 5.3F,
                FALL_LEAN, 0.0F, 0.0F));
        body.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(0, 12)
                .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.5F, 11.0F, 2.4F,
                TAIL_DROOP, 0.0F, 0.0F)).addOrReplaceChild(TAIL_TIP, CubeListBuilder.create().texOffs(16, 12)
                .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F,
                TIP_CURL, 0.0F, 0.0F));
        PartDefinition right = root.getChild("right_arm"), left = root.getChild("left_arm");
        right.addOrReplaceChild(CLAWS, CubeListBuilder.create().texOffs(30, 12)
                .addBox(-2.5F, 9.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.ZERO);
        left.addOrReplaceChild(CLAWS, CubeListBuilder.create().texOffs(30, 12).mirror()
                .addBox(-0.5F, 9.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.ZERO);
        right.addOrReplaceChild(BLADE, CubeListBuilder.create().texOffs(52, 12)
                .addBox(-6.1F, 3.0F, -0.5F, 2.0F, 7.0F, 1.0F), PartPose.ZERO);
        left.addOrReplaceChild(BLADE, CubeListBuilder.create().texOffs(52, 12).mirror()
                .addBox(4.1F, 3.0F, -0.5F, 2.0F, 7.0F, 1.0F), PartPose.ZERO);
        for (String leg : List.of("right_leg", "left_leg")) {
            root.getChild(leg).addOrReplaceChild(TOES, CubeListBuilder.create().texOffs(42, 12)
                    .addBox(-1.5F, 11.1F, -4.4F, 3.0F, 1.0F, 2.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Anything worn on his head (a helmet or a skull given by command) sits where his jaw is, as on an NPC, and hides
     * all his head's parts. His release's show only while he is released, set afresh for each body, his forearm blades
     * not while they are gone as darts; his tail sways by time alone, a placeholder.
     */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean pantera = npc.isReleased();
        for (ModelPart part : released) {
            part.visible = pantera;
        }
        if (npc instanceof Grimmjow grimmjow && grimmjow.bladesGone()) {
            rightBlade.visible = leftBlade.visible = false;
        }
        tail.yRot = Mth.sin(ageInTicks * TAIL_PACE) * TAIL_SWAY;
        tailTip.yRot = Mth.sin(ageInTicks * TAIL_PACE - TIP_LAG) * TIP_SWAY;
    }

    /** How many parts of his release the last {@link #wear} set to show. */
    @Override
    protected int shown() {
        return (int) released.stream().filter(part -> part.visible).count();
    }
}
