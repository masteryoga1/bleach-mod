package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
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
import net.minecraft.world.entity.EquipmentSlot;

/**
 * An Arrancar player in its second release (see {@link SegundaModel}): black, with its ribs, tips and rings alight in
 * its own blade's colour, as bright by night.
 */
public final class SegundaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/segunda.png");
    public static final ResourceLocation GLOW = BleachMod.id("textures/entity/segunda_glow.png");

    /** How far from the blade's own colour to white its light is, as some blades are near black. */
    private static final float PALE = 0.25F;
    /** The share of the way its wings open or shut in a tick. */
    private static final float OPENING = 0.2F;

    /** How open each player's wings were drawn last, and at what age, so they open and shut smoothly. */
    private static final Map<AbstractClientPlayer, float[]> OPEN = new WeakHashMap<>();

    private final SegundaModel model;

    public SegundaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                        EntityModelSet models) {
        super(parent);
        model = new SegundaModel(models.bakeLayer(BleachModelLayers.SEGUNDA));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        SoulAppearance soul = ClientSouls.appearance(player);
        int look = soul.hollowLook();
        if (player.isInvisible() || (look & HollowPlayerLogic.LOOK_SEGUNDA) == 0) {
            return;
        }
        boolean ownTail = (look & (HollowMutation.VENOM_TAIL.lookBit() | HollowMutation.CAST_TAIL.lookBit())) == 0;
        model.setup(getParentModel(), ageInTicks, open(player, ageInTicks),
                Closet.seen(player, EquipmentSlot.HEAD).isEmpty(), ownTail);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F), -1);
        int colour = FastColor.ARGB32.lerp(PALE,
                FastColor.ARGB32.opaque(soul.ownHollow().map(HollowDesign.Look::power).orElseGet(() -> ArrancarLogic.blade(player.getUUID()).colour())), -1);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(GLOW)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
    }

    /** How open its wings are now: they open as it leaves the ground, and shut on it. */
    private static float open(AbstractClientPlayer player, float age) {
        float to = player.onGround() || player.isInWater() || player.isPassenger() ? 0.0F : 1.0F;
        float[] last = OPEN.computeIfAbsent(player, key -> new float[] {to, age});
        float ticks = Mth.clamp(age - last[1], 0.0F, 20.0F);
        last[0] = Mth.lerp(1.0F - (float) Math.pow(1.0F - OPENING, ticks), last[0], to);
        last[1] = age;
        return last[0];
    }
}
