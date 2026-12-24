package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.SoulCopy;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * A copy of a soul: a player's body in the game's default skin, near black, without the skin's second layer or a name, and
 * what it holds and wears drawn by the game's own layers. Whose it is ({@link SoulCopy#soulId}) does not show yet.
 */
public final class SoulCopyRenderer extends HumanoidMobRenderer<SoulCopy, HumanoidModel<SoulCopy>> {
    /** What the skin's colours are multiplied by. Less light would not darken it: the dome's is bright wherever it falls. */
    private static final int DARK = 0xFF4A424F;

    public SoulCopyRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<SoulCopy>(context.bakeLayer(ModelLayers.PLAYER)) {
            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
                super.renderToBuffer(pose, buffer, light, overlay, FastColor.ARGB32.multiply(colour, DARK));
            }
        }, 0.5F);
        getModel().hat.visible = false;
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(SoulCopy copy) {
        return ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
    }
}
