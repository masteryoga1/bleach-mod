package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.MilaRose;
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
 * Mila Rose's own look over an NPC's: long hair in waves, a crown of three points of bone, a collar of it, and her broad
 * sword. Released, a lioness's mane, ears and tail, armour on her shoulders and shins, and the sword half as long again.
 */
final class MilaRoseModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", CROWN = "crown", COLLAR = "collar", SWORD = "sword", GREAT = "great", MANE = "mane",
            PLATE = "plate", TAIL = "tail";

    MilaRoseModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-5.0F, -5.7F, 0.0F, 10.0F, 9.0F, 5.0F), PartPose.ZERO);
        PartDefinition crown = head.addOrReplaceChild(CROWN, CubeListBuilder.create()
                .texOffs(36, 0).addBox(-5.0F, -7.4F, -5.0F, 10.0F, 1.0F, 6.0F), PartPose.ZERO);
        for (int i = -1; i <= 1; i++) {
            crown.addOrReplaceChild(CROWN + i, CubeListBuilder.create().texOffs(68, 0)
                            .addBox(-1.0F, i == 0 ? -4.0F : -3.0F, -0.5F, 2.0F, i == 0 ? 4.0F : 3.0F, 1.0F),
                    PartPose.offset(3.2F * i, -7.0F, -4.6F));
        }
        head.addOrReplaceChild(MANE, CubeListBuilder.create()
                .texOffs(0, 26).addBox(-7.0F, -10.5F, -2.0F, 14.0F, 13.0F, 4.0F)
                .texOffs(36, 26).addBox(-6.0F, -9.5F, 2.0F, 12.0F, 15.0F, 4.0F)
                .texOffs(74, 0).addBox(-6.0F, -12.0F, -2.5F, 3.0F, 3.0F, 1.0F)
                .texOffs(74, 0).mirror().addBox(3.0F, -12.0F, -2.5F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(82, 0).addBox(-3.5F, -0.8F, -3.0F, 7.0F, 2.0F, 6.0F),
                PartPose.ZERO);
        PartDefinition tail = body;
        for (int i = 0; i < 3; i++) {
            tail = tail.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(108, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F),
                    PartPose.offset(0.0F, i == 0 ? 11.0F : 0.0F, i == 0 ? 1.8F : 4.7F));
        }
        tail.addOrReplaceChild(MANE, CubeListBuilder.create().texOffs(108, 8).addBox(-1.0F, -1.0F, 4.0F, 2.0F, 2.0F, 3.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(PLATE, CubeListBuilder.create().mirror(left)
                    .texOffs(68, 26).addBox(side - 3.0F, -3.2F, -3.0F, 6.0F, 4.0F, 6.0F)
                    .texOffs(92, 26).addBox(side - 2.5F, 5.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(PLATE, CubeListBuilder.create().mirror(left)
                    .texOffs(68, 36).addBox(-2.6F, 5.0F, -2.8F, 5.2F, 6.0F, 5.2F), PartPose.ZERO);
        }
        PartDefinition arm = root.getChild("right_arm");
        arm.addOrReplaceChild(SWORD, sword(15.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        arm.addOrReplaceChild(GREAT, sword(22.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A broad sword held out before the hand, its blade this long. */
    private static CubeListBuilder sword(float blade) {
        int v = blade > 20.0F ? 70 : 46;
        return CubeListBuilder.create().texOffs(88, 46).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 7.0F)
                .texOffs(104, 46).addBox(-1.0F, -2.5F, -4.0F, 2.0F, 5.0F, 1.0F)
                .texOffs(0, v).addBox(-0.5F, -2.5F, -4.0F - blade, 1.0F, 5.0F, blade);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof MilaRose her ? her.art() : null;
        if (art != null) {
            MilaRose her = (MilaRose) npc;
            boolean strikes = her.striking();
            float since = her.artAge(age - her.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            if (art == MilaRose.TAJO) {
                float up = strikes ? Mth.lerp(Mth.clamp(since / 3.0F, 0.0F, 1.0F), -2.8F, -0.5F) : -2.8F * told;
                his.rightArm.setRotation(up, -0.25F, 0.0F);
                his.leftArm.setRotation(up, 0.35F, 0.0F);
            } else if (art == MilaRose.SALTO) {
                boolean air = strikes && since < MilaRose.LEAP && !her.onGround();
                his.rightArm.setRotation(strikes ? air ? -2.8F : -0.4F : -1.0F * told, -0.2F, 0.0F);
                his.leftArm.setRotation(strikes ? air ? -2.8F : -0.4F : -1.0F * told, 0.2F, 0.0F);
                his.rightLeg.xRot = air ? -1.0F : 0.0F;
                his.leftLeg.xRot = air ? 0.6F : 0.0F;
            } else {
                his.head.xRot = strikes ? -0.2F : 0.6F * told;
                his.rightArm.setRotation(0.5F * told, 0.0F, 0.9F * told);
                his.leftArm.setRotation(0.5F * told, 0.0F, -0.9F * told);
            }
        }
        ModelPart tail = body.getChild(TAIL);
        for (int i = 0; i < 3; i++) {
            tail.xRot = (i == 0 ? -1.0F : 0.45F) + Mth.sin(age * 0.08F + i) * 0.08F;
            tail.yRot = Mth.sin(age * 0.06F + i) * 0.25F;
            tail = i < 2 ? tail.getChild(TAIL) : tail;
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        head.getChild(CROWN).visible = body.getChild(COLLAR).visible = rightArm.getChild(SWORD).visible = !released;
        head.getChild(MANE).visible = body.getChild(TAIL).visible = rightArm.getChild(GREAT).visible = released;
        for (ModelPart part : new ModelPart[] {rightArm, leftArm, rightLeg, leftLeg}) {
            part.getChild(PLATE).visible = released;
        }
    }

    /** Her sword is drawn in her hand here, a broader one than any item. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return head.getChild(MANE).visible ? 2 : 0;
    }
}
