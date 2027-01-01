package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SpiritFloat;
import io.github.masteryoga1.bleach.entity.SpiritFloat.Mood;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.FishingHook;

/** A spirit rod's float: vanilla's line, and before its small float a bunny's head that can be made out from the bank, with a large mark over it for as long as one has to click. */
final class SpiritFloatRenderer extends FishingHookRenderer {
    private static final RenderType FLOAT = RenderType.entityCutout(BleachMod.id("textures/entity/spirit_float.png"));
    private static final RenderType NOW = RenderType.text(BleachMod.id("textures/entity/spirit_float_now.png"));
    private static final float SIZE = 0.8F, MARK = 0.9F;

    SpiritFloatRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FishingHook hook, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light) {
        super.render(hook, yaw, partialTicks, pose, buffer, light);
        if (!(hook instanceof SpiritFloat thrown) || hook.getPlayerOwner() == null) {
            return;
        }
        // Water lets its lower half be seen; sand and lava would hide it.
        picture(pose, buffer.getBuffer(FLOAT), thrown.level().getFluidState(thrown.blockPosition()).is(FluidTags.WATER) ? 0.1F : 0.35F, SIZE, light);
        if (thrown.mood() == Mood.BITTEN || thrown.mood() == Mood.DIVES) {
            float hop = Mth.abs(Mth.sin((thrown.tickCount + partialTicks) * 0.45F));
            picture(pose, buffer.getBuffer(NOW), 1.35F + 0.2F * hop, MARK, LightTexture.FULL_BRIGHT);
        }
    }

    /** A picture that always faces the camera, so large and so high over the float, a hair before vanilla's. */
    private void picture(PoseStack pose, VertexConsumer to, float high, float size, int light) {
        pose.pushPose();
        pose.translate(0.0F, high, 0.0F);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.translate(0.0F, 0.0F, 0.02F);
        pose.scale(size, size, size);
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < 4; i++) {
            int u = i == 1 || i == 2 ? 1 : 0, v = i < 2 ? 1 : 0;
            to.addVertex(last, u - 0.5F, 0.5F - v, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0.0F, 1.0F, 0.0F);
        }
        pose.popPose();
    }
}
