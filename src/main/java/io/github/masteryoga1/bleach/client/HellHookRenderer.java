package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellHook;
import io.github.masteryoga1.bleach.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The hook of a Chain of Hell, a weight of black iron with three claws, and the chain from it to its thrower's hand. */
public final class HellHookRenderer extends EntityRenderer<HellHook> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/hell_hook.png");
    /** Frames in which one was drawn with its chain since the game started, for the smoke test. */
    static int drawn;

    private final ModelPart hook;

    public HellHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        hook = context.bakeLayer(BleachModelLayers.HELL_HOOK);
    }

    /** Its point along +z. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("weight", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 5.0F),
                PartPose.ZERO);
        for (int i = 0; i < 3; i++) {
            PartDefinition arm = root.addOrReplaceChild("arm_" + i, CubeListBuilder.create().texOffs(0, 8)
                    .addBox(-0.5F, 1.0F, 0.5F, 1.0F, 4.0F, 1.0F), PartPose.rotation(0.35F, 0.0F, i * Mth.TWO_PI / 3.0F));
            arm.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(4, 8).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 1.0F, 4.0F),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.8F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void render(HellHook entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        Player owner = entity.owner();
        if (owner == null) {
            return;
        }
        Vec3 hand = hand(owner, partialTick).subtract(entity.getPosition(partialTick));
        HellChain.draw(poseStack, buffer, hand, Vec3.ZERO, packedLight);
        poseStack.pushPose();
        // Its point away from the hand.
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(-hand.x, -hand.z)));
        poseStack.mulPose(Axis.XP.rotation((float) Mth.atan2(hand.y, hand.horizontalDistance())));
        hook.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(SKIN)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        drawn++;
    }

    /** Where the hand that holds the chain is: before a player's own eyes as they see it, and at their side for others. */
    private Vec3 hand(Player owner, float partialTick) {
        boolean main = owner.getMainHandItem().is(ModItems.CHAIN_OF_HELL.get());
        float side = owner.getMainArm() == HumanoidArm.RIGHT == main ? 1.0F : -1.0F;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.getCameraType().isFirstPerson() && owner == minecraft.player) {
            Vec3 near = entityRenderDispatcher.camera.getNearPlane().getPointOnPlane(side * 0.6F, -0.55F)
                    .scale(960.0 / entityRenderDispatcher.options.fov().get());
            return owner.getEyePosition(partialTick).add(near);
        }
        float yaw = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw), out = side * 0.35 * owner.getScale(), fore = 0.5 * owner.getScale();
        return owner.getPosition(partialTick).add(-cos * out - sin * fore, owner.getBbHeight() * (owner instanceof AbstractClientPlayer
                && owner.isCrouching() ? 0.42 : 0.5), -sin * out + cos * fore);
    }

    @Override
    public ResourceLocation getTextureLocation(HellHook entity) {
        return SKIN;
    }
}
