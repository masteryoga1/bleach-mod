package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.DiRoy;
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
 * Di Roy's own look over an NPC's: a helm of bone down to his eyes, drawn out to each side as a hammer shark's head is, a high
 * collar, and long nails. He goes bent, his arms before him.
 */
final class DiRoyModel extends NamedEspadaRenderer.LookModel {
    private static final String HELM = "helm", COLLAR = "collar", NAILS = "nails";
    /** How far he is bent. */
    private static final float BENT = 0.3F;

    DiRoyModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild(HELM, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.6F, -9.0F, -4.8F, 9.2F, 5.0F, 9.4F)
                .texOffs(38, 0).addBox(-9.0F, -7.6F, -4.0F, 4.4F, 2.4F, 4.0F)
                .texOffs(38, 0).mirror().addBox(4.6F, -7.6F, -4.0F, 4.4F, 2.4F, 4.0F).mirror(false)
                .texOffs(56, 0).addBox(-0.5F, -11.5F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild(COLLAR, CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4.5F, -2.0F, -2.8F, 9.0F, 3.0F, 5.6F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            root.getChild(side > 0 ? "left_arm" : "right_arm").addOrReplaceChild(NAILS, CubeListBuilder.create().mirror(side > 0)
                    .texOffs(30, 16).addBox(side - 2.0F, 10.0F, -2.2F, 4.0F, 4.0F, 1.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 32);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof DiRoy him ? him.art() : null;
        if (art == null) {
            his.rightArm.xRot -= 0.35F;
            his.leftArm.xRot -= 0.35F;
        } else {
            DiRoy him = (DiRoy) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 7.0F, 0.0F, 1.0F);
            if (art == DiRoy.SALTO) {
                FraccionPoses.leaps(his, strikes, strikes && !him.onGround(), told);
            } else { // The one hand, then the other.
                boolean other = strikes && since >= DiRoy.OTHER;
                float down = strikes ? Mth.clamp((since - (other ? DiRoy.OTHER : 0)) / 3.0F, 0.0F, 1.0F) : 0.0F;
                float hits = Mth.lerp(down, -2.6F * (strikes ? 1.0F : told), -0.5F), waits = other ? -0.5F : -2.6F * told;
                his.rightArm.setRotation(other ? waits : hits, -0.3F, 0.0F);
                his.leftArm.setRotation(other ? hits : waits, 0.3F, 0.0F);
            }
        }
        his.body.xRot = BENT;
        his.body.z = his.rightArm.z = his.leftArm.z = -3.0F;
        his.head.z = -3.0F;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return 0;
    }
}
