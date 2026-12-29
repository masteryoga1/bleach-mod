package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.BlackSun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Fushi no Kōjō's black sun: a dark core in hoops of chain that turn every way, and a rope from it to each neck it holds. */
public final class BlackSunRenderer extends EntityRenderer<BlackSun> {
    private static final ResourceLocation COAL = ResourceLocation.withDefaultNamespace("textures/block/coal_block.png");
    private static final ResourceLocation IRON = ResourceLocation.withDefaultNamespace("textures/block/netherite_block.png");
    /** Half the core's breadth, its hoops and how far out they lie, and the links of one; the noose's radius, and its links. */
    private static final float CORE = 0.95F, OUT = 1.55F, LOOP = 0.3F;
    private static final int HOOPS = 9, LINKS = 30, LOOPED = 9;
    /** How much of the rope next to his own neck its wielder does not see. */
    private static final double BARE = 1.2;
    private static int drawn;

    public BlackSunRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(BlackSun sun, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        drawn++;
        float age = sun.tickCount + partialTick, size = sun.grown(partialTick);
        poseStack.pushPose();
        poseStack.scale(size, size, size);
        VertexConsumer coal = buffer.getBuffer(RenderType.entityCutoutNoCull(COAL));
        for (int i = 0; i < 4; i++) { // Four boxes, each turned from the last, look round.
            poseStack.mulPose(Axis.YP.rotationDegrees(45.0F + age * 0.3F));
            poseStack.mulPose(Axis.XP.rotationDegrees(33.0F));
            ZabimaruLashRenderer.segment(coal, poseStack.last(), packedLight, CORE, CORE, CORE);
        }
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.scale(size, size, size);
        VertexConsumer iron = buffer.getBuffer(RenderType.entityCutoutNoCull(IRON));
        for (int i = 0; i < HOOPS; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 360.0F / HOOPS + age * (i % 2 == 0 ? 1.1F : -0.8F)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(20.0F + i * 53.0F));
            hoop(poseStack, iron, packedLight, OUT, LINKS, 0.13F, 0.045F, 0.17F);
            poseStack.popPose();
        }
        poseStack.popPose();
        Vec3 here = sun.getPosition(partialTick);
        rope(sun.wearer(), here, partialTick, poseStack, iron, packedLight);
        rope(sun.tied(), here, partialTick, poseStack, iron, packedLight);
        super.render(sun, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** From the sun down to this neck, and round it; not round his own, who looks out over it. */
    private static void rope(LivingEntity on, Vec3 here, float partialTick, PoseStack poseStack, VertexConsumer iron, int light) {
        if (on == null) {
            return;
        }
        Vec3 line = on.getPosition(partialTick).add(0.0, on.getBbHeight() * 0.76, 0.0).subtract(here);
        boolean own = on == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType()
                .isFirstPerson();
        ChainedSickleRenderer.chain(poseStack, iron, light, own
                ? line.scale(Math.max(0.0, 1.0 - BARE / Math.max(BARE, line.length()))) : line);
        if (!own) {
            float wide = Math.max(LOOP, on.getBbWidth() * 0.5F);
            poseStack.pushPose();
            poseStack.translate(line.x, line.y, line.z);
            hoop(poseStack, iron, light, wide, LOOPED, 0.07F, 0.03F, wide * 0.38F);
            poseStack.popPose();
        }
    }

    /** So many links in a ring this far out about the pose's upright. */
    private static void hoop(PoseStack poseStack, VertexConsumer iron, int light, float out, int links, float wide, float thick,
                             float half) {
        for (int i = 0; i < links; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 360.0F / links));
            poseStack.translate(out, 0.0F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(i % 2 * 90.0F));
            ZabimaruLashRenderer.segment(iron, poseStack.last(), light, wide, thick, half);
            poseStack.popPose();
        }
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(BlackSun sun) {
        return IRON;
    }
}
