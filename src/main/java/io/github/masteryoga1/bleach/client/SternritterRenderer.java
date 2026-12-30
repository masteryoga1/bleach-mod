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
public class SternritterRenderer<T extends Sternritter> extends QuincyNpcRenderer<T> {
    /** The types drawn with their Vollständig on since the game started, for the smoke test. */
    static final Set<String> WINGED = new HashSet<>();
    /** For {@code wings}: what this one puts on at half its health is no Vollständig, and is not seen on its body. */
    static final int NO_WINGS = -1;

    public SternritterRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, ResourceLocation texture,
                               int wings) {
        this(context, layer, texture, wings, VollstandigLayer.TEXTURE, 1);
    }

    /** One whose wings are its own, on this sheet, and so many pairs of them. */
    protected SternritterRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, ResourceLocation texture,
                                  int wings, ResourceLocation feathers, int pairs) {
        super(context, texture, new SternritterModel<>(context.bakeLayer(layer)));
        addLayer(new Wings<>(this, context.getModelSet(), wings, feathers, pairs));
    }

    /** A player's own Vollständig ({@link VollstandigLayer}) on this body, in this colour, for those who see spirits. */
    private static final class Wings<T extends Sternritter> extends RenderLayer<T, PlayerModel<T>> {
        private final VollstandigModel model;
        private final int colour, pairs;
        private final RenderType type;

        private Wings(RenderLayerParent<T, PlayerModel<T>> parent, EntityModelSet models, int colour, ResourceLocation feathers, int pairs) {
            super(parent);
            this.model = new VollstandigModel(models.bakeLayer(BleachModelLayers.VOLLSTANDIG));
            this.colour = colour == NO_WINGS ? NO_WINGS : 0xFF000000 | colour;
            this.pairs = pairs;
            this.type = RenderType.entityTranslucentEmissive(feathers);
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
            for (int pair = 0; pair < pairs; pair++) {
                model.setup(getParentModel(), ageInTicks, false, false);
                if (pairs > 1) {
                    model.fan(pair, pairs);
                }
                model.renderToBuffer(poseStack, buffer.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
            }
        }
    }
}
