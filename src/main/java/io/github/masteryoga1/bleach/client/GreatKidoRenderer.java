package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GreatKido;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What a great Kidō raises, drawn by its kind. The unaware never see it, as with every spirit (see {@code mixin.client}). */
public final class GreatKidoRenderer extends EntityRenderer<GreatKido> {
    /** An iron pillar on the left half of the sheet, 16 by 64, and the chain between two on the right, 16 by 8. */
    private static final ResourceLocation PILLAR = BleachMod.id("textures/entity/kido_pillar.png");
    private static final float PILLAR_HALF = 0.3F, DROP = 16.0F, LEAN = 7.0F, CHAIN_HALF = 0.11F;
    /** A wall of the coffin on the left three quarters of the sheet, and a spear on the right. */
    private static final ResourceLocation COFFIN = BleachMod.id("textures/entity/kido_coffin.png");
    /** Ticks the spears hang about the coffin before they are driven in. */
    private static final float SPEARS_WAIT = 7.0F;
    /** How long a lance is before it flies, in blocks. */
    private static final float LANCE = 2.2F;
    private static int drawn;

    public GreatKidoRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(GreatKido work, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        switch (work.kind()) {
            case PILLARS -> pillars(work, partialTick, poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(PILLAR)), packedLight);
            case COFFIN -> coffin(work, partialTick, poseStack, buffer);
            case LANCES -> lances(work, partialTick, poseStack, buffer);
        }
        drawn++;
        super.render(work, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** Each falls out of the sky in its turn, faster and faster, and leans in; the chains are there once all stand. */
    private static void pillars(GreatKido work, float partialTick, PoseStack poseStack, VertexConsumer out, int light) {
        float age = work.age(partialTick), size = work.size(), height = work.height();
        float sunk = height * (1.0F - Mth.clamp(work.left(partialTick) / GreatKido.SINK_TICKS, 0.0F, 1.0F));
        for (int i = 0; i < GreatKido.PILLARS; i++) {
            float fallen = Mth.clamp((age - i * GreatKido.STAGGER_TICKS) / GreatKido.FALL_TICKS, 0.0F, 1.0F);
            if (fallen <= 0.0F) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(0.0F, DROP * (1.0F - fallen * fallen) - sunk, 0.0F);
            // Out along local x, so that x reaches it and it leans back over the middle.
            poseStack.mulPose(Axis.YP.rotation((float) -work.angleOf(i)));
            poseStack.translate(size + PILLAR_HALF, 0.0F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(LEAN));
            box(out, poseStack.last(), -PILLAR_HALF, -0.6F, -PILLAR_HALF, PILLAR_HALF, height, PILLAR_HALF, 0.0F, 0.0F, 0.5F, 1.0F, light, -1);
            poseStack.popPose();
        }
        if (age < GreatKido.FALL_TICKS + GreatKido.PILLARS * GreatKido.STAGGER_TICKS) {
            return;
        }
        for (float up : new float[] {0.35F, 0.75F}) {
            // As far in as the lean has brought them at that height.
            float in = size + PILLAR_HALF - height * up * Mth.sin(LEAN * Mth.DEG_TO_RAD);
            float half = in * Mth.sin(Mth.PI / GreatKido.PILLARS), mid = in * Mth.cos(Mth.PI / GreatKido.PILLARS);
            for (int i = 0; i < GreatKido.PILLARS; i++) {
                poseStack.pushPose();
                poseStack.translate(0.0F, height * up - sunk, 0.0F);
                poseStack.mulPose(Axis.YP.rotation((float) (-work.angleOf(i) - Math.PI / GreatKido.PILLARS)));
                poseStack.translate(mid, 0.0F, 0.0F);
                PoseStack.Pose pose = poseStack.last();
                float long0 = half * 4.0F;
                corner(out, pose, 0.0F, -CHAIN_HALF, -half, 0.5F, 0.125F, light, -1, Direction.EAST);
                corner(out, pose, 0.0F, -CHAIN_HALF, half, 0.5F + 0.5F * Math.min(1.0F, long0 / 4.0F), 0.125F, light, -1, Direction.EAST);
                corner(out, pose, 0.0F, CHAIN_HALF, half, 0.5F + 0.5F * Math.min(1.0F, long0 / 4.0F), 0.0F, light, -1, Direction.EAST);
                corner(out, pose, 0.0F, CHAIN_HALF, -half, 0.5F, 0.0F, light, -1, Direction.EAST);
                poseStack.popPose();
            }
        }
    }

    /**
     * Four black walls that grow out of the ground, the two halves of the lid, and then the spears, which come out of the air
     * about it, wait, and are driven in; at last the walls fall open and are gone. It takes no light.
     */
    private static void coffin(GreatKido work, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        float age = work.age(partialTick), half = work.size(), height = work.height();
        float gone = 1.0F - Mth.clamp(work.left(partialTick) / GreatKido.COFFIN_FADE, 0.0F, 1.0F);
        VertexConsumer out = buffer.getBuffer(gone > 0.0F ? RenderType.entityTranslucent(COFFIN) : RenderType.entityCutoutNoCull(COFFIN));
        int colour = FastColor.ARGB32.color(Math.round(255.0F * (1.0F - gone)), 255, 255, 255), light = LightTexture.FULL_BRIGHT;
        float risen = Mth.clamp(age / (GreatKido.COFFIN_SHUT - 3), 0.0F, 1.0F), top = height * Mth.sin(risen * Mth.HALF_PI);
        float shut = Mth.clamp((age - GreatKido.COFFIN_SHUT + 4) / 4.0F, 0.0F, 1.0F);
        float jolt = age >= GreatKido.COFFIN_STRIKE && age < GreatKido.COFFIN_STRIKE + 4 ? 0.06F * Mth.sin(age * 9.0F) : 0.0F;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-work.getYRot()));
        poseStack.translate(jolt, 0.0F, 0.0F);
        for (int side = 0; side < 4; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F * side));
            poseStack.translate(0.0F, 0.0F, half);
            poseStack.mulPose(Axis.XP.rotationDegrees(70.0F * gone * gone));
            PoseStack.Pose pose = poseStack.last();
            float v = 1.0F - top / height;
            corner(out, pose, -half, 0.0F, 0.0F, 0.0F, 1.0F, light, colour, Direction.UP);
            corner(out, pose, half, 0.0F, 0.0F, 0.75F, 1.0F, light, colour, Direction.UP);
            corner(out, pose, half, top, 0.0F, 0.75F, v, light, colour, Direction.UP);
            corner(out, pose, -half, top, 0.0F, 0.0F, v, light, colour, Direction.UP);
            if (side % 2 == 0 && shut > 0.0F) {
                // Half the lid, drawn in from this wall to the middle.
                float in = -half * shut;
                corner(out, pose, -half, top, 0.0F, 0.0F, 0.0F, light, colour, Direction.UP);
                corner(out, pose, half, top, 0.0F, 0.75F, 0.0F, light, colour, Direction.UP);
                corner(out, pose, half, top, in, 0.75F, 0.5F * shut, light, colour, Direction.UP);
                corner(out, pose, -half, top, in, 0.0F, 0.5F * shut, light, colour, Direction.UP);
            }
            spears(out, poseStack, age, half, height, side, light, colour);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** The spears of one wall, which stands across local x with its outside towards positive z. */
    private static void spears(VertexConsumer out, PoseStack poseStack, float age, float half, float height, int side, int light, int colour) {
        float come = Mth.clamp((age - GreatKido.COFFIN_STRIKE + SPEARS_WAIT) / 3.0F, 0.0F, 1.0F);
        if (come <= 0.0F) {
            return;
        }
        float driven = Mth.clamp((age - GreatKido.COFFIN_STRIKE + 1.0F) / 1.5F, 0.0F, 1.0F);
        int across = Math.max(2, Math.round(half * 1.4F)), up = Math.max(3, Math.round(height));
        float length = 1.2F + half * 0.7F, thick = 0.05F + 0.02F * half;
        for (int i = 0; i < across * up; i++) {
            // No two walls alike, and the same in every frame.
            float odd = Mth.frac(Mth.sin((i + 1) * 12.9898F + side * 78.233F) * 43758.547F);
            float x = half * (2.0F * (i % across + 0.2F + 0.6F * odd) / across - 1.0F);
            float y = height * (i / across + 0.2F + 0.6F * Mth.frac(odd * 7.0F)) / up;
            // Its point waits a little way out, and goes in past the wall.
            float point = Mth.lerp(driven, 0.7F + 0.8F * odd, -0.35F * half);
            poseStack.pushPose();
            poseStack.translate(x, y, point);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F + 14.0F * (odd - 0.5F)));
            poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
            poseStack.scale(come, come, come);
            box(out, poseStack.last(), -thick, 0.0F, -thick, thick, length, thick, 0.75F, 0.0F, 1.0F, 1.0F, light, colour);
            poseStack.popPose();
        }
    }

    /** Streaks of light that come up one after another in a ring before the caster, turn to the mark, and are loosed at it. */
    private void lances(GreatKido work, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        float age = work.age(partialTick);
        Vector3f mark = work.mark().subtract(work.position()).toVector3f();
        Vector3f eye = entityRenderDispatcher.camera.getPosition().subtract(work.getPosition(partialTick)).toVector3f();
        Vector3f ahead = Vec3.directionFromRotation(0.0F, work.getYRot()).toVector3f(), right = Vec3.directionFromRotation(0.0F, work.getYRot() + 90.0F).toVector3f();
        PoseStack.Pose pose = poseStack.last();
        for (boolean core : new boolean[] {false, true}) {
            VertexConsumer out = buffer.getBuffer(PowerLight.type(core ? PowerLight.STREAK_CORE : PowerLight.STREAK));
            for (int i = 0; i < GreatKido.LANCES; i++) {
                float come = Mth.clamp((age - i * 0.8F) / 5.0F, 0.0F, 1.0F);
                float flown = Mth.clamp((age - GreatKido.LANCES_FLY - i % 4) / (GreatKido.LANCES_BURST - GreatKido.LANCES_FLY - 3.0F), 0.0F, 1.0F);
                if (come <= 0.0F || flown >= 1.0F) {
                    continue;
                }
                double angle = Math.PI * (-0.15 + 1.3 * i / (GreatKido.LANCES - 1));
                float out0 = i % 2 == 0 ? 2.1F : 2.9F;
                Vector3f from = new Vector3f(ahead).mul(1.4F).add(new Vector3f(right).mul((float) Math.cos(angle) * out0))
                        .add(0.0F, (float) Math.sin(angle) * out0 * 0.8F + 0.05F * Mth.sin(age * 0.4F + i), 0.0F);
                Vector3f way = new Vector3f(mark).sub(from);
                float far = Math.max(0.01F, way.length()), gone = flown * flown;
                way.div(far);
                float length = LANCE * come * (1.0F + 2.0F * flown);
                Vector3f head = new Vector3f(from).add(new Vector3f(way).mul(Math.min(far, far * gone + length * 0.5F)));
                Vector3f tail = new Vector3f(head).sub(new Vector3f(way).mul(length));
                PowerLight.streak(out, pose, head, tail, eye, core ? 0.16F : 0.38F, core ? 0xFFFFFF : work.colour(), come * (core ? 0.95F : 0.8F));
            }
        }
    }

    /**
     * A box with this piece of the sheet on each side, upright, and its top row on both ends; in a colour as ARGB, -1 for the
     * sheet's own.
     */
    static void box(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float u0,
                    float v0, float u1, float v1, int light, int colour) {
        float[][] round = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        Direction[] faces = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int side = 0; side < 4; side++) {
            float[] from = round[side], to = round[(side + 1) % 4];
            corner(out, pose, from[0], y0, from[1], u0, v1, light, colour, faces[side]);
            corner(out, pose, to[0], y0, to[1], u1, v1, light, colour, faces[side]);
            corner(out, pose, to[0], y1, to[1], u1, v0, light, colour, faces[side]);
            corner(out, pose, from[0], y1, from[1], u0, v0, light, colour, faces[side]);
        }
        float end = v0 + (v1 - v0) * 0.0625F;
        for (Direction face : new Direction[] {Direction.DOWN, Direction.UP}) {
            float y = face == Direction.UP ? y1 : y0;
            for (int i = 0; i < 4; i++) {
                corner(out, pose, round[i][0], y, round[i][1], i == 1 || i == 2 ? u1 : u0, i < 2 ? v0 : end, light, colour, face);
            }
        }
    }

    static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, int colour,
                       Direction face) {
        out.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(GreatKido work) {
        return PILLAR;
    }
}
