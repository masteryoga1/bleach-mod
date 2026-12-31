package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Tessai;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Tessai, a head taller than most. */
public final class TessaiRenderer extends MobRenderer<Tessai, TessaiModel> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/tessai.png");
    private static final float SCALE = 1.06F;

    public TessaiRenderer(EntityRendererProvider.Context context) {
        super(context, new TessaiModel(context.bakeLayer(BleachModelLayers.TESSAI)), 0.55F);
    }

    @Override
    protected void scale(Tessai him, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(Tessai him) {
        return TEXTURE;
    }
}
