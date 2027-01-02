package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.camera.PictureFrame;
import io.github.masteryoga1.bleach.camera.Print;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Draws a printed picture in its frame, in a hand, in a bag or on a wall: its middle where the pen is, looking along z, {@link #DEPTH} thick with its back at 0. */
final class FramedPicture {
    static final float DEPTH = 0.0625F;
    /** How far back the picture lies in its frame, and how long a strip of a frame is before it begins again, in breadths of the frame. */
    private static final float SUNK = 0.7F, STRIP = 1.0F;
    private static final ResourceLocation WAITS = texture("waits"), LOST = texture("lost");

    private FramedPicture() {
    }

    private static ResourceLocation texture(String name) {
        return BleachMod.id("textures/entity/picture/" + name + ".png");
    }

    static ResourceLocation frame(PictureFrame frame) {
        return texture(frame.getSerializedName());
    }

    /** What to draw with, and the light at the four corners of what is drawn: left below, right below, right above and left above. */
    private record Pen(VertexConsumer out, PoseStack.Pose pose, int[] light, int overlay) {
        void point(float x, float y, float z, float u, float v, int corner, float nx, float ny, float nz) {
            out.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light[corner]).setNormal(pose, nx, ny, nz);
        }
    }

    /**
     * Draws it.
     *
     * @param wide   how wide it is with its frame
     * @param high   how high it is with its frame
     * @param border how broad the frame is
     * @param light  the light at its corners: left below, right below, right above and left above, as one looks at it
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, Print print, float wide, float high, float border, int[] light, int overlay) {
        // White paper has but a narrow edge.
        border *= print.frame() == PictureFrame.PAPER ? 0.6F : 1.0F;
        float right = wide / 2.0F, top = high / 2.0F, inRight = right - border, inTop = top - border, sunk = DEPTH * SUNK;
        float[][] outer = {{-right, -top}, {right, -top}, {right, top}, {-right, top}}, inner = {{-inRight, -inTop}, {inRight, -inTop}, {inRight, inTop}, {-inRight, inTop}};
        Pen pen = new Pen(buffers.getBuffer(RenderType.entitySolid(frame(print.frame()))), pose.last(), light, overlay);
        for (int side = 0; side < 4; side++) {
            int next = (side + 1) % 4;
            // Below, right, above, left: its outer edge lies at the top of the strip, its inner at the foot.
            float length = side % 2 == 0 ? wide : high, end = length / (border * STRIP), corner = 1.0F / STRIP;
            pen.point(outer[side][0], outer[side][1], DEPTH, 0.0F, 0.0F, side, 0.0F, 0.0F, 1.0F);
            pen.point(outer[next][0], outer[next][1], DEPTH, end, 0.0F, next, 0.0F, 0.0F, 1.0F);
            pen.point(inner[next][0], inner[next][1], sunk, end - corner, 1.0F, next, 0.0F, 0.0F, 1.0F);
            pen.point(inner[side][0], inner[side][1], sunk, corner, 1.0F, side, 0.0F, 0.0F, 1.0F);
            float nx = side == 1 ? 1.0F : side == 3 ? -1.0F : 0.0F, ny = side == 0 ? -1.0F : side == 2 ? 1.0F : 0.0F;
            pen.point(outer[side][0], outer[side][1], 0.0F, 0.0F, 0.3F, side, nx, ny, 0.0F);
            pen.point(outer[next][0], outer[next][1], 0.0F, end, 0.3F, next, nx, ny, 0.0F);
            pen.point(outer[next][0], outer[next][1], DEPTH, end, 0.1F, next, nx, ny, 0.0F);
            pen.point(outer[side][0], outer[side][1], DEPTH, 0.0F, 0.1F, side, nx, ny, 0.0F);
        }
        for (int corner : new int[] {1, 0, 3, 2}) {
            pen.point(outer[corner][0], outer[corner][1], 0.0F, outer[corner][0] / border, 0.4F + 0.2F * (corner / 2), corner, 0.0F, 0.0F, -1.0F);
        }
        picture(pose, buffers, print.photo(), inner, sunk, light, overlay);
    }

    /** What it shows, cut a little where the frame leaves it another shape, or a sheet with nothing on it. */
    private static void picture(PoseStack pose, MultiBufferSource buffers, Photo photo, float[][] inner, float z, int[] light, int overlay) {
        ResourceLocation look = PictureBook.look(photo.id());
        float shape = inner[2][0] / inner[2][1], own = look == null ? shape : Picture.width(photo.tall()) / (float) Picture.height(photo.tall());
        float cutU = shape < own ? (1.0F - shape / own) / 2.0F : 0.0F, cutV = shape > own ? (1.0F - own / shape) / 2.0F : 0.0F;
        Pen pen = new Pen(buffers.getBuffer(RenderType.entitySolid(look != null ? look : PictureBook.isLost(photo.id()) ? LOST : WAITS)), pose.last(), light, overlay);
        for (int corner = 0; corner < 4; corner++) {
            pen.point(inner[corner][0], inner[corner][1], z, corner == 0 || corner == 3 ? cutU : 1.0F - cutU, corner < 2 ? 1.0F - cutV : cutV, corner, 0.0F, 0.0F, 1.0F);
        }
    }
}
