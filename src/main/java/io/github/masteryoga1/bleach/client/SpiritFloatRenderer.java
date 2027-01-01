package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SpiritFloat;
import io.github.masteryoga1.bleach.entity.SpiritFloat.Mood;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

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
        picture(entityRenderDispatcher, pose, buffer.getBuffer(FLOAT), thrown.level().getFluidState(thrown.blockPosition()).is(FluidTags.WATER) ? 0.1F : 0.35F, SIZE, light);
        if (thrown.mood() == Mood.BITTEN || thrown.mood() == Mood.DIVES) {
            float hop = Mth.abs(Mth.sin((thrown.tickCount + partialTicks) * 0.45F));
            picture(entityRenderDispatcher, pose, buffer.getBuffer(NOW), 1.35F + 0.2F * hop, MARK, LightTexture.FULL_BRIGHT);
        }
    }

    /** One that is pulled down into sand is as light as what lies over it, and not as dark as the sand's inside. */
    @Override
    protected int getBlockLightLevel(FishingHook hook, BlockPos pos) {
        return super.getBlockLightLevel(hook, open(hook, pos));
    }

    @Override
    protected int getSkyLightLevel(FishingHook hook, BlockPos pos) {
        return super.getSkyLightLevel(hook, open(hook, pos));
    }

    private static BlockPos open(FishingHook hook, BlockPos pos) {
        return hook.level().getBlockState(pos).canOcclude() ? pos.above() : pos;
    }

    /** The line and float of somebody who only seems to fish, from the tip of the rod to the water, both seen from the pose's place. */
    static void still(EntityRenderDispatcher camera, Vec3 tip, Vec3 water, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(water.x, water.y, water.z);
        picture(camera, pose, buffer.getBuffer(FLOAT), 0.1F, SIZE, light);
        pose.popPose();
        VertexConsumer line = buffer.getBuffer(RenderType.lineStrip());
        PoseStack.Pose last = pose.last();
        Vec3 way = tip.subtract(water), along = way.normalize();
        for (int i = 0; i <= 16; i++) {
            // It hangs through a little, as vanilla's does.
            double part = i / 16.0, high = way.y * (part * part + part) * 0.5 + 0.2 * (1.0 - part);
            line.addVertex(last, (float) (water.x + way.x * part), (float) (water.y + high), (float) (water.z + way.z * part)).setColor(0xFF000000)
                    .setNormal(last, (float) along.x, (float) along.y, (float) along.z);
        }
    }

    /** A picture that always faces the camera, so large and so high over the float, a hair before vanilla's. */
    private static void picture(EntityRenderDispatcher camera, PoseStack pose, VertexConsumer to, float high, float size, int light) {
        pose.pushPose();
        pose.translate(0.0F, high, 0.0F);
        pose.mulPose(camera.cameraOrientation());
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
