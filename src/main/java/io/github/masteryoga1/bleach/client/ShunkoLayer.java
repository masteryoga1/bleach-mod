package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/**
 * Shunkō: lightning that leaps about the shoulders, the back and the arms, a little way off the body and over whatever is
 * worn, for as long as the soul holds it; in first person, about its own arm. Only souls who can see spirits see it. Its
 * textures are frames of one flicker, in the player skin's layout and clear everywhere but the bolts.
 */
public final class ShunkoLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final List<ResourceLocation> FRAMES = IntStream.range(0, 4)
            .mapToObj(frame -> BleachMod.id("textures/entity/shunko_" + frame + ".png")).toList();
    private static final int TICKS_A_FRAME = 2;

    private static int drawnFrames;
    /** Whether the arm being drawn is this layer's own call, so its event is let through. */
    private static boolean drawingArm;

    /** The shell the bolts are drawn on about the soul's own arm in first person, where no layer is asked. */
    @Nullable
    private static HumanoidModel<AbstractClientPlayer> inHand;

    private final HumanoidModel<AbstractClientPlayer> shell;

    public ShunkoLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        shell = new HumanoidModel<>(models.bakeLayer(BleachModelLayers.VEIN_SHELL));
        shell.setAllVisible(false);
        shell.body.visible = true;
        shell.rightArm.visible = true;
        shell.leftArm.visible = true;
        inHand = shell;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !shows(player)) {
            return;
        }
        getParentModel().copyPropertiesTo(shell);
        shell.renderToBuffer(poseStack, bolts(buffer, player), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        drawnFrames++;
    }

    /** The bolts about the soul's own bare arm in first person: the arm is drawn first, then they are over it. */
    static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (drawingArm || inHand == null || event.isCanceled() || player.isInvisible() || !shows(player)
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        event.setCanceled(true);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        drawingArm = true;
        try {
            if (right) {
                renderer.renderRightHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), player);
            } else {
                renderer.renderLeftHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), player);
            }
        } finally {
            drawingArm = false;
        }
        // Off the skin's sleeve, which would hide them.
        ModelPart round = right ? inHand.rightArm : inHand.leftArm;
        round.copyFrom(right ? renderer.getModel().rightArm : renderer.getModel().leftArm);
        round.render(event.getPoseStack(), bolts(event.getMultiBufferSource(), player), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY);
    }

    private static VertexConsumer bolts(MultiBufferSource buffer, AbstractClientPlayer player) {
        return buffer.getBuffer(RenderType.eyes(FRAMES.get(Math.floorMod(player.tickCount / TICKS_A_FRAME, FRAMES.size()))));
    }

    /** Whether this soul holds it, as far as this client knows, and the one who looks can see it. */
    static boolean shows(AbstractClientPlayer player) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        return (ClientSouls.appearance(player).bodyLook() & BodyRecord.LOOK_SHUNKO) != 0
                && viewer != null && SoulLogic.seesSpirits(viewer);
    }

    /** How many times it has been drawn about a body: the smoke test reads it. */
    static int drawnFrames() {
        return drawnFrames;
    }
}
