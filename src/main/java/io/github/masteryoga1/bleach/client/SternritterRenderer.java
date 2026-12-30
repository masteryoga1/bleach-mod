package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** One of the Sternritter in its uniform, bare-headed, with its Vollständig's wings and halo once they are on. */
public final class SternritterRenderer<T extends Sternritter> extends QuincyNpcRenderer<T> {
    /** The types drawn with their Vollständig on since the game started, for the smoke test. */
    static final Set<String> WINGED = new HashSet<>();
    /** For {@code wings}: what this one puts on at half its health is no Vollständig, and is not seen on its body. */
    static final int NO_WINGS = -1;

    public SternritterRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, ResourceLocation texture,
                               int wings) {
        super(context, texture, new SternritterModel<>(context.bakeLayer(layer)));
        addLayer(new Wings<>(this, context.getModelSet(), wings));
    }

    /** A player's own Vollständig ({@link VollstandigLayer}) on this body, in this colour, for those who see spirits. */
    private static final class Wings<T extends Sternritter> extends RenderLayer<T, PlayerModel<T>> {
        private static final RenderType TYPE = RenderType.entityTranslucentEmissive(VollstandigLayer.TEXTURE);

        private final VollstandigModel model;
        private final int colour;

        private Wings(RenderLayerParent<T, PlayerModel<T>> parent, EntityModelSet models, int colour) {
            super(parent);
            this.model = new VollstandigModel(models.bakeLayer(BleachModelLayers.VOLLSTANDIG));
            this.colour = 0xFF000000 | colour;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T knight, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            LocalPlayer viewer = Minecraft.getInstance().player;
            if (!knight.released() || knight.isInvisible() || viewer == null || !SoulLogic.seesSpirits(viewer)) {
                return;
            }
            WINGED.add(knight.getType().toShortString());
            if (colour == NO_WINGS) {
                return;
            }
            model.setup(getParentModel(), ageInTicks, false, false);
            model.renderToBuffer(poseStack, buffer.getBuffer(TYPE), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
        }
    }
}
