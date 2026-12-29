package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Ggio;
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
 * Ggio's own look over an NPC's: black hair and a braid to his knees, a band of bone with two long fangs beside his face, and a
 * short sword. Released, a cat's ears and tail and a curved blade on each arm; as El Sable a beast's shoulders and arms, striped,
 * a mane, and fangs as long as his head.
 */
final class GgioModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", BRAID = "braid", MASK = "mask", SWORD = "sword", EARS = "ears", TAIL = "tail",
            BLADE = "blade", SABLE = "sable";
    /** How many pieces his braid and his tail have, and how far El Sable leans forward. */
    private static final int PIECES = 4;
    private static final float LEAN = 0.35F;

    GgioModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition braid = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.7F, 0.5F, 9.0F, 5.0F, 4.0F), PartPose.ZERO), tail = body;
        for (int i = 0; i < PIECES; i++) {
            braid = braid.addOrReplaceChild(BRAID, CubeListBuilder.create().texOffs(26, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                    PartPose.offset(0.0F, i == 0 ? -1.5F : 4.7F, i == 0 ? 4.5F : 0.0F));
            tail = tail.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(34, 12).addBox(-0.75F, -0.75F, 0.0F, 1.5F, 1.5F, 5.0F),
                    PartPose.offset(0.0F, i == 0 ? 11.0F : 0.0F, i == 0 ? 1.8F : 4.6F));
        }
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.8F, -7.4F, -4.9F, 9.6F, 2.0F, 6.0F)
                .texOffs(68, 0).addBox(-4.9F, -5.4F, -5.0F, 1.0F, 6.0F, 1.0F)
                .texOffs(68, 0).mirror().addBox(3.9F, -5.4F, -5.0F, 1.0F, 6.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild(EARS, CubeListBuilder.create()
                .texOffs(74, 0).addBox(-4.8F, -11.5F, -1.5F, 3.0F, 3.0F, 1.0F)
                .texOffs(74, 0).mirror().addBox(1.8F, -11.5F, -1.5F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild(SABLE, CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.0F, -10.0F, -1.0F, 12.0F, 12.0F, 6.0F)
                .texOffs(36, 24).addBox(-3.0F, -2.4F, -6.6F, 6.0F, 3.0F, 3.0F)
                .texOffs(62, 24).addBox(-4.6F, -8.8F, -4.7F, 9.2F, 4.0F, 4.0F)
                .texOffs(54, 24).addBox(-3.0F, -0.5F, -6.8F, 1.0F, 8.0F, 2.0F)
                .texOffs(54, 24).mirror().addBox(2.0F, -0.5F, -6.8F, 1.0F, 8.0F, 2.0F), PartPose.ZERO);
        body.addOrReplaceChild(SABLE, CubeListBuilder.create()
                .texOffs(0, 42).addBox(-8.0F, -2.0F, -4.5F, 16.0F, 9.0F, 9.0F)
                .texOffs(50, 42).addBox(-5.5F, 7.0F, -3.5F, 11.0F, 6.0F, 7.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild(BLADE, CubeListBuilder.create().mirror(left)
                            .texOffs(86, 0).addBox(-0.5F, -3.0F, -1.5F, 1.0F, 15.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 3.2F, 8.0F, 0.0F, -0.25F, 0.0F, 0.0F));
            arm.addOrReplaceChild(SABLE, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 60).addBox(side - 3.5F, -3.5F, -3.5F, 7.0F, 8.0F, 7.0F)
                    .texOffs(28, 60).addBox(side - 3.0F, 4.5F, -3.0F, 6.0F, 9.0F, 6.0F)
                    .texOffs(52, 60).addBox(side - 2.5F, 13.5F, -3.5F, 5.0F, 2.0F, 2.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(SABLE, CubeListBuilder.create().mirror(left)
                    .texOffs(66, 60).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 13.0F, 6.0F), PartPose.ZERO);
        }
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(88, 80, 2.0F, 10.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    /** As El Sable only his head is as before. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.setAllVisible(!sable(npc));
        his.head.visible = true;
    }

    private static boolean sable(NamedEspada npc) {
        return npc instanceof Ggio him && him.state() == Ggio.SABLE;
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        boolean sable = sable(npc), released = npc.isReleased();
        FormerEspada.Art art = npc instanceof Ggio him ? him.art() : null;
        if (art != null) {
            Ggio him = (Ggio) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 7.0F, 0.0F, 1.0F);
            float up = his.head.xRot - Mth.HALF_PI;
            if (art == Ggio.PUNAL) {
                FraccionPoses.cuts(his, strikes, since, told);
            } else if (art == Ggio.MANGA) {
                float out = strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F;
                his.leftArm.setRotation(Mth.lerp(out, -0.6F * told, up), Mth.lerp(out, 1.0F * told, 0.1F), 0.0F);
            } else if (art == Ggio.ZARPAZO) { // Drawn back over each shoulder in turn, then through.
                float in = strikes ? since % Ggio.EVERY : 0.0F;
                boolean runs = strikes && in < Ggio.RUNS;
                his.rightArm.setRotation(runs ? -1.7F : 0.9F * told, runs ? 0.5F : 0.0F, runs ? 0.0F : 0.6F * told);
                his.leftArm.setRotation(runs ? -1.7F : 0.9F * told, runs ? -0.5F : 0.0F, runs ? 0.0F : -0.6F * told);
                his.head.xRot = 0.3F * told;
            } else if (art == Ggio.COLMILLOS) {
                boolean second = strikes && since >= Ggio.EVERY - Ggio.FIXED;
                his.rightArm.setRotation(second ? up : 0.4F * told, second ? -0.1F : 0.0F, 0.0F);
                his.leftArm.setRotation(second ? 0.4F : Mth.lerp(told, 0.0F, up), second ? 0.0F : 0.1F, 0.0F);
            } else {
                FraccionPoses.leaps(his, strikes, strikes && !him.onGround(), told);
            }
        }
        his.body.xRot = sable ? LEAN : his.crouching ? 0.5F : 0.0F;
        his.head.z = sable ? -4.0F : 0.0F;
        FraccionPoses.wide(his, sable ? 8.0F : 5.0F, sable ? 3.4F : 1.9F);
        if (sable) {
            his.body.z = his.rightArm.z = his.leftArm.z = -2.5F;
        } else {
            his.body.z = 0.0F;
        }
        ModelPart braid = head.getChild(HAIR), tail = body;
        for (int i = 0; i < PIECES; i++) {
            braid = braid.getChild(BRAID);
            braid.xRot = (i == 0 ? 0.25F - his.head.xRot : -0.04F) + Mth.sin(age * 0.09F - i * 0.6F) * 0.06F;
            braid.zRot = Mth.sin(age * 0.07F - i * 0.7F) * 0.07F;
            tail = tail.getChild(TAIL);
            tail.xRot = (i == 0 ? -0.9F : 0.3F) + Mth.sin(age * 0.1F - i) * 0.1F;
            tail.yRot = Mth.sin(age * 0.08F - i * 0.8F) * 0.25F;
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean released = npc.isReleased(), sable = sable(npc);
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        rightArm.getChild(SWORD).visible = !released;
        FraccionPoses.show(released, head.getChild(EARS), body.getChild(TAIL), rightArm.getChild(BLADE), leftArm.getChild(BLADE));
        FraccionPoses.show(sable, head.getChild(SABLE), body.getChild(SABLE), rightArm.getChild(SABLE), leftArm.getChild(SABLE),
                rightLeg.getChild(SABLE), leftLeg.getChild(SABLE));
        head.getChild(MASK).visible = head.getChild(HAIR).visible = !sable;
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
