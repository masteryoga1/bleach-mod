package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Edrad;
import io.github.masteryoga1.bleach.entity.FormerEspada;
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
 * Edrad's own look over an NPC's: a red crest of hair, a visor of bone with two round holes, and bracers. Released, two arms of
 * dark rock as thick as he is, a crater with fire in it on each shoulder, and vents behind.
 */
final class EdradModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", VISOR = "visor", BRACER = "bracer", ROCK = "rock";

    EdradModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.3F, -8.5F, -4.3F, 8.6F, 1.5F, 8.6F)
                .texOffs(34, 0).addBox(-1.5F, -11.5F, -4.5F, 3.0F, 4.0F, 9.0F)
                .texOffs(58, 0).addBox(-1.5F, -8.0F, 4.0F, 3.0F, 8.0F, 1.5F), PartPose.ZERO);
        head.addOrReplaceChild(VISOR, CubeListBuilder.create()
                .texOffs(68, 0).addBox(-4.8F, -5.2F, -5.1F, 9.6F, 2.6F, 5.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild(BRACER, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 14).addBox(side - 2.6F, 5.0F, -2.6F, 5.2F, 4.0F, 5.2F), PartPose.ZERO);
            arm.addOrReplaceChild(ROCK, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 26).addBox(-4.5F, -5.5F, -4.5F, 9.0F, 8.0F, 9.0F)
                    .texOffs(36, 26).addBox(-3.0F, -8.5F, -3.0F, 6.0F, 3.0F, 6.0F)
                    .texOffs(60, 26).addBox(-1.0F, -9.5F, 3.0F, 2.0F, 5.0F, 2.0F)
                    .texOffs(0, 44).addBox(-4.0F, 2.5F, -4.0F, 8.0F, 8.0F, 8.0F)
                    .texOffs(32, 44).addBox(-3.5F, 10.5F, -3.5F, 7.0F, 4.0F, 7.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Edrad him = (Edrad) npc;
        boolean released = him.isReleased();
        FormerEspada.Art art = him.art();
        if (released && art == null) {
            his.rightArm.zRot += 0.15F;
            his.leftArm.zRot -= 0.15F;
        } else if (art != null) {
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            float out = strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F;
            if (art == Edrad.CARGA) {
                FraccionPoses.rushes(his, strikes ? 1.0F : told);
            } else if (art == Edrad.PUNO || art == Edrad.LLAMARADA) {
                FraccionPoses.punches(his, told, out);
            } else { // Both arms up, then down.
                float up = Mth.lerp(out, -2.7F * told, -0.6F);
                his.rightArm.setRotation(up, -0.2F, 0.0F);
                his.leftArm.setRotation(up, 0.2F, 0.0F);
            }
        }
        FraccionPoses.wide(his, released ? 8.5F : 5.0F, 1.9F);
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            arm.getChild(BRACER).visible = !released;
            arm.getChild(ROCK).visible = released;
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return rightArm.getChild(ROCK).visible ? 2 : 0;
    }
}
