package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.RisenDead;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;

/** Draws a {@link RisenDead} as the creature it was, by that one's own renderer, but the colour of the dead, and out of the ground. */
public final class RisenDeadRenderer extends EntityRenderer<RisenDead> {
    /** What is left of its red, green and blue. */
    private static final float RED = 0.62F, GREEN = 0.66F, BLUE = 0.74F;

    public RisenDeadRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public void render(RisenDead dead, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        LivingEntity body = dead.picture();
        if (body != null) {
            // Apart from the game's own, which whatever goes wrong in another's renderer must not leave askew.
            PoseStack own = new PoseStack();
            own.last().pose().set(poseStack.last().pose());
            own.last().normal().set(poseStack.last().normal());
            own.translate(0.0F, body.getBbHeight() * 1.05F * (dead.risen(partialTick) - 1.0F), 0.0F);
            try {
                draw(body, partialTick, own, type -> new Pale(buffer.getBuffer(type)), packedLight);
            } catch (RuntimeException e) {
                dead.unseen(e);
            }
        }
        super.render(dead, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private <T extends LivingEntity> void draw(T body, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        entityRenderDispatcher.getRenderer(body).render(body, body.getYRot(), partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RisenDead dead) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    /** Whatever is drawn through this loses its colour. */
    private record Pale(VertexConsumer to) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            to.setColor((int) (red * RED), (int) (green * GREEN), (int) (blue * BLUE), alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
