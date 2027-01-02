package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a squad's flag in the world: its pole, and its cloth in the wind, which is read from both sides. */
final class FlagCloth {
    private static final ResourceLocation WOOD = ResourceLocation.withDefaultNamespace("textures/block/stripped_oak_log.png"),
            DARK_WOOD = ResourceLocation.withDefaultNamespace("textures/block/stripped_dark_oak_log.png"), GOLD = ResourceLocation.withDefaultNamespace("textures/block/gold_block.png");
    /** How many waves there are along the cloth, and how far the cloth's end is blown about, in shares of its length. */
    private static final float WAVES = 1.25F, BLOWN = 0.085F, SAGS = 0.05F;
    /** How much of the light from above the cloth takes. */
    private static final float BRIGHT = 1.3F;
    /** How far the lower edge of one that hangs on a wall swings out, in shares of its height. */
    private static final float SWINGS = 0.07F;
    /** How large a dot of what is on top of the pole is, in shares of the pole. */
    private static final float TOP_DOT = 0.42F;

    private final PoseStack.Pose pose;
    private final MultiBufferSource buffers;
    private final int light, overlay;

    FlagCloth(PoseStack.Pose pose, MultiBufferSource buffers, int light, int overlay) {
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.overlay = overlay;
    }

    /** Where a dot of the cloth is, so far along it and so far down, each from 0 to 1. */
    private interface Bent {
        float z(float along, float down);
    }

    /**
     * A flag on its pole, whose foot is at 0, 0, 0: the cloth goes off to the right, seen from the front, which is towards +z.
     *
     * @param pole  how high the pole is
     * @param thick how thick it is
     * @param wide  how long the cloth is
     * @param time  in ticks; the cloth stands still if it does
     */
    void standing(@Nullable Squad squad, float pole, float thick, float wide, float time, boolean giant) {
        FlagStyle style = style(squad);
        float half = thick / 2.0F, knob = thick * 0.9F, high = wide * SquadFlag.HIGH / SquadFlag.WIDE, top = pole - knob - 0.03F * wide;
        box(giant ? DARK_WOOD : WOOD, -half, 0.0F, -half, half, pole - knob, half);
        top(style.top(), pole, thick, knob);
        float pace = Mth.TWO_PI / (28.0F + 8.0F * wide);
        cloth(squad, half, top, wide, high, giant ? 24 : 14, 1, SAGS, (along, down) -> along * BLOWN * wide * Mth.sin(WAVES * Mth.TWO_PI * along - time * pace + 0.5F * down));
    }

    /** One that hangs from a bar, whose middle is at 0, 0, 0, on a wall behind it. */
    void hanging(@Nullable Squad squad, float thick, float wide, float time, boolean giant) {
        float half = thick / 2.0F, high = wide * SquadFlag.HIGH / SquadFlag.WIDE, reach = wide / 2.0F + thick;
        box(giant ? DARK_WOOD : WOOD, -reach, -half, -half, reach, half, half);
        box(GOLD, -reach - thick, -thick, -thick * 0.8F, -reach, thick, thick * 0.8F);
        box(GOLD, reach, -thick, -thick * 0.8F, reach + thick, thick, thick * 0.8F);
        float pace = Mth.TWO_PI / (50.0F + 10.0F * wide);
        cloth(squad, -wide / 2.0F, 0.0F, wide, high, 8, 6, 0.0F, (along, down) -> half + down * SWINGS * high * (0.6F + 0.4F * Mth.sin(3.0F * along + 2.0F * down - time * pace)));
    }

    private static FlagStyle style(@Nullable Squad squad) {
        return squad == null ? FlagStyle.PLAIN : squad.style();
    }

    /** What is on top of the pole: a ball, or a figure of gold dots over its end. */
    private void top(FlagStyle.Top top, float pole, float thick, float knob) {
        String[] rows = top.rows();
        if (rows.length == 0) {
            box(GOLD, -knob, pole - 2.0F * knob, -knob, knob, pole, knob);
            return;
        }
        box(GOLD, -knob * 0.8F, pole - 1.6F * knob, -knob * 0.8F, knob * 0.8F, pole - knob, knob * 0.8F);
        float dot = thick * TOP_DOT, deep = dot * 0.75F, foot = pole - knob;
        for (int row = 0; row < rows.length; row++) {
            float y = foot + (rows.length - 1 - row) * dot, left = -rows[row].length() * dot / 2.0F;
            for (int from = rows[row].indexOf('#'); from >= 0; ) {
                int to = from;
                while (to < rows[row].length() && rows[row].charAt(to) == '#') {
                    to++;
                }
                box(GOLD, left + from * dot, y, -deep, left + to * dot, y + dot, deep);
                from = rows[row].indexOf('#', to);
            }
        }
    }

    /** The cloth, its upper left corner here, in so many pieces along and down. White where there is no squad. */
    private void cloth(@Nullable Squad squad, float left, float top, float wide, float high, int columns, int rows, float sags, Bent bent) {
        SquadFlag flag = squad == null ? SquadFlag.PLAIN : squad.look().flag();
        FlagStyle style = style(squad);
        int lit = style.glows() ? LightTexture.FULL_BRIGHT : light;
        boolean framed = FlagTextures.isFramed(style);
        if (framed) {
            // The dots round it are more cloth.
            float dot = wide / SquadFlag.WIDE;
            left -= dot * FlagTextures.EDGE;
            top += dot * FlagTextures.EDGE;
            wide += 2.0F * dot * FlagTextures.EDGE;
            high += 2.0F * dot * FlagTextures.EDGE;
        }
        // Seen from in front, and from behind, where the picture is turned round so that it reads as well.
        for (boolean front : new boolean[] {true, false}) {
            VertexConsumer to = buffers.getBuffer(RenderType.entityCutout(framed ? FlagTextures.of(flag, style, !front) : FlagTextures.of(flag)));
            for (int column = 0; column < columns; column++) {
                for (int row = 0; row < rows; row++) {
                    float u0 = column / (float) columns, u1 = (column + 1) / (float) columns, v0 = row / (float) rows, v1 = (row + 1) / (float) rows;
                    corner(to, left, top, wide, high, sags, bent, front ? u0 : u1, v1, front, lit);
                    corner(to, left, top, wide, high, sags, bent, front ? u1 : u0, v1, front, lit);
                    corner(to, left, top, wide, high, sags, bent, front ? u1 : u0, v0, front, lit);
                    corner(to, left, top, wide, high, sags, bent, front ? u0 : u1, v0, front, lit);
                }
            }
        }
    }

    private void corner(VertexConsumer to, float left, float top, float wide, float high, float sags, Bent bent, float u, float v, boolean front, int lit) {
        float step = 0.02F, slopeX = (bent.z(u + step, v) - bent.z(u - step, v)) / (2.0F * step * wide), slopeY = -(bent.z(u, v + step) - bent.z(u, v - step)) / (2.0F * step * high);
        // Cloth lets light through: it is lit as if it lay half towards the sky, whichever way it hangs.
        float way = front ? 1.0F : -1.0F, up = BRIGHT - slopeY * way, size = Mth.invSqrt(1.0F + slopeX * slopeX + up * up);
        to.addVertex(pose, left + u * wide, top - v * high - sags * u * u * wide, bent.z(u, v)).setColor(-1).setUv(front ? u : 1.0F - u, v).setOverlay(overlay).setLight(lit)
                .setNormal(pose, -slopeX * way * size, up * size, way * size);
    }

    /** A box of one stuff, whose picture goes on and on along it. */
    private void box(ResourceLocation stuff, float x0, float y0, float z0, float x1, float y1, float z1) {
        VertexConsumer to = buffers.getBuffer(RenderType.entitySolid(stuff));
        float x = x1 - x0, y = y1 - y0, z = z1 - z0;
        face(to, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x, y, 0.0F, 0.0F, 1.0F);
        face(to, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, x, y, 0.0F, 0.0F, -1.0F);
        face(to, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, z, y, 1.0F, 0.0F, 0.0F);
        face(to, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, z, y, -1.0F, 0.0F, 0.0F);
        face(to, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, x, z, 0.0F, 1.0F, 0.0F);
        face(to, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, x, z, 0.0F, -1.0F, 0.0F);
    }

    private void face(VertexConsumer to, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u, float v, float nx, float ny, float nz) {
        dot(to, ax, ay, az, 0.0F, v, nx, ny, nz);
        dot(to, bx, by, bz, u, v, nx, ny, nz);
        dot(to, cx, cy, cz, u, 0.0F, nx, ny, nz);
        dot(to, dx, dy, dz, 0.0F, 0.0F, nx, ny, nz);
    }

    private void dot(VertexConsumer to, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        to.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
