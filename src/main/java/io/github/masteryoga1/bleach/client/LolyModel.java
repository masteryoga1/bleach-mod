package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Loly;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Loly's own look over an NPC's: black hair in two long tails, and a patch of bone over her left eye. Released, each arm is
 * a centipede, plate on plate from her shoulder to the ground and along it behind her.
 */
final class LolyModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", TAIL = "tail", MASK = "mask", PLATE = "plate";
    /** The plates of an arm, how many of them hang, and how long each is. */
    private static final int PLATES = 12, HANGING = 5;
    private static final float LONG = 3.8F;
    /** How far a lash draws her arm out. */
    private static final float LASH = 2.4F;

    LolyModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(36, 0).addBox(-4.5F, -5.7F, 0.5F, 9.0F, 5.0F, 4.0F), PartPose.ZERO);
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(0, 13).addBox(0.4F, -5.6F, -4.9F, 4.0F, 4.0F, 1.0F)
                .texOffs(12, 13).addBox(4.0F, -6.6F, -4.9F, 1.0F, 5.0F, 6.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            head.addOrReplaceChild((left ? "left_" : "right_") + TAIL, CubeListBuilder.create().mirror(left)
                            .texOffs(64, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.offset(side * 5.6F, -7.0F, 1.5F))
                    .addOrReplaceChild(TAIL, CubeListBuilder.create().mirror(left)
                            .texOffs(76, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.offset(0.0F, 8.8F, 0.0F));
            PartDefinition plate = root.getChild(left ? "left_arm" : "right_arm");
            for (int i = 0; i < PLATES; i++) {
                float wide = i < PLATES - 2 ? 5.0F : 3.0F;
                plate = plate.addOrReplaceChild(PLATE, CubeListBuilder.create()
                        .texOffs(i < PLATES - 2 ? 0 : 20, 24).addBox(-wide / 2.0F, 0.0F, -wide / 2.0F, wide, 4.0F, wide)
                        .texOffs(32, 24).addBox(-5.5F, 1.5F, -0.5F, 11.0F, 1.0F, 1.0F),
                        PartPose.offset(i == 0 ? side : 0.0F, i == 0 ? -2.5F : LONG, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Loly her = (Loly) npc;
        FormerEspada.Art art = her.art();
        boolean released = her.isReleased(), strikes = her.striking();
        float since = her.artAge(age - her.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F), lash = 0.0F;
        if (released) {
            his.rightArm.setRotation(his.rightArm.xRot * 0.3F, 0.0F, 0.3F);
            his.leftArm.setRotation(his.leftArm.xRot * 0.3F, 0.0F, -0.3F);
        }
        if (art == Loly.PATADA) {
            his.rightLeg.xRot = strikes ? -1.6F : 0.6F * told;
            his.leftLeg.xRot = 0.0F;
            his.rightArm.setRotation(0.5F * told, 0.0F, 0.6F * told);
            his.leftArm.setRotation(-0.6F * told, 0.0F, -0.6F * told);
        } else if (art == Loly.PUNALADA) {
            FraccionPoses.punches(his, told, strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F);
        } else if (art == Loly.LATIGO) {
            lash = strikes ? Mth.clamp(Math.min(since / 2.0F, (art.lasts() - since) / 4.0F), 0.0F, 1.0F) : 0.0F;
            his.rightArm.setRotation(strikes ? his.head.xRot - Mth.HALF_PI : 0.9F * told, his.head.yRot, 0.3F * (1.0F - lash));
        } else if (art == Loly.VENENO) {
            float up = strikes ? 0.6F : 2.4F * told;
            his.rightArm.setRotation(-up, 0.0F, 0.5F);
            his.leftArm.setRotation(-up, 0.0F, -0.5F);
        }
        if (released) {
            arm(rightArm, his.rightArm.xRot, age, lash);
            arm(leftArm, his.leftArm.xRot, age + 13.0F, 0.0F);
        }
        for (int side = -1; side <= 1; side += 2) {
            ModelPart tail = head.getChild((side > 0 ? "left_" : "right_") + TAIL);
            float goes = Math.min(1.0F, (float) npc.getDeltaMovement().horizontalDistance() * 5.0F);
            tail.xRot = 0.7F * goes - his.head.xRot;
            tail.zRot = -side * (0.2F + 0.04F * Mth.sin(age * 0.09F));
            tail.getChild(TAIL).zRot = side * 0.12F;
        }
    }

    /** Lays the plates of one arm, raised by so much: down to the ground and along it, or straight out as far as it lashes. */
    private static void arm(ModelPart arm, float raised, float age, float lash) {
        ModelPart plate = arm;
        for (int i = 0; i < PLATES; i++) {
            plate = plate.getChild(PLATE);
            float hangs = i == HANGING ? 0.65F : i == HANGING + 1 ? 0.8F : i == HANGING - 2 ? -0.8F * raised : 0.0F;
            plate.xRot = hangs * (1.0F - lash);
            plate.zRot = i < HANGING ? 0.0F : Mth.sin(age * 0.12F - i * 0.8F) * 0.25F * (1.0F - lash);
            plate.yScale = i == 0 ? 1.0F + (LASH - 1.0F) * lash : 1.0F;
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        FraccionPoses.show(npc.isReleased(), rightArm.getChild(PLATE), leftArm.getChild(PLATE));
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return !npc.isReleased();
    }

    @Override
    protected int shown() {
        return rightArm.getChild(PLATE).visible ? 2 : 0;
    }
}
