package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellBeing;
import io.github.masteryoga1.bleach.entity.Kushanada;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** A warden of Hell, and the ground it comes up out of, goes down into and sinks back in once it is felled. */
public final class KushanadaRenderer extends MobRenderer<Kushanada, KushanadaModel> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/kushanada.png");
    /** The fires in its sockets and between its ribs, which need no light. */
    private static final RenderType EMBERS = RenderType.eyes(BleachMod.id("textures/entity/kushanada_embers.png"));
    /** Whether one was drawn standing whole since the game started, for the smoke test. */
    static boolean drawn;

    public KushanadaRenderer(EntityRendererProvider.Context context) {
        super(context, new KushanadaModel(context.bakeLayer(BleachModelLayers.KUSHANADA)), 2.0F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EMBERS;
            }
        });
    }

    @Override
    public void render(Kushanada warden, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        super.render(warden, entityYaw, partialTick, poseStack, buffer, packedLight);
        drawn |= warden.sunk(partialTick) == 0.0F;
    }

    @Override
    protected void scale(Kushanada warden, PoseStack poseStack, float partialTick) {
        poseStack.scale(KushanadaModel.SCALE, KushanadaModel.SCALE, KushanadaModel.SCALE);
    }

    @Override
    protected void setupRotations(Kushanada warden, PoseStack poseStack, float bob, float yBodyRot, float partialTick,
                                  float scale) {
        float gone = warden.deathTime > 0 ? Math.min(1.0F, (warden.deathTime + partialTick) / HellBeing.SINK_TICKS)
                : warden.sunk(partialTick);
        poseStack.translate(0.0F, -gone * (warden.getBbHeight() + 0.5F), 0.0F);
        super.setupRotations(warden, poseStack, bob, yBodyRot, partialTick, scale);
    }

    @Override
    protected float getFlipDegrees(Kushanada warden) {
        return 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(Kushanada warden) {
        return SKIN;
    }
}
