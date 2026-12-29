package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Poww;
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
 * Poww's own look: only his bald head is an NPC's, with a crest of bone along it; a belly as round as a barrel, thick arms and
 * legs. Released, a whale's bulk upon two legs, its back dark and its throat pale and furrowed, arms as long as he is, and a tail.
 */
final class PowwModel extends NamedEspadaRenderer.LookModel {
    private static final String CREST = "crest", MAN = "man", WHALE = "whale", TAIL = "tail";

    PowwModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(CREST, CubeListBuilder.create()
                .texOffs(44, 0).addBox(-1.0F, -10.0F, -4.5F, 2.0F, 2.0F, 9.0F)
                .texOffs(66, 0).addBox(-4.4F, -8.4F, -4.4F, 8.8F, 1.0F, 8.8F), PartPose.ZERO);
        body.addOrReplaceChild(MAN, CubeListBuilder.create().texOffs(0, 0).addBox(-6.5F, -0.5F, -4.5F, 13.0F, 13.0F, 9.0F), PartPose.ZERO);
        PartDefinition whale = body.addOrReplaceChild(WHALE, CubeListBuilder.create()
                .texOffs(0, 42).addBox(-10.0F, -6.0F, -6.0F, 20.0F, 20.0F, 14.0F)
                .texOffs(68, 42).addBox(-8.0F, 0.0F, -8.0F, 16.0F, 13.0F, 2.0F)
                .texOffs(68, 58).addBox(-7.0F, -12.0F, -2.0F, 14.0F, 6.0F, 9.0F), PartPose.ZERO);
        PartDefinition tail = whale.addOrReplaceChild(TAIL, CubeListBuilder.create()
                .texOffs(66, 76).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 9.0F), PartPose.offset(0.0F, 9.0F, 7.0F));
        tail.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(66, 92).addBox(-8.0F, -0.5F, 0.0F, 16.0F, 1.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, 8.5F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm"), leg = root.getChild(left ? "left_leg" : "right_leg");
            arm.addOrReplaceChild(MAN, CubeListBuilder.create().mirror(left).texOffs(0, 22)
                    .addBox(-3.0F, -2.5F, -3.0F, 6.0F, 13.0F, 6.0F), PartPose.ZERO);
            arm.addOrReplaceChild(WHALE, CubeListBuilder.create().mirror(left).texOffs(0, 76)
                    .addBox(-4.5F, -3.5F, -4.5F, 9.0F, 18.0F, 9.0F), PartPose.ZERO);
            leg.addOrReplaceChild(MAN, CubeListBuilder.create().mirror(left).texOffs(24, 22)
                    .addBox(-3.0F, 0.0F, -3.0F, 6.0F, 12.0F, 6.0F), PartPose.ZERO);
            leg.addOrReplaceChild(WHALE, CubeListBuilder.create().mirror(left).texOffs(36, 76)
                    .addBox(-3.5F, 0.0F, -4.0F, 7.0F, 12.0F, 8.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Only his head is as another man's. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.setAllVisible(false);
        his.head.visible = true;
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Poww him = (Poww) npc;
        boolean released = him.isReleased();
        float hangs = released ? 0.22F : 0.12F, swells = 1.0F;
        his.rightArm.zRot += hangs;
        his.leftArm.zRot -= hangs;
        FormerEspada.Art art = him.art();
        if (art != null) {
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 10.0F, 0.0F, 1.0F);
            float out = strikes ? Mth.clamp(since / 3.0F, 0.0F, 1.0F) : 0.0F;
            if (art == Poww.PALMADA) {
                his.rightArm.setRotation(Mth.lerp(out, 0.9F * told, -1.5F), Mth.lerp(out, 0.0F, -0.4F), 0.2F);
                his.leftArm.setRotation(-0.5F * told, 0.0F, -0.4F);
            } else if (art == Poww.PISOTON) {
                his.rightLeg.xRot = -1.2F * told * (1.0F - out);
                his.leftLeg.xRot = 0.0F;
                his.rightArm.setRotation(-0.5F * told, 0.0F, 0.9F * told);
                his.leftArm.setRotation(-0.5F * told, 0.0F, -0.9F * told);
            } else if (art == Poww.BRAZO) { // Out to the side, then right across.
                his.rightArm.setRotation(-Mth.HALF_PI * told, Mth.lerp(out, 1.7F * told, -1.1F), 0.0F);
                his.leftArm.setRotation(0.4F * told, 0.0F, -0.5F);
            } else if (art == Poww.SOPLO) {
                swells = strikes ? Mth.lerp(out, 1.18F, 0.94F) : 1.0F + 0.18F * Mth.clamp(since / art.tell(), 0.0F, 1.0F);
                his.rightArm.setRotation(Mth.lerp(out, 0.6F * told, -0.3F), 0.0F, 0.7F * told);
                his.leftArm.setRotation(Mth.lerp(out, 0.6F * told, -0.3F), 0.0F, -0.7F * told);
                his.head.xRot = Mth.lerp(out, -0.5F * told, 0.25F);
            } else {
                boolean air = strikes && !him.onGround();
                FraccionPoses.leaps(his, strikes, air, told);
                his.rightArm.zRot = air ? 0.8F : 0.4F;
                his.leftArm.zRot = air ? -0.8F : -0.4F;
            }
        }
        his.body.xScale = his.body.zScale = swells;
        his.rightArm.x = released ? -14.0F : -8.5F;
        his.leftArm.x = released ? 14.0F : 8.5F;
        his.rightLeg.x = released ? -5.0F : -3.2F;
        his.leftLeg.x = released ? 5.0F : 3.2F;
        if (released) { // His head sits low before the bulk.
            his.head.y -= 4.0F;
            his.head.z = -6.0F;
        } else {
            his.head.z = 0.0F;
        }
        ModelPart tail = body.getChild(WHALE).getChild(TAIL);
        tail.xRot = -0.55F + Mth.sin(age * 0.07F) * 0.1F;
        tail.getChild(TAIL).xRot = 0.3F + Mth.sin(age * 0.07F - 0.8F) * 0.2F;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        for (ModelPart part : new ModelPart[] {body, rightArm, leftArm, rightLeg, leftLeg}) {
            part.getChild(MAN).visible = !released;
            part.getChild(WHALE).visible = released;
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(WHALE).visible ? 2 : 0;
    }
}
