package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulState;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * What a king of Hueco Mundo wears ({@link io.github.masteryoga1.bleach.soul.HollowCrown}): a ring of bone spikes about the brow, two
 * great horns that sweep up from the temples, and a torn cape that hangs from a collar of bone, sways, and streams out behind a runner.
 */
public final class CrownLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/hollow_crown.png");
    /** The pieces of a horn, root to tip: wide, long, the turn forward, the turn outward, and where on the texture. */
    private static final float[][] HORN = {{3.0F, 4.0F, 0.2F, 1.15F, 32.0F}, {2.0F, 5.0F, 0.15F, -0.75F, 44.0F}, {1.0F, 4.0F, 0.1F, -0.45F, 52.0F}};
    private static final int SPIKES = 8, FALLS = 3;
    private static final float RING = 4.6F, PACE = 0.07F, SWAY = 0.035F, STREAM = 0.75F;

    private final ModelPart head, body;

    public CrownLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(BleachModelLayers.HOLLOW_CROWN);
        head = root.getChild("head");
        body = root.getChild("body");
    }

    /** The mesh on a 64 by 64 texture, in the frames of the player model's head and body. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-4.0F, -8.6F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.75F, 0.1F, 0.75F)), PartPose.ZERO);
        for (int i = 0; i < SPIKES; i++) {
            float turn = Mth.TWO_PI * i / SPIKES;
            // The one over the brow, which looks to -z, is the tallest.
            float tall = i == 0 ? 5.0F : i % 2 == 0 ? 4.0F : 3.0F;
            head.addOrReplaceChild("spike" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -tall, -1.0F, 2.0F, tall, 2.0F),
                            PartPose.offsetAndRotation(-Mth.sin(turn) * RING, -8.4F, -Mth.cos(turn) * RING, 0.22F, turn, 0.0F))
                    .addOrReplaceChild("tip", CubeListBuilder.create().texOffs(8, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                            PartPose.offsetAndRotation(0.0F, -tall + 0.2F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = head;
            for (float[] piece : HORN) {
                boolean root = horn == head;
                horn = horn.addOrReplaceChild("horn" + side, CubeListBuilder.create().mirror(side > 0).texOffs((int) piece[4], 0)
                                .addBox(-piece[0] / 2.0F, -piece[1], -piece[0] / 2.0F, piece[0], piece[1], piece[0]),
                        PartPose.offsetAndRotation(root ? side * 4.4F : 0.0F, root ? -5.5F : piece[0] == 2.0F ? -3.6F : -4.7F, root ? -1.0F : 0.0F,
                                piece[2], 0.0F, side * piece[3]));
            }
        }
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 50)
                .addBox(-6.0F, -1.0F, -3.0F, 12.0F, 3.0F, 6.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
        for (int i = 0; i < 5; i++) {
            body.addOrReplaceChild("collar" + i, CubeListBuilder.create().texOffs(12, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation((i - 2) * 2.6F, -1.0F, 3.0F - Math.abs(i - 2) * 0.6F, -0.45F, 0.0F, (i - 2) * 0.22F));
        }
        PartDefinition fall = body;
        for (int i = 0; i < FALLS; i++) {
            fall = fall.addOrReplaceChild("fall", CubeListBuilder.create().texOffs(0, 20 + 10 * i).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 8.0F, 1.0F,
                    new CubeDeformation(0.35F * i, 0.0F, 0.0F)), PartPose.offset(0.0F, i == 0 ? 0.0F : 7.9F, i == 0 ? 3.2F : 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        SoulAppearance look = ClientSouls.appearance(player);
        if (player.isInvisible() || look.state() != SoulState.HOLLOW || (look.bodyLook() & BodyRecord.LOOK_CROWN) == 0) {
            return;
        }
        head.copyFrom(getParentModel().head);
        body.copyFrom(getParentModel().body);
        ModelPart fall = body;
        for (int i = 0; i < FALLS; i++) {
            fall = fall.getChild("fall");
            fall.xRot = (i == 0 ? 0.1F + STREAM * Mth.clamp(limbSwingAmount, 0.0F, 1.0F) + (player.isCrouching() ? 0.25F : 0.0F) : 0.03F)
                    + Mth.sin(ageInTicks * PACE - i) * SWAY;
            fall.zRot = Mth.sin(ageInTicks * PACE * 0.7F - i) * SWAY * 0.6F;
        }
        var skin = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        head.render(poseStack, skin, packedLight, overlay);
        body.render(poseStack, skin, packedLight, overlay);
    }
}
