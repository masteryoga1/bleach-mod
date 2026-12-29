package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yylfordt;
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
 * Yylfordt's own look over an NPC's: fair hair to his waist, a piece of a mask with a horn at the left of his brow, and a
 * sword. Released, a bull's helm with two great horns, a bull's shoulders, plated fists and a tail.
 */
final class YylfordtModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", MASK = "mask", SWORD = "sword", BULL = "bull", TAIL = "tail";

    YylfordtModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.7F, 0.5F, 9.0F, 7.0F, 4.0F), PartPose.ZERO);
        body.addOrReplaceChild(HAIR, CubeListBuilder.create().texOffs(26, 12).addBox(-4.0F, 0.0F, 2.3F, 8.0F, 11.0F, 1.5F), PartPose.ZERO);
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(36, 0).addBox(0.5F, -8.9F, -4.9F, 4.4F, 3.0F, 7.0F)
                .texOffs(60, 0).addBox(4.6F, -9.0F, -3.0F, 3.0F, 2.0F, 2.0F)
                .texOffs(70, 0).addBox(6.6F, -12.0F, -2.9F, 1.5F, 4.0F, 1.5F), PartPose.ZERO);
        PartDefinition helm = head.addOrReplaceChild(BULL, CubeListBuilder.create()
                .texOffs(0, 26).addBox(-5.0F, -9.4F, -5.2F, 10.0F, 7.0F, 10.0F)
                .texOffs(40, 26).addBox(-3.0F, -5.5F, -8.0F, 6.0F, 4.0F, 3.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            helm.addOrReplaceChild(left ? "left_horn" : "right_horn", CubeListBuilder.create().mirror(left)
                    .texOffs(58, 26).addBox(left ? 4.8F : -10.8F, -9.0F, -2.5F, 6.0F, 3.0F, 3.0F)
                    .texOffs(76, 26).addBox(left ? 8.8F : -10.8F, -10.0F, -8.5F, 2.0F, 2.0F, 7.0F)
                    .texOffs(94, 26).addBox(left ? 9.0F : -10.5F, -13.0F, -9.5F, 1.5F, 4.0F, 1.5F), PartPose.ZERO);
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild(BULL, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 60).addBox(side - 3.5F, -4.0F, -3.5F, 7.0F, 7.0F, 7.0F)
                    .texOffs(28, 60).addBox(side - 3.0F, 5.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.ZERO);
        }
        body.addOrReplaceChild(BULL, CubeListBuilder.create()
                .texOffs(0, 44).addBox(-5.5F, -1.5F, -3.5F, 11.0F, 8.0F, 8.0F), PartPose.ZERO);
        body.addOrReplaceChild(TAIL, CubeListBuilder.create()
                .texOffs(52, 60).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F)
                .texOffs(58, 60).addBox(-1.0F, 10.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 10.0F, 2.0F, 0.4F, 0.0F, 0.0F));
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(0, 78, 2.0F, 15.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Yylfordt him ? him.art() : null;
        float bent = 0.0F;
        if (art != null) {
            Yylfordt him = (Yylfordt) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 7.0F, 0.0F, 1.0F);
            if (art == Yylfordt.TAJO) {
                FraccionPoses.cuts(his, strikes, since, told);
            } else if (art == Yylfordt.ESTOQUE) {
                FraccionPoses.punches(his, told, strikes ? 1.0F : 0.0F);
            } else { // Head down behind his horns; for the toss it comes up.
                float up = art == Yylfordt.CORNADA && strikes ? Mth.clamp(since / 3.0F, 0.0F, 1.0F) : 0.0F;
                bent = 0.6F * (strikes ? 1.0F - up : told);
                his.head.xRot = Mth.lerp(up, 0.5F * (strikes ? 1.0F : told), -0.8F);
                his.rightArm.setRotation(1.0F * told, 0.0F, 0.4F);
                his.leftArm.setRotation(1.0F * told, 0.0F, -0.4F);
            }
        }
        FraccionPoses.bends(his, bent);
        body.getChild(TAIL).zRot = Mth.sin(age * 0.15F) * 0.4F;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        FraccionPoses.show(released, head.getChild(BULL), body.getChild(BULL), body.getChild(TAIL), rightArm.getChild(BULL), leftArm.getChild(BULL));
        FraccionPoses.show(!released, head.getChild(MASK), body.getChild(HAIR), rightArm.getChild(SWORD));
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(TAIL).visible ? 2 : 0;
    }
}
