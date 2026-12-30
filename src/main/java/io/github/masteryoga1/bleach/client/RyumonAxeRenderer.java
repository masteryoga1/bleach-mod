package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.RyumonAxe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Ryūmon Hōzukimaru's axe: hung across its wielder's back between two lengths of chain, or out at the end of one, its blade
 * to the way it goes. The dragon on it fills with red from below.
 */
public final class RyumonAxeRenderer extends EntityRenderer<RyumonAxe> {
    private static final ResourceLocation AXE = BleachMod.id("textures/entity/ryumon_axe.png");
    private static final RenderType STEEL = RenderType.entityCutoutNoCull(AXE);
    private static final RenderType CREST = RenderType.entityCutoutNoCull(BleachMod.id("textures/entity/ryumon_crest.png"));
    private static final RenderType IRON = RenderType.entityCutoutNoCull(
            ResourceLocation.withDefaultNamespace("textures/block/netherite_block.png"));
    /** Half its breadth and half its depth, in blocks; how high at his back it hangs, how far behind him, and how it leans. */
    private static final float HALF = 0.95F, DEEP = 0.04F, HIGH = 1.15F, BEHIND = 0.42F, LEANS = 20.0F;
    private static final float LINKS = 0.6F;
    /** How often one was drawn, and with some red on it, since the game started: the smoke test reads it. */
    private static int drawn;

    public RyumonAxeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RyumonAxe axe, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(axe.owner() instanceof LivingEntity wielder)) {
            return;
        }
        Vec3 here = axe.getPosition(partialTick);
        boolean own = wielder == Minecraft.getInstance().getCameraEntity()
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        if (!axe.isSwung() && own) {
            return; // It is behind his back.
        }
        drawn++;
        poseStack.pushPose();
        if (axe.isSwung()) {
            Vec3 hand = ZabimaruLashRenderer.handPosition(entityRenderDispatcher, wielder, partialTick, -0.6F).subtract(here);
            chain(poseStack, buffer, packedLight, Vec3.ZERO, own ? hand.scale(0.7) : hand);
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(-hand.x, -hand.z)));
            poseStack.mulPose(Axis.XP.rotationDegrees(80.0F));
        } else {
            Vec3 at = wielder.getPosition(partialTick).subtract(here);
            poseStack.translate(at.x, at.y + (wielder.isCrouching() ? HIGH - 0.2F : HIGH), at.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, wielder.yBodyRotO, wielder.yBodyRot)));
            poseStack.translate(0.0F, 0.0F, BEHIND);
            chain(poseStack, buffer, packedLight, new Vec3(-0.2, -0.1, 0.0), new Vec3(-0.55, -0.55, -0.4));
            chain(poseStack, buffer, packedLight, new Vec3(0.2, -0.1, 0.0), new Vec3(0.55, -0.55, -0.4));
            poseStack.mulPose(Axis.ZP.rotationDegrees(LEANS));
        }
        VertexConsumer steel = buffer.getBuffer(STEEL);
        for (float side : new float[] {-DEEP, 0.0F, DEEP}) {
            side(steel, poseStack.last(), packedLight, side, 1.0F);
        }
        if (axe.crest() > 0.0F) {
            VertexConsumer crest = buffer.getBuffer(CREST);
            side(crest, poseStack.last(), packedLight, -DEEP - 0.006F, axe.crest());
            side(crest, poseStack.last(), packedLight, DEEP + 0.006F, axe.crest());
        }
        poseStack.popPose();
        super.render(axe, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void chain(PoseStack poseStack, MultiBufferSource buffer, int light, Vec3 from, Vec3 to) {
        poseStack.pushPose();
        poseStack.translate(from.x, from.y, from.z);
        poseStack.scale(LINKS, LINKS, LINKS);
        ChainedSickleRenderer.chain(poseStack, buffer.getBuffer(IRON), light, to.subtract(from).scale(1.0 / LINKS));
        poseStack.popPose();
    }

    /** The whole breadth of its picture at this depth, and as much of its height, from below. */
    private static void side(VertexConsumer consumer, PoseStack.Pose pose, int light, float z, float share) {
        float top = Mth.lerp(share, -HALF, HALF);
        float normal = z < 0.0F ? -1.0F : 1.0F;
        corner(consumer, pose, light, -HALF, -HALF, z, 0.0F, 1.0F, normal);
        corner(consumer, pose, light, HALF, -HALF, z, 1.0F, 1.0F, normal);
        corner(consumer, pose, light, HALF, top, z, 1.0F, 1.0F - share, normal);
        corner(consumer, pose, light, -HALF, top, z, 0.0F, 1.0F - share, normal);
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, int light, float x, float y, float z, float u,
                               float v, float normal) {
        consumer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, 0.0F, 0.0F, normal);
    }

    /** How much of this player's own dragon is red, for the gauge that he reads it from. */
    static float crestOf(LocalPlayer player) {
        return player.level().getEntitiesOfClass(RyumonAxe.class, player.getBoundingBox().inflate(16.0),
                axe -> axe.owner() == player).stream().findFirst().map(RyumonAxe::crest).orElse(0.0F);
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(RyumonAxe axe) {
        return AXE;
    }
}
