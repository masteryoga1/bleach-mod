package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.SnowBuild;
import io.github.masteryoga1.bleach.entity.SnowHill;
import io.github.masteryoga1.bleach.snow.SnowSlope;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The hill for sleds ({@link SnowHill}), smooth as snow is, with the flags and the finish of its run. All here is in the town's own terms, from the hill's own place. */
public final class SnowHillRenderer extends EntityRenderer<SnowHill> {
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("textures/block/snow.png"), CLOTH = ResourceLocation.withDefaultNamespace("textures/block/white_concrete_powder.png"),
            WOOD = ResourceLocation.withDefaultNamespace("textures/block/spruce_log.png");
    private static final int TOP = 0xFFF6FAFF, WALL = 0xFFCFDDEC, LOW = 0xFFAFC3D9, JUMP = 0xFFC3DCF8, RED = 0xFFE0443C, BLUE = 0xFF3A78D8, WHITE = 0xFFFFFFFF, BLACK = 0xFF25252B, GOLD = 0xFFF2B632;
    /** How long a strip of the slope is that is drawn as one level. */
    private static final double STRIP = 0.5;
    private static final double MIDDLE = (SnowSlope.WEST + SnowSlope.EAST) / 2.0;

    public SnowHillRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(SnowHill hill) {
        return SNOW;
    }

    @Override
    public void render(SnowHill hill, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float grown = hill.grown(partialTick);
        if (grown <= 0.0F) {
            return;
        }
        Mesh mesh = new Mesh(hill, pose.last(), buffer.getBuffer(RenderType.entityCutoutNoCull(SNOW)), grown);
        // Its floor, and the walls about that; the bank hides what of them is in it.
        for (double x = SnowSlope.WEST; x < 33.0; x += 3.15) {
            mesh.top(x, SnowSlope.TOP, Math.min(33.0, x + 3.15), SnowSlope.SOUTH, TOP);
        }
        mesh.wall(SnowSlope.EAST, SnowSlope.TOP, 33.0, SnowSlope.TOP, SnowSlope.HIGH, SnowSlope.HIGH, 0, -1);
        mesh.wall(SnowSlope.WEST, SnowSlope.SOUTH, 33.0, SnowSlope.SOUTH, SnowSlope.HIGH, SnowSlope.HIGH, 0, 1);
        mesh.wall(SnowSlope.WEST, SnowSlope.TOP, SnowSlope.WEST, SnowSlope.SOUTH, SnowSlope.HIGH, SnowSlope.HIGH, -1, 0);
        mesh.slope(SnowSlope.FOOT, SnowSlope.TOP, TOP);
        mesh.slope(SnowSlope.JUMP_TO, SnowSlope.JUMP_FROM, JUMP);
        mesh.wall(SnowSlope.WEST, SnowSlope.JUMP_TO, SnowSlope.EAST, SnowSlope.JUMP_TO, SnowSlope.JUMP_HIGH, SnowSlope.JUMP_HIGH, 0, -1);

        float time = hill.tickCount + partialTick;
        // Red to the left of whoever comes down, blue to the right.
        for (SnowSlope.Flags two : SnowSlope.FLAGS) {
            flag(hill, pose, buffer, two.x() - SnowSlope.Flags.HALF - MIDDLE, 0.0, two.z() - SnowSlope.TOP, 1.7F, 0.62F, RED, grown, time);
            flag(hill, pose, buffer, two.x() + SnowSlope.Flags.HALF - MIDDLE, 0.0, two.z() - SnowSlope.TOP, 1.7F, 0.62F, BLUE, grown, time + 9.0F);
        }
        flag(hill, pose, buffer, SnowSlope.WEST + 0.15 - MIDDLE, SnowSlope.HIGH, 0.1, 1.9F, 0.7F, RED, grown, time + 3.0F);
        flag(hill, pose, buffer, SnowSlope.EAST - 0.15 - MIDDLE, SnowSlope.HIGH, 0.1, 1.9F, 0.7F, BLUE, grown, time + 14.0F);
        // One on a high pole, to be found by from far off.
        flag(hill, pose, buffer, 32.4 - MIDDLE, SnowSlope.HIGH, 0.3, 6.5F, 1.9F, GOLD, grown, time + 20.0F);
        finish(hill, pose, buffer, grown, time);
        super.render(hill, entityYaw, partialTick, pose, buffer, packedLight);
    }

    /** The light at this place, from the build's own. */
    static int light(SnowBuild build, double x, double high, double z) {
        return LevelRenderer.getLightColor(build.level(), BlockPos.containing(build.getX() + x, build.getY() + high + 0.6, build.getZ() + z));
    }

    /** A pole with a cloth that moves in the wind, at this place from the build's own. */
    static void flag(SnowBuild hill, PoseStack pose, MultiBufferSource buffer, double x, double high, double z, float tall, float wide, int colour, float grown, float time) {
        int light = light(hill, x, high, z);
        pose.pushPose();
        pose.translate(x, high * grown, z);
        float thin = 0.03F + tall * 0.008F, top = tall * grown;
        SnowmanRenderer.box(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(WOOD)), -thin, 0.0F, -thin, thin, top, thin, WHITE, light);
        VertexConsumer cloth = buffer.getBuffer(RenderType.entityCutoutNoCull(CLOTH));
        int pieces = 5;
        for (int piece = 0; piece < pieces; piece++) {
            float from = thin + wide * piece / pieces, to = thin + wide * (piece + 1) / pieces, sways = Mth.sin(time * 0.16F - piece * 0.9F) * 0.05F * wide * (piece + 1) / pieces;
            // It gets narrower to its end.
            float half = wide * 0.34F * (1.0F - 0.7F * piece / pieces);
            SnowmanRenderer.box(pose, cloth, from, top - wide * 0.38F - half, sways - 0.02F, to, top - wide * 0.38F + half, sways + 0.02F, piece % 2 == 0 ? colour : FestivalPropRenderer.shade(colour, 0.92F), light);
        }
        pose.popPose();
    }

    /** Two poles and between them a cloth in black and white squares. */
    private static void finish(SnowHill hill, PoseStack pose, MultiBufferSource buffer, float grown, float time) {
        int light = light(hill, 22.0 - MIDDLE, 2.0, SnowSlope.FINISH - SnowSlope.TOP);
        pose.pushPose();
        pose.translate(-MIDDLE, 0.0, SnowSlope.FINISH - SnowSlope.TOP);
        float west = (float) SnowSlope.FINISH_WEST + 0.6F, east = (float) SnowSlope.FINISH_EAST - 0.3F, high = 3.7F * grown, square = (east - west) / 20.0F;
        VertexConsumer wood = buffer.getBuffer(RenderType.entityCutoutNoCull(WOOD));
        SnowmanRenderer.box(pose, wood, west - 0.12F, 0.0F, -0.08F, west, high + 0.1F, 0.08F, WHITE, light);
        SnowmanRenderer.box(pose, wood, east, 0.0F, -0.08F, east + 0.12F, high + 0.1F, 0.08F, WHITE, light);
        VertexConsumer cloth = buffer.getBuffer(RenderType.entityCutoutNoCull(CLOTH));
        for (int column = 0; column < 20; column++) {
            float sways = Mth.sin(time * 0.1F + column * 0.5F) * 0.04F, x = west + column * square;
            for (int row = 0; row < 2; row++) {
                SnowmanRenderer.box(pose, cloth, x, high - (row + 1) * square, sways - 0.02F, x + square, high - row * square, sways + 0.02F, (column + row) % 2 == 0 ? BLACK : WHITE, light);
            }
        }
        pose.popPose();
    }

    /** Draws its snow: levels, and walls down to the grass. */
    private record Mesh(SnowHill hill, PoseStack.Pose at, VertexConsumer vertices, float grown) {
        private void top(double west, double north, double east, double south, int colour) {
            double high = SnowSlope.HIGH;
            int light = light(hill, (west + east) / 2.0 - MIDDLE, high, (north + south) / 2.0 - SnowSlope.TOP);
            corner(west, high, south, west, south, 0.0F, 1.0F, 0.0F, colour, light);
            corner(east, high, south, east, south, 0.0F, 1.0F, 0.0F, colour, light);
            corner(east, high, north, east, north, 0.0F, 1.0F, 0.0F, colour, light);
            corner(west, high, north, west, north, 0.0F, 1.0F, 0.0F, colour, light);
        }

        /** The run from this row to that one, strip by strip, with the walls at its sides. */
        private void slope(double from, double to, int colour) {
            int strips = (int) Math.ceil((to - from) / STRIP);
            double within = SnowSlope.WEST + 1.0;
            for (int strip = 0; strip < strips; strip++) {
                double north = Mth.lerp((double) strip / strips, from, to), south = Mth.lerp((strip + 1.0) / strips, from, to);
                double low = SnowSlope.high(within, north), high = strip == strips - 1 && to == SnowSlope.JUMP_FROM ? 0.0 : SnowSlope.high(within, south);
                int light = light(hill, 0.0, Math.max(low, high), (north + south) / 2.0 - SnowSlope.TOP);
                Vec3 up = new Vec3(0.0, south - north, (low - high) * grown).normalize();
                float ny = (float) up.y, nz = (float) up.z;
                corner(SnowSlope.WEST, high, south, SnowSlope.WEST, south, 0.0F, ny, nz, colour, light);
                corner(SnowSlope.EAST, high, south, SnowSlope.EAST, south, 0.0F, ny, nz, colour, light);
                corner(SnowSlope.EAST, low, north, SnowSlope.EAST, north, 0.0F, ny, nz, colour, light);
                corner(SnowSlope.WEST, low, north, SnowSlope.WEST, north, 0.0F, ny, nz, colour, light);
                wall(SnowSlope.WEST, north, SnowSlope.WEST, south, low, high, -1, 0);
                wall(SnowSlope.EAST, north, SnowSlope.EAST, south, low, high, 1, 0);
            }
        }

        /** An upright face from one place to another, so high at each of them. */
        private void wall(double x0, double z0, double x1, double z1, double high0, double high1, int nx, int nz) {
            int light = light(hill, (x0 + x1) / 2.0 + nx * 0.6 - MIDDLE, 0.0, (z0 + z1) / 2.0 + nz * 0.6 - SnowSlope.TOP);
            double u0 = x0 + z0, u1 = x1 + z1;
            corner(x0, 0.0, z0, u0, 0.0, nx, 0.0F, nz, LOW, light);
            corner(x1, 0.0, z1, u1, 0.0, nx, 0.0F, nz, LOW, light);
            corner(x1, high1, z1, u1, -high1, nx, 0.0F, nz, WALL, light);
            corner(x0, high0, z0, u0, -high0, nx, 0.0F, nz, WALL, light);
        }

        private void corner(double x, double high, double z, double u, double v, float nx, float ny, float nz, int colour, int light) {
            vertices.addVertex(at, (float) (x - MIDDLE), (float) high * grown, (float) (z - SnowSlope.TOP)).setColor(colour).setUv((float) u, (float) v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(at, nx, ny, nz);
        }
    }
}
