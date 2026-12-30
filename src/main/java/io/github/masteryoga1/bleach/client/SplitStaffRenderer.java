package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SplitStaff;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Hōzukimaru in three: from the hand, which holds the first stave, a chain to the second, a chain to the third, and the
 * spearhead at the end of that. The staves hang back behind the head as it swings.
 */
public final class SplitStaffRenderer extends EntityRenderer<SplitStaff> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/split_staff.png");
    private static final RenderType WOOD = RenderType.entityCutoutNoCull(TEXTURE);
    private static final RenderType IRON = RenderType.entityCutoutNoCull(
            ResourceLocation.withDefaultNamespace("textures/block/netherite_block.png"));
    private static final RenderType STEEL = RenderType.entityCutoutNoCull(
            ResourceLocation.withDefaultNamespace("textures/block/iron_block.png"));
    /** Where along the way to the head the staves begin and end, as shares of it; half a stave's thickness, in blocks. */
    private static final float[][] STAVES = {{0.14F, 0.5F}, {0.58F, 0.92F}};
    private static final float THICK = 0.045F;
    /** How large its links are drawn beside Kazeshini's. */
    private static final float LINKS = 0.5F;
    /** How far the middle of it hangs back, for each block the head goes in a tick, and the most it does. */
    private static final double TRAILS = 0.55, MOST = 1.4;
    private static int drawn;

    public SplitStaffRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SplitStaff staff, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(staff.owner() instanceof LivingEntity wielder)) {
            return;
        }
        drawn++;
        // The pose's origin is the head.
        Vec3 hand = ZabimaruLashRenderer.handPosition(entityRenderDispatcher, wielder, partialTick, -0.6F)
                .subtract(staff.getPosition(partialTick));
        Vec3 back = staff.went().scale(-TRAILS);
        back = back.length() > MOST ? back.normalize().scale(MOST) : back;
        float from = 0.0F;
        for (float[] stave : STAVES) {
            Vec3 root = along(hand, back, stave[0]), end = along(hand, back, stave[1]);
            poseStack.pushPose();
            Vec3 link = along(hand, back, from);
            poseStack.translate(link.x, link.y, link.z);
            poseStack.scale(LINKS, LINKS, LINKS);
            ChainedSickleRenderer.chain(poseStack, buffer.getBuffer(IRON), packedLight, root.subtract(link).scale(1.0 / LINKS));
            poseStack.popPose();
            piece(poseStack, buffer.getBuffer(WOOD), packedLight, root, end, THICK, THICK);
            from = stave[1];
        }
        Vec3 neck = along(hand, back, from), head = along(hand, back, 1.0F);
        Vec3 way = head.subtract(neck).normalize();
        piece(poseStack, buffer.getBuffer(STEEL), packedLight, neck, neck.add(way.scale(0.3)), 0.03F, 0.09F);
        piece(poseStack, buffer.getBuffer(STEEL), packedLight, neck.add(way.scale(0.3)), neck.add(way.scale(0.6)), 0.02F, 0.05F);
        super.render(staff, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** A place on the way from the hand to the head, which bends back in its middle. */
    private static Vec3 along(Vec3 hand, Vec3 back, float share) {
        return hand.scale(1.0 - share).add(back.scale(Mth.sin(share * Mth.PI)));
    }

    /** One straight piece between these two places, so thick by halves. */
    private static void piece(PoseStack poseStack, VertexConsumer consumer, int light, Vec3 from, Vec3 to, float wide, float high) {
        Vec3 way = to.subtract(from), middle = from.add(to).scale(0.5);
        poseStack.pushPose();
        poseStack.translate(middle.x, middle.y, middle.z);
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance())));
        ZabimaruLashRenderer.segment(consumer, poseStack.last(), light, wide, high, (float) way.length() / 2.0F);
        poseStack.popPose();
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(SplitStaff staff) {
        return TEXTURE;
    }
}
