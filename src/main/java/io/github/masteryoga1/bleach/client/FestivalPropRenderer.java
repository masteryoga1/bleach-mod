package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.festival.FestivalThing;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The festival's things, put together of boxes out of one sheet of patches ({@code textures/entity/festival.png}): each in its own
 * terms, x to its left and z the way it looks, turned to where it faces. Lanterns shine by themselves and sway a little.
 */
public final class FestivalPropRenderer extends EntityRenderer<FestivalProp> {
    static final ResourceLocation SHEET = BleachMod.id("textures/entity/festival.png");
    private static final float SIDE = 128.0F;
    static final int WHITE = 0xFFFFFFFF, CREAM = 0xFFFFF4DC;
    /** How high a string of lanterns hangs at its poles, how far it sags, and how many lanterns are on it. */
    private static final float HIGH = 3.9F, SAG = 0.55F;
    private static final int LANTERNS = 5, PIECES = 12;
    /** The lanterns on the river, how far they are strung out, and how fast they go, in blocks a tick. */
    private static final int FLOATING = 18;
    private static final float REACH = 62.0F, FLOW = 0.012F;

    /** The patches of the sheet, sixteen pixels a side, in their order, and the boards after them, each two wide. */
    enum Patch {
        PLAIN, WOOD, DARK, PLANK, ROPE, LANTERN, PALE, CAP, DRUM, SKIN, GLOW, IRON;

        private int left() {
            return ordinal() % 8 * 16;
        }

        private int top() {
            return ordinal() / 8 * 16;
        }
    }

    public FestivalPropRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(FestivalProp prop) {
        return SHEET;
    }

    @Override
    public void render(FestivalProp prop, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-prop.getYRot()));
        // A stall is lit by the lanterns on it.
        int light = prop.thing().stall() ? LightTexture.pack(Math.max(LightTexture.block(packedLight), 12), LightTexture.sky(packedLight)) : packedLight;
        Pen pen = new Pen(buffer.getBuffer(RenderType.entityCutoutNoCull(SHEET)), poseStack, light, true);
        float time = prop.level().getGameTime() % 72000L + partialTick;
        switch (prop.thing()) {
            case FOOD -> {
                stall(pen, time, 0xFFE8504A, 0, true);
                snacks(pen);
            }
            case FIREWORKS -> {
                stall(pen, time, 0xFF3C62C8, 1, true);
                shells(pen);
            }
            case DRUM -> drum(pen, prop.sinceBeaten(partialTick));
            case GATE -> gate(pen, time);
            case LANTERNS -> string(pen, time, (float) FestivalThing.LANTERNS.length(), false);
            case LANTERNS_OVER -> string(pen, time, (float) FestivalThing.LANTERNS_OVER.length(), true);
            case RIVER -> river(pen, time);
            case GOLDFISH -> {
                stall(pen, time, 0xFF2C9CB4, 3, false);
                FestivalGameDrawing.goldfish(pen, prop, partialTick);
                // The water goes over all that is in it, so it is drawn last.
                FestivalGameDrawing.water(new Pen(buffer.getBuffer(RenderType.entityTranslucent(SHEET)), poseStack, light), time);
            }
            case BOP -> {
                stall(pen, time, 0xFF8048B8, 4, false);
                FestivalGameDrawing.bop(pen, prop, partialTick);
            }
            case CORKS -> {
                stall(pen, time, 0xFF38904C, 5, true);
                FestivalGameDrawing.corks(pen, prop, partialTick);
            }
            case PRIZES -> {
                stall(pen, time, 0xFFE89028, 6, true);
                FestivalGameDrawing.prizes(pen);
            }
        }
        poseStack.popPose();
        super.render(prop, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    // ---- A stall ----

    /** Posts, a counter unless a game stands in its place, a striped roof, a back wall, the board with its picture and two lanterns: all that every stall has. */
    private static void stall(Pen pen, float time, int colour, int board, boolean counter) {
        float side = 2.4F, back = -1.05F, front = 1.35F;
        for (float x : new float[] {-side, side - 0.14F}) {
            pen.box(x, 0.0F, front - 0.14F, x + 0.14F, 2.75F, front, Patch.WOOD, WHITE);
            pen.box(x, 0.0F, back, x + 0.14F, 2.95F, back + 0.14F, Patch.WOOD, WHITE);
            pen.box(x + 0.03F, 0.0F, back + 0.14F, x + 0.11F, 0.95F, front - 0.14F, Patch.PLANK, WHITE);
        }
        pen.box(-side + 0.14F, 0.0F, back + 0.02F, side - 0.14F, 2.9F, back + 0.08F, Patch.PLAIN, shade(colour, 0.8F));
        // The counter, and its cloth in stripes.
        if (counter) {
            pen.box(-side, 0.0F, 0.95F, side, 0.94F, front - 0.15F, Patch.PLANK, WHITE);
            pen.box(-side - 0.08F, 0.94F, 0.8F, side + 0.08F, 1.02F, front + 0.15F, Patch.WOOD, WHITE);
        }
        float cloths = board == 3 ? 0.72F : 0.94F;
        int strips = 12;
        float wide = side * 2.0F / strips;
        for (int i = 0; i < strips; i++) {
            int cloth = i % 2 == 0 ? colour : CREAM;
            float x = -side + i * wide;
            pen.box(x, cloths - 0.62F, front + 0.02F, x + wide, cloths, front + 0.06F, Patch.PLAIN, cloth);
            // The roof comes down to the front, and its edge hangs over it in tongues.
            pen.push();
            pen.move(x, 3.02F, back - 0.15F);
            pen.turnX(7.5F);
            pen.box(-0.01F * (i % 2), 0.0F, 0.0F, wide, 0.06F, 3.15F, Patch.PLAIN, cloth);
            pen.pop();
            float low = 2.28F + (i % 2 == 0 ? 0.0F : 0.07F);
            pen.box(x, low, front + 0.48F, x + wide, 2.63F, front + 0.52F, Patch.PLAIN, cloth);
        }
        // A short curtain over the keeper's head, in four pieces.
        for (int i = 0; i < 4; i++) {
            float x = -side + 0.14F + i * 1.15F;
            pen.box(x + 0.04F, 2.1F, front - 0.1F, x + 1.11F, 2.7F, front - 0.07F, Patch.PLAIN, shade(colour, 0.9F));
        }
        pen.box(-side, 2.62F, front - 0.15F, side, 2.74F, front + 0.02F, Patch.WOOD, WHITE);
        pen.board(board, 0.0F, 2.72F, front + 0.56F, 2.2F, 1.1F);
        pen.box(-1.0F, 2.6F, front + 0.44F, -0.9F, 3.7F, front + 0.52F, Patch.WOOD, WHITE);
        pen.box(0.9F, 2.6F, front + 0.44F, 1.0F, 3.7F, front + 0.52F, Patch.WOOD, WHITE);
        for (float x : new float[] {-1.9F, 1.9F}) {
            lantern(pen, x, 2.3F, front + 0.72F, time, x, Patch.LANTERN, 1.0F);
        }
    }

    static int shade(int colour, float by) {
        return 0xFF000000 | (int) ((colour >> 16 & 255) * by) << 16 | (int) ((colour >> 8 & 255) * by) << 8 | (int) ((colour & 255) * by);
    }

    /** One that hangs from here, and sways as the wind has it. */
    static void lantern(Pen pen, float x, float y, float z, float time, float seed, Patch paper, float size) {
        pen.push();
        pen.move(x, y, z);
        pen.scale(size);
        pen.turnZ(4.0F * Mth.sin(time * 0.06F + seed * 1.7F));
        pen.turnX(3.0F * Mth.sin(time * 0.047F + seed * 2.3F));
        pen.box(-0.02F, -0.12F, -0.02F, 0.02F, 0.02F, 0.02F, Patch.ROPE, WHITE);
        pen.box(-0.12F, -0.18F, -0.12F, 0.12F, -0.1F, 0.12F, Patch.CAP, WHITE);
        pen.lit(-0.19F, -0.64F, -0.19F, 0.19F, -0.16F, 0.19F, paper);
        pen.lit(-0.235F, -0.57F, -0.235F, 0.235F, -0.23F, 0.235F, paper);
        pen.box(-0.12F, -0.71F, -0.12F, 0.12F, -0.63F, 0.12F, Patch.CAP, WHITE);
        pen.box(-0.02F, -0.86F, -0.02F, 0.02F, -0.71F, 0.02F, Patch.PLAIN, 0xFFFFD060);
        pen.pop();
    }

    /** What is on the counter of the one that sells snacks: candy apples in a stand, clouds of sugar, and the iron with its takoyaki. */
    private static void snacks(Pen pen) {
        float top = 1.02F;
        pen.box(-2.1F, top, 1.02F, -1.0F, top + 0.16F, 1.36F, Patch.PLANK, WHITE);
        for (int i = 0; i < 8; i++) {
            float x = -1.97F + i % 4 * 0.28F, z = 1.1F + i / 4 * 0.17F, y = top + 0.16F;
            pen.box(x - 0.015F, y, z - 0.015F, x + 0.015F, y + 0.16F, z + 0.015F, Patch.WOOD, WHITE);
            pen.box(x - 0.085F, y + 0.12F, z - 0.085F, x + 0.085F, y + 0.29F, z + 0.085F, Patch.PLAIN, 0xFFE02838);
            pen.box(x - 0.06F, y + 0.1F, z - 0.06F, x + 0.06F, y + 0.31F, z + 0.06F, Patch.PLAIN, 0xFFF04858);
        }
        for (int i = 0; i < 3; i++) {
            float x = -0.55F + i * 0.45F, y = top + 0.22F;
            int colour = i == 1 ? 0xFFBCE4FF : 0xFFFFB0D0;
            pen.box(x - 0.02F, top, 1.18F, x + 0.02F, y + 0.1F, 1.22F, Patch.ROPE, CREAM);
            pen.box(x - 0.17F, y, 1.03F, x + 0.17F, y + 0.32F, 1.37F, Patch.PLAIN, colour);
            pen.box(x - 0.13F, y - 0.06F, 1.07F, x + 0.13F, y + 0.42F, 1.33F, Patch.PLAIN, colour);
            pen.box(x - 0.2F, y + 0.06F, 1.07F, x + 0.2F, y + 0.25F, 1.33F, Patch.PLAIN, colour);
        }
        pen.box(0.95F, top, 0.95F, 2.15F, top + 0.1F, 1.42F, Patch.IRON, WHITE);
        for (int i = 0; i < 15; i++) {
            float x = 1.07F + i % 5 * 0.235F, z = 1.03F + i / 5 * 0.145F;
            pen.box(x - 0.06F, top + 0.08F, z - 0.055F, x + 0.06F, top + 0.18F, z + 0.055F, Patch.PLAIN, i % 4 == 0 ? 0xFFF0D090 : 0xFFC87832);
        }
    }

    /** What is on the other's: rockets in the colours they burst in, tubes and bundles of sparklers. */
    private static void shells(Pen pen) {
        float top = 1.02F;
        Firework[] kinds = Firework.values();
        for (int i = 0; i < 12; i++) {
            float x = -2.0F + i % 6 * 0.36F, z = 1.06F + i / 6 * 0.24F, y = top;
            int colour = 0xFF000000 | kinds[i].colour(), second = 0xFF000000 | kinds[i].second();
            pen.box(x - 0.1F, y, z - 0.1F, x + 0.1F, y + 0.2F, z + 0.1F, Patch.PLAIN, colour);
            pen.box(x - 0.115F, y + 0.07F, z - 0.115F, x + 0.115F, y + 0.13F, z + 0.115F, Patch.PLAIN, second);
            pen.box(x - 0.015F, y + 0.2F, z - 0.015F, x + 0.015F, y + 0.29F, z + 0.015F, Patch.ROPE, WHITE);
        }
        for (int i = 0; i < 3; i++) {
            float x = 0.55F + i * 0.42F;
            pen.box(x - 0.13F, top, 1.07F, x + 0.13F, top + 0.42F, 1.33F, Patch.DRUM, WHITE);
            pen.box(x - 0.09F, top + 0.42F, 1.11F, x + 0.09F, top + 0.43F, 1.29F, Patch.CAP, WHITE);
        }
        for (int i = 0; i < 9; i++) {
            float x = 1.85F + i % 3 * 0.09F, z = 1.08F + i / 3 * 0.09F;
            pen.box(x - 0.012F, top, z - 0.012F, x + 0.012F, top + 0.34F, z + 0.012F, Patch.IRON, 0xFFC8CCD8);
        }
        pen.box(1.8F, top + 0.02F, 1.03F, 2.08F, top + 0.12F, 1.31F, Patch.PLAIN, 0xFFE8504A);
    }

    // ---- The drum, the gate, the strings and the river ----

    /** A great barrel on its stand, its skin to the front, that jumps as it is beaten. */
    private static void drum(Pen pen, float since) {
        float hit = since < 8.0F ? Mth.sin(since * 2.4F) * (1.0F - since / 8.0F) * 0.04F : 0.0F;
        for (float x : new float[] {-0.75F, 0.61F}) {
            pen.box(x, 0.0F, -0.6F, x + 0.14F, 0.12F, 0.6F, Patch.DARK, WHITE);
            pen.box(x, 0.12F, -0.45F, x + 0.14F, 0.95F, -0.29F, Patch.WOOD, WHITE);
            pen.box(x, 0.12F, 0.29F, x + 0.14F, 0.95F, 0.45F, Patch.WOOD, WHITE);
        }
        pen.box(-0.75F, 0.45F, -0.43F, 0.75F, 0.57F, -0.31F, Patch.WOOD, WHITE);
        pen.box(-0.75F, 0.45F, 0.31F, 0.75F, 0.57F, 0.43F, Patch.WOOD, WHITE);
        pen.push();
        pen.move(0.0F, 1.45F, 0.0F);
        pen.scale(1.0F + hit);
        // Eight staves about its axis, and both its skins, each a square and two that lean.
        float round = 0.8F, half = round * Mth.sin(Mth.PI / 8.0F), out = round * Mth.cos(Mth.PI / 8.0F);
        for (int i = 0; i < 8; i++) {
            pen.push();
            pen.turnZ(45.0F * i);
            pen.box(-half, out - 0.08F, -0.62F, half, out, 0.62F, Patch.DRUM, WHITE);
            pen.box(-half * 1.03F, out - 0.06F, 0.5F, half * 1.03F, out + 0.03F, 0.64F, Patch.ROPE, WHITE);
            pen.box(-half * 1.03F, out - 0.06F, -0.64F, half * 1.03F, out + 0.03F, -0.5F, Patch.ROPE, WHITE);
            pen.pop();
        }
        pen.skin(round, 0.63F + hit);
        pen.skin(round, -0.63F - hit);
        pen.pop();
    }

    /** Two posts with a beam, its board and four lanterns, at the head of the steps. */
    private static void gate(Pen pen, float time) {
        for (float x : new float[] {-2.4F, 2.1F}) {
            pen.box(x, 0.0F, -0.15F, x + 0.3F, 4.1F, 0.15F, Patch.PLAIN, 0xFFC8322C);
            pen.box(x - 0.06F, 0.0F, -0.21F, x + 0.36F, 0.35F, 0.21F, Patch.DARK, WHITE);
        }
        pen.box(-2.9F, 4.05F, -0.2F, 2.9F, 4.32F, 0.2F, Patch.PLAIN, 0xFFC8322C);
        pen.box(-3.05F, 4.32F, -0.25F, 3.05F, 4.44F, 0.25F, Patch.DARK, WHITE);
        pen.box(-2.1F, 3.4F, -0.08F, 2.1F, 3.56F, 0.08F, Patch.PLAIN, 0xFFC8322C);
        pen.board(2, 0.0F, 3.3F, 0.24F, 2.0F, 1.0F);
        pen.push();
        pen.turnY(180.0F);
        pen.board(2, 0.0F, 3.3F, 0.24F, 2.0F, 1.0F);
        pen.pop();
        for (int i = 0; i < 4; i++) {
            lantern(pen, (i < 2 ? -1.75F : 1.0F) + i % 2 * 0.75F, 3.4F, 0.0F, time, i, i % 2 == 0 ? Patch.LANTERN : Patch.PALE, 1.15F);
        }
    }

    /** A string of lanterns along local z, from a pole to where the next one stands, or from one of those strings to a pole of its own. */
    private static void string(Pen pen, float time, float length, boolean over) {
        pole(pen, over ? length : 0.0F);
        float before = HIGH;
        for (int i = 1; i <= PIECES; i++) {
            float at = i / (float) PIECES, high = hang(at), from = (i - 1) / (float) PIECES * length, step = length / PIECES;
            pen.push();
            pen.move(0.0F, before, from);
            pen.turnX((float) -Math.toDegrees(Math.atan2(high - before, step)));
            pen.box(-0.015F, -0.015F, 0.0F, 0.015F, 0.015F, Mth.sqrt(step * step + (high - before) * (high - before)), Patch.CAP, WHITE);
            pen.pop();
            before = high;
        }
        for (int i = 0; i < LANTERNS; i++) {
            float at = (i + 0.5F) / LANTERNS;
            lantern(pen, 0.0F, hang(at), at * length, time, i * 1.3F + length, i % 2 == 0 ? Patch.LANTERN : Patch.PALE, 1.0F);
        }
    }

    private static float hang(float at) {
        return HIGH - 4.0F * SAG * at * (1.0F - at);
    }

    private static void pole(Pen pen, float z) {
        pen.box(-0.07F, 0.0F, z - 0.07F, 0.07F, HIGH + 0.15F, z + 0.07F, Patch.PLAIN, 0xFF88A850);
        for (float y : new float[] {0.9F, 1.9F, 2.9F}) {
            pen.box(-0.085F, y, z - 0.085F, 0.085F, y + 0.06F, z + 0.085F, Patch.PLAIN, 0xFF6C8840);
        }
    }

    /** Small lamps of paper on boards, that float down the river one behind another, and come again at its head. */
    private static void river(Pen pen, float time) {
        for (int i = 0; i < FLOATING; i++) {
            float z = (i * REACH / FLOATING + time * FLOW * (1.0F + 0.2F * Mth.sin(i * 2.1F))) % REACH - REACH * 0.5F;
            // They grow out of nothing at one end, and are gone at the other.
            float there = Mth.clamp((REACH * 0.5F - Math.abs(z)) / 2.0F, 0.0F, 1.0F);
            pen.push();
            pen.move(2.3F * Mth.sin(i * 2.7F + time * 0.004F), 0.02F * Mth.sin(time * 0.07F + i), z);
            pen.scale(there);
            pen.turnY(40.0F * Mth.sin(time * 0.01F + i * 1.9F));
            pen.box(-0.25F, -0.04F, -0.25F, 0.25F, 0.04F, 0.25F, Patch.DARK, WHITE);
            pen.lit(-0.17F, 0.04F, -0.17F, 0.17F, 0.44F, 0.17F, i % 4 == 0 ? Patch.LANTERN : Patch.GLOW);
            pen.pop();
        }
    }

    /**
     * Puts boxes down where its pose is, a pixel of a patch for a sixteenth of a block, over and over where a box is longer than a patch.
     * One that is {@code seen} by an eye at the pose's own zero, as all in the world is, leaves out the sides that are turned away from it:
     * they lie behind the others, as no patch lets anything through.
     */
    record Pen(VertexConsumer out, PoseStack pose, int light, boolean seen) {
        /** How far from the pose's zero the eye may be, in blocks: a walker's bobs a little. */
        private static final float BOBS = 0.2F;

        Pen(VertexConsumer out, PoseStack pose, int light) {
            this(out, pose, light, false);
        }

        void push() {
            pose.pushPose();
        }

        void pop() {
            pose.popPose();
        }

        void move(float x, float y, float z) {
            pose.translate(x, y, z);
        }

        void scale(float by) {
            pose.scale(by, by, by);
        }

        void turnX(float by) {
            pose.mulPose(Axis.XP.rotationDegrees(by));
        }

        void turnY(float by) {
            pose.mulPose(Axis.YP.rotationDegrees(by));
        }

        void turnZ(float by) {
            pose.mulPose(Axis.ZP.rotationDegrees(by));
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, Patch patch, int colour) {
            box(x0, y0, z0, x1, y1, z1, patch, colour, light, false);
        }

        /** One that shines, with the whole patch on each of its sides. */
        void lit(float x0, float y0, float z0, float x1, float y1, float z1, Patch patch) {
            box(x0, y0, z0, x1, y1, z1, patch, WHITE, LightTexture.FULL_BRIGHT, true);
        }

        private void box(float x0, float y0, float z0, float x1, float y1, float z1, Patch patch, int colour, int light, boolean whole) {
            Vector3f eye = seen ? eye() : null;
            float bobs = seen ? BOBS / pose.last().pose().getScale(new Vector3f()).x : 0.0F;
            // From within a box all of it is seen.
            boolean all = eye == null || eye.x > x0 - bobs && eye.x < x1 + bobs && eye.y > y0 - bobs && eye.y < y1 + bobs && eye.z > z0 - bobs && eye.z < z1 + bobs;
            if (all || eye.z > z1 - bobs) {
                side(x0, y0, z1, x1 - x0, 0, 0, 0, y1 - y0, 0, 0, 0, 1, patch, colour, light, whole);
            }
            if (all || eye.z < z0 + bobs) {
                side(x1, y0, z0, x0 - x1, 0, 0, 0, y1 - y0, 0, 0, 0, -1, patch, colour, light, whole);
            }
            if (all || eye.x > x1 - bobs) {
                side(x1, y0, z1, 0, 0, z0 - z1, 0, y1 - y0, 0, 1, 0, 0, patch, colour, light, whole);
            }
            if (all || eye.x < x0 + bobs) {
                side(x0, y0, z0, 0, 0, z1 - z0, 0, y1 - y0, 0, -1, 0, 0, patch, colour, light, whole);
            }
            if (all || eye.y > y1 - bobs) {
                side(x0, y1, z1, x1 - x0, 0, 0, 0, 0, z0 - z1, 0, 1, 0, patch, colour, light, whole);
            }
            if (all || eye.y < y0 + bobs) {
                side(x0, y0, z0, x1 - x0, 0, 0, 0, 0, z1 - z0, 0, -1, 0, patch, colour, light, whole);
            }
        }

        /** Where the pose's zero is in its own terms, as it only turns, moves and grows alike every way. */
        private Vector3f eye() {
            Matrix4f to = pose.last().pose();
            float size = -(to.m00() * to.m00() + to.m01() * to.m01() + to.m02() * to.m02());
            return new Vector3f((to.m00() * to.m30() + to.m01() * to.m31() + to.m02() * to.m32()) / size, (to.m10() * to.m30() + to.m11() * to.m31() + to.m12() * to.m32()) / size,
                    (to.m20() * to.m30() + to.m21() * to.m31() + to.m22() * to.m32()) / size);
        }

        /** One side from its lower left corner, by the two ways it goes from there. */
        private void side(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int nx, int ny, int nz, Patch patch, int colour, int light, boolean whole) {
            float wide = Math.abs(ax + ay + az), high = Math.abs(bx + by + bz);
            int across = whole ? 1 : Math.max(1, Mth.ceil(wide - 1.0E-3F)), up = whole ? 1 : Math.max(1, Mth.ceil(high - 1.0E-3F));
            Matrix4f to = pose.last().pose();
            Vector3f way = pose.last().transformNormal(nx, ny, nz, new Vector3f());
            for (int i = 0; i < across; i++) {
                float a0 = i / (wide <= 1.0F || whole ? 1.0F : wide), a1 = across == 1 ? 1.0F : Math.min(1.0F, (i + 1) / wide), u = whole ? 16.0F : Math.max(0.5F, (a1 - a0) * wide * 16.0F);
                for (int j = 0; j < up; j++) {
                    float b0 = j / (high <= 1.0F || whole ? 1.0F : high), b1 = up == 1 ? 1.0F : Math.min(1.0F, (j + 1) / high), v = whole ? 16.0F : Math.max(0.5F, (b1 - b0) * high * 16.0F);
                    float u0 = patch.left() / SIDE, u1 = (patch.left() + u) / SIDE, v1 = (patch.top() + 16.0F) / SIDE, v0 = (patch.top() + 16.0F - v) / SIDE;
                    corner(to, x + ax * a0 + bx * b0, y + ay * a0 + by * b0, z + az * a0 + bz * b0, u0, v1, way, colour, light);
                    corner(to, x + ax * a1 + bx * b0, y + ay * a1 + by * b0, z + az * a1 + bz * b0, u1, v1, way, colour, light);
                    corner(to, x + ax * a1 + bx * b1, y + ay * a1 + by * b1, z + az * a1 + bz * b1, u1, v0, way, colour, light);
                    corner(to, x + ax * a0 + bx * b1, y + ay * a0 + by * b1, z + az * a0 + bz * b1, u0, v0, way, colour, light);
                }
            }
        }

        /** A board with the picture of this number, its foot's middle here, that is lit so that one sees from afar what it says. */
        void board(int which, float x, float y, float z, float wide, float high) {
            box(x - wide * 0.5F, y, z - 0.05F, x + wide * 0.5F, y + high, z - 0.005F, Patch.WOOD, WHITE);
            float u0 = which % 4 * 32 / SIDE, v0 = (32 + which / 4 * 16) / SIDE, u1 = u0 + 32 / SIDE, v1 = v0 + 16 / SIDE;
            int bright = LightTexture.pack(13, 15);
            Matrix4f to = pose.last().pose();
            Vector3f way = pose.last().transformNormal(0, 0, 1, new Vector3f());
            corner(to, x - wide * 0.5F, y, z, u0, v1, way, WHITE, bright);
            corner(to, x + wide * 0.5F, y, z, u1, v1, way, WHITE, bright);
            corner(to, x + wide * 0.5F, y + high, z, u1, v0, way, WHITE, bright);
            corner(to, x - wide * 0.5F, y + high, z, u0, v0, way, WHITE, bright);
        }

        /** A round skin of eight corners across local z, here. */
        void skin(float round, float z) {
            Matrix4f to = pose.last().pose();
            Vector3f way = pose.last().transformNormal(0, 0, z > 0.0F ? 1 : -1, new Vector3f());
            float left = Patch.SKIN.left() + 8.0F, top = Patch.SKIN.top() + 8.0F;
            for (int i = 0; i < 8; i += 2) {
                corner(to, 0.0F, 0.0F, z, left / SIDE, top / SIDE, way, WHITE, light);
                for (int j = 0; j < 3; j++) {
                    float turn = Mth.PI / 8.0F + Mth.PI / 4.0F * (i + j);
                    corner(to, round * Mth.cos(turn), round * Mth.sin(turn), z, (left + 7.9F * Mth.cos(turn)) / SIDE, (top - 7.9F * Mth.sin(turn)) / SIDE, way, WHITE, light);
                }
            }
        }

        /** All of a corner at once, which is a good deal quicker than part by part; there are tens of thousands of them in a picture. */
        private void corner(Matrix4f to, float x, float y, float z, float u, float v, Vector3f way, int colour, int light) {
            out.addVertex(to.m00() * x + to.m10() * y + to.m20() * z + to.m30(), to.m01() * x + to.m11() * y + to.m21() * z + to.m31(), to.m02() * x + to.m12() * y + to.m22() * z + to.m32(),
                    colour, u, v, OverlayTexture.NO_OVERLAY, light, way.x, way.y, way.z);
        }
    }
}
