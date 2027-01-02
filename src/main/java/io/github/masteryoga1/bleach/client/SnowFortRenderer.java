package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.SnowFort;
import io.github.masteryoga1.bleach.snow.SnowPitch;
import io.github.masteryoga1.bleach.snow.SnowSide;
import io.github.masteryoga1.bleach.snow.SnowSides;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The forts and walls of a snowball fight ({@link SnowFort}), out of big blocks of snow, each fort with its flags; and who may still join reads over each that a click is enough. */
public final class SnowFortRenderer extends EntityRenderer<SnowFort> {
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("textures/block/snow.png");
    private static final int TOP = 0xFFFCFEFF, SIDE = 0xFFFFFFFF, END = 0xFFF0F6FF, LOW = 0xFFD3E2F2;
    /** How long a block of snow is of which a wall is built, and how much is between two. */
    private static final double BLOCK = 0.75, GAP = 0.02;
    /** From how near the words are read. */
    private static final double READS = 20.0;

    public SnowFortRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(SnowFort fort) {
        return SNOW;
    }

    @Override
    public void render(SnowFort fort, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float grown = fort.grown(partialTick);
        if (grown <= 0.0F) {
            return;
        }
        pose.pushPose();
        pose.translate(-SnowPitch.X, -SnowPitch.GRASS, -SnowPitch.Z);
        VertexConsumer snow = buffer.getBuffer(RenderType.entityCutoutNoCull(SNOW));
        for (AABB wall : SnowPitch.WALLS) {
            wall(fort, pose.last(), snow, wall, grown);
        }
        pose.popPose();
        float time = fort.tickCount + partialTick;
        for (SnowSide side : SnowSide.values()) {
            double way = side.north() ? -1.0 : 1.0;
            for (int end = -1; end <= 1; end += 2) {
                SnowHillRenderer.flag(fort, pose, buffer, end * 2.6, 0.0, way * 7.45, 2.5F, 0.8F, side.colour(), grown, time + end * 7.0F + (float) way * 3.0F);
            }
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (grown >= 1.0F && !SnowSides.begun() && minecraft.player != null && !minecraft.options.hideGui) {
            SnowSide mine = SnowSides.of(minecraft.player);
            for (SnowSide side : SnowSide.values()) {
                Vec3 at = new Vec3(0.0, 2.1, side.north() ? -6.5 : 6.5);
                if (side != mine && fort.position().add(at).closerThan(minecraft.player.position(), READS)) {
                    words(pose, buffer, Component.translatable("message.bleach.snow_battle.click", side.title()), at);
                }
            }
        }
        super.render(fort, entityYaw, partialTick, pose, buffer, packedLight);
    }

    private void words(PoseStack pose, MultiBufferSource buffer, Component words, Vec3 at) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(0.03F, -0.03F, 0.03F);
        Font font = getFont();
        float x = -font.width(words) / 2.0F;
        // As over a head: the board first, then the words alone, or it lies over them.
        font.drawInBatch(words, x, 0.0F, 0x21FFFFFF, false, pose.last().pose(), buffer, Font.DisplayMode.SEE_THROUGH, 0xA0102038, LightTexture.FULL_BRIGHT);
        font.drawInBatch(words, x, 0.0F, -1, false, pose.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** One wall, in two rows of blocks, the upper of which begins half a block further on, and with every other of a third row on top. */
    private static void wall(SnowFort fort, PoseStack.Pose at, VertexConsumer snow, AABB wall, float grown) {
        boolean along = wall.getXsize() > wall.getZsize();
        double from = along ? wall.minX : wall.minZ, to = along ? wall.maxX : wall.maxZ, row = SnowPitch.HIGH / 2.0;
        int many = Math.max(1, (int) Math.round((to - from) / BLOCK));
        double step = (to - from) / many;
        int light = SnowHillRenderer.light(fort, wall.getCenter().x - SnowPitch.X, 1.0, wall.getCenter().z - SnowPitch.Z);
        for (int high = 0; high < 2; high++) {
            for (int block = 0; block <= many; block++) {
                double begin = Math.max(from, from + (block - 0.5 * high) * step), end = Math.min(to, from + (block + 1 - 0.5 * high) * step);
                if (end - begin > 0.05) {
                    double low = high * row, off = 0.015 * ((block * 7 + high * 3) % 3);
                    block(at, snow, wall, along, begin + GAP, end - GAP, off, low, low + row - GAP, grown, light);
                }
            }
        }
        for (int block = 0; block < many; block += 2) {
            block(at, snow, wall, along, from + block * step + 0.06, from + (block + 1) * step - 0.06, 0.08, SnowPitch.HIGH - GAP, SnowPitch.HIGH + 0.12, grown, light);
        }
    }

    private static void block(PoseStack.Pose at, VertexConsumer snow, AABB wall, boolean along, double from, double to, double off, double low, double high, float grown, int light) {
        float x0 = (float) (along ? from : wall.minX + off), x1 = (float) (along ? to : wall.maxX - off), z0 = (float) (along ? wall.minZ + off : from), z1 = (float) (along ? wall.maxZ - off : to);
        float y0 = (float) (SnowPitch.GRASS + low * grown), y1 = (float) (SnowPitch.GRASS + high * grown);
        int foot = low <= 0.0 ? LOW : END;
        side(at, snow, x0, z1, x1, z1, y0, y1, 0, 1, SIDE, foot, light);
        side(at, snow, x1, z0, x0, z0, y0, y1, 0, -1, SIDE, foot, light);
        side(at, snow, x1, z1, x1, z0, y0, y1, 1, 0, END, foot, light);
        side(at, snow, x0, z0, x0, z1, y0, y1, -1, 0, END, foot, light);
        corner(at, snow, x0, y1, z1, x0, z1, 0, 1, 0, TOP, light);
        corner(at, snow, x1, y1, z1, x1, z1, 0, 1, 0, TOP, light);
        corner(at, snow, x1, y1, z0, x1, z0, 0, 1, 0, TOP, light);
        corner(at, snow, x0, y1, z0, x0, z0, 0, 1, 0, TOP, light);
    }

    private static void side(PoseStack.Pose at, VertexConsumer snow, float ax, float az, float bx, float bz, float y0, float y1, int nx, int nz, int colour, int foot, int light) {
        float a = ax + az, b = bx + bz;
        corner(at, snow, ax, y0, az, a, -y0, nx, 0, nz, foot, light);
        corner(at, snow, bx, y0, bz, b, -y0, nx, 0, nz, foot, light);
        corner(at, snow, bx, y1, bz, b, -y1, nx, 0, nz, colour, light);
        corner(at, snow, ax, y1, az, a, -y1, nx, 0, nz, colour, light);
    }

    private static void corner(PoseStack.Pose at, VertexConsumer snow, float x, float y, float z, float u, float v, int nx, int ny, int nz, int colour, int light) {
        snow.addVertex(at, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, nx, ny, nz);
    }
}
