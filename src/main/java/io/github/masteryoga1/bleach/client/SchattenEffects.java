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
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Schatten Bereich's sky: a blue dark that deepens to black overhead, and in it a sun with the shadow before it, only
 * its cold rim to be seen. All light there is cold: what no lamp reaches lies in a pale blue dusk.
 */
public class SchattenEffects extends DimensionSpecialEffects {
    /** The id the Schatten Bereich's dimension type names as its effects. */
    public static final ResourceLocation ID = BleachMod.id("schatten_bereich");
    /** How far off the sky and its sun are drawn. */
    private static final float DISTANCE = 100.0F;
    /** The sky's colours from its foot to overhead, each with its height in degrees: the first is the biome's fog. */
    private static final float[][] SKY = {{-12.0F, 0.141F, 0.216F, 0.322F}, {6.0F, 0.141F, 0.216F, 0.322F},
            {28.0F, 0.075F, 0.125F, 0.216F}, {60.0F, 0.031F, 0.055F, 0.114F}, {90.0F, 0.016F, 0.027F, 0.067F}};
    private static final int SIDES = 24;
    /** What a cell's light is made of, cold, and how much brighter than its own measure it is drawn. */
    private static final Vector3f COLD = new Vector3f(0.84F, 0.95F, 1.12F);
    private static final float BRIGHTER = 1.75F;

    private final ResourceLocation sunTexture;
    /** The sun's half-width, and how high it stands over the north, in degrees. */
    private final float sunHalf, sunHeight;
    private final float[][] sky;

    public SchattenEffects() {
        this(BleachMod.id("textures/environment/shadow_sun.png"), 26.0F, 52.0F, SKY);
    }

    /** One with this sun, so large and so high, in a sky of these colours from its foot to overhead. */
    protected SchattenEffects(ResourceLocation sunTexture, float sunHalf, float sunHeight, float[][] sky) {
        super(Float.NaN, true, SkyType.NONE, false, false);
        this.sunTexture = sunTexture;
        this.sunHalf = sunHalf;
        this.sunHeight = sunHeight;
        this.sky = sky;
    }

    /** Registers its sky; on the mod bus, on the client only. */
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ID, new SchattenEffects());
    }

    /** The biome's fog colour as it is, at any hour, as in the Nether. */
    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor;
    }

    /** Its fog stands as far off as the world is seen, so that the palace shows from the gates. */
    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    /** Every cell's light, in the measure vanilla gives it, but cold; night vision, darkness and the gamma follow. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker,
            float skyLight, int pixelX, int pixelY, Vector3f colors) {
        float light = LightTexture.getBrightness(level.dimensionType(), pixelX) * BRIGHTER;
        colors.set(COLD).mul(light);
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
        for (int i = 1; i < sky.length; i++) {
            BufferBuilder band = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int side = 0; side <= SIDES; side++) {
                point(band, pose.last().pose(), sky[i - 1], side);
                point(band, pose.last().pose(), sky[i], side);
            }
            BufferUploader.drawWithShader(band.buildOrThrow());
        }
        RenderSystem.enableCull();
        // Straight ahead of a soul that looks north, and up.
        pose.mulPose(Axis.XP.rotationDegrees(sunHeight));
        Matrix4f matrix = pose.last().pose();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, sunTexture);
        BufferBuilder sun = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        sun.addVertex(matrix, -sunHalf, -sunHalf, -DISTANCE).setUv(0.0F, 1.0F);
        sun.addVertex(matrix, sunHalf, -sunHalf, -DISTANCE).setUv(1.0F, 1.0F);
        sun.addVertex(matrix, sunHalf, sunHalf, -DISTANCE).setUv(1.0F, 0.0F);
        sun.addVertex(matrix, -sunHalf, sunHalf, -DISTANCE).setUv(0.0F, 0.0F);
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
