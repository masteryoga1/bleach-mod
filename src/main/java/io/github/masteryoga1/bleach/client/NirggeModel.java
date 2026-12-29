package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nirgge;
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
 * Nirgge's own look: a man's head, a cap of bone with two short tusks beside his mouth, and a giant's belly and limbs. Released,
 * a mammoth upon two legs: a great skull with ears, tusks that turn up, a trunk of five pieces, a hump, and long brown fur.
 */
final class NirggeModel extends NamedEspadaRenderer.LookModel {
    private static final String MASK = "mask", MAN = "man", MAMMOTH = "mammoth", EAR = "ear", TUSK = "tusk", TRUNK = "trunk";
    /** How many pieces his trunk has. */
    private static final int PIECES = 5;

    NirggeModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        FraccionPoses.giant(root, MAN);
        PartDefinition mask = head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(44, 0).addBox(-4.5F, -8.7F, -4.7F, 9.0F, 3.0F, 9.0F), PartPose.ZERO);
        PartDefinition skull = head.addOrReplaceChild(MAMMOTH, CubeListBuilder.create()
                .texOffs(0, 42).addBox(-5.5F, -11.0F, -6.5F, 11.0F, 12.0F, 11.0F)
                .texOffs(44, 42).addBox(-4.0F, -13.0F, -4.5F, 8.0F, 2.0F, 7.0F), PartPose.ZERO);
        PartDefinition trunk = skull;
        for (int i = 0; i < PIECES; i++) {
            float wide = 4.0F - 0.5F * i;
            trunk = trunk.addOrReplaceChild(TRUNK, CubeListBuilder.create().texOffs(74, 42 + 9 * i)
                    .addBox(-wide * 0.5F, 0.0F, -wide * 0.5F, wide, 5.0F, wide), PartPose.offset(0.0F, i == 0 ? -4.0F : 4.6F, i == 0 ? -6.5F : 0.0F));
        }
        body.addOrReplaceChild(MAMMOTH, CubeListBuilder.create()
                .texOffs(0, 65).addBox(-9.0F, -3.0F, -6.0F, 18.0F, 17.0F, 12.0F)
                .texOffs(60, 87).addBox(-7.0F, -7.0F, -3.0F, 14.0F, 5.0F, 10.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            mask.addOrReplaceChild(TUSK + side, CubeListBuilder.create().mirror(left).texOffs(80, 0)
                            .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 3.6F, -2.5F, -4.4F, -0.7F, 0.0F, -side * 0.15F));
            skull.addOrReplaceChild(EAR + side, CubeListBuilder.create().mirror(left).texOffs(92, 0)
                            .addBox(left ? 0.0F : -7.0F, -2.0F, 0.0F, 7.0F, 9.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 5.0F, -7.0F, -1.0F, 0.0F, -side * 0.5F, side * 0.15F));
            PartDefinition tusk = skull.addOrReplaceChild(TUSK + side, CubeListBuilder.create().mirror(left).texOffs(92, 12)
                            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 3.8F, -1.5F, -6.0F, -0.8F, 0.0F, -side * 0.3F));
            tusk.addOrReplaceChild(TUSK, CubeListBuilder.create().mirror(left).texOffs(102, 12)
                            .addBox(-0.75F, 0.0F, -0.75F, 1.5F, 8.0F, 1.5F),
                    PartPose.offsetAndRotation(0.0F, 7.4F, 0.0F, -1.1F, 0.0F, side * 0.35F));
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(MAMMOTH, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 95).addBox(-4.0F, -3.5F, -4.0F, 8.0F, 17.0F, 8.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(MAMMOTH, CubeListBuilder.create().mirror(left)
                    .texOffs(32, 103).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 12.0F, 8.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Sealed, only his head is as another man's; released, not even that. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.setAllVisible(false);
        his.head.visible = !npc.isReleased();
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Nirgge him = (Nirgge) npc;
        boolean released = him.isReleased();
        his.rightArm.zRot += 0.15F;
        his.leftArm.zRot -= 0.15F;
        // How far his trunk is swung up before him.
        float swung = 0.12F + Mth.sin(age * 0.06F) * 0.08F;
        FormerEspada.Art art = him.art();
        his.head.zRot = 0.0F;
        if (him.dazed()) { // He reels, head down and arms hanging.
            his.head.xRot = 0.6F;
            his.head.zRot = Mth.sin(age * 0.25F) * 0.25F;
            his.rightArm.setRotation(-0.35F, 0.0F, 0.1F);
            his.leftArm.setRotation(-0.35F, 0.0F, -0.1F);
        } else if (art != null) {
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 10.0F, 0.0F, 1.0F);
            float out = strikes ? Mth.clamp(since / 3.0F, 0.0F, 1.0F) : 0.0F;
            if (art == Nirgge.PUNO) {
                FraccionPoses.punches(his, told, out);
            } else if (art == Nirgge.CARGA || art == Nirgge.COLMILLADA) {
                FraccionPoses.rushes(his, strikes ? 1.0F : told);
                swung = art == Nirgge.COLMILLADA ? 0.55F : swung;
            } else if (art == Nirgge.TROMPA) { // Curled under, then out and up.
                swung = Mth.lerp(out, -0.45F * told, 0.5F);
                his.head.xRot = Mth.lerp(out, 0.5F * told, -0.4F);
            } else {
                his.rightLeg.xRot = -1.3F * told * (1.0F - out);
                his.leftLeg.xRot = 0.0F;
                his.rightArm.setRotation(-2.4F * told * (1.0F - out), 0.0F, 0.5F);
                his.leftArm.setRotation(-2.4F * told * (1.0F - out), 0.0F, -0.5F);
                swung = 0.6F * told * (1.0F - out);
            }
        }
        FraccionPoses.wide(his, released ? 12.5F : 8.5F, released ? 4.6F : 3.2F);
        his.head.z = released ? -5.0F : 0.0F;
        ModelPart trunk = head.getChild(MAMMOTH).getChild(TRUNK);
        for (int i = 0; i < PIECES; i++) {
            trunk.xRot = -swung * (i == 0 ? 1.6F : 1.0F) - (i == 0 ? 0.15F : 0.0F);
            trunk = i < PIECES - 1 ? trunk.getChild(TRUNK) : trunk;
        }
        for (int side = -1; side <= 1; side += 2) {
            head.getChild(MAMMOTH).getChild(EAR + side).yRot = -side * (0.5F + Mth.sin(age * 0.09F) * 0.15F);
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty() || npc.isReleased();
        boolean released = npc.isReleased();
        head.getChild(MASK).visible = !released;
        head.getChild(MAMMOTH).visible = released;
        for (ModelPart part : new ModelPart[] {body, rightArm, leftArm, rightLeg, leftLeg}) {
            part.getChild(MAN).visible = !released;
            part.getChild(MAMMOTH).visible = released;
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(MAMMOTH).visible ? 2 : 0;
    }
}
