package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;

/**
 * The sky about the Soul King Palace: always noon, pale at the foot and a deep blue overhead, as high up as this, with a
 * sun ringed in gold over the Great Palace as one comes up to it, and the clouds far below.
 */
public final class ReiokyuEffects extends DimensionSpecialEffects {
    /** The id the Soul King Palace's dimension type names as its effects. */
    public static final ResourceLocation ID = BleachMod.id("reiokyu");
    private static final ResourceLocation SUN = BleachMod.id("textures/environment/palace_sun.png");
    /** The sun's half-width, how far off it is drawn, and how high it stands over the north, in degrees. */
    private static final float SUN_HALF = 34.0F, DISTANCE = 100.0F, SUN_HEIGHT = 58.0F;
    /** How high the clouds lie: under every island. */
    private static final float CLOUDS = 34.0F;
    /** The sky's colours from straight down to overhead, each with its height in degrees: the third is the biome's fog. */
    private static final float[][] SKY = {{-90.0F, 0.914F, 0.953F, 1.0F}, {-25.0F, 0.914F, 0.953F, 1.0F}, {0.0F, 0.804F, 0.898F, 1.0F},
            {18.0F, 0.561F, 0.765F, 0.976F}, {45.0F, 0.275F, 0.525F, 0.875F}, {90.0F, 0.094F, 0.275F, 0.659F}};
    private static final int SIDES = 24;

    public ReiokyuEffects() {
        super(CLOUDS, true, SkyType.NONE, false, false);
    }

    /** Registers its sky; on the mod bus, on the client only. */
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ID, new ReiokyuEffects());
    }

    /** The biome's fog colour as it is: it is always noon. */
    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor;
    }

    /** Its fog stands as far off as the world is seen, so that the islands show from one another. */
    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
            Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        setupFog.run();
        FogType fluid = camera.getFluidInCamera();
        if (isFoggy || fluid != FogType.NONE || camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return true;
        }
        PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        for (int i = 1; i < SKY.length; i++) {
            BufferBuilder band = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int side = 0; side <= SIDES; side++) {
                point(band, pose.last().pose(), SKY[i - 1], side);
                point(band, pose.last().pose(), SKY[i], side);
            }
            BufferUploader.drawWithShader(band.buildOrThrow());
        }
        RenderSystem.enableCull();
        // Straight ahead of a soul that looks north, and up.
        pose.mulPose(Axis.XP.rotationDegrees(SUN_HEIGHT));
        Matrix4f matrix = pose.last().pose();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, SUN);
        BufferBuilder sun = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        sun.addVertex(matrix, -SUN_HALF, -SUN_HALF, -DISTANCE).setUv(0.0F, 1.0F);
        sun.addVertex(matrix, SUN_HALF, -SUN_HALF, -DISTANCE).setUv(1.0F, 1.0F);
        sun.addVertex(matrix, SUN_HALF, SUN_HALF, -DISTANCE).setUv(1.0F, 0.0F);
        sun.addVertex(matrix, -SUN_HALF, SUN_HALF, -DISTANCE).setUv(0.0F, 0.0F);
        BufferUploader.drawWithShader(sun.buildOrThrow());
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void point(BufferBuilder band, Matrix4f matrix, float[] at, int side) {
        float around = Mth.TWO_PI * side / SIDES, up = at[0] * Mth.DEG_TO_RAD;
        band.addVertex(matrix, Mth.cos(around) * Mth.cos(up) * DISTANCE, Mth.sin(up) * DISTANCE,
                Mth.sin(around) * Mth.cos(up) * DISTANCE).setColor(at[1], at[2], at[3], 1.0F);
    }
}
