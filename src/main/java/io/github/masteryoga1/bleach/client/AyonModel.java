package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Ayon;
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

/**
 * Ayon's whole body, as nothing of an NPC's shows: a hunched giant, a deer's skull with antlers looking out of a lion's
 * mane, arms down to its knees, a deer's legs, and a snake for a tail. Once its arms have swollen each is twice as thick.
 */
final class AyonModel extends NamedEspadaRenderer.LookModel {
    private static final String SKULL = "skull", JAW = "jaw", ANTLER = "antler", CHEST = "chest", TAIL = "tail", LIMB = "limb",
            GROWN = "grown";
    /** How many pieces its tail has, the last the snake's head. */
    private static final int PIECES = 6;
    /** How far it leans on its way, and bent over its fists; and how far its arms and legs stand from its middle. */
    private static final float HUNCH = 0.3F, BENT = 0.85F, SHOULDER = 9.5F, HIP = 3.6F;

    AyonModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition skull = head.addOrReplaceChild(SKULL, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -7.0F, 8.0F, 7.0F, 7.0F)
                .texOffs(30, 0).addBox(-2.5F, -5.0F, -12.0F, 5.0F, 4.0F, 5.0F)
                .texOffs(0, 16).addBox(-6.5F, -10.5F, -4.0F, 13.0F, 14.0F, 9.0F), PartPose.ZERO);
        skull.addOrReplaceChild(JAW, CubeListBuilder.create().texOffs(50, 0).addBox(-2.0F, 0.0F, -9.0F, 4.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, -1.0F, -2.0F));
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition beam = skull.addOrReplaceChild(ANTLER + side, CubeListBuilder.create()
                            .texOffs(76, 0).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F),
                    PartPose.offsetAndRotation(3.0F * side, -9.5F, -4.0F, 0.35F, 0.0F, 0.75F * side));
            beam.addOrReplaceChild(ANTLER, CubeListBuilder.create().texOffs(76, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -7.5F, 0.0F, -0.5F, 0.0F, -0.8F * side));
            for (int tine = 0; tine < 2; tine++) {
                beam.addOrReplaceChild(LIMB + tine, CubeListBuilder.create().texOffs(82, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                        PartPose.offsetAndRotation(0.0F, -3.0F - 3.0F * tine, 0.0F, 0.9F, 0.0F, -0.5F * side));
            }
        }
        body.addOrReplaceChild(CHEST, CubeListBuilder.create()
                .texOffs(0, 40).addBox(-8.0F, -2.0F, -4.5F, 16.0F, 9.0F, 9.0F)
                .texOffs(50, 40).addBox(-5.0F, 7.0F, -3.0F, 10.0F, 6.0F, 6.0F)
                .texOffs(46, 16).addBox(-6.5F, -3.0F, 3.5F, 13.0F, 14.0F, 4.0F), PartPose.ZERO);
        PartDefinition tail = body;
        for (int i = 0; i < PIECES; i++) {
            boolean last = i == PIECES - 1;
            tail = tail.addOrReplaceChild(TAIL, last
                    ? CubeListBuilder.create().texOffs(100, 16).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 6.0F)
                    : CubeListBuilder.create().texOffs(80, 28).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F),
                    PartPose.offset(0.0F, i == 0 ? 11.0F : 0.0F, i == 0 ? 2.0F : 6.5F));
        }
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm"), leg = root.getChild(left ? "left_leg" : "right_leg");
            arm.addOrReplaceChild(LIMB, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 60).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                    .texOffs(24, 60).addBox(-3.5F, 7.0F, -3.5F, 7.0F, 11.0F, 7.0F), PartPose.ZERO);
            arm.addOrReplaceChild(GROWN, CubeListBuilder.create().mirror(left)
                    .texOffs(52, 60).addBox(-5.0F, 5.0F, -5.0F, 10.0F, 14.0F, 10.0F)
                    .texOffs(92, 60).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 9.0F, 8.0F), PartPose.ZERO);
            leg.addOrReplaceChild(LIMB, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 86).addBox(-3.0F, -2.0F, -3.5F, 6.0F, 7.0F, 7.0F)
                    .texOffs(26, 86).addBox(-2.0F, 5.0F, 0.0F, 4.0F, 6.0F, 4.0F)
                    .texOffs(42, 86).addBox(-2.5F, 10.0F, -2.0F, 5.0F, 2.0F, 6.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Nothing of a man is drawn. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.setAllVisible(false);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Ayon it = (Ayon) npc;
        FormerEspada.Art art = it.art();
        float lean = HUNCH, jaw = 0.12F + Mth.sin(age * 0.09F) * 0.06F, part = 0.0F;
        if (art == null) {
            for (int side = -1; side <= 1; side += 2) {
                ModelPart arm = side > 0 ? his.leftArm : his.rightArm;
                arm.zRot -= side * (0.18F + Mth.sin(age * 0.07F) * 0.03F);
            }
        } else {
            boolean strikes = it.striking();
            float since = it.artAge(age - it.tickCount), told = Mth.clamp(since / 10.0F, 0.0F, 1.0F);
            if (art == Ayon.PUNO) {
                float out = strikes ? Mth.clamp(since / 2.0F, 0.0F, 1.0F) : 0.0F;
                his.rightArm.setRotation(Mth.lerp(out, 1.1F * told, -1.45F), Mth.lerp(out, 0.0F, -0.35F), 0.35F * (1.0F - out));
                his.leftArm.setRotation(-0.4F * told, 0.0F, -0.3F);
                lean = Mth.lerp(out, HUNCH - 0.15F * told, 0.55F);
            } else if (art == Ayon.SALTO) {
                boolean air = strikes && !it.onGround();
                float up = strikes ? air ? -2.7F : -0.5F : 0.8F * told;
                his.rightArm.setRotation(up, -0.15F, 0.1F);
                his.leftArm.setRotation(up, 0.15F, -0.1F);
                his.rightLeg.xRot = air ? -0.7F : 0.0F;
                his.leftLeg.xRot = air ? 0.7F : 0.0F;
                lean = strikes ? air ? HUNCH : BENT : Mth.lerp(told, HUNCH, 0.65F);
            } else {
                // Up over its head, and down before it; El Martillo's go up again for each blow but the last.
                float blow = strikes ? art == Ayon.MARTILLO && since < 2 * Ayon.EVERY ? since % Ayon.EVERY : since : -1.0F;
                float down = blow < 0.0F ? 0.0F : blow < 5.0F ? Mth.clamp(blow / 2.0F, 0.0F, 1.0F)
                        : art == Ayon.MARTILLO && since < 2 * Ayon.EVERY ? Mth.clamp(1.0F - (blow - 5.0F) / 5.0F, 0.0F, 1.0F) : 1.0F;
                float raised = strikes ? 1.0F : told, turn = Mth.lerp(down, -2.9F * raised, -0.95F);
                his.rightArm.setRotation(turn, -0.3F * raised, 0.0F);
                his.leftArm.setRotation(turn, 0.3F * raised, 0.0F);
                lean = Mth.lerp(down, HUNCH - 0.25F * raised, BENT);
                part = 0.25F * raised;
            }
            jaw = strikes ? 0.55F : 0.12F + 0.3F * told;
        }
        leans(his, lean, part);
        head.getChild(SKULL).getChild(JAW).xRot = jaw;
        ModelPart tail = body.getChild(TAIL);
        for (int i = 0; i < PIECES; i++) {
            tail.xRot = i == 0 ? -0.35F - lean : i < 3 ? 0.28F : -0.12F;
            tail.yRot = Mth.sin(age * 0.08F - i * 0.7F) * 0.22F;
            tail = i < PIECES - 1 ? tail.getChild(TAIL) : tail;
        }
    }

    /** Leans it forward this far from its hips, which stay over its hooves, its legs this far apart back and fore. */
    private static void leans(PlayerModel<ArrancarNpc> his, float lean, float part) {
        float back = 12.0F * Mth.sin(lean), drop = 12.0F * (1.0F - Mth.cos(lean)), from = back * -0.6F;
        his.body.xRot = lean;
        his.body.setPos(0.0F, drop, from);
        his.head.setPos(0.0F, drop + 1.0F, from - 3.0F);
        his.rightArm.setPos(-SHOULDER, drop + 2.0F, from);
        his.leftArm.setPos(SHOULDER, drop + 2.0F, from);
        his.rightLeg.setPos(-HIP, 12.0F, from + back);
        his.leftLeg.setPos(HIP, 12.0F, from + back);
        his.rightLeg.xRot += part;
        his.leftLeg.xRot -= part;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            arm.getChild(GROWN).visible = npc.isReleased();
            arm.getChild(LIMB).visible = !npc.isReleased();
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return rightArm.getChild(GROWN).visible ? 2 : 0;
    }
}
