package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.StoryThing;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * What there is to find in the story adventure: a marble with a dream in it, which shines and floats up and down, balls of yarn and
 * night lamps; and Granny Ito's wheel and the dream doors ({@link StoryThingModels}).
 */
public final class StoryThingRenderer extends EntityRenderer<StoryThing> {
    private static final ResourceLocation DREAM = of("dream"), YARN = of("yarn"), LAMP = of("lamp"), LAMP_LIT = of("lamp_lit"), WHEEL = of("wheel"), DOOR = of("door"), SKY = of("sky"), SKY_HOME = of("sky_home"), STARS = of("stars");
    /** What colour each one is, by its number. */
    private static final int[] DREAMS = {0xFFC4EC, 0xFFEB9E, 0xA8E8FF, 0xD2F8B0, 0xE0C8FF}, YARNS = {0xFF94BC, 0x86C4FF, 0xFFCE62};
    private static final int BRIGHT = 0xF000F0, WHITE = 0xFFFFFF;
    private static final float YARN_SIZE = 1.55F;

    private final ModelPart yarn, lamp, wheel, door;

    public StoryThingRenderer(EntityRendererProvider.Context context) {
        super(context);
        yarn = context.bakeLayer(BleachModelLayers.STORY_YARN);
        lamp = context.bakeLayer(BleachModelLayers.STORY_LAMP);
        wheel = context.bakeLayer(BleachModelLayers.STORY_WHEEL);
        door = context.bakeLayer(BleachModelLayers.STORY_DOOR);
    }

    private static ResourceLocation of(String name) {
        return BleachMod.id("textures/entity/story/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(StoryThing thing) {
        return DREAM;
    }

    @Override
    protected float getShadowRadius(StoryThing thing) {
        return switch (thing.kind()) {
            case YARN -> 0.35F;
            case LAMP -> 0.4F;
            case WHEEL -> 0.5F;
            case DREAM, DOOR -> 0.0F;
        };
    }

    @Override
    public void render(StoryThing thing, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float time = thing.tickCount + partialTick, left = thing.left(partialTick);
        pose.pushPose();
        if (thing.kind() == StoryThing.Kind.DREAM) {
            dream(thing, time, left, pose, buffer);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, thing.yRotO, thing.getYRot())));
            // As a mob's model: upside down, its feet at 24.
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.translate(0.0F, -1.5F, 0.0F);
            switch (thing.kind()) {
                case YARN -> yarn(thing, partialTick, left, pose, buffer, light);
                case LAMP -> {
                    lamp.getChild("stand").render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(LAMP)), light, OverlayTexture.NO_OVERLAY);
                    boolean lit = thing.isBurst();
                    lamp.getChild("light").render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(lit ? LAMP_LIT : LAMP)), lit ? BRIGHT : light, OverlayTexture.NO_OVERLAY);
                }
                case WHEEL -> {
                    wheel.getChild("wheel").zRot = time * 0.12F;
                    wheel.getChild("spindle").xRot = time * 0.9F;
                    wheel.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(WHEEL)), light, OverlayTexture.NO_OVERLAY);
                }
                default -> door(thing, time, left, pose, buffer, light);
            }
        }
        pose.popPose();
        super.render(thing, entityYaw, partialTick, pose, buffer, light);
    }

    private void dream(StoryThing thing, float time, float left, PoseStack pose, MultiBufferSource buffer) {
        float size = 1.1F * (left > 0.5F ? 1.0F + (1.0F - left) : left * 3.0F);
        if (size > 0.01F) {
            pose.translate(0.0F, 0.75F + 0.1F * Mth.sin(time * 0.09F) + (1.0F - left) * 0.6F, 0.0F);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotation(Mth.sin(time * 0.05F) * 0.3F));
            pose.scale(size, size, size);
            quad(buffer.getBuffer(RenderType.entityTranslucent(DREAM)), pose.last(), DREAMS[Math.floorMod(thing.index(), DREAMS.length)], 1.0F, -0.5F, 0.5F, 0.5F, -0.5F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);
        }
    }

    /** It rolls as far as it goes, and breathes while it lies there. */
    private void yarn(StoryThing thing, float partialTick, float left, PoseStack pose, MultiBufferSource buffer, int light) {
        ModelPart ball = yarn.getChild("ball");
        ball.resetPose();
        double fast = Math.hypot(thing.getX() - thing.xo, thing.getZ() - thing.zo);
        float time = thing.tickCount + partialTick, size = YARN_SIZE * left;
        ball.xRot = fast > 0.01 ? time * 0.9F : thing.index() * 1.3F;
        ball.yRot = thing.index() * 2.1F;
        ball.zRot = fast > 0.01 ? 0.0F : Mth.sin(time * 0.16F) * 0.12F;
        pose.translate(0.0F, 1.5F, 0.0F);
        pose.scale(size, size * (fast > 0.01 ? 1.0F : 1.0F + 0.05F * Mth.sin(time * 0.3F)), size);
        pose.translate(0.0F, -1.5F, 0.0F);
        yarn.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(YARN)), light, OverlayTexture.NO_OVERLAY, 0xFF000000 | YARNS[Math.floorMod(thing.index(), YARNS.length)]);
    }

    /** It grows out of a slit, and shuts to one again. */
    private void door(StoryThing thing, float time, float left, PoseStack pose, MultiBufferSource buffer, int light) {
        float open = Mth.clamp(time / StoryThing.OPENS, 0.0F, 1.0F);
        open = (1.0F - (1.0F - open) * (1.0F - open)) * left;
        if (open < 0.02F) {
            return;
        }
        pose.scale(open, 1.0F, open);
        float swell = 1.0F + 0.02F * Mth.sin(time * 0.1F);
        pose.scale(swell, 1.0F, 1.0F);
        door.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(DOOR)), Math.max(light, 0xA000A0), OverlayTexture.NO_OVERLAY);
        float half = StoryThingModels.DOOR_HALF / 16.0F, top = StoryThingModels.DOOR_TOP / 16.0F, foot = StoryThingModels.DOOR_FOOT / 16.0F;
        VertexConsumer sky = buffer.getBuffer(RenderType.entityCutoutNoCull(thing.leadsHome() ? SKY_HOME : SKY));
        float u = time * 0.002F, v = -time * 0.0035F;
        quad(sky, pose.last(), WHITE, -1.0F, -half, half, top, foot, 0.0F, u, v, u + 0.625F, v + 1.125F);
        for (int side = -1; side <= 1; side += 2) {
            float drift = Mth.sin(time * 0.02F) * 0.05F;
            quad(buffer.getBuffer(RenderType.entityTranslucent(STARS)), pose.last(), WHITE, -1.0F, -half, half, top, foot, side * 0.03F, drift, -time * 0.006F, drift + 0.625F, -time * 0.006F + 1.125F);
        }
    }

    /** A flat piece of a picture that shines by itself, from (left, top) to (right, foot), so far before the middle; {@code up} is -1 where the world stands on its head. */
    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int colour, float up, float left, float right, float top, float foot, float before, float u0, float v0, float u1, float v1) {
        for (int corner = 0; corner < 4; corner++) {
            boolean beyond = corner == 1 || corner == 2, over = corner > 1;
            buffer.addVertex(pose, beyond ? right : left, over ? top : foot, before).setColor(0xFF000000 | colour).setUv(beyond ? u1 : u0, over ? v0 : v1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(BRIGHT).setNormal(pose, 0.0F, up, 0.0F);
        }
    }
}
