package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Charlotte;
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
 * Charlotte's own look over an NPC's: purple hair in waves to his waist, a tiara of bone, a frill at his throat, and a slim
 * sword. Released, a ruff of petals about his neck, a short stiff skirt, thorns on his shoulders and briars round his arms.
 */
final class CharlotteModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", TIARA = "tiara", FRILL = "frill", SWORD = "sword", RUFF = "ruff", SKIRT = "skirt",
            THORN = "thorn", BRIAR = "briar";

    CharlotteModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-5.0F, -5.8F, -0.5F, 10.0F, 9.0F, 5.5F), PartPose.ZERO);
        body.addOrReplaceChild(HAIR, CubeListBuilder.create().texOffs(30, 12).addBox(-5.0F, 0.0F, 2.2F, 10.0F, 12.0F, 2.0F),
                PartPose.ZERO);
        PartDefinition tiara = head.addOrReplaceChild(TIARA, CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.8F, -8.0F, -5.1F, 9.6F, 1.0F, 5.0F), PartPose.ZERO);
        for (int i = -1; i <= 1; i++) {
            tiara.addOrReplaceChild(TIARA + i, CubeListBuilder.create().texOffs(66, 0)
                            .addBox(-1.0F, i == 0 ? -4.0F : -2.5F, -0.5F, 2.0F, i == 0 ? 4.0F : 3.0F, 1.0F),
                    PartPose.offsetAndRotation(2.6F * i, -7.6F, -4.7F, 0.0F, 0.0F, 0.25F * i));
        }
        body.addOrReplaceChild(FRILL, CubeListBuilder.create().texOffs(72, 0).addBox(-4.5F, -1.0F, -3.2F, 9.0F, 3.0F, 6.4F),
                PartPose.ZERO);
        body.addOrReplaceChild(RUFF, CubeListBuilder.create().texOffs(0, 28).addBox(-8.0F, -1.5F, -6.0F, 16.0F, 2.0F, 12.0F),
                PartPose.rotation(0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild(SKIRT, CubeListBuilder.create().texOffs(0, 74).addBox(-9.0F, 9.5F, -9.0F, 18.0F, 1.0F, 18.0F)
                .texOffs(0, 94).addBox(-6.0F, 8.5F, -6.0F, 12.0F, 3.0F, 12.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            for (int i = 0; i < 3; i++) {
                arm.addOrReplaceChild(THORN + i, CubeListBuilder.create().texOffs(104, 0).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                        PartPose.offsetAndRotation(side * 1.5F, -1.5F, 0.0F, (i - 1) * 0.6F, 0.0F, side * 0.7F));
            }
            arm.addOrReplaceChild(BRIAR, CubeListBuilder.create().mirror(left)
                    .texOffs(56, 28).addBox(side - 2.6F, 0.5F, -2.6F, 5.2F, 9.0F, 5.2F), PartPose.ZERO);
        }
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(0, 46, 2.0F, 15.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Charlotte him ? him.art() : null;
        if (art == null) {
            if (his.attackTime <= 0.0F) { // A hand on his hip.
                his.leftArm.setRotation(0.35F, 0.0F, -0.75F);
            }
            return;
        }
        Charlotte him = (Charlotte) npc;
        boolean strikes = him.striking();
        float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        if (art == Charlotte.TAJO) {
            FraccionPoses.cuts(his, strikes, since, told);
        } else if (art == Charlotte.GUILLOTINA) {
            FraccionPoses.leaps(his, strikes, strikes && !him.onGround(), told);
        } else if (art == Charlotte.ROSA) { // His arms wide, then crossed.
            float shut = strikes ? Mth.clamp(since / 3.0F, 0.0F, 1.0F) : 0.0F;
            his.rightArm.setRotation(-1.3F * told, Mth.lerp(shut, 1.2F, -0.9F) * told, 0.0F);
            his.leftArm.setRotation(-1.3F * told, Mth.lerp(shut, -1.2F, 0.9F) * told, 0.0F);
        } else {
            FraccionPoses.aims(his, strikes ? 1.0F : told);
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean released = npc.isReleased();
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        FraccionPoses.show(!released, body.getChild(FRILL), rightArm.getChild(SWORD));
        FraccionPoses.show(released, body.getChild(RUFF), body.getChild(SKIRT));
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            FraccionPoses.show(released, arm.getChild(BRIAR), arm.getChild(THORN + 0), arm.getChild(THORN + 1), arm.getChild(THORN + 2));
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(RUFF).visible ? 2 : 0;
    }
}
