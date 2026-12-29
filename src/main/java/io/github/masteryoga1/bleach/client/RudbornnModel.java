package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Rudbornn;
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
 * Rudbornn's own look over an NPC's: a bull's skull over all of his head, with its horns, a cloak, and a sword. Released, a
 * tree grows out of his back, a skull at the end of each branch, and bark over his arms.
 */
final class RudbornnModel extends NamedEspadaRenderer.LookModel {
    private static final String SKULL = "skull", CLOAK = "cloak", SWORD = "sword", TREE = "tree", BARK = "bark", TWIG = "twig";
    /** How far each branch leans to its side, and back. */
    private static final float[][] LEANS = {{0.35F, -0.25F}, {0.95F, 0.05F}, {1.5F, -0.3F}};

    RudbornnModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition skull = head.addOrReplaceChild(SKULL, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.ZERO);
        skull.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(36, 0).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 5.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, -3.5F, 0.45F, 0.0F, 0.0F));
        body.addOrReplaceChild(CLOAK, CubeListBuilder.create().texOffs(0, 18).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 20.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 2.3F));
        PartDefinition tree = body.addOrReplaceChild(TREE, CubeListBuilder.create()
                .texOffs(0, 40).addBox(-3.0F, -8.0F, 0.0F, 6.0F, 18.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 2.0F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            skull.addOrReplaceChild(left ? "left_horn" : "right_horn", CubeListBuilder.create().mirror(left)
                    .texOffs(56, 0).addBox(left ? 4.0F : -9.0F, -9.0F, -1.5F, 5.0F, 2.0F, 2.0F)
                    .texOffs(70, 0).addBox(left ? 8.0F : -10.0F, -14.0F, -1.5F, 2.0F, 6.0F, 2.0F), PartPose.ZERO);
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(BARK, CubeListBuilder.create().mirror(left)
                    .texOffs(48, 40).addBox(side - 2.5F, 2.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.ZERO);
            for (int i = 0; i < LEANS.length; i++) {
                PartDefinition branch = tree.addOrReplaceChild(branch(side, i), CubeListBuilder.create().mirror(left)
                        .texOffs(20, 40).addBox(-1.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F), PartPose.offset(side * 2.0F, -5.0F + 4.0F * i, 2.0F));
                branch.addOrReplaceChild(TWIG, CubeListBuilder.create().mirror(left)
                        .texOffs(28, 40).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F)
                        .texOffs(32, 40).addBox(-2.0F, -13.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, -13.0F, 0.0F));
            }
        }
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(0, 64, 2.0F, 14.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static String branch(int side, int i) {
        return (side > 0 ? "left_" : "right_") + i;
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Rudbornn him = (Rudbornn) npc;
        FormerEspada.Art art = him.art();
        boolean strikes = him.striking();
        float since = him.artAge(age - him.tickCount), told = art == null ? 0.0F : Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        float spread = 0.0F, shaken = 0.0F, dips = 0.0F;
        if (art == Rudbornn.CORTE) {
            FraccionPoses.cuts(his, strikes, since, told);
        } else if (art == Rudbornn.ESTOCADA) {
            FraccionPoses.punches(his, told, strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F);
        } else if (art == Rudbornn.RAMAZO) { // His branches drawn up, then flung wide.
            spread = strikes ? 0.7F * Mth.clamp(since / 3.0F, 0.0F, 1.0F) : -0.3F * told;
            float up = strikes ? 0.3F : 1.2F * told;
            his.rightArm.setRotation(-up, 0.0F, strikes ? 1.4F : 0.3F);
            his.leftArm.setRotation(-up, 0.0F, strikes ? -1.4F : -0.3F);
        } else if (art == Rudbornn.RAMAS) { // They go down into the ground behind him.
            dips = strikes ? 1.0F : 0.6F * told;
            his.rightArm.setRotation(strikes ? -1.5F : -0.4F * told, -0.2F, 0.0F);
            his.leftArm.setRotation(strikes ? -1.5F : -0.4F * told, 0.2F, 0.0F);
        } else if (art == Rudbornn.COSECHA) {
            shaken = strikes ? 1.0F : 0.4F * told;
            his.rightArm.setRotation(-2.6F * told, 0.0F, -0.3F);
            his.leftArm.setRotation(-2.6F * told, 0.0F, 0.3F);
        }
        ModelPart tree = body.getChild(TREE);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < LEANS.length; i++) {
                ModelPart branch = tree.getChild(branch(side, i));
                float sway = Mth.sin(age * (0.06F + 0.9F * shaken) + i * 1.3F + side) * (0.04F + 0.12F * shaken);
                branch.zRot = side * (LEANS[i][0] + spread * (1.6F - LEANS[i][0]) + 0.9F * dips) + sway;
                branch.xRot = LEANS[i][1] - 0.5F * dips;
                branch.getChild(TWIG).zRot = side * (0.5F * (1.0F - spread) + 0.7F * dips) + sway;
            }
        }
        body.getChild(CLOAK).xRot = 0.06F + Math.min(0.7F, (float) npc.getDeltaMovement().horizontalDistance() * 3.0F);
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean released = npc.isReleased();
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        FraccionPoses.show(released, body.getChild(TREE), rightArm.getChild(BARK), leftArm.getChild(BARK));
        body.getChild(CLOAK).visible = !released;
        rightArm.getChild(SWORD).visible = !released;
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(TREE).visible ? 2 : 0;
    }
}
