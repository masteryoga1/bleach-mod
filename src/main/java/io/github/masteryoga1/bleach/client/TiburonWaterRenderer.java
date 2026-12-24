package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import java.util.Arrays;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;

/**
 * Harribel's water where it lies: one flat, clear blue sheet, 3 blocks across and paler at its edge, as bright by night as
 * by day; boiling, white within that edge and bubbling. This kind of draw leaves no depth behind it, so a pool never
 * flickers with another over it, nor hides it.
 * Cascada's is a column of 8 sides over her, wider as it climbs, then a wall of strips, one to each degree of its arc.
 */
public final class TiburonWaterRenderer extends EntityRenderer<TiburonWater> {
    private static final ResourceLocation SHEET = BleachMod.id("textures/entity/tiburon_water.png"),
            BOILING = BleachMod.id("textures/entity/tiburon_water_boiling.png"),
            CASCADA = BleachMod.id("textures/entity/tiburon_water_cascada.png");
    /** The wall cut across, from foot to tail: how far past its front, how high of its height, how far down its texture. */
    private static final float[][] WALL = {{0.5F, 0.0F, 0.0F}, {0.0F, 0.6F, 0.3F}, {0.4F, 1.0F, 0.5F}, {-0.6F, 0.7F, 0.7F},
            {-2.5F, 0.0F, 1.0F}};
    /** The id of the pool last drawn, or -1, and whether a strip of any wall has been drawn, for the smoke test. */
    static int lastDrawn = -1;
    static boolean wallDrawn;

    public TiburonWaterRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TiburonWater water, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        VertexConsumer sheet = buffer.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(water)));
        if (water.falls()) {
            cascada(water, water.fallen(partialTick), sheet, poseStack.last());
            return;
        }
        // Boiling, the sheet lies a quarter further round every 3 ticks, so that its bubbles come and go.
        int round = water.boils() ? water.tickCount / 3 : 0;
        for (int corner = 0; corner < 4; corner++) {
            int u = corner / 2, v = (corner + 1) / 2 % 2, at = (corner + round) % 4;
            corner(sheet, poseStack.last(), u * 3.0F - 1.5F, 0.0F, v * 3.0F - 1.5F, at / 2, (at + 1) / 2 % 2, -1);
        }
        lastDrawn = water.getId();
    }

    /** The column, at last 7 blocks over any stone of her court; or the wall where its front is now, thinner as it goes. */
    private static void cascada(TiburonWater water, float age, VertexConsumer sheet, PoseStack.Pose pose) {
        boolean climbs = age < 0.0F;
        float front = (float) TiburonWater.front(age), height = (float) TiburonWater.height(front), wide = climbs ? 45 : 1,
                climbed = Math.max(0.0F, 1.0F + age / BleachConfig.get(BleachConfig.HARRIBEL_CASCADA_WIND_UP_TICKS));
        float[][] cut = climbs ? new float[][] {{0.2F, 2.0F, 0.1F}, {0.2F + 1.3F * climbed, 2.0F + 8.0F * climbed, 0.5F}}
                : Arrays.stream(WALL).map(at -> new float[] {front + at[0], height * at[1], at[2]}).toArray(float[][]::new);
        for (int strip = 0; age < TiburonWater.FALL_TICKS && strip < (climbs ? 8 : TiburonWater.ARC); strip++) {
            // Drawn where the line on either side of it comes so far: a gap is shelter on the ground, but a strip each side.
            boolean drawn = climbs || Math.max(water.shore[strip], water.shore[strip + 1]) >= front;
            wallDrawn |= drawn && !climbs;
            for (int corner = 0; drawn && corner < 4 * (cut.length - 1); corner++) {
                int right = (corner + 1) / 2 % 2;
                float[] at = cut[corner / 4 + corner % 4 / 2];
                Vec3 way = water.way((strip + right) * wide - TiburonWater.ARC / 2);
                corner(sheet, pose, (float) way.x * at[0], at[1], (float) way.z * at[0], ((strip + water.tickCount / 2) % 8
                        + right) / 8.0F, at[2], FastColor.ARGB32.color(climbs ? 255 : 255 - (int) (4.0F * age), -1));
            }
        }
    }

    private static void corner(VertexConsumer sheet, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               int colour) {
        sheet.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(TiburonWater water) {
        return water.falls() ? CASCADA : water.boils() ? BOILING : SHEET;
    }
}
