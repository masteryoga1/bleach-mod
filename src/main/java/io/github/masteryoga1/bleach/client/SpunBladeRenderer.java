package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.SpunBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** Sakanade in its wielder's hand, spinning by the ring at its hilt, flat against the way he looks. */
public final class SpunBladeRenderer extends EntityRenderer<SpunBlade> {
    /** Degrees it turns in a tick. */
    private static final float TURNS = 48.0F;
    /** How far its ring is from the middle of its picture, to the side and down, in blocks. */
    private static final float RING = 6.0F / 16.0F;
    /** How large it is drawn, for others and in his own eyes, to which it is much nearer. */
    private static final float LARGE = 0.9F, NEAR = 0.45F;
    private static int drawn;
    private final ItemRenderer items;

    public SpunBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(SpunBlade blade, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(blade.owner() instanceof LivingEntity wielder)) {
            return;
        }
        drawn++;
        Vec3 hand = ZabimaruLashRenderer.handPosition(entityRenderDispatcher, wielder, partialTick, -0.35F)
                .subtract(blade.getPosition(partialTick));
        boolean his = wielder == Minecraft.getInstance().player && entityRenderDispatcher.options.getCameraType().isFirstPerson();
        float size = his ? NEAR : LARGE;
        Vec3 ahead = wielder.getViewVector(partialTick).scale(his ? 0.25 : 0.35);
        poseStack.pushPose();
        poseStack.translate(hand.x + ahead.x, hand.y + ahead.y, hand.z + ahead.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-wielder.getViewYRot(partialTick)));
        poseStack.mulPose(Axis.XP.rotationDegrees(wielder.getViewXRot(partialTick)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(TURNS * (blade.age() + partialTick)));
        poseStack.scale(size, size, size);
        poseStack.translate(RING, RING, 0.0F);
        // Without its holder, or it would be drawn as the hand holds it now: as a ring.
        items.renderStatic(wielder.getMainHandItem(), ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack,
                buffer, blade.level(), blade.getId());
        poseStack.popPose();
        super.render(blade, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(SpunBlade blade) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
