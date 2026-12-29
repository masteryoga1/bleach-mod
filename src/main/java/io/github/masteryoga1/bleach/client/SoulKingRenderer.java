package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SoulKing;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Soul King, larger than life in his crystal, rising and sinking slowly. Awake, he looks at whoever looks at him. */
public final class SoulKingRenderer extends EntityRenderer<SoulKing> {
    private static final ResourceLocation ASLEEP = BleachMod.id("textures/entity/soul_king.png");
    private static final ResourceLocation AWAKE = BleachMod.id("textures/entity/soul_king_awake.png");
    /** How big he is next to a player, and where his neck is over his feet, in blocks of that size. */
    private static final float SIZE = 3.2F, NECK = 0.875F;
    /** How many times he was drawn with his eyes open, for the smoke test. */
    static int drawn;

    private final SoulKingModel model;

    public SoulKingRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new SoulKingModel(context.bakeLayer(BleachModelLayers.SOUL_KING));
    }

    @Override
    public void render(SoulKing king, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float sway = 0.12F * Mth.sin((king.tickCount + partialTick) * 0.03F);
        // He faces the door, to the north.
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(king.getPosition(partialTick)).subtract(0.0, (NECK + 0.25F) * SIZE + sway, 0.0);
        if (king.awake()) {
            model.look((float) Mth.atan2(eye.x, -eye.z), (float) -Mth.atan2(eye.y, eye.horizontalDistance()));
            drawn++;
        } else {
            model.look(0.0F, 0.45F);
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, sway + NECK * SIZE, 0.0F);
        poseStack.scale(SIZE, SIZE, SIZE);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(king))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(king, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SoulKing king) {
        return king.awake() ? AWAKE : ASLEEP;
    }
}
