package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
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

    /** Shows each of these or not. */
    static void show(boolean shown, ModelPart... parts) {
        for (ModelPart part : parts) {
            part.visible = shown;
        }
    }
}
