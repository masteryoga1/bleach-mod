package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Findorr;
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
 * Findorr's own look over an NPC's: fair hair down his back, a mask of bone in four pieces over his face, of which only one
 * stays, and a sword. Released, a crab's shell on his back with three legs folded at each side, eyes on stalks, and two
 * claws: a great one for his left hand, a small one for his right.
 */
final class FindorrModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", MASK = "mask", SWORD = "sword", SHELL = "shell", STALKS = "stalks", LEG = "leg",
            CLAW = "claw", UPPER = "upper", LOWER = "lower";
    /** How far his claws stand open while he does nothing. */
    private static final float OPEN = 0.18F;

    FindorrModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.7F, 0.0F, 9.0F, 8.0F, 5.0F), PartPose.ZERO);
        body.addOrReplaceChild(HAIR, CubeListBuilder.create().texOffs(28, 12).addBox(-4.0F, 0.0F, 2.2F, 8.0F, 9.0F, 2.0F),
                PartPose.ZERO);
        // The upper piece at his left stays; the lower ones go first.
        for (int i = 0; i <= Findorr.PIECES; i++) {
            boolean left = i % 2 == 0;
            head.addOrReplaceChild(MASK + i, CubeListBuilder.create().texOffs(36 + 14 * i, 0)
                    .addBox(left ? 0.0F : -4.7F, i < 2 ? -6.7F : -2.9F, -5.2F, 4.7F, 3.8F, 1.0F), PartPose.ZERO);
        }
        head.addOrReplaceChild(STALKS, CubeListBuilder.create()
                .texOffs(50, 12).addBox(-3.0F, -12.5F, -3.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(50, 12).mirror().addBox(2.0F, -12.5F, -3.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(56, 12).addBox(-3.5F, -14.0F, -3.5F, 2.0F, 2.0F, 2.0F)
                .texOffs(56, 12).mirror().addBox(1.5F, -14.0F, -3.5F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        PartDefinition shell = body.addOrReplaceChild(SHELL, CubeListBuilder.create()
                .texOffs(0, 28).addBox(-7.0F, -2.0F, 2.0F, 14.0F, 13.0F, 4.0F)
                .texOffs(36, 28).addBox(-5.0F, -0.5F, 6.0F, 10.0F, 9.0F, 2.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            for (int i = 0; i < 3; i++) {
                PartDefinition leg = shell.addOrReplaceChild(LEG + side * (i + 1), CubeListBuilder.create().mirror(left)
                                .texOffs(64, 12).addBox(left ? 0.0F : -7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                        PartPose.offsetAndRotation(side * 6.0F, 2.0F + 3.5F * i, 4.0F, 0.0F, side * 0.3F, side * (-0.7F + 0.35F * i)));
                leg.addOrReplaceChild(LEG, CubeListBuilder.create().mirror(left)
                                .texOffs(84, 12).addBox(left ? 0.0F : -7.0F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F),
                        PartPose.offsetAndRotation(side * 6.6F, 0.0F, 0.0F, 0.0F, side * 0.4F, side * 1.7F));
            }
            // The claws go on from the arm, their two halves hinged at its end.
            int v = left ? 46 : 74;
            float s = left ? 1.0F : 0.6F;
            PartDefinition claw = root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(CLAW, CubeListBuilder.create()
                    .texOffs(0, v).addBox(side - 4.0F * s, left ? 2.0F : 4.0F, -4.0F * s, 8.0F * s, left ? 8.0F : 6.0F, 8.0F * s),
                    PartPose.ZERO);
            claw.addOrReplaceChild(UPPER, CubeListBuilder.create().texOffs(left ? 34 : 22, v)
                            .addBox(-3.5F * s, 0.0F, -5.0F * s, 7.0F * s, 15.0F * s, 5.0F * s), PartPose.offset(side, 9.5F, 0.0F));
            claw.addOrReplaceChild(LOWER, CubeListBuilder.create().texOffs(left ? 60 : 38, v)
                            .addBox(-3.0F * s, 0.0F, 0.0F, 6.0F * s, 13.0F * s, 3.0F * s), PartPose.offset(side, 9.5F, 0.0F));
        }
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(78, 56, 2.0F, 15.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Findorr him ? him.art() : null;
        float great = OPEN + Mth.sin(age * 0.08F) * 0.05F, small = OPEN;
        if (art != null) {
            Findorr him = (Findorr) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            float out = strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F, up = his.head.xRot - Mth.HALF_PI;
            if (art == Findorr.TAJO) {
                FraccionPoses.cuts(his, strikes, since, told);
            } else if (art == Findorr.DEDO) { // His left hand points; each shot throws it up a little.
                float kick = strikes ? Mth.clamp(1.0F - since % Findorr.EVERY / 4.0F, 0.0F, 1.0F) : 0.0F;
                his.leftArm.setRotation(up * (strikes ? 1.0F : told) - 0.35F * kick, his.head.yRot + 0.1F, 0.0F);
            } else if (art == Findorr.PINZA) {
                his.leftArm.setRotation(Mth.lerp(out, 0.7F * told, up), Mth.lerp(out, -0.4F * told, 0.25F), -0.3F * told * (1.0F - out));
                his.rightArm.setRotation(-0.5F * told, 0.0F, 0.2F);
                great = Mth.lerp(out, OPEN + 0.5F * told, 0.0F);
            } else { // The small claw goes along with the jet, from his left to his right.
                float turn = strikes ? Mth.clamp(since / (Findorr.SPRAYS - 1.0F), 0.0F, 1.0F) : 0.0F;
                his.rightArm.setRotation(-Mth.HALF_PI * (strikes ? 1.0F : told),
                        (float) Math.toRadians(Findorr.ARC) * (turn - 0.5F) * (strikes ? 1.0F : told), 0.0F);
                small = 0.45F;
            }
        }
        opens(leftArm, great);
        opens(rightArm, small);
    }

    private static void opens(ModelPart arm, float wide) {
        ModelPart claw = arm.getChild(CLAW);
        claw.getChild(UPPER).xRot = -wide;
        claw.getChild(LOWER).xRot = wide;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean released = npc.isReleased();
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        int gone = npc instanceof Findorr him ? him.state() : 0;
        for (int i = 0; i <= Findorr.PIECES; i++) {
            head.getChild(MASK + i).visible = i <= Findorr.PIECES - gone;
        }
        rightArm.getChild(SWORD).visible = !released;
        FraccionPoses.show(released, head.getChild(STALKS), body.getChild(SHELL), leftArm.getChild(CLAW), rightArm.getChild(CLAW));
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(SHELL).visible ? 2 : 0;
    }
}
