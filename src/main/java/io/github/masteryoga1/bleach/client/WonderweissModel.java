package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Wonderweiss;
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
 * Wonderweiss's own look over an NPC's: untidy fair hair, a small crown of bone and a great blade on his back. Released, the
 * crown is a tall one over his whole head, his shoulders and thighs are swollen, and three long arms hang from each shoulder.
 */
final class WonderweissModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", CROWN = "crown", BLADE = "blade", GREAT = "great", ARM = "arm", HAND = "hand";
    /** The arms on each side, how long each is in the model, and a block there. */
    private static final int ARMS = 3;
    private static final float LONG = 14.0F, BLOCK = 16.0F;

    private final ModelPart[] arms = new ModelPart[2 * ARMS];

    WonderweissModel(ModelPart root) {
        super(root);
        for (int i = 0; i < arms.length; i++) {
            arms[i] = body.getChild(ARM + i);
        }
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.6F, 9.0F, 4.0F, 9.0F)
                .texOffs(36, 0).addBox(-4.5F, -4.8F, -0.5F, 9.0F, 4.0F, 5.0F), PartPose.ZERO);
        CubeListBuilder crown = CubeListBuilder.create().texOffs(0, 13).addBox(-5.0F, -8.4F, -5.0F, 10.0F, 1.0F, 10.0F);
        for (int i = 0; i < 4; i++) {
            crown.texOffs(40, 13).addBox(-4.8F + 2.9F * i, -10.4F, -5.0F, 1.0F, 2.0F, 1.0F);
        }
        head.addOrReplaceChild(CROWN, crown, PartPose.ZERO);
        body.addOrReplaceChild(BLADE, CubeListBuilder.create()
                .texOffs(0, 26).addBox(-1.0F, -13.0F, -0.5F, 2.0F, 8.0F, 1.0F)
                .texOffs(6, 26).addBox(-4.0F, -5.0F, -1.0F, 8.0F, 2.0F, 2.0F)
                .texOffs(26, 26).addBox(-2.5F, -3.0F, -0.5F, 5.0F, 24.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, 3.4F, 0.0F, 0.0F, 0.6F));
        head.addOrReplaceChild(GREAT, CubeListBuilder.create()
                .texOffs(64, 0).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 5.0F, 10.0F)
                .texOffs(104, 0).addBox(-5.0F, -16.0F, -5.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(104, 0).addBox(3.0F, -16.0F, -5.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(112, 0).addBox(-1.5F, -19.0F, -5.0F, 3.0F, 10.0F, 2.0F)
                .texOffs(104, 0).addBox(-5.0F, -14.0F, 2.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(104, 0).addBox(3.0F, -14.0F, 2.0F, 2.0F, 7.0F, 2.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            body.addOrReplaceChild(GREAT + side, CubeListBuilder.create().mirror(left)
                    .texOffs(64, 15).addBox(-4.5F, -4.0F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.offset(side * 7.5F, 1.0F, 0.0F));
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(GREAT, CubeListBuilder.create().mirror(left)
                    .texOffs(100, 15).addBox(-3.2F, -0.5F, -3.0F, 6.0F, 7.0F, 6.0F), PartPose.ZERO);
            for (int i = 0; i < ARMS; i++) {
                body.addOrReplaceChild(ARM + (left ? ARMS + i : i), CubeListBuilder.create().mirror(left)
                                .texOffs(64, 34).addBox(-1.0F, 0.0F, -1.0F, 2.0F, LONG, 2.0F),
                                PartPose.offset(side * (8.5F + 1.2F * i), 1.0F + 1.5F * i, 1.5F * (i - 1)))
                        .addOrReplaceChild(HAND, CubeListBuilder.create().mirror(left)
                                .texOffs(72, 34).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 4.0F, 4.0F), PartPose.offset(0.0F, LONG, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Wonderweiss him = (Wonderweiss) npc;
        FormerEspada.Art art = him.art();
        boolean released = him.isReleased(), strikes = him.striking();
        float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        if (art == null && !released) { // He looks about with his head on one side, his arms hanging before him.
            his.head.zRot = 0.18F * Mth.sin(age * 0.03F);
        } else {
            his.head.zRot = 0.0F;
        }
        if (art == Wonderweiss.ZARPA) {
            FraccionPoses.cuts(his, strikes, since, told);
        } else if (art == Wonderweiss.MANO) {
            FraccionPoses.punches(his, told, strikes && since > Wonderweiss.LATER ? Mth.clamp((since - Wonderweiss.LATER) / 2.0F, 0.0F, 1.0F) : 0.0F);
        } else if (art == Wonderweiss.GRITO) {
            his.head.xRot = strikes ? -0.5F : 0.7F * told;
            his.rightArm.setRotation(0.5F * told, 0.0F, 0.7F * told);
            his.leftArm.setRotation(0.5F * told, 0.0F, -0.7F * told);
        } else if (released) {
            his.rightArm.setRotation(his.rightArm.xRot * 0.4F, 0.0F, 0.25F);
            his.leftArm.setRotation(his.leftArm.xRot * 0.4F, 0.0F, -0.25F);
        }
        for (int i = 0; i < arms.length && released; i++) {
            lays(i, art, strikes, since, told, age, his.head.xRot);
        }
    }

    /** One of the grown arms: hanging and swaying, or as the art goes: drawn back and struck out in turn, shot out, or up. */
    private void lays(int i, FormerEspada.Art art, boolean strikes, float since, float told, float age, float pitch) {
        int side = i < ARMS ? -1 : 1, one = i % ARMS;
        float hangs = 0.25F * Mth.sin(age * 0.07F + i * 1.7F), up = 0.35F * (one - 1) + hangs * 0.6F, out = -side * (0.45F + 0.3F * one + hangs * 0.4F);
        float turn = 0.0F, far = 1.0F;
        if (art == Wonderweiss.PUNOS) {
            float beat = strikes ? Math.max(0.0F, Mth.sin(since * 1.4F + i * 1.1F)) : 0.0F;
            up = Mth.lerp(told, up, strikes ? -Mth.HALF_PI + 0.12F * (one - 1) : 0.7F);
            out = Mth.lerp(told, out, 0.0F);
            turn = strikes ? side * (0.28F - 0.2F * one) : 0.0F;
            far = 1.0F + 3.2F * beat;
        } else if (art == Wonderweiss.BRAZOS) {
            int goes = i < ARMS ? i : i - ARMS + 2; // The middle one of the five is of both sides.
            float shot = strikes ? Mth.clamp(Math.min(since / 2.0F, (art.lasts() - since) / 4.0F), 0.0F, 1.0F) : 0.0F;
            up = Mth.lerp(told, up, strikes ? pitch - Mth.HALF_PI : 0.8F);
            out = Mth.lerp(told, out, 0.0F);
            turn = -Mth.DEG_TO_RAD * Wonderweiss.APART * (goes - Wonderweiss.FAN / 2) * (strikes ? 1.0F : 0.0F);
            far = 1.0F + ((float) Wonderweiss.REACH * BLOCK / LONG - 1.0F) * shot;
        } else if (art == Wonderweiss.LLUVIA) {
            up = Mth.lerp(told, up, -Mth.PI + 0.15F * (one - 1));
            out = Mth.lerp(told, out, side * 0.15F);
            far = 1.0F + (strikes ? 3.0F : told);
        }
        arms[i].setRotation(up, turn, out);
        arms[i].yScale = far;
        arms[i].getChild(HAND).yScale = 1.0F / far;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean released = npc.isReleased(), bare = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        head.visible = bare;
        FraccionPoses.show(!released, head.getChild(HAIR), head.getChild(CROWN), body.getChild(BLADE));
        FraccionPoses.show(released, head.getChild(GREAT), body.getChild(GREAT + -1), body.getChild(GREAT + 1), rightLeg.getChild(GREAT),
                leftLeg.getChild(GREAT));
        FraccionPoses.show(released, arms);
    }

    /** He fights with his bare hands, his blade on his back. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return arms[0].visible ? arms.length : 0;
    }
}
