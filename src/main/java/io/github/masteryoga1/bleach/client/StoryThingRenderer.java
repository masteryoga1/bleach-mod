package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.StoryThing;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What there is to find in the story adventure: a marble with a dream in it, which shines and floats up and down. */
public final class StoryThingRenderer extends EntityRenderer<StoryThing> {
    private static final ResourceLocation DREAM = BleachMod.id("textures/entity/story/dream.png");
    /** What colour each one is, by its number. */
    private static final int[] COLOURS = {0xFFC4EC, 0xFFEB9E, 0xA8E8FF, 0xD2F8B0, 0xE0C8FF};
    private static final int BRIGHT = 0xF000F0;

    public StoryThingRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(StoryThing thing) {
        return DREAM;
    }

    @Override
    public void render(StoryThing thing, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float time = thing.tickCount + partialTick, left = thing.left(partialTick), size = 1.1F * (left > 0.5F ? 1.0F + (1.0F - left) : left * 3.0F);
        if (size > 0.01F) {
            pose.pushPose();
            pose.translate(0.0F, 0.75F + 0.1F * Mth.sin(time * 0.09F) + (1.0F - left) * 0.6F, 0.0F);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotation(Mth.sin(time * 0.05F) * 0.3F));
            pose.scale(size, size, size);
            quad(buffer.getBuffer(RenderType.entityTranslucent(DREAM)), pose.last(), COLOURS[Math.floorMod(thing.index(), COLOURS.length)]);
            pose.popPose();
        }
        super.render(thing, entityYaw, partialTick, pose, buffer, light);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int colour) {
        for (int corner = 0; corner < 4; corner++) {
            boolean right = corner == 1 || corner == 2, up = corner > 1;
            buffer.addVertex(pose, right ? 0.5F : -0.5F, up ? 0.5F : -0.5F, 0.0F).setColor(0xFF000000 | colour).setUv(right ? 1.0F : 0.0F, up ? 0.0F : 1.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }
}
