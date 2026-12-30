package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.LilleBarro;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Lille Barro: with eight wings full of holes in his Vollständig, off the ground, and all light while things pass through him. */
public final class LilleBarroRenderer extends SternritterRenderer<LilleBarro> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/lille_barro.png");
    private static final int PAIRS = 4, LIGHT = 0xC8F0FF, GLIMMER = 0xFF2A424F;

    public LilleBarroRenderer(EntityRendererProvider.Context context) {
        super(context, BleachModelLayers.LILLE_BARRO, TEXTURE, LIGHT, BleachMod.id("textures/entity/jilliel.png"), PAIRS);
        HumanoidArmorModel<LilleBarro> shell = new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LilleBarro lille, float limbSwing,
                               float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                if (lille.passes() && !lille.isInvisible()) {
                    getParentModel().copyPropertiesTo(shell);
                    shell.setAllVisible(true);
                    float drift = Mth.frac(ageInTicks * 0.01F);
                    poseStack.pushPose();
                    // Round his coat too, which is as wide as the shell itself.
                    poseStack.scale(1.08F, 1.03F, 1.08F);
                    shell.renderToBuffer(poseStack, buffer.getBuffer(RenderType.energySwirl(CeroBeamRenderer.BEAM_TEXTURE, drift, drift)),
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, GLIMMER);
                    poseStack.popPose();
                }
            }
        });
    }

    @Override
    public Vec3 getRenderOffset(LilleBarro lille, float partialTick) {
        return lille.released() ? new Vec3(0.0, 0.35 + 0.08 * Mth.sin((lille.tickCount + partialTick) * 0.1F), 0.0)
                : super.getRenderOffset(lille, partialTick);
    }
}
