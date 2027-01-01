package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.PersonSpirit;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

/**
 * A spirit of a person's shape drawn out, on a player's model with wide arms as Zangetsu is (see
 * {@link ZangetsuSpiritRenderer}), in its own spirit's skin: {@code textures/entity/<spirit>_spirit.png}, in the
 * namespace of the spirit's id, so another such spirit needs a skin there and nothing here. The spirit of a sword that a player
 * made up is the player's own likeness, aglow in the colour of its power.
 */
public final class PersonSpiritRenderer extends HumanoidMobRenderer<PersonSpirit, PlayerModel<PersonSpirit>> {
    private static final int GLOW = 0x90;
    private static int drawn;
    private final PlayerModel<PersonSpirit> wide, slim;

    public PersonSpiritRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = getModel();
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new Glow(this));
    }

    @Override
    public void render(PersonSpirit spirit, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        PlayerSkin own = own(spirit);
        model = own != null && own.model() == PlayerSkin.Model.SLIM ? slim : wide;
        boolean right = spirit.getMainArm() == HumanoidArm.RIGHT;
        getModel().rightArmPose = right ? HumanoidModel.ArmPose.ITEM : HumanoidModel.ArmPose.EMPTY;
        getModel().leftArmPose = right ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(spirit, yaw, partialTick, poseStack, buffer, packedLight);
        drawn++;
    }

    @Override
    public ResourceLocation getTextureLocation(PersonSpirit spirit) {
        PlayerSkin own = own(spirit);
        return own != null ? own.texture() : spirit.shown().map(PersonSpiritRenderer::skin).orElseGet(DefaultPlayerSkin::getDefaultTexture);
    }

    /** The skin of the player who made this spirit's sword up, or null for any other spirit. */
    @Nullable
    private static PlayerSkin own(PersonSpirit spirit) {
        UUID soul = spirit.shown().map(OwnSwords::soulOf).orElse(null);
        ClientPacketListener server = Minecraft.getInstance().getConnection();
        if (soul == null) {
            return null;
        }
        PlayerInfo known = server == null ? null : server.getPlayerInfo(soul);
        return known == null ? DefaultPlayerSkin.get(soul) : known.getSkin();
    }

    /** The colour of its power over all of it, for a spirit that is its player's likeness. */
    private static final class Glow extends RenderLayer<PersonSpirit, PlayerModel<PersonSpirit>> {
        private Glow(PersonSpiritRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, PersonSpirit spirit, float swing, float amount,
                           float partialTick, float age, float yaw, float pitch) {
            PlayerSkin own = spirit.isInvisible() ? null : own(spirit);
            if (own != null) {
                getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(own.texture())), light,
                        OverlayTexture.NO_OVERLAY, GLOW << 24 | ZanpakutoItem.blade(spirit.getMainHandItem()).colour() & 0xFFFFFF);
            }
        }
    }

    /** Sakanade stands on her head, which she would deny. */
    @Override
    protected void setupRotations(PersonSpirit spirit, PoseStack poseStack, float bob, float bodyYaw, float partialTick, float scale) {
        super.setupRotations(spirit, poseStack, bob, bodyYaw, partialTick, scale);
        if (spirit.shown().filter(ZanpakutoSpirits.SAKANADE.location()::equals).isPresent()) {
            poseStack.translate(0.0F, (spirit.getBbHeight() + 0.1F) / scale, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    static ResourceLocation skin(ResourceLocation spirit) {
        return spirit.withPath(name -> "textures/entity/" + name + "_spirit.png");
    }

    /** How many times such a spirit has been drawn since the game started: the smoke test reads it. */
    public static int drawnFrames() {
        return drawn;
    }
}
