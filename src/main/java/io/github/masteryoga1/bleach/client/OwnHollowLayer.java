package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.client.HollowPartsLayer.Frame;
import io.github.masteryoga1.bleach.client.HollowPartsLayer.Place;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * What hangs behind a Hollow that a player made up, or behind an Arrancar in its released form: a mane, spikes, wings, a tail or a
 * cloak. None of it does anything, and what the body has grown there ({@link HollowMutation}) takes its place. On an Adjuchas it
 * draws the hide and the mask too, over the beast's own.
 */
final class OwnHollowLayer<M extends EntityModel<AbstractClientPlayer>> extends RenderLayer<AbstractClientPlayer, M> {
    /** Where a player's head, which all masks are made for, comes to lie on an Adjuchas's, and how big. */
    private static final float BEAST_HEAD_Y = 3.5F / 16.0F, BEAST_HEAD_Z = -2.5F / 16.0F, BEAST_HEAD_SIZE = 0.875F;
    /** How wings hang folded and how they spread in a fall, and how far a cloak flies up behind one who runs. */
    private static final float FOLDED = -0.5F, FOLDED_SWEEP = 0.6F, SPREAD = 0.25F, FLYING = 0.7F;

    private final Function<M, Frame> frame;

    OwnHollowLayer(RenderLayerParent<AbstractClientPlayer, M> parent, Function<M, Frame> frame) {
        super(parent);
        this.frame = frame;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        SoulAppearance soul = ClientSouls.appearance(player);
        int bits = soul.hollowLook();
        boolean released = (bits & HollowPlayerLogic.LOOK_RESURRECCION) != 0;
        if (soul.ownHollow().isEmpty() || player.isInvisible() || soul.state() != SoulState.HOLLOW && !released) {
            return;
        }
        HollowDesign.Look look = soul.ownHollow().get();
        OwnHollowArt.Brush brush = new OwnHollowArt.Brush(pose, buffer, light, LivingEntityRenderer.getOverlayCoords(player, 0.0F));
        Frame body = frame.apply(getParentModel());
        boolean beast = getParentModel() instanceof AdjuchasModel<?>;
        if (beast) {
            OwnHollowArt.beast(brush, look, ((AdjuchasModel<?>) getParentModel()).root());
            pose.pushPose();
            toHead(body, pose, true);
            OwnHollowArt.mask(brush, look, soul);
            pose.popPose();
        }
        behind(brush, look, body, player, bits, beast, limbSwingAmount, ageInTicks);
    }

    /** What it bears behind, on a body that is so. */
    static void behind(OwnHollowArt.Brush brush, HollowDesign.Look look, Frame body, LivingEntity bearer, int bits, boolean beast, float limbSwingAmount, float ageInTicks) {
        PoseStack pose = brush.pose();
        boolean backGrown = grown(bits, HollowMutation.Place.BACK);
        float sway = Mth.sin(ageInTicks * 0.09F), run = Math.min(1.0F, limbSwingAmount);
        switch (look.back()) {
            case MANE -> {
                pose.pushPose();
                toHead(body, pose, beast);
                brush.lay(OwnHollowArt.behindSheet(), OwnHollowArt.behind("hair"), look.mark());
                pose.popPose();
                ModelPart locks = OwnHollowArt.behind("locks");
                locks.xRot = 0.1F + 0.5F * run + 0.03F * sway;
                lay(brush, body.back(), locks, OwnHollowArt.behindSheet(), look.mark());
            }
            case SPIKES -> {
                if (!backGrown) {
                    lay(brush, body.back(), OwnHollowArt.spikes(), OwnHollowArt.boneSheet(), look.bone());
                }
            }
            case WINGS -> {
                // An Arrancar's second release has wings of its own.
                if (!backGrown && (bits & HollowPlayerLogic.LOOK_SEGUNDA) == 0) {
                    float spread = bearer.onGround() ? 0.0F : Mth.clamp((float) (bearer.yOld - bearer.getY()) / 0.1F, 0.0F, 1.0F);
                    float lift = Mth.lerp(spread, FOLDED + 0.05F * sway, SPREAD + 0.1F * Mth.sin(ageInTicks * 0.35F));
                    float sweep = Mth.lerp(spread, FOLDED_SWEEP, SPREAD);
                    ModelPart wings = OwnHollowArt.behind("wings");
                    wings.getChild("right").setRotation(0.0F, sweep, lift);
                    wings.getChild("left").setRotation(0.0F, -sweep, -lift);
                    lay(brush, body.back(), wings, OwnHollowArt.behindSheet(), look.hide());
                }
            }
            case CLOAK -> {
                if (!backGrown) {
                    ModelPart cloak = OwnHollowArt.behind("cloak");
                    cloak.xRot = beast ? 0.06F + 0.05F * run : 0.08F + FLYING * run + 0.03F * sway;
                    lay(brush, body.back(), cloak, OwnHollowArt.behindSheet(), look.mark());
                    lay(brush, body.back(), OwnHollowArt.behind("collar"), OwnHollowArt.behindSheet(), look.mark());
                }
            }
            case TAIL -> {
                // An Adjuchas has one of its own, which is then a long one.
                if (!beast && !grown(bits, HollowMutation.Place.TAIL)) {
                    ModelPart tail = OwnHollowArt.behind("tail");
                    tail.yRot = 0.12F * sway;
                    tail.xRot += 0.4F * run;
                    tail.getChild("mid").yRot = 0.24F * Mth.sin(ageInTicks * 0.09F - 0.6F);
                    lay(brush, body.tail(), tail, OwnHollowArt.behindSheet(), look.hide());
                }
            }
            case NONE -> {
            }
        }
    }

    private static boolean grown(int bits, HollowMutation.Place place) {
        for (HollowMutation part : HollowMutation.values()) {
            if (part.place == place && (bits & part.lookBit()) != 0) {
                return true;
            }
        }
        return false;
    }

    private static void toHead(Frame body, PoseStack pose, boolean beast) {
        body.head().part().translateAndRotate(pose);
        if (beast) {
            pose.translate(0.0F, BEAST_HEAD_Y, BEAST_HEAD_Z);
            pose.scale(BEAST_HEAD_SIZE, BEAST_HEAD_SIZE, BEAST_HEAD_SIZE);
        }
    }

    private static void lay(OwnHollowArt.Brush brush, Place place, ModelPart part, ResourceLocation sheet, int colour) {
        brush.pose().pushPose();
        place.enter(brush.pose());
        brush.lay(sheet, part, colour);
        brush.pose().popPose();
    }
}
