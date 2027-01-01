package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/**
 * Daiguren Hyōrinmaru's two wings and tail, strung in boxes of his dragon's ice on the back of who holds it
 * ({@link BankaiLook#worn}), for souls who can see spirits, and as with every layer never for himself in first person.
 *
 * <p>They must not hide what he fights from the camera four blocks behind him, so they spread to the sides and down: no
 * part is higher than 1.36 blocks over his feet, a quarter of a block under his eyes, and none moves up. On a level look
 * they are some 4 degrees under the crosshair, and the tail 11, so a foe three blocks ahead shows over them from 1.15
 * blocks up and one twenty off whole; they come as high as the crosshair only on a look 15 degrees up. They hang level and
 * behind him however his body leans, swims or glides. They begin at the back of a chestplate, and come out through a cape
 * or an elytra, which are drawn as ever.
 */
final class IceWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /**
     * The left wing's bones and then its three blades, in blocks from between the shoulders, out, down and back: where each
     * begins, where it ends, and half its width and height. The right one is its likeness.
     */
    private static final float[][] WING = {{0.12F, 0.18F, 0.22F, 0.62F, 0.12F, 0.5F, 0.07F, 0.07F},
            {0.62F, 0.12F, 0.5F, 1.2F, 0.16F, 0.72F, 0.06F, 0.06F}, {1.2F, 0.16F, 0.72F, 1.85F, 0.5F, 0.86F, 0.05F, 0.04F},
            {0.42F, 0.18F, 0.42F, 0.55F, 0.85F, 0.66F, 0.15F, 0.025F},
            {0.82F, 0.16F, 0.6F, 1.02F, 1.0F, 0.86F, 0.15F, 0.025F},
            {1.18F, 0.2F, 0.72F, 1.45F, 1.0F, 0.96F, 0.14F, 0.025F}};
    /** The tail's, which end to end run from the small of his back. */
    private static final float[][] TAIL = {{0.0F, 0.7F, 0.2F, 0.0F, 0.95F, 0.62F, 0.12F, 0.11F},
            {0.0F, 0.95F, 0.62F, 0.0F, 1.12F, 1.1F, 0.1F, 0.09F}, {0.0F, 1.12F, 1.1F, 0.0F, 1.08F, 1.58F, 0.08F, 0.07F},
            {0.0F, 1.08F, 1.58F, 0.0F, 0.9F, 1.98F, 0.05F, 0.05F}};
    /** How far back the wings sweep, to and fro as he stands and more at a run, in degrees. */
    private static final float SWAY = 6.0F, SWEEP = 14.0F;
    /** Pairs of wings drawn since the game started, one for each wearer in each frame, for the smoke test. */
    static int drawn;

    IceWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (BankaiLook.worn(player) != BankaiLook.DAIGUREN_HYORINMARU || player.isInvisible() || viewer == null
                || !SoulLogic.seesSpirits(viewer)) {
            return;
        }
        drawn++;
        // As it lies down to swim or glide, they stand up from it as much: a model is drawn turned over, so the same angle
        // undoes itself.
        draw(poseStack, buffer, packedLight, getParentModel().body, laidDown(player, partialTick), limbSwingAmount, ageInTicks);
    }

    /** Draws them on this body, which its renderer has laid down by this angle, at its place and turn, and not its lean. */
    static void draw(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ModelPart body, float laidDown, float limbSwingAmount, float ageInTicks) {
        draw(poseStack, buffer.getBuffer(IceDragonRenderer.ICE), packedLight, -1, TAIL.length, body, laidDown, limbSwingAmount, ageInTicks);
    }

    /** The same of this look and in this colour, with so much of the tail. */
    static void draw(PoseStack poseStack, VertexConsumer ice, int packedLight, int colour, int tail, ModelPart body, float laidDown, float limbSwingAmount,
                     float ageInTicks) {
        float slow = ageInTicks * 0.08F, back = SWAY * Mth.sin(slow) + SWEEP * Math.min(1.0F, limbSwingAmount);
        poseStack.pushPose();
        poseStack.translate(body.x / 16.0F, body.y / 16.0F, body.z / 16.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(laidDown));
        poseStack.mulPose(Axis.YP.rotation(body.yRot));
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-side * back));
            for (float[] bone : WING) {
                bone(ice, poseStack, packedLight, colour, bone, side * bone[0], side * bone[3]);
            }
            poseStack.popPose();
        }
        for (int i = 0; i < tail; i++) {
            bone(ice, poseStack, packedLight, colour, TAIL[i], aside(slow, i), aside(slow, i + 1));
        }
        poseStack.popPose();
    }

    /** The angle by which the player's renderer lays the whole body down to glide or to swim, in degrees. */
    static float laidDown(AbstractClientPlayer player, float partialTick) {
        float down = -90.0F - player.getViewXRot(partialTick);
        if (player.isFallFlying()) {
            float ticks = player.getFallFlyingTicks() + partialTick;
            return player.isAutoSpinAttack() ? 0.0F : Math.min(1.0F, ticks * ticks / 100.0F) * down;
        }
        return player.getSwimAmount(partialTick) * (player.isInWater() ? down : -90.0F);
    }

    /** How far to a side the tail's joint after so many bones has swung: not at its root, and further towards its end. */
    private static float aside(float slow, int joint) {
        return 0.07F * joint * Mth.sin(slow - 0.6F * joint);
    }

    /** One of these from its beginning to its end, which lie this far to the left. */
    private static void bone(VertexConsumer ice, PoseStack poseStack, int light, int colour, float[] bone, float from, float to) {
        float out = to - from, down = bone[4] - bone[1], on = bone[5] - bone[2];
        float length = Mth.sqrt(out * out + down * down + on * on);
        poseStack.pushPose();
        poseStack.translate((from + to) / 2.0F, (bone[1] + bone[4]) / 2.0F, (bone[2] + bone[5]) / 2.0F);
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(out, on)));
        poseStack.mulPose(Axis.XP.rotation((float) -Math.asin(down / length)));
        ZabimaruLashRenderer.segment(ice, poseStack.last(), light, colour, bone[6], bone[7], length / 2.0F);
        poseStack.popPose();
    }
}
