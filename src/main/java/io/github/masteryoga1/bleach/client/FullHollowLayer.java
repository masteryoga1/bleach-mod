package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.VisoredMask;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * A Visored whose Hollow is out whole, and that Hollow itself when it is fought so (see {@link FullHollowModel}). The hair
 * is the colour of whoever in canon wears that mask, or that of the paint on one a player made up; the Hollow's own is white, like the rest of it.
 */
final class FullHollowLayer<T extends LivingEntity> extends RenderLayer<T, PlayerModel<T>> {
    static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/full_hollow.png"),
            MANE = BleachMod.id("textures/entity/full_hollow_mane.png");

    /** How many times it has been drawn since the game started, for the client smoke test. */
    private static int drawn;

    /**
     * What is drawn on one creature.
     *
     * @param hair the hair's colour
     * @param mask the mask it wears here, or null for one that another layer draws
     */
    record Look(int hair, @Nullable VisoredMask mask) {
        private static final int WHITE = 0xFFF4F4F8;

        /** A player's, or null while its Hollow is not out whole, or for a viewer who sees no spirits. */
        @Nullable
        static Look of(AbstractClientPlayer player) {
            SoulAppearance soul = ClientSouls.appearance(player);
            int look = soul.hollowLook();
            return (look & HollowPlayerLogic.LOOK_FULL_HOLLOW) == 0 || !SoulLayer.viewerSeesSpirits() ? null
                    : new Look(soul.ownHollow().map(own -> OwnHollowArt.solid(own.mark())).orElseGet(() -> hair(VisoredMask.inLook(look))), null);
        }

        @Nullable
        static Look of(InnerHollow hollow) {
            return hollow.isWhole() ? new Look(WHITE, hollow.mask()) : null;
        }

        private static int hair(VisoredMask mask) {
            return switch (mask) {
                case STRIPED -> 0xFFF07A1E;
                case PHARAOH -> 0xFFF2D668;
                case LOZENGE -> 0xFF2C2A3C;
                case GUARD -> 0xFFC4C8D2;
                case HORNET -> 0xFF9CCB3C;
                case HORNED -> 0xFFE8C24A;
                case DEMON -> 0xFFE58CA8;
                case BEAKED -> 0xFFD8B26A;
                case ONI -> 0xFF4A3A34;
            };
        }
    }

    private final Function<T, Look> looks;
    private final FullHollowModel model, mane;
    private final VisoredMaskModel mask;
    /** Whether the arms it is drawn on are slim, which the model cannot say. */
    private final boolean slim;

    FullHollowLayer(RenderLayerParent<T, PlayerModel<T>> parent, EntityModelSet models, boolean slim, Function<T, Look> looks) {
        super(parent);
        this.slim = slim;
        this.looks = looks;
        model = new FullHollowModel(models.bakeLayer(BleachModelLayers.FULL_HOLLOW));
        mane = new FullHollowModel(models.bakeLayer(BleachModelLayers.FULL_HOLLOW_MANE));
        mask = new VisoredMaskModel(models.bakeLayer(BleachModelLayers.VISORED_MASK));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T body, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Look look = body.isInvisible() ? null : looks.apply(body);
        if (look == null) {
            return;
        }
        drawn++;
        boolean bareHead = Closet.seen(body, EquipmentSlot.HEAD).isEmpty();
        int overlay = LivingEntityRenderer.getOverlayCoords(body, 0.0F);
        model.setup(getParentModel(), bareHead, slim);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, overlay, -1);
        if (!bareHead) {
            return;
        }
        mane.setupMane(getParentModel(), ageInTicks, limbSwingAmount);
        mane.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(MANE)), packedLight, overlay, look.hair());
        if (look.mask() != null) {
            poseStack.pushPose();
            getParentModel().getHead().translateAndRotate(poseStack);
            mask.setup(look.mask(), false);
            mask.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(SoulLayer.visoredMask(look.mask()))),
                    packedLight, overlay, -1);
            poseStack.popPose();
        }
    }

    static int drawnFrames() {
        return drawn;
    }
}
