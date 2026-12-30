package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.NerveKnot;
import io.github.masteryoga1.bleach.entity.StoneHand;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** What Pernida makes: a small hand out of a finger struck off it, a great one of stone, and the knot its nerve ties in someone. */
public final class PernidaThrallRenderer<T extends Entity> extends EntityRenderer<T> {
    static final ResourceLocation STONE = BleachMod.id("textures/entity/pernida_stone_hand.png"),
            KNOT = BleachMod.id("textures/entity/nerve_knot.png");
    private static final float SMALL = 0.47F, GREAT = 1.5F, HIGH = 2.1F;

    private final PernidaHandModel hand;
    private final ModelPart knot;

    public PernidaThrallRenderer(EntityRendererProvider.Context context) {
        super(context);
        hand = new PernidaHandModel(context.bakeLayer(BleachModelLayers.PERNIDA_HAND));
        knot = context.bakeLayer(BleachModelLayers.NERVE_KNOT);
    }

    /** A bundle of nerves, two boxes the one in the other. */
    public static LayerDefinition knot() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("knot", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        poseStack.pushPose();
        if (entity instanceof NerveKnot tied) {
            VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(KNOT));
            float beats = 0.75F + 0.12F * Mth.sin(age * 0.7F);
            poseStack.translate(0.0F, entity.getBbHeight() * 0.5F, 0.0F);
            for (int i = 0; i < 2; i++) {
                poseStack.pushPose();
                poseStack.mulPose(Axis.YP.rotationDegrees(age * (i == 0 ? 5.0F : -8.0F)));
                poseStack.mulPose(Axis.XP.rotationDegrees(45.0F + age * 3.0F));
                float size = beats * (i == 0 ? 1.0F : 1.3F);
                poseStack.scale(size, size, size);
                knot.render(poseStack, consumer, LightTexture.FULL_BRIGHT, hurt(tied));
                poseStack.popPose();
            }
        } else {
            boolean stone = entity instanceof StoneHand;
            float size = stone ? GREAT : SMALL;
            if (entity instanceof StoneHand risen) {
                float out = risen.risen(partialTick);
                poseStack.translate(0.0F, (out - 1.0F) * HIGH * GREAT, 0.0F);
                hand.stand(0.05F, 0.75F - 0.45F * out, 0.7F, 0.0F, 5, false, 0.0F);
            } else {
                boolean runs = entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4;
                hand.stand(runs ? 0.5F + 0.3F * Mth.sin(age * 0.8F) : 0.15F, 0.25F, 0.6F, runs ? 0.4F : 0.12F, 5, false, runs ? age * 7.0F : age);
            }
            float yaw = entity instanceof LivingEntity one ? Mth.rotLerp(partialTick, one.yBodyRotO, one.yBodyRot) : entity.getYRot();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.scale(-size, -size, size);
            poseStack.translate(0.0F, -1.501F, 0.0F);
            hand.renderToBuffer(poseStack, buffer.getBuffer(hand.renderType(getTextureLocation(entity))), packedLight,
                    entity instanceof LivingEntity one ? hurt(one) : OverlayTexture.NO_OVERLAY, -1);
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static int hurt(LivingEntity one) {
        return OverlayTexture.pack(OverlayTexture.u(0.0F), one.hurtTime > 0 || one.deathTime > 0);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return entity instanceof NerveKnot ? KNOT : entity instanceof StoneHand ? STONE : PernidaRenderer.HAND;
    }
}
