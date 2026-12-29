package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Menoly;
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

/** Menoly's own look over an NPC's: short fair hair, and a mask of bone with one horn over her right eye. */
final class MenolyModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", MASK = "mask", HORN = "horn";

    MenolyModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition head = mesh.getRoot().getChild("head");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(36, 0).addBox(-4.5F, -5.7F, -0.5F, 9.0F, 5.0F, 5.0F), PartPose.ZERO);
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-4.8F, -6.6F, -4.9F, 5.0F, 5.0F, 1.0F)
                        .texOffs(12, 13).addBox(-4.8F, -6.6F, -3.9F, 1.0F, 4.0F, 5.0F), PartPose.ZERO)
                .addOrReplaceChild(HORN, CubeListBuilder.create().texOffs(26, 13).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                        PartPose.offsetAndRotation(-3.5F, -6.4F, -4.4F, 0.3F, 0.0F, -0.35F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Menoly her = (Menoly) npc;
        FormerEspada.Art art = her.art();
        if (art == null) {
            return;
        }
        boolean strikes = her.striking();
        float since = her.artAge(age - her.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        if (art == Menoly.VUELO) {
            boolean air = strikes && !her.onGround();
            FraccionPoses.leaps(his, strikes, air, told);
            if (air) { // Feet first.
                his.rightLeg.xRot = -1.5F;
                his.leftLeg.xRot = -1.2F;
            }
        } else if (art == Menoly.AGARRE) {
            float out = strikes ? 1.0F : 0.6F * told;
            FraccionPoses.aims(his, out);
            his.rightArm.yRot += strikes ? 0.0F : -0.5F * told;
            his.leftArm.yRot += strikes ? 0.0F : 0.5F * told;
        } else {
            FraccionPoses.punches(his, told, strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F);
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    /** She fights with her bare hands. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return 0;
    }
}
