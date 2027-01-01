package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A little spirit, with what shines of it, its ribbon, and over its head the bubble with what it would love to eat. The
 * unaware never see it, as with every spirit (see {@code EntityRenderDispatcherMixin}).
 */
public final class SpiritPetRenderer extends EntityRenderer<SpiritPet> {
    private static final ResourceLocation BUBBLE = texture("bubble");
    /** How many ticks lie between two blinks, and how many one takes. */
    private static final int BLINKS = 90, BLINK = 4;
    /** How near the eye must be for the bubble to be drawn. */
    private static final double BUBBLE_RANGE = 24.0;

    private final Map<PetKind, SpiritPetModel> models = new EnumMap<>(PetKind.class);
    private final Map<PetKind, ResourceLocation[]> textures = new EnumMap<>(PetKind.class);
    private final ItemRenderer items;

    public SpiritPetRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
        this.shadowRadius = 0.25F;
        EntityModelSet layers = context.getModelSet();
        for (PetKind kind : PetKind.values()) {
            models.put(kind, new SpiritPetModel(layers.bakeLayer(BleachModelLayers.SPIRIT_PETS.get(kind)), kind));
            String name = kind.getSerializedName();
            textures.put(kind, new ResourceLocation[] {texture(name), texture(name + "_blink"), texture(name + "_glow")});
        }
    }

    private static ResourceLocation texture(String name) {
        return BleachMod.id("textures/entity/pet/" + name + ".png");
    }

    @Override
    public void render(SpiritPet pet, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float trick = pet.trick <= 0 ? 0.0F : 1.0F - (pet.trick - partialTick) / SpiritPet.TRICK_TICKS;
        poseStack.translate(0.0F, Mth.sin(trick * Mth.PI) * 0.7F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, pet.yRotO, pet.getYRot()) + trick * 720.0F));
        DanceGuests.sway(pet, poseStack, partialTick);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        draw(pet, partialTick, poseStack, buffer, packedLight);
        poseStack.popPose();
        if (pet.wants() && entityRenderDispatcher.distanceToSqr(pet) < BUBBLE_RANGE * BUBBLE_RANGE) {
            bubble(pet, partialTick, poseStack, buffer);
        }
        super.render(pet, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void draw(SpiritPet pet, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        PetKind kind = pet.kind();
        SpiritPetModel model = models.get(kind);
        ResourceLocation[] sheets = textures.get(kind);
        float age = pet.tickCount + partialTick;
        model.setupAnim(pet, pet.walk.position(partialTick), pet.walk.speed(partialTick), age,
                Mth.lerp(partialTick, pet.headYawO, pet.headYaw), Mth.lerp(partialTick, pet.headPitchO, pet.headPitch));
        boolean shut = pet.isAsleep() || (pet.tickCount + pet.getId() * 37) % BLINKS < BLINK;
        // The flame is its own light, and seen through a little.
        boolean flame = burns(pet);
        model.show(false);
        ResourceLocation sheet = sheets[shut ? 1 : 0];
        model.renderToBuffer(poseStack, flame ? new Shadeless(buffer.getBuffer(RenderType.entityTranslucent(sheet))) : buffer.getBuffer(RenderType.entityCutoutNoCull(sheet)),
                flame ? LightTexture.FULL_BRIGHT : packedLight, OverlayTexture.NO_OVERLAY);
        if (!flame) {
            model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(sheets[2])), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        if (pet.ribbon() != Pet.NO_RIBBON) {
            model.show(true);
            model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(sheets[0])), packedLight, OverlayTexture.NO_OVERLAY, 0xFF000000 | pet.ribbon());
        }
        model.show(false);
    }

    /** What it thinks of, in a bubble that faces the eye. */
    private void bubble(SpiritPet pet, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();
        poseStack.translate(0.0, pet.getBbHeight() + (burns(pet) ? 0.62 : 0.42) + Mth.sin((pet.tickCount + partialTick) * 0.1F) * 0.03, 0.0);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.scale(0.8F, 0.8F, 0.8F);
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer paper = buffer.getBuffer(RenderType.entityCutoutNoCull(BUBBLE));
        corner(paper, pose, -0.34F, -0.36F, 0.0F, 1.0F);
        corner(paper, pose, 0.34F, -0.36F, 1.0F, 1.0F);
        corner(paper, pose, 0.34F, 0.32F, 1.0F, 0.0F);
        corner(paper, pose, -0.34F, 0.32F, 0.0F, 0.0F);
        poseStack.translate(0.0F, 0.06F, 0.02F);
        poseStack.scale(0.36F, 0.36F, 0.02F);
        items.renderStatic(new ItemStack(pet.kind().snack()), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffer, pet.level(), 0);
        poseStack.popPose();
    }

    /** The flame's own tip is as high as another's bubble. */
    private static boolean burns(SpiritPet pet) {
        return pet.kind() == PetKind.WISP;
    }

    private static void corner(VertexConsumer paper, PoseStack.Pose pose, float x, float y, float u, float v) {
        paper.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritPet pet) {
        return textures.get(pet.kind())[0];
    }

    /** Draws all sides as bright as the one that faces up. */
    private record Shadeless(VertexConsumer to) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            to.setColor(red, green, blue, alpha);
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
            to.setNormal(0.0F, 1.0F, 0.0F);
            return this;
        }
    }
}
