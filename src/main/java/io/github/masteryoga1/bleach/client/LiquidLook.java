package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** A soul that Ashisogi Jizō has turned to liquid: a puddle with two eyes in it where he stands, and neither body nor hands. */
final class LiquidLook {
    private static final RenderType PUDDLE = RenderType.entityCutoutNoCull(BleachMod.id("textures/entity/liquid.png"));
    /** Half its breadth, and how much of that it quivers by, in blocks. */
    private static final float HALF = 0.7F, QUIVER = 0.06F;

    private LiquidLook() {
    }

    static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if ((ClientSouls.appearance(event.getEntity()).bodyLook() & BodyRecord.LOOK_LIQUID) == 0) {
            return;
        }
        event.setCanceled(true);
        float age = event.getEntity().tickCount + event.getPartialTick();
        float along = HALF + QUIVER * Mth.sin(age * 0.4F), across = HALF - QUIVER * Mth.sin(age * 0.4F);
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        // The eyes look where he does.
        stack.mulPose(Axis.YP.rotationDegrees(180.0F - event.getEntity().getViewYRot(event.getPartialTick())));
        PoseStack.Pose pose = stack.last();
        VertexConsumer out = event.getMultiBufferSource().getBuffer(PUDDLE);
        for (int corner = 0; corner < 4; corner++) {
            float u = corner == 1 || corner == 2 ? 1.0F : 0.0F, v = corner < 2 ? 1.0F : 0.0F;
            out.addVertex(pose, (2.0F * u - 1.0F) * across, 0.02F, (2.0F * v - 1.0F) * along).setColor(-1).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(event.getPackedLight()).setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
        stack.popPose();
    }

    static void onRenderHand(RenderHandEvent event) {
        LocalPlayer self = Minecraft.getInstance().player;
        if (self != null && self.hasEffect(ModEffects.LIQUID)) {
            event.setCanceled(true);
        }
    }
}
