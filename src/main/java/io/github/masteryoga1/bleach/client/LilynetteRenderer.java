package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Lilynette;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lilynette: a humanoid's parts posed by hand, as a humanoid's model takes only the living. No name is drawn over her. */
public final class LilynetteRenderer extends EntityRenderer<Lilynette> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/lilynette.png");
    /**
     * Each state's pose, taken at once as vanilla's sneak is: how far her hips sink, in pixels; how far she leans forward
     * from them, and nods; how her left arm turns about each axis, her right as in a mirror; how far her shoulders drop, in
     * pixels; and her right and left leg's swing. She stands with folded arms, kicks, ducks with her hands on her ears,
     * laughs with her head back, and scolds, or waves one of them, with her hands on her hips.
     */
    private static final float[][] POSES = {{0.0F, 0.0F, 0.0F, -1.15F, 1.0F, 0.25F, 1.0F, 0.0F, 0.0F},
            {0.0F, -0.22F, 0.15F, 0.5F, 0.0F, -0.5F, 0.0F, -1.25F, 0.22F},
            {5.5F, 0.65F, 0.1F, -2.55F, 0.0F, 0.12F, 4.0F, -1.05F, -1.05F},
            {0.0F, -0.12F, -0.3F, 0.35F, 0.0F, -0.75F, 0.0F, 0.0F, 0.0F},
            {0.0F, 0.2F, 0.0F, 0.35F, 0.0F, -0.75F, 0.0F, 0.1F, -0.1F},
            {0.0F, 0.0F, 0.0F, 0.35F, 0.0F, -0.75F, 0.0F, 0.0F, 0.0F}};
    /** How many times she has been drawn ducking since the game started, for the smoke test. */
    static int ducksDrawn;

    private final ModelPart root;

    public LilynetteRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.3F;
        root = context.bakeLayer(BleachModelLayers.LILYNETTE);
    }

    /** On her head: her hair, her mask's cap, its plate over her left eye, its whole horn at her right and the stump. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = mesh.getRoot().getChild("head");
        head.addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F))
                .texOffs(0, 32).addBox(-5.0F, -9.2F, -5.0F, 10.0F, 4.0F, 10.0F)
                .texOffs(40, 32).addBox(0.1F, -5.4F, -5.2F, 5.0F, 5.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("horn", CubeListBuilder.create().texOffs(0, 48).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(-4.6F, -8.0F, 0.0F, 0.0F, 0.0F, -0.6F)).addOrReplaceChild("tip",
                CubeListBuilder.create().texOffs(12, 48).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.0F, 0.0F, 0.5F));
        head.addOrReplaceChild("stump", CubeListBuilder.create().texOffs(20, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 2.0F,
                3.0F), PartPose.offsetAndRotation(4.6F, -8.0F, 0.0F, 0.0F, 0.0F, 0.6F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** As a mob's model is drawn: turned to its yaw, flipped upright, and stood on its feet. */
    @Override
    public void render(Lilynette her, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        float yaw = Mth.rotLerp(partialTick, her.yRotO, her.getYRot());
        pose(her, yaw, partialTick);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        root.render(poseStack, buffer.getBuffer(RenderType.entityCutout(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        ducksDrawn += her.state() == Lilynette.DUCKS ? 1 : 0;
    }

    /** Standing, her legs go as she does, and she looks at whoever is within 10 blocks, from 12 off; he beaten, at him. */
    private void pose(Lilynette her, float bodyYaw, float partialTick) {
        float[] now = POSES[her.state()];
        float turn = 0.0F, nod = now[2], stride = 0.0F;
        if (her.state() == Lilynette.STANDS || her.state() >= Lilynette.SCOLDS) {
            LivingEntity near = her.state() == Lilynette.STANDS ? her.level().getNearestPlayer(her, 12.0) : her.by();
            if (near != null) {
                Vec3 way = near.getEyePosition(partialTick).subtract(her.getEyePosition(partialTick));
                float heeds = Math.min(1.0F, 6.0F - near.distanceTo(her) / 2.0F);
                float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
                turn = heeds * Mth.clamp(Mth.wrapDegrees(yaw - bodyYaw), -70.0F, 70.0F) * Mth.DEG_TO_RAD;
                nod = heeds * Mth.clamp((float) Mth.atan2(-way.y, way.horizontalDistance()), -0.7F, 0.7F);
            }
            stride = Mth.cos((her.tickCount + partialTick) * 0.6662F)
                    * (float) Math.min(1.0, 4.0 * her.position().subtract(her.xo, her.yo, her.zo).horizontalDistance());
        }
        put("head", 0.0F, 0.0F, now, nod, turn, 0.0F);
        put("body", 0.0F, 0.0F, now, now[1], 0.0F, 0.0F);
        put("right_arm", -5.0F, 2.0F + now[6], now, now[3], -now[4], -now[5]);
        put("left_arm", 5.0F, 2.0F + now[6], now, now[3], now[4], her.state() != Lilynette.WAVES ? now[5]
                : 0.3F * Mth.sin((her.tickCount + partialTick) * 0.6F) - 2.6F);
        put("right_leg", -1.9F, 12.0F, now, now[7] + stride, 0.0F, 0.0F);
        put("left_leg", 1.9F, 12.0F, now, now[8] - stride, 0.0F, 0.0F);
    }

    /** Puts a part this far aside and down from her neck, along her back as it sinks and leans, turned so. */
    private void put(String part, float aside, float down, float[] now, float xRot, float yRot, float zRot) {
        ModelPart it = root.getChild(part);
        it.setPos(aside, 12.0F + now[0] - (12.0F - down) * Mth.cos(now[1]), -(12.0F - down) * Mth.sin(now[1]));
        it.setRotation(xRot, yRot, zRot);
    }

    @Override
    public ResourceLocation getTextureLocation(Lilynette her) {
        return TEXTURE;
    }
}
