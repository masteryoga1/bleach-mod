package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Keeps a squad's flag up in a hand: a flag on a pole moves with an arm that swings, and no further, so that it flies over whoever throws up its arms with it. */
public final class HeldFlags {
    /** How an arm with something in it hangs, and how far off that a flag goes along with it. */
    private static final float HANGS = -Mth.PI / 10.0F, ALONG = 0.45F;
    /** Where the hand is on the pole, in the item's own space. */
    private static final float HAND_Y = 0.33F, HAND_Z = 0.45F;

    private static float right = HANGS, left = HANGS;

    private HeldFlags() {
    }

    /** This body's hands are drawn next. */
    public static void hold(EntityModel<?> body) {
        right = body instanceof HumanoidModel<?> model ? model.rightArm.xRot : HANGS;
        left = body instanceof HumanoidModel<?> model ? model.leftArm.xRot : HANGS;
    }

    /** Turns what is drawn next, in the item's own space, back up. */
    static void up(PoseStack pose, ItemDisplayContext context) {
        if (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            return;
        }
        float off = (float) Mth.wrapDegrees(Math.toDegrees((context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND ? right : left) - HANGS)) * Mth.DEG_TO_RAD, turn = off - Mth.clamp(off, -ALONG, ALONG);
        if (turn != 0.0F) {
            pose.rotateAround(Axis.XP.rotation(turn), 0.5F, HAND_Y, HAND_Z);
        }
    }
}
