package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Orihime;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Orihime, 157 cm tall. */
public final class OrihimeRenderer extends MobRenderer<Orihime, OrihimeModel> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/orihime.png");
    private static final float SCALE = 0.86F;

    public OrihimeRenderer(EntityRendererProvider.Context context) {
        super(context, new OrihimeModel(context.bakeLayer(BleachModelLayers.ORIHIME)), 0.4F);
    }

    @Override
    protected void scale(Orihime her, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(Orihime her) {
        return TEXTURE;
    }
}
