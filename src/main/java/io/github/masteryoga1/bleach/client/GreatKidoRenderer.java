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
import org.joml.Quaternionf;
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
    /** The point of a katana, of flame. */
    private static final ResourceLocation BLADE = BleachMod.id("textures/entity/kido_blade.png");
    /** Cloth, the great weight's side and a bolt; and a dragon's scales, belly, mane and head. */
    private static final ResourceLocation SEAL = BleachMod.id("textures/entity/kido_seal.png");
    private static final ResourceLocation DRAGON = BleachMod.id("textures/entity/kido_dragon.png");
    /** How many tongues of fire stand about the blade, how many bolts the second song drives, and how many pieces a dragon's body is. */
    private static final int TONGUES = 9, BOLTS = 10, BODY = 16;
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
            case PYRE -> pyre(work, partialTick, poseStack, buffer);
            case SEAL -> seal(work, partialTick, poseStack, buffer, packedLight);
            case DRAGONS -> dragons(work, partialTick, poseStack, buffer);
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
        Vector3f eye = eye(work, partialTick);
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

    /** A ring of light on the ground, and out of it the point of a blade of flame, turned to whoever looks, with fire about its foot. */
    private void pyre(GreatKido work, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        float age = work.age(partialTick), size = work.size(), fade = Mth.clamp(work.left(partialTick) / GreatKido.PYRE_FADE, 0.0F, 1.0F);
        PoseStack.Pose pose = poseStack.last();
        ground(pose, buffer, size * (0.4F + 0.6F * Mth.clamp(age / GreatKido.PYRE_STRIKE, 0.0F, 1.0F)), age, work.colour(), fade);
        float up = Mth.clamp((age - GreatKido.PYRE_STRIKE + 1.0F) / 4.0F, 0.0F, 1.0F);
        if (up <= 0.0F) {
            return;
        }
        Vector3f eye = eye(work, partialTick);
        float risen = 1.0F - (1.0F - up) * (1.0F - up), tall = work.height() * risen * (0.6F + 0.4F * fade);
        VertexConsumer fire = buffer.getBuffer(PowerLight.type(PowerLight.STREAK));
        for (int i = 0; i < TONGUES; i++) {
            // In a ring about its foot, and none still.
            float angle = i * Mth.TWO_PI / TONGUES + age * 0.03F, high = tall * (0.32F + 0.12F * Mth.sin(age * 1.3F + i * 1.9F));
            float x = Mth.cos(angle) * size * 0.7F, z = Mth.sin(angle) * size * 0.7F;
            PowerLight.streak(fire, pose, new Vector3f(x * 0.6F, high, z * 0.6F), new Vector3f(x, -high * 0.4F, z), eye, size * 0.3F,
                    i % 2 == 0 ? work.colour() : 0xFFC04A, 0.7F * fade);
        }
        PowerLight.streak(fire, pose, new Vector3f(0.0F, tall * 0.7F, 0.0F), new Vector3f(0.0F, -tall * 0.5F, 0.0F), eye, size * 1.2F, work.colour(), 0.5F * fade);
        // Its flat to the eye, its edge and its flames never quite still.
        Vector3f across = new Vector3f(-eye.z, 0.0F, eye.x);
        across = across.lengthSquared() < 1.0E-6F ? new Vector3f(1.0F, 0.0F, 0.0F) : across.normalize();
        float wide = size * 0.75F * (1.0F + 0.04F * Mth.sin(age * 1.7F)), sway = 0.15F * Mth.sin(age * 0.9F);
        VertexConsumer blade = buffer.getBuffer(RenderType.entityTranslucent(BLADE));
        int colour = FastColor.ARGB32.color(Math.round(245.0F * fade), 255, 255, 255);
        PowerLight.corner(blade, pose, -across.x * wide, 0.0F, -across.z * wide, 0.0F, risen, colour);
        PowerLight.corner(blade, pose, across.x * wide, 0.0F, across.z * wide, 1.0F, risen, colour);
        PowerLight.corner(blade, pose, across.x * (wide + sway), tall, across.z * (wide + sway), 1.0F, 0.0F, colour);
        PowerLight.corner(blade, pose, across.x * (sway - wide), tall, across.z * (sway - wide), 0.0F, 0.0F, colour);
    }

    /** The cloth, wound up from the feet; the bolts, driven through it from all sides; and the weight, out of the sky. */
    private static void seal(GreatKido work, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = work.age(partialTick), half = work.size(), height = work.height();
        float sunk = 1.0F - Mth.clamp(work.left(partialTick) / GreatKido.SINK_TICKS, 0.0F, 1.0F);
        VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(SEAL));
        poseStack.pushPose();
        poseStack.translate(0.0F, -height * 1.6F * sunk, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-work.getYRot()));
        float wound = Mth.clamp(age / GreatKido.SEAL_CLOTH, 0.0F, 1.0F);
        box(out, poseStack.last(), -half, 0.0F, -half, half, height * wound, half, 0.0F, 0.5F - 0.5F * wound, 0.5F, 0.5F, light, -1);
        float driven = Mth.clamp((age - GreatKido.SEAL_BOLTS + 5.0F) / 5.0F, 0.0F, 1.0F);
        if (driven > 0.0F) {
            for (int i = 0; i < BOLTS; i++) {
                poseStack.pushPose();
                poseStack.translate(0.0F, height * (0.15F + 0.7F * (i % 5) / 4.0F), 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(360.0F / BOLTS * i * 3.0F));
                poseStack.translate(0.0F, 0.0F, half * 0.7F + 2.5F * (1.0F - driven * driven));
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                box(out, poseStack.last(), -0.07F, 0.0F, -0.07F, 0.07F, 0.7F + half * 0.4F, 0.07F, 0.0F, 0.5F, 0.125F, 1.0F, light, -1);
                poseStack.popPose();
            }
        }
        float falling = (age - GreatKido.SEAL_WEIGHT + GreatKido.SEAL_FALL) / GreatKido.SEAL_FALL;
        if (falling > 0.0F) {
            float wide = half * 1.9F + 0.35F, tall = height * 0.9F + 0.6F, from = DROP * (1.0F - Math.min(1.0F, falling * falling));
            box(out, poseStack.last(), -wide, from, -wide, wide, from + tall, wide, 0.5F, 0.0F, 1.0F, 0.5F, light, -1);
        }
        poseStack.popPose();
    }

    /** Five long bodies that wind up out of a ring of light, head first, and turn about its middle as they climb. */
    private void dragons(GreatKido work, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        float age = work.age(partialTick), size = work.size(), fade = Mth.clamp(work.left(partialTick) / GreatKido.DRAGONS_FADE, 0.0F, 1.0F);
        ground(poseStack.last(), buffer, size * (0.3F + 0.7F * Mth.clamp(age / GreatKido.DRAGONS_STRIKE, 0.0F, 1.0F)), age, work.colour(), fade);
        float up = Mth.clamp((age - GreatKido.DRAGONS_STRIKE + 2.0F) / 16.0F, 0.0F, 1.0F);
        if (up <= 0.0F) {
            return;
        }
        // Not the emissive type, which clouds behind it would be drawn over.
        VertexConsumer out = buffer.getBuffer(RenderType.entityTranslucent(DRAGON));
        int colour = FastColor.ARGB32.color(Math.round(255.0F * fade), 255, 255, 255);
        float head = 1.0F - (1.0F - up) * (1.0F - up), turn = age * 0.02F;
        for (int i = 0; i < GreatKido.DRAGONS; i++) {
            float start = (float) (Math.toRadians(work.getYRot()) + Math.PI * 2.0 * i / GreatKido.DRAGONS);
            for (int part = 0; part <= BODY; part++) {
                float along = head - part * (0.9F / BODY);
                if (along < 0.0F) {
                    break;
                }
                Vector3f at = coil(start + turn, along, size, work.height()), next = coil(start + turn, along + 0.03F, size, work.height());
                Vector3f way = next.sub(at, new Vector3f()).normalize();
                float thick = part == 0 ? 0.75F : 0.62F * (1.0F - 0.6F * part / BODY);
                poseStack.pushPose();
                poseStack.translate(at.x, at.y, at.z);
                poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), way));
                PoseStack.Pose pose = poseStack.last();
                if (part == 0) {
                    // The head: skull, snout, jaw and two horns, along the way it goes.
                    box(out, pose, -thick, -0.6F, -thick, thick, 0.8F, thick, 0.5F, 0.5F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT, colour);
                    box(out, pose, -thick * 0.6F, 0.8F, -thick * 0.5F, thick * 0.6F, 1.9F, thick * 0.3F, 0.5F, 0.5F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT, colour);
                    box(out, pose, -thick * 0.5F, 0.6F, thick * 0.45F, thick * 0.5F, 1.6F, thick * 0.8F, 0.5F, 0.0F, 1.0F, 0.5F, LightTexture.FULL_BRIGHT, colour);
                    for (int side = -1; side <= 1; side += 2) {
                        box(out, pose, side * 0.45F - 0.12F, -1.9F, -thick - 0.25F, side * 0.45F + 0.12F, -0.2F, -thick, 0.0F, 0.5F, 0.5F, 1.0F, LightTexture.FULL_BRIGHT, colour);
                    }
                } else {
                    float half = work.height() * 0.9F / BODY * 0.85F;
                    box(out, pose, -thick, -half, -thick, thick, half, thick, 0.0F, 0.0F, 0.5F, 0.5F, LightTexture.FULL_BRIGHT, colour);
                    // Its mane, down the back.
                    box(out, pose, -0.08F, -half, -thick - 0.4F, 0.08F, half * 0.4F, -thick, 0.0F, 0.5F, 0.5F, 1.0F, LightTexture.FULL_BRIGHT, colour);
                }
                poseStack.popPose();
            }
        }
    }

    /** Where a dragon's body is, so far along its way: out of the ground, outwards, and round over the middle. */
    private static Vector3f coil(float start, float along, float size, float height) {
        float angle = start + along * 2.2F, out = size * ((float) GreatKido.DRAGONS_OUT + 0.3F * Mth.sin(along * Mth.PI) - 0.25F * along);
        return new Vector3f(Mth.cos(angle) * out, height * along - 0.8F, Mth.sin(angle) * out);
    }

    /** Two rings of light on the ground that turn against each other, this wide. */
    private static void ground(PoseStack.Pose pose, MultiBufferSource buffer, float size, float age, int colour, float alpha) {
        VertexConsumer out = buffer.getBuffer(PowerLight.type(PowerLight.RING));
        for (int i = 0; i < 2; i++) {
            float turn = (i == 0 ? 0.05F : -0.08F) * age, wide = size * (i == 0 ? 1.0F : 0.6F);
            Vector3f right = new Vector3f(Mth.cos(turn) * wide, 0.0F, Mth.sin(turn) * wide);
            PowerLight.flat(out, pose, new Vector3f(0.0F, 0.06F + 0.02F * i, 0.0F), right, new Vector3f(-right.z, 0.0F, right.x), colour, 0.9F * alpha);
        }
    }

    private Vector3f eye(GreatKido work, float partialTick) {
        return entityRenderDispatcher.camera.getPosition().subtract(work.getPosition(partialTick)).toVector3f();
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
