package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Snowman;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Quaternionf;

/**
 * A big ball of snow or a snowman. Each ball is made of boxes, as round as boxes can be, out of the game's own snow; its face, its arms
 * and its scarf are boxes of one colour each, and its hat is worn by an armor stand nobody sees.
 */
public final class SnowmanRenderer extends EntityRenderer<Snowman> {
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("textures/block/snow.png");
    /** The patches of colour: the grain of wood for the arms, and plain wool for all else. */
    private static final ResourceLocation WOOD = ResourceLocation.withDefaultNamespace("textures/block/spruce_log.png"), WOOL = ResourceLocation.withDefaultNamespace("textures/block/white_concrete_powder.png"),
            IRON = ResourceLocation.withDefaultNamespace("textures/block/iron_block.png");
    private static final int WHITE = 0xFFFFFFFF, CARROT = 0xFFF08A24, TIP = 0xFFD9701A, COAL = 0xFF26262C;
    /** How far the boxes of a ball reach on each axis, as a share of how wide it is. */
    private static final float[][] BALL = {{0.5F, 0.3F, 0.3F}, {0.3F, 0.5F, 0.3F}, {0.3F, 0.3F, 0.5F}, {0.42F, 0.42F, 0.3F}, {0.42F, 0.3F, 0.42F}, {0.3F, 0.42F, 0.42F}};
    /** How high over an armor stand's feet the middle of its head is, and how wide that head is. */
    private static final float HEAD_MIDDLE = 1.69F, HEAD = 0.5F;
    /** How much wider than that ball a hat's own head is, so that the ball fits into a helmet. */
    private static final float ROOMY = 0.94F;

    private final ItemRenderer items;
    private final BlockRenderDispatcher blocks;
    private final ArmorStandRenderer stands;
    /** Wears the hats. Made for the world it is in. */
    @Nullable
    private ArmorStand stand;

    public SnowmanRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
        blocks = context.getBlockRenderDispatcher();
        // Of the stand itself nothing is drawn, not even for who looks on and sees all that is invisible.
        stands = new ArmorStandRenderer(context) {
            @Override
            @Nullable
            protected RenderType getRenderType(ArmorStand stand, boolean visible, boolean translucent, boolean glows) {
                return null;
            }
        };
    }

    @Override
    public ResourceLocation getTextureLocation(Snowman snowman) {
        return SNOW;
    }

    @Override
    protected float getShadowRadius(Snowman snowman) {
        return snowman.sizes().getFirst() * 0.45F;
    }

    @Override
    public void render(Snowman snowman, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        List<Float> sizes = snowman.sizes();
        float[] middles = Snowman.middles(sizes);
        int top = middles.length - 1;
        pose.pushPose();
        if (top == 0) {
            pose.translate(0.0F, middles[0], 0.0F);
            pose.mulPose(snowman.rolled(partialTick));
            snow(pose, buffer, sizes.getFirst(), light);
            pose.popPose();
            super.render(snowman, entityYaw, partialTick, pose, buffer, light);
            return;
        }
        float hop = snowman.hop(partialTick) * sizes.getLast();
        pose.mulPose(Axis.YP.rotationDegrees(-snowman.getYRot()));
        for (int ball = 0; ball < top; ball++) {
            pose.pushPose();
            pose.translate(0.0F, middles[ball], 0.0F);
            // Each lies a little differently.
            pose.mulPose(new Quaternionf().rotationY(ball * 0.35F - 0.2F));
            snow(pose, buffer, sizes.get(ball), light);
            pose.popPose();
        }
        body(snowman, pose, buffer, light, sizes.get(top - 1), middles[top - 1], snowman.tickCount + partialTick);
        pose.translate(0.0F, middles[top] + hop, 0.0F);
        float size = sizes.get(top);
        scarf(snowman.scarf(), pose, buffer, light, size, sizes.get(top - 1));
        pose.mulPose(Axis.YP.rotationDegrees(-snowman.head(partialTick)));
        snow(pose, buffer, size, light);
        face(snowman, pose, buffer, light, size);
        hat(snowman, snowman.hat(), partialTick, pose, buffer, light, size);
        pose.popPose();
        super.render(snowman, entityYaw, partialTick, pose, buffer, light);
    }

    private static void snow(PoseStack pose, MultiBufferSource buffer, float size, int light) {
        // White on white can't be told apart: it is white on top and bluer the lower, however it has turned.
        float middle = pose.last().pose().m31();
        VertexConsumer vertices = new Shaded(buffer.getBuffer(RenderType.entityCutoutNoCull(SNOW)), middle - size * 0.5F, size);
        for (float[] box : BALL) {
            box(pose, vertices, -box[0] * size, -box[1] * size, -box[2] * size, box[0] * size, box[1] * size, box[2] * size, WHITE, light);
        }
    }

    /** Draws everything in the colour of snow at its height, whatever colour is asked for. */
    private static final class Shaded implements VertexConsumer {
        private static final int LOW = 0xFFB0C4DA, HIGH = 0xFFFAFDFF;

        private final VertexConsumer to;
        private final float from, high;
        private float y;

        private Shaded(VertexConsumer to, float from, float high) {
            this.to = to;
            this.from = from;
            this.high = high;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.y = y;
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            int colour = FastColor.ARGB32.lerp(Mth.clamp((y - from) / high, 0.0F, 1.0F), LOW, HIGH);
            to.setColor(FastColor.ARGB32.red(colour), FastColor.ARGB32.green(colour), FastColor.ARGB32.blue(colour), 255);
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

    /** How far before a ball's middle its snow ends, at this place of its front. */
    private static float front(float x, float y) {
        float far = 0.0F;
        for (float[] box : BALL) {
            if (Math.abs(x) < box[0] && Math.abs(y) < box[1]) {
                far = Math.max(far, box[2]);
            }
        }
        return far;
    }

    /** A lump of coal on the front of a ball of this size. */
    private static void lump(PoseStack pose, VertexConsumer vertices, float x, float y, float wide, float size, int light) {
        float from = front(x, y) * size, half = wide * size / 2.0F;
        box(pose, vertices, x * size - half, y * size - half, from - half, x * size + half, y * size + half, from + half * 0.9F, COAL, light);
    }

    private static void face(Snowman snowman, PoseStack pose, MultiBufferSource buffer, int light, float size) {
        VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(WOOL));
        if (snowman.has(Snowman.EYES)) {
            lump(pose, vertices, -0.19F, 0.13F, 0.13F, size, light);
            lump(pose, vertices, 0.19F, 0.13F, 0.13F, size, light);
        }
        if (snowman.has(Snowman.MOUTH)) {
            for (int tooth = -2; tooth <= 2; tooth++) {
                lump(pose, vertices, tooth * 0.115F, -0.28F + tooth * tooth * 0.028F, 0.075F, size, light);
            }
        }
        if (snowman.has(Snowman.NOSE)) {
            float from = 0.48F * size;
            for (int piece = 0; piece < 4; piece++) {
                float half = (0.08F - piece * 0.017F) * size, next = from + 0.13F * size;
                box(pose, vertices, -half, -0.03F * size - half, from, half, -0.03F * size + half, next, piece == 3 ? TIP : CARROT, light);
                from = next;
            }
        }
    }

    /** Buttons and arms, on the ball under its head. */
    private void body(Snowman snowman, PoseStack pose, MultiBufferSource buffer, int light, float size, float middle, float time) {
        pose.pushPose();
        pose.translate(0.0F, middle, 0.0F);
        if (snowman.has(Snowman.BUTTONS)) {
            VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(WOOL));
            for (int button = -1; button <= 1; button++) {
                lump(pose, vertices, 0.0F, button * 0.23F, 0.1F, size, light);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            if (!snowman.has(side < 0 ? Snowman.RIGHT : Snowman.LEFT)) {
                continue;
            }
            pose.pushPose();
            pose.translate(side * 0.42F * size, 0.12F * size, 0.0F);
            // They sway a little in the wind.
            pose.mulPose(Axis.ZP.rotationDegrees(side * (32.0F + Mth.sin(time * 0.05F + side) * 2.5F)));
            pose.mulPose(Axis.YP.rotationDegrees(side * -18.0F));
            float out = 0.72F * size + 0.12F, thick = 0.028F + 0.02F * size;
            VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(WOOD));
            bar(pose, vertices, side, 0.0F, out, thick, light);
            for (int twig = -1; twig <= 1; twig += 2) {
                pose.pushPose();
                pose.translate(side * out * 0.72F, 0.0F, 0.0F);
                pose.mulPose(Axis.ZP.rotationDegrees(side * twig * 42.0F));
                bar(pose, vertices, side, 0.0F, out * 0.3F, thick * 0.75F, light);
                pose.popPose();
            }
            if (side < 0 && !snowman.held().isEmpty()) {
                // Upright in its hand, whichever way the arm points.
                pose.translate(-out * 0.78F, 0.0F, 0.0F);
                pose.mulPose(Axis.YP.rotationDegrees(-18.0F));
                pose.mulPose(Axis.ZP.rotationDegrees(32.0F));
                float scale = 0.55F + size * 0.35F;
                pose.scale(scale, scale, scale);
                if (snowman.held().getItem() instanceof BlockItem lantern) {
                    BlockState hangs = lantern.getBlock().defaultBlockState().trySetValue(BlockStateProperties.HANGING, true);
                    pose.translate(-0.5F, -0.95F, -0.5F);
                    blocks.renderSingleBlock(hangs, pose, buffer, LightTexture.pack(15, LightTexture.sky(light)), OverlayTexture.NO_OVERLAY);
                } else {
                    // It is drawn aslant, and stands with its blade up.
                    pose.translate(0.0F, 0.2F, 0.0F);
                    pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
                    items.renderStatic(snowman.held(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffer, snowman.level(), snowman.getId());
                }
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void bar(PoseStack pose, VertexConsumer vertices, int side, float from, float to, float thick, int light) {
        box(pose, vertices, side < 0 ? -to : from, -thick, -thick, side < 0 ? -from : to, thick, thick, WHITE, light);
    }

    /** About its neck, and one end of it hangs down before the ball below. */
    private static void scarf(@Nullable DyeColor colour, PoseStack pose, MultiBufferSource buffer, int light, float size, float below) {
        if (colour == null) {
            return;
        }
        VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(WOOL));
        int wool = 0xFF000000 | colour.getTextureDiffuseColor(), dark = FestivalPropRenderer.shade(wool, 0.84F);
        float half = 0.44F * size, low = -0.52F * size, high = -0.34F * size, slim = 0.34F * size;
        box(pose, vertices, -half, low, -slim, half, high, slim, wool, light);
        box(pose, vertices, -slim, low + 0.002F, -half, slim, high - 0.002F, half, wool, light);
        // Over the shoulder and down.
        float left = 0.08F * size, right = 0.27F * size, shoulder = -0.5F * size + 0.11F * below, before = 0.5F * below + 0.01F, thick = 0.07F * size, end = shoulder - 0.5F * size;
        box(pose, vertices, left, shoulder - 0.002F, half - 0.05F, right, shoulder + thick, before + thick, wool, light);
        box(pose, vertices, left + 0.002F, end, before, right - 0.002F, shoulder, before + thick, wool, light);
        box(pose, vertices, left + 0.002F, end - 0.08F * size, before + 0.004F, right - 0.002F, end, before + thick - 0.004F, dark, light);
    }

    private void hat(Snowman snowman, ItemStack hat, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, float size) {
        if (hat.isEmpty()) {
            return;
        }
        pose.pushPose();
        if (hat.is(Items.BUCKET)) {
            // Upside down, and a little askew.
            pose.translate(0.0F, 0.3F * size, 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(-7.0F));
            VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(IRON));
            box(pose, vertices, -0.4F * size, 0.0F, -0.4F * size, 0.4F * size, 0.1F * size, 0.4F * size, 0xFFC8C8CE, light);
            box(pose, vertices, -0.35F * size, 0.1F * size, -0.35F * size, 0.35F * size, 0.34F * size, 0.35F * size, WHITE, light);
            box(pose, vertices, -0.29F * size, 0.34F * size, -0.29F * size, 0.29F * size, 0.56F * size, 0.29F * size, WHITE, light);
        } else {
            if (stand == null || stand.level() != snowman.level()) {
                stand = new ArmorStand(snowman.level(), 0.0, 0.0, 0.0);
                stand.setInvisible(true);
            }
            stand.setItemSlot(EquipmentSlot.HEAD, hat);
            float scale = size / HEAD * ROOMY;
            pose.scale(scale, scale, scale);
            pose.translate(0.0F, -HEAD_MIDDLE, 0.0F);
            stands.render(stand, 0.0F, partialTick, pose, buffer, light);
        }
        pose.popPose();
    }

    // ---- A box ----

    /** A box with its picture a pixel for each sixteenth of a block, so that a ball that grows has more of it and no bigger one. */
    private static void box(PoseStack pose, VertexConsumer vertices, float x0, float y0, float z0, float x1, float y1, float z1, int colour, int light) {
        PoseStack.Pose at = pose.last();
        float wide = Math.min(1.0F, x1 - x0), high = Math.min(1.0F, y1 - y0), long_ = Math.min(1.0F, z1 - z0);
        face(at, vertices, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, wide, high, colour, light);
        face(at, vertices, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, wide, high, colour, light);
        face(at, vertices, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, long_, high, colour, light);
        face(at, vertices, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, long_, high, colour, light);
        face(at, vertices, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, wide, long_, colour, light);
        face(at, vertices, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, wide, long_, colour, light);
    }

    private static void face(PoseStack.Pose at, VertexConsumer vertices, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
            int nx, int ny, int nz, float u, float v, int colour, int light) {
        corner(at, vertices, ax, ay, az, 0.0F, v, nx, ny, nz, colour, light);
        corner(at, vertices, bx, by, bz, u, v, nx, ny, nz, colour, light);
        corner(at, vertices, cx, cy, cz, u, 0.0F, nx, ny, nz, colour, light);
        corner(at, vertices, dx, dy, dz, 0.0F, 0.0F, nx, ny, nz, colour, light);
    }

    private static void corner(PoseStack.Pose at, VertexConsumer vertices, float x, float y, float z, float u, float v, int nx, int ny, int nz, int colour, int light) {
        vertices.addVertex(at, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, nx, ny, nz);
    }
}
