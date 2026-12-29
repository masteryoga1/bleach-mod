package io.github.masteryoga1.bleach.client;

import java.util.List;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The poses and parts several of the Fracción share. */
final class FraccionPoses {
    private FraccionPoses() {
    }

    /** A cut from over the head, told for this share, then struck since this many ticks, the other arm out for balance. */
    static void cuts(PlayerModel<ArrancarNpc> his, boolean strikes, float since, float told) {
        float up = strikes ? Mth.lerp(Mth.clamp(since / 3.0F, 0.0F, 1.0F), -2.7F, -0.4F) : -2.7F * told;
        his.rightArm.setRotation(up, -0.2F, 0.0F);
        his.leftArm.setRotation(0.4F * told, 0.0F, -0.4F * told);
    }

    /** A leap: crouched back while it is told, then in the air both arms up and one leg before the other, then down. */
    static void leaps(PlayerModel<ArrancarNpc> his, boolean strikes, boolean air, float told) {
        float up = strikes ? air ? -2.7F : -0.4F : 0.9F * told;
        his.rightArm.setRotation(up, -0.2F, 0.0F);
        his.leftArm.setRotation(up, 0.2F, 0.0F);
        his.rightLeg.xRot = air ? -1.0F : 0.0F;
        his.leftLeg.xRot = air ? 0.7F : 0.0F;
    }

    /** A run, shoulder first, its arms back. */
    static void rushes(PlayerModel<ArrancarNpc> his, float share) {
        his.head.xRot = 0.5F * share;
        his.rightArm.setRotation(-0.6F * share, -0.6F * share, 0.0F);
        his.leftArm.setRotation(1.0F * share, 0.0F, -0.3F * share);
    }

    /** Both arms out before it, the way it looks, for this share. */
    static void aims(PlayerModel<ArrancarNpc> his, float share) {
        float up = (his.head.xRot - Mth.HALF_PI) * share;
        his.rightArm.setRotation(up, his.head.yRot - 0.35F * share, 0.0F);
        his.leftArm.setRotation(up, his.head.yRot + 0.35F * share, 0.0F);
    }

    /** A sword held out before the hand: its hilt and guard at 88, 46 on a texture 128 wide, its blade there. */
    static CubeListBuilder sword(int u, int v, float high, float blade) {
        return CubeListBuilder.create().texOffs(88, 46).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 7.0F)
                .texOffs(104, 46).addBox(-1.0F, -1.5F, -4.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(u, v).addBox(-0.5F, -high * 0.5F, -4.0F - blade, 1.0F, high, blade);
    }

    /** A fat giant's belly, arms and legs, as parts of this name on his own, at 0, 0 and 0, 22 and 24, 22 on the texture. */
    static void giant(PartDefinition root, String name) {
        root.getChild("body").addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.5F, -0.5F, -4.5F, 13.0F, 13.0F, 9.0F), PartPose.ZERO);
        for (String side : List.of("right", "left")) {
            root.getChild(side + "_arm").addOrReplaceChild(name, CubeListBuilder.create().mirror(side.equals("left"))
                    .texOffs(0, 22).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 13.0F, 6.0F), PartPose.ZERO);
            root.getChild(side + "_leg").addOrReplaceChild(name, CubeListBuilder.create().mirror(side.equals("left"))
                    .texOffs(24, 22).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 12.0F, 6.0F), PartPose.ZERO);
        }
    }

    /** Sets his shoulders and his hips this far from his middle. */
    static void wide(PlayerModel<ArrancarNpc> his, float shoulders, float hips) {
        his.rightArm.x = -shoulders;
        his.leftArm.x = shoulders;
        his.rightLeg.x = -hips;
        his.leftLeg.x = hips;
    }

    /** His right arm drawn back for this share, then out before him for that. */
    static void punches(PlayerModel<ArrancarNpc> his, float told, float out) {
        his.rightArm.setRotation(Mth.lerp(out, 0.9F * told, -1.5F), Mth.lerp(out, 0.0F, -0.4F), 0.2F);
        his.leftArm.setRotation(-0.5F * told, 0.0F, -0.4F);
    }

    /** Bent forward from the hips by this, in radians: its head and arms go with its chest. */
    static void bends(PlayerModel<ArrancarNpc> his, float by) {
        his.body.xRot = by;
        his.head.z = his.body.z = his.rightArm.z = his.leftArm.z = -10.0F * Mth.sin(by);
    }

    /** Shows each of these or not. */
    static void show(boolean shown, ModelPart... parts) {
        for (ModelPart part : parts) {
            part.visible = shown;
        }
    }
}
