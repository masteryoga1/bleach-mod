package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.registry.PowerTint;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Vector3f;

/**
 * Heilig Pfeil and the arrows of the later arts: drawn as a vanilla arrow, in reishi and as bright
 * in the dark as at noon. A plain Heilig Pfeil is pale and a little bigger the harder it was drawn
 * (a Licht Regen or stream arrow counts as half drawn); a Seele Schneider is a blade of the same
 * size in flight or stuck in the ground; a Letzt Pfeil is two and a half times the size, burning
 * pale gold; and one off a bow of a player's own making has the shape and the colour that were chosen for it. The unaware never see any of them, as with every spirit (see
 * {@code EntityRenderDispatcherMixin}). Behind each runs a streak of light, and {@link PowerTrails} throws its sparks.
 */
public final class HeiligPfeilRenderer<T extends HeiligPfeil> extends ArrowRenderer<T> {
    public static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/heilig_pfeil.png");
    public static final ResourceLocation SEELE_TEXTURE = BleachMod.id("textures/entity/seele_schneider.png");
    public static final ResourceLocation LETZT_TEXTURE = BleachMod.id("textures/entity/letzt_pfeil.png");

    /** A tap is drawn at this size, and a full draw this much bigger again. */
    private static final float TAP_SCALE = 0.8F;
    private static final float FULL_DRAW_EXTRA_SCALE = 0.4F;
    /** How many times as big the one great arrow is that a bow of its Quincy's own making may loose. */
    private static final float GREAT = 2.6F;
    private static final int FULL_BRIGHT_BLOCK_LIGHT = 15;
    /** How long the light behind a tapped arrow is, and how much longer behind a fully drawn one, in blocks. */
    private static final double TRAIL = 2.2;
    private static final double TRAIL_PER_CHARGE = 2.3;
    /**
     * An arrow just shot is not drawn nearer than this to the eye of whoever shot it, in blocks, and the light behind it stops
     * as far off, or it would cover the screen.
     */
    private static final double OWN_VIEW_GAP = 3.5;

    private final ResourceLocation texture;
    private final float baseScale;
    private final float chargeScale;

    /** The plain Heilig Pfeil. */
    public HeiligPfeilRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE, TAP_SCALE, FULL_DRAW_EXTRA_SCALE);
    }

    /**
     * An arrow in this texture, drawn {@code baseScale} times a vanilla arrow's size, and
     * {@code chargeScale} times bigger again for a full draw.
     */
    public HeiligPfeilRenderer(EntityRendererProvider.Context context, ResourceLocation texture, float baseScale,
                               float chargeScale) {
        super(context);
        this.texture = texture;
        this.baseScale = baseScale;
        this.chargeScale = chargeScale;
    }

    @Override
    public void render(T arrow, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        double far = entityRenderDispatcher.camera.getPosition().distanceTo(arrow.getPosition(partialTick));
        boolean own = arrow.getOwner() == entityRenderDispatcher.camera.getEntity();
        if (own && arrow.tickCount < 2 && far < OWN_VIEW_GAP) {
            return;
        }
        float scale = (baseScale + chargeScale * arrow.charge()) * (arrow.isGreat() ? GREAT : 1.0F);
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        super.render(arrow, entityYaw, partialTick, poseStack, arrow.ownArrow() == null ? buffer : coloured(buffer, arrow.tint().colour()), packedLight);
        poseStack.popPose();
        Vec3 way = arrow.getDeltaMovement();
        double speed = way.length();
        if (arrow.isFlying() && speed > 0.1) {
            // The light it draws after it: no longer than it has flown.
            double behind = Math.min((arrow.tickCount + partialTick) * speed, TRAIL + TRAIL_PER_CHARGE * arrow.charge());
            if (own) {
                behind = Math.min(behind, Math.max(0.0, far - OWN_VIEW_GAP));
            }
            Vector3f head = way.scale(0.35 * scale / speed).toVector3f(), tail = way.scale(-behind / speed).toVector3f();
            Vector3f eye = entityRenderDispatcher.camera.getPosition().subtract(arrow.getPosition(partialTick)).toVector3f();
            PowerTint tint = arrow.tint();
            PoseStack.Pose pose = poseStack.last();
            PowerLight.streak(buffer.getBuffer(PowerLight.type(PowerLight.STREAK)), pose, head, tail, eye, 0.22F * scale, tint.colour(), 0.9F);
            PowerLight.streak(buffer.getBuffer(PowerLight.type(PowerLight.STREAK_CORE)), pose, head, tail, eye, 0.13F * scale, tint.core(), 1.0F);
            PowerLight.ball(buffer.getBuffer(PowerLight.type(PowerLight.BALL)), pose, head, 0.34F * scale,
                    entityRenderDispatcher.cameraOrientation(), tint.colour(), 0.8F);
        }
    }

    /** Reishi gives its own light. */
    @Override
    protected int getBlockLightLevel(T arrow, BlockPos pos) {
        return FULL_BRIGHT_BLOCK_LIGHT;
    }

    @Override
    public ResourceLocation getTextureLocation(T arrow) {
        BowDesign.Arrow own = arrow.ownArrow();
        return own == null ? texture : OwnBowArt.flight(own);
    }

    /** What is drawn into these is of this colour: an arrow of a player's own making is drawn in greys. */
    private static MultiBufferSource coloured(MultiBufferSource buffer, int colour) {
        return type -> new VertexConsumerWrapper(buffer.getBuffer(type)) {
            @Override
            public VertexConsumer setColor(int red, int green, int blue, int alpha) {
                return super.setColor(FastColor.ARGB32.red(colour), FastColor.ARGB32.green(colour), FastColor.ARGB32.blue(colour), alpha);
            }
        };
    }
}
