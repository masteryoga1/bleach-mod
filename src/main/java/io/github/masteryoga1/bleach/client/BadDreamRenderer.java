package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.BadDream;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** A bad dream, whose face shines. It shrinks to nothing as it goes up in smoke. */
public final class BadDreamRenderer extends MobRenderer<BadDream, BadDreamModel> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/story/bad_dream.png");
    private static final RenderType FACE = RenderType.eyes(BleachMod.id("textures/entity/story/bad_dream_face.png"));

    public BadDreamRenderer(EntityRendererProvider.Context context) {
        super(context, new BadDreamModel(context.bakeLayer(BleachModelLayers.BAD_DREAM)), 0.4F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return FACE;
            }
        });
    }

    @Override
    protected void scale(BadDream dream, PoseStack pose, float partialTick) {
        float left = dream.left(partialTick);
        pose.translate(0.0F, 0.9F * (1.0F - left), 0.0F);
        pose.scale(left, left, left);
    }

    @Override
    public ResourceLocation getTextureLocation(BadDream dream) {
        return SKIN;
    }
}
