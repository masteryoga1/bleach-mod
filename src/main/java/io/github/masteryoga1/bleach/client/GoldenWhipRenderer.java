package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GoldenWhip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Kinshara: a golden rope from its wielder's hand, which swings, and trembles as it is tuned, and a flower of five petals at its tip. */
public final class GoldenWhipRenderer extends EntityRenderer<GoldenWhip> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/golden_whip.png");
    /** Pieces of rope, how thick it is by halves, how far it swings, and how large the flower is of the great one's size. */
    private static final int PIECES = 28, PETALS = 5;
    private static final float THICK = 0.045F, SWINGS = 0.45F, SIZE = 0.2F;
    /** How much of the rope next to his hand its own wielder does not see. */
    private static final double BARE = 0.5;
    private static int drawn;

    public GoldenWhipRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GoldenWhip whip, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(whip.owner() instanceof LivingEntity wielder)) {
            return;
        }
        drawn++;
        Vec3 line = ZabimaruLashRenderer.handPosition(entityRenderDispatcher, wielder, partialTick, -0.6F)
                .subtract(whip.getPosition(partialTick));
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && wielder == Minecraft.getInstance().getCameraEntity()) {
            line = line.scale(Math.max(0.0, 1.0 - BARE / Math.max(BARE, line.length())));
        }
        float age = whip.tickCount + partialTick, tuned = whip.tuned();
        int light = tuned > 0.0F ? LightTexture.FULL_BRIGHT : packedLight;
        rope(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, line, age,
                tuned > 0.0F ? SWINGS * 0.25F * (1.0F - 0.6F * tuned) : SWINGS, tuned > 0.0F ? 2.6F + 2.0F * tuned : 0.7F, THICK);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(line.x, line.z)));
        poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(line.y, line.horizontalDistance())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F)); // Its root is where the rope comes from.
        flower(poseStack, buffer, age * (tuned > 0.0F ? 4.0F : 14.0F), SIZE * (1.0F + 0.5F * tuned));
        poseStack.popPose();
        super.render(whip, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** A flower of five golden petals that opens upwards from the pose's origin. */
    static void flower(PoseStack poseStack, MultiBufferSource buffer, float turn, float size) {
        VertexConsumer petals = buffer.getBuffer(TreasureFlowerRenderer.PETALS_OF);
        for (int i = 0; i < PETALS; i++) {
            poseStack.pushPose();
            poseStack.scale(size, size, size);
            poseStack.mulPose(Axis.YP.rotationDegrees(turn + i * 360.0F / PETALS));
            TreasureFlowerRenderer.petal(petals, poseStack.last(), TreasureFlowerRenderer.INNER, 1.0F, 0xFFFFFFFF);
            poseStack.popPose();
        }
    }

    /** Pieces from the pose's origin along this line, which swings from side to side but at its ends. */
    static void rope(PoseStack poseStack, VertexConsumer consumer, int light, Vec3 line, float age, float swings, float fast, float thick) {
        if (line.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 side = Math.abs(line.normalize().y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : line.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 up = side.cross(line).normalize();
        Vec3 last = Vec3.ZERO;
        for (int i = 1; i <= PIECES; i++) {
            float along = (float) i / PIECES, wide = swings * Mth.sin(Mth.PI * along);
            Vec3 next = line.scale(along).add(side.scale(wide * Mth.sin(along * 11.0F + age * fast)))
                    .add(up.scale(wide * 0.6 * Mth.cos(along * 9.0F + age * fast)));
            piece(poseStack, consumer, light, last, next, thick);
            last = next;
        }
    }

    private static void piece(PoseStack poseStack, VertexConsumer consumer, int light, Vec3 from, Vec3 to, float thick) {
        Vec3 way = to.subtract(from), middle = from.add(way.scale(0.5));
        poseStack.pushPose();
        poseStack.translate(middle.x, middle.y, middle.z);
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance())));
        ZabimaruLashRenderer.segment(consumer, poseStack.last(), light, thick, thick, (float) way.length() * 0.55F);
        poseStack.popPose();
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(GoldenWhip whip) {
        return TEXTURE;
    }
}
