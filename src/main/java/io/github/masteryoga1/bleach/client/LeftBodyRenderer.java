package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.LeftBody;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * A body its soul has left: the soul's own skin, both layers of it, wide or slim as that is, flat on its back with its
 * middle where the body is, or, with a Gikon in it, on its feet as a player. It wears nothing, as the soul took its armour along.
 */
public final class LeftBodyRenderer extends HumanoidMobRenderer<LeftBody, PlayerModel<LeftBody>> {
    /** Half its length, and how high its middle lies, so its head rests on the ground, in blocks. */
    private static final float HALF_LENGTH = 0.9F, LIES_AT = 0.2F;
    private static int lastDrawn = -1;
    private final PlayerModel<LeftBody> wide, slim;

    public LeftBodyRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = getModel();
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    private static PlayerSkin skin(LeftBody body) {
        return SoulCopyRenderer.skin(body.ownerId().orElse(body.getUUID()));
    }

    /** The id of the body last drawn, or -1: the smoke test reads it. */
    static int lastDrawn() {
        return lastDrawn;
    }

    @Override
    public ResourceLocation getTextureLocation(LeftBody body) {
        return skin(body).texture();
    }

    @Override
    public void render(LeftBody body, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        model = skin(body).model() == PlayerSkin.Model.SLIM ? slim : wide;
        super.render(body, entityYaw, partialTick, poseStack, buffer, packedLight);
        lastDrawn = body.getId();
    }

    /** At a player's size: the game would draw a mob in this model a fifteenth larger. */
    @Override
    protected void scale(LeftBody body, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    /** Lying, it is face up, its feet the way it faced. */
    @Override
    protected void setupRotations(LeftBody body, PoseStack poseStack, float bob, float bodyYaw, float partialTick,
                                  float scale) {
        if (body.isDriven()) {
            super.setupRotations(body, poseStack, bob, bodyYaw, partialTick, scale);
            return;
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.0F, LIES_AT, -HALF_LENGTH);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
    }
}
