package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * The armour a Fullbringer wears while what it cherishes is drawn out in Complete Fullbring ({@link CompleteFullbringModel}),
 * over its garb and any armour: bone lit by the world, and the light in its seams, as bright in the dark as at noon, which
 * swells and dims slowly. It is drawn by what every client already knows, the object held or worn
 * ({@link FullbringLogic#completeLook}), and goes with it. A Fullbring is drawn out of matter in a living body, so everyone
 * sees it, the spiritually unaware too; as with every layer, never the wearer itself in first person.
 */
public final class CompleteFullbringLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation BONE = BleachMod.id("textures/entity/complete_fullbring.png");
    public static final ResourceLocation LIGHT = BleachMod.id("textures/entity/complete_fullbring_light.png");
    /** The dimmest the light gets, of its full brightness, and how fast it swells, in radians a tick. */
    private static final float DIMMEST = 0.55F, SWELL = 0.09F;

    /** Suits of it drawn since the game started, one for each wearer in each frame, for the smoke test. */
    private static int drawn;

    private final CompleteFullbringModel<AbstractClientPlayer> model;

    public CompleteFullbringLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                                  EntityModelSet models) {
        super(parent);
        model = new CompleteFullbringModel<>(models.bakeLayer(BleachModelLayers.COMPLETE_FULLBRING));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        FullbringKind kind = FullbringLogic.completeLook(player).orElse(null);
        if (kind == null || player.isInvisible()) {
            return;
        }
        drawn++;
        getParentModel().copyPropertiesTo(model);
        model.ready(kind, player.getMainArm(), coated(player), ageInTicks);
        // Drawn as armour is, which the game brings a little nearer the camera, as the garb beneath would else hide it from afar.
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(BONE)), packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F));
        glow(model, poseStack, buffer, ageInTicks);
    }

    /** Draws the light in its seams. */
    static void glow(CompleteFullbringModel<?> model, PoseStack poseStack, MultiBufferSource buffer, float ageInTicks) {
        float light = Mth.lerp(0.5F + 0.5F * Mth.sin(ageInTicks * SWELL), DIMMEST, 1.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(LightType.TYPE), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.colorFromFloat(1.0F, light, light, light));
    }

    /** Whether this client draws a Bankai's coat over the armour: worn, and seen, as only who sees spirits sees one. */
    private static boolean coated(AbstractClientPlayer player) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        return BankaiLook.worn(player).coat() && viewer != null && SoulLogic.seesSpirits(viewer);
    }

    /** How many suits have been drawn since the game started, one for each wearer in each frame, for the smoke test. */
    public static int drawnFrames() {
        return drawn;
    }

    /**
     * How the light is drawn: added to what is there, as a spider's eyes are, but brought as near the camera as the game
     * brings armour, so it lies at the bone's own depth both in the world and on the inventory screen. A subclass only to
     * reach the game's own states.
     */
    private static final class LightType extends RenderType {
        static final RenderType TYPE = create("bleach_complete_fullbring_light", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder()
                        .setShaderState(RENDERTYPE_EYES_SHADER)
                        .setTextureState(new TextureStateShard(LIGHT, false, false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private LightType(String name, VertexFormat format, VertexFormat.Mode mode, int size, Runnable set, Runnable clear) {
            super(name, format, mode, size, false, true, set, clear);
        }
    }
}
