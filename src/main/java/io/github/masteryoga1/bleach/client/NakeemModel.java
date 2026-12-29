package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Nakeem;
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

/** Nakeem's own look: a fringe of black hair, a plate of bone over the right half of his face, and a giant's belly and limbs. */
final class NakeemModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", MASK = "mask", MAN = "man";

    NakeemModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        FraccionPoses.giant(root, MAN);
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(44, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 4.0F, 9.0F)
                .texOffs(80, 0).addBox(-4.5F, -4.7F, 0.5F, 9.0F, 3.0F, 4.0F), PartPose.ZERO);
        head.addOrReplaceChild(MASK, CubeListBuilder.create().texOffs(48, 22).addBox(-4.8F, -9.0F, -5.0F, 5.0F, 7.0F, 6.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Only his head is as another man's. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.setAllVisible(false);
        his.head.visible = true;
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Nakeem him = (Nakeem) npc;
        his.rightArm.zRot += 0.12F;
        his.leftArm.zRot -= 0.12F;
        FormerEspada.Art art = him.art();
        if (art != null) {
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            if (art == Nakeem.CAIDA) {
                FraccionPoses.leaps(his, strikes, strikes && !him.onGround(), told);
            } else {
                float at = art == Nakeem.ESPALDA ? Nakeem.LATER : 0.0F;
                FraccionPoses.punches(his, told, strikes ? Mth.clamp((since - at) / 2.0F, 0.0F, 1.0F) : 0.0F);
            }
        }
        FraccionPoses.wide(his, 8.5F, 3.2F);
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
