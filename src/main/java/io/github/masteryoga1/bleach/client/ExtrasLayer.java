package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.Extra;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a closet put on with a top ({@link Extra}), on whoever is seen in that top: a hat where the head is bare, glasses where no helmet is
 * over the face, a scarf, and a coat, unless a Bankai's own is worn. A Hollow's mask or head goes before them. As the top itself, they show
 * on one who is invisible.
 */
public final class ExtrasLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    static final ResourceLocation DYED = BleachMod.id("textures/entity/closet_extras.png"), OWN = BleachMod.id("textures/entity/closet_extras_own.png");

    /** Extras drawn since the game started, one for each in each frame, for the smoke test. */
    private static int drawn;

    private final ModelPart root, tails;
    private final HaoriModel<T> coat;

    public ExtrasLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        root = models.bakeLayer(BleachModelLayers.CLOSET_EXTRAS);
        tails = root.getChild(ExtrasModel.TAILS);
        coat = new HaoriModel<>(models.bakeLayer(BleachModelLayers.CAPTAIN_HAORI));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T wearer, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack top = Closet.seen(wearer, EquipmentSlot.CHEST);
        ClothesLook look = Closet.look(top);
        if (look.extras().isEmpty() || !Closet.isClothes(top)) {
            return;
        }
        ItemStack onHead = Closet.seen(wearer, EquipmentSlot.HEAD);
        look.extras().forEach((extra, colour) -> {
            boolean seen = switch (extra.place()) {
                case HEAD -> onHead.isEmpty();
                case FACE -> onHead.isEmpty() || Closet.isClothes(onHead);
                case NECK -> true;
                case BACK -> !(wearer instanceof Player player && BankaiLook.worn(player).coat());
            };
            // A mask or a Hollow's head is drawn only over a bare head, and not on one who is invisible.
            if (!seen || onHead.isEmpty() && !wearer.isInvisible() && taken(wearer, extra.place())) {
                return;
            }
            drawn++;
            if (extra == Extra.COAT) {
                getParentModel().copyPropertiesTo(coat);
                coat.hangSkirt();
                coat.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(ClothesTextures.coat(look, colour))), packedLight, OverlayTexture.NO_OVERLAY);
                return;
            }
            boolean onBody = extra.place() == Extra.Place.NECK;
            poseStack.pushPose();
            if (getParentModel().young) {
                // As the game draws a small stand: half as large, and its head three quarters.
                float small = onBody ? 0.5F : 0.75F;
                poseStack.scale(small, small, small);
                poseStack.translate(0.0F, onBody ? 1.5F : 1.0F, 0.0F);
            }
            ModelPart part = root.getChild(extra.getSerializedName());
            part.copyFrom(onBody ? getParentModel().body : getParentModel().head);
            draw(part, poseStack, buffer, packedLight, colour);
            if (extra == Extra.SCARF) {
                getParentModel().body.translateAndRotate(poseStack);
                // They lift as their wearer runs.
                tails.xRot = 0.06F + Math.min(1.0F, limbSwingAmount) * 0.55F;
                draw(tails, poseStack, buffer, packedLight, colour);
            }
            poseStack.popPose();
        });
    }

    /** Whether a player's own Hollow is drawn there: on the face a mask, and on all of the head a Hollow's, a whole Hollow's or a release's. */
    private static boolean taken(LivingEntity wearer, Extra.Place place) {
        if (place != Extra.Place.HEAD && place != Extra.Place.FACE || !(wearer instanceof AbstractClientPlayer player)) {
            return false;
        }
        SoulAppearance soul = ClientSouls.appearance(player);
        int look = soul.hollowLook();
        return soul.state() == SoulState.HOLLOW || (look & (HollowPlayerLogic.LOOK_RESURRECCION | HollowPlayerLogic.LOOK_SEGUNDA)) != 0
                || (look & (place == Extra.Place.FACE ? HollowPlayerLogic.LOOK_FULL_HOLLOW | HollowPlayerLogic.LOOK_MASK | HollowPlayerLogic.LOOK_TAKEN_OVER : HollowPlayerLogic.LOOK_FULL_HOLLOW)) != 0
                && SoulLayer.viewerSeesSpirits();
    }

    /** Dyed in this colour, and then what on it has its own. Drawn as armour is, a little nearer the camera than what is beneath. */
    private static void draw(ModelPart part, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int colour) {
        part.render(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(DYED)), packedLight, OverlayTexture.NO_OVERLAY, 0xFF000000 | colour);
        part.render(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(OWN)), packedLight, OverlayTexture.NO_OVERLAY);
    }

    /** How many extras have been drawn since the game started, one for each in each frame. */
    public static int drawnFrames() {
        return drawn;
    }
}
