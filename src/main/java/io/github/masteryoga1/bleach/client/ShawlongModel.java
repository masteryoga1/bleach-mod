package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Shawlong;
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
 * Shawlong's own look over an NPC's: black hair drawn into a braid to his knees, half a helm of bone with a spike, a long
 * chin, a sword. Released, an earwig's shell with a mask over his whole face, five long blades to each hand, and the braid a
 * jointed tail that ends in pincers.
 */
final class ShawlongModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", BRAID = "braid", MASK = "mask", SWORD = "sword", SHELL = "shell", TAIL = "tail",
            PINCERS = "pincers", CLAWS = "claws";
    /** How many pieces his braid and his tail have. */
    private static final int PIECES = 4;

    ShawlongModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition braid = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.4F, -8.5F, -4.4F, 8.8F, 2.0F, 8.8F)
                .texOffs(0, 12).addBox(-4.4F, -6.5F, 0.5F, 8.8F, 6.0F, 4.0F), PartPose.ZERO), tail = body;
        for (int i = 0; i < PIECES; i++) {
            braid = braid.addOrReplaceChild(BRAID, CubeListBuilder.create().texOffs(26, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                    PartPose.offset(0.0F, i == 0 ? -1.5F : 5.7F, i == 0 ? 4.5F : 0.0F));
            tail = tail.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(34, 12).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 6.0F),
                    PartPose.offset(0.0F, i == 0 ? 10.0F : 0.0F, i == 0 ? 2.0F : 5.6F));
        }
        for (int side = -1; side <= 1; side += 2) {
            tail.addOrReplaceChild((side > 0 ? "left_" : "right_") + PINCERS, CubeListBuilder.create().mirror(side > 0)
                            .texOffs(54, 12).addBox(-0.75F, -0.75F, 0.0F, 1.5F, 1.5F, 8.0F),
                    PartPose.offsetAndRotation(side * 1.5F, 0.0F, 5.6F, 0.0F, side * 0.35F, 0.0F));
        }
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(36, 0).addBox(0.2F, -9.0F, -4.8F, 4.8F, 5.0F, 9.0F)
                .texOffs(64, 0).addBox(1.5F, -13.0F, -1.0F, 1.0F, 4.0F, 3.0F), PartPose.ZERO);
        head.addOrReplaceChild(SHELL, CubeListBuilder.create()
                .texOffs(0, 26).addBox(-5.0F, -9.2F, -5.0F, 10.0F, 9.0F, 10.0F)
                .texOffs(42, 26).addBox(-3.5F, -14.0F, -3.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(42, 26).mirror().addBox(2.5F, -14.0F, -3.0F, 1.0F, 5.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild(SHELL, CubeListBuilder.create()
                .texOffs(0, 46).addBox(-5.0F, -0.5F, -3.0F, 10.0F, 9.0F, 6.0F)
                .texOffs(32, 46).addBox(-3.5F, 8.5F, -2.6F, 7.0F, 4.0F, 5.2F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild(SHELL, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 62).addBox(side - 3.0F, -3.5F, -3.0F, 6.0F, 5.0F, 6.0F)
                    .texOffs(24, 62).addBox(side - 2.5F, 4.0F, -2.5F, 5.0F, 6.0F, 5.0F), PartPose.ZERO);
            CubeListBuilder claws = CubeListBuilder.create().mirror(left);
            for (int one = 0; one < 5; one++) {
                claws.texOffs(44 + 6 * one, 62).addBox(side * 0.6F - 0.5F, one == 2 ? 10.0F : 9.0F, -2.9F + 1.25F * one, 1.0F, 13.0F, 0.8F);
            }
            arm.addOrReplaceChild(CLAWS, claws, PartPose.ZERO);
        }
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(0, 76, 2.0F, 15.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Shawlong him ? him.art() : null;
        float over = 0.0F; // How far his tail comes over his head.
        if (art != null) {
            Shawlong him = (Shawlong) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            float out = strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F;
            if (art == Shawlong.TAJO) {
                FraccionPoses.cuts(his, strikes, since, told);
            } else if (art == Shawlong.PUNTA) {
                FraccionPoses.punches(his, told, out);
            } else if (art == Shawlong.CINCO) { // One hand back at his side, then across.
                his.rightArm.setRotation(Mth.lerp(out, -1.2F * told, -1.4F), Mth.lerp(out, 1.4F * told, -0.8F), 0.0F);
                his.leftArm.setRotation(0.3F * told, 0.0F, -0.4F * told);
            } else if (art == Shawlong.TIJERAS) { // Both arms wide, then shut.
                float wide = Mth.lerp(out, 1.3F * told, -0.35F);
                his.rightArm.setRotation(-1.5F * told, wide, 0.0F);
                his.leftArm.setRotation(-1.5F * told, -wide, 0.0F);
            } else {
                over = strikes ? 1.0F : 0.7F * told;
                his.rightArm.zRot += 0.3F;
                his.leftArm.zRot -= 0.3F;
            }
        }
        FraccionPoses.bends(his, 0.35F * over);
        ModelPart braid = head.getChild(HAIR), tail = body;
        for (int i = 0; i < PIECES; i++) {
            braid = braid.getChild(BRAID);
            braid.xRot = (i == 0 ? 0.25F - his.head.xRot : -0.04F) + Mth.sin(age * 0.08F - i * 0.6F) * 0.05F;
            braid.zRot = Mth.sin(age * 0.06F - i * 0.7F) * 0.06F;
            tail = tail.getChild(TAIL);
            tail.xRot = Mth.lerp(over, (i == 0 ? -0.6F : 0.25F) + Mth.sin(age * 0.09F - i) * 0.06F, i == 0 ? 1.2F : 0.62F);
            tail.yRot = (1.0F - over) * Mth.sin(age * 0.07F - i * 0.8F) * 0.2F;
        }
        float open = art == Shawlong.COLA && over < 1.0F ? 0.8F : 0.35F;
        tail.getChild("left_" + PINCERS).yRot = open;
        tail.getChild("right_" + PINCERS).yRot = -open;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        FraccionPoses.show(released, head.getChild(SHELL), body.getChild(SHELL), body.getChild(TAIL), rightArm.getChild(SHELL), leftArm.getChild(SHELL),
                rightArm.getChild(CLAWS), leftArm.getChild(CLAWS));
        FraccionPoses.show(!released, head.getChild(HAIR), head.getChild(MASK), rightArm.getChild(SWORD));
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
