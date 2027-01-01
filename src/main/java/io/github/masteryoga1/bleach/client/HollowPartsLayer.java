package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The parts a Hollow player has grown from the Hollows it devoured (see {@link HollowMutation}), each in the colours of
 * the kind it came from, for as long as the server shows them. They hang on the player model, or on the beast an Adjuchas
 * is drawn as (see {@link MenosPlayerRenderer}), so each body says by a {@link Frame} where its head, back, tail and limbs
 * are. The fists show on the first-person arm too (see {@link #renderFist}).
 */
public final class HollowPartsLayer<M extends EntityModel<AbstractClientPlayer>> extends RenderLayer<AbstractClientPlayer, M> {
    public static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/hollow_parts.png");

    /** How high the wings lift as they glide and how far they beat, and how they hang folded. */
    private static final float SPREAD_LIFT = 0.3F, BEAT = 0.12F, SPREAD_SWEEP = 0.25F, FOLDED = -1.15F, FOLDED_SWEEP = 0.35F;
    /** The fall in blocks a tick at which the wings are fully spread. */
    private static final float SPREAD_AT = 0.1F;
    private static final float TAIL_SWAY = 0.12F, FEELER_SWAY = 0.1F, SCUTTLE = 0.35F;

    /** A place on a body model: the part it moves with, and how far from that part's pivot, in pixels, and how turned, it is. */
    public record Place(ModelPart part, float x, float y, float z, float turn) {
        Place(ModelPart part) {
            this(part, 0.0F, 0.0F, 0.0F, 0.0F);
        }

        /** Into the space a group of parts hung here is made in. */
        void enter(PoseStack poseStack) {
            part.translateAndRotate(poseStack);
            poseStack.translate(x / 16.0F, y / 16.0F, z / 16.0F);
            if (turn != 0.0F) {
                poseStack.mulPose(Axis.XP.rotation(turn));
            }
        }
    }

    /** Where a body model bears each group of parts. */
    public record Frame(Place head, Place back, Place hips, Place tail, Place rightArm, Place leftArm, Place rightLeg,
                        Place leftLeg) {
        /** The player model's own, which the groups are made for. */
        static Frame of(PlayerModel<?> model) {
            return new Frame(new Place(model.head), new Place(model.body), new Place(model.body),
                    new Place(model.body, 0.0F, 11.0F, 2.0F, 0.0F),
                    new Place(model.rightArm), new Place(model.leftArm), new Place(model.rightLeg), new Place(model.leftLeg));
        }

        /** The Adjuchas's: it goes on all fours, so its back lies flat, and its forelegs bear the fists. */
        static Frame of(AdjuchasModel<?> model) {
            ModelPart root = model.root();
            return new Frame(new Place(root.getChild("head"), 0.0F, 4.5F, -1.0F, 0.0F),
                    new Place(root.getChild("body"), 0.0F, -2.0F, -6.0F, Mth.HALF_PI),
                    // The spider's legs, made to hang at the hips of one who stands, hang at its flanks.
                    new Place(root.getChild("body"), 0.0F, -9.0F, 0.0F, 0.0F),
                    new Place(root.getChild("body"), 0.0F, -2.0F, 9.0F, 0.0F),
                    new Place(root.getChild("right_front_leg"), 1.0F, -1.0F, 0.0F, 0.0F),
                    new Place(root.getChild("left_front_leg"), -1.0F, -1.0F, 0.0F, 0.0F),
                    new Place(root.getChild("right_hind_leg"), 0.0F, -2.0F, 0.0F, 0.0F),
                    new Place(root.getChild("left_hind_leg"), 0.0F, -2.0F, 0.0F, 0.0F));
        }
    }

    /** The last fists baked, for the first-person arm; built again with every resource reload. */
    @Nullable
    private static ModelPart rightFist, leftFist;

    private final Function<M, Frame> frame;
    private final ModelPart head, wings, shell, spider, rightArm, leftArm, rightLeg, leftLeg, venomTail, lizardTail;

    public HollowPartsLayer(RenderLayerParent<AbstractClientPlayer, M> parent, EntityModelSet models, Function<M, Frame> frame) {
        super(parent);
        this.frame = frame;
        ModelPart root = models.bakeLayer(BleachModelLayers.HOLLOW_PARTS);
        head = root.getChild("feelers");
        wings = root.getChild("wings");
        shell = root.getChild("shell");
        spider = root.getChild("spider");
        rightArm = root.getChild("right_fist");
        leftArm = root.getChild("left_fist");
        rightLeg = root.getChild("right_hound");
        leftLeg = root.getChild("left_hound");
        venomTail = root.getChild("venom_tail");
        lizardTail = root.getChild("lizard_tail");
        rightFist = rightArm;
        leftFist = leftArm;
    }

    /** The mesh on a 64 by 64 texture, each group measured from the pivot of the player model's part that bears it. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition feelers = root.addOrReplaceChild("feelers", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition wings = root.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition spider = root.addOrReplaceChild("spider", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            boolean mirror = side > 0;
            feelers.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror).texOffs(0, 0)
                            .addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.0F, -7.5F, -3.0F, 0.35F, 0.0F, side * 0.35F))
                    .addOrReplaceChild("tip", CubeListBuilder.create().mirror(mirror).texOffs(4, 0)
                                    .addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                            PartPose.offsetAndRotation(0.0F, -6.7F, 0.0F, 0.9F, 0.0F, side * 0.3F));
            wings.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 8).addBox(side < 0 ? -16.0F : 0.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F)
                    .texOffs(0, 10).addBox(side < 0 ? -16.0F : 0.0F, 0.0F, 0.0F, 16.0F, 10.0F, 0.0F),
                    PartPose.offset(side * 1.5F, 1.5F, 2.8F));
            for (int pair = 0; pair < 2; pair++) {
                spider.addOrReplaceChild(name + pair, CubeListBuilder.create().mirror(mirror).texOffs(44, 20)
                                .addBox(side < 0 ? -8.0F : 0.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F),
                        PartPose.offsetAndRotation(side * 2.5F, 9.5F + pair, 2.0F, 0.0F, side * (pair == 0 ? -0.3F : -0.95F),
                                side * (pair == 0 ? -0.7F : -0.5F)))
                        .addOrReplaceChild("shin", CubeListBuilder.create().mirror(mirror).texOffs(44, 22)
                                        .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                                PartPose.offsetAndRotation(side * 7.5F, 0.0F, 0.0F, 0.0F, 0.0F, side * (pair == 0 ? 0.55F : 0.35F)));
            }
            root.addOrReplaceChild(name + "_fist", CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 20).addBox(side < 0 ? -4.0F : -2.0F, 5.5F, -3.0F, 6.0F, 6.0F, 6.0F)
                    .texOffs(24, 20).addBox(side < 0 ? -3.5F : -1.5F, 2.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.ZERO);
            root.addOrReplaceChild(name + "_hound", CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 32).addBox(-2.5F, -0.2F, -2.5F, 5.0F, 7.0F, 5.0F)
                    .texOffs(20, 32).addBox(-1.0F, 5.5F, 1.8F, 2.0F, 4.0F, 2.0F)
                    .texOffs(28, 32).addBox(-2.5F, 10.2F, -4.5F, 5.0F, 2.0F, 7.0F), PartPose.ZERO);
        }
        root.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.5F, -0.6F, 1.6F, 9.0F, 11.0F, 3.0F)
                .texOffs(60, 0).addBox(-0.5F, 0.5F, 4.6F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 0).addBox(-0.5F, 4.0F, 4.6F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 0).addBox(-0.5F, 7.5F, 4.6F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 0).addBox(-4.0F, -2.2F, 2.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 0).addBox(3.0F, -2.2F, 2.5F, 1.0F, 2.0F, 1.0F), PartPose.ZERO);
        // A positive turn about x lifts what runs back along z, so each tail hangs first and then curls up.
        root.addOrReplaceChild("venom_tail", CubeListBuilder.create().texOffs(0, 44)
                        .addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F), PartPose.rotation(-0.75F, 0.0F, 0.0F))
                .addOrReplaceChild("mid", CubeListBuilder.create().texOffs(18, 44)
                        .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.55F, 0.0F, 0.0F))
                .addOrReplaceChild("tip", CubeListBuilder.create()
                                .texOffs(34, 44).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F)
                                .texOffs(46, 44).addBox(-0.5F, -0.5F, 3.0F, 1.0F, 1.0F, 3.0F),
                        PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.9F, 0.0F, 0.0F));
        root.addOrReplaceChild("lizard_tail", CubeListBuilder.create().texOffs(0, 53)
                        .addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 6.0F), PartPose.rotation(-0.9F, 0.0F, 0.0F))
                .addOrReplaceChild("mid", CubeListBuilder.create().texOffs(18, 53)
                        .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.4F, 0.0F, 0.0F))
                .addOrReplaceChild("tip", CubeListBuilder.create().texOffs(34, 53)
                        .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.5F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        int look = ClientSouls.appearance(player).hollowLook();
        if ((look & HollowMutation.LOOK_MASK) == 0 || player.isInvisible()) {
            return;
        }
        Frame body = frame.apply(getParentModel());
        VertexConsumer skin = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        float sway = Mth.sin(ageInTicks * 0.09F);
        if (shows(look, HollowMutation.FEELERS)) {
            pose(head, "right").zRot -= FEELER_SWAY * sway;
            pose(head, "left").zRot -= FEELER_SWAY * Mth.sin(ageInTicks * 0.11F);
            draw(body.head, head, poseStack, skin, packedLight, overlay);
        }
        // Its second release has wings of its own.
        if (shows(look, HollowMutation.WINGS) && (look & HollowPlayerLogic.LOOK_SEGUNDA) == 0) {
            float spread = !HollowGlide.aloft(player) ? 0.0F
                    : Mth.clamp((float) (player.yOld - player.getY()) / SPREAD_AT, 0.0F, 1.0F);
            float lift = Mth.lerp(spread, FOLDED + 0.04F * sway, SPREAD_LIFT + BEAT * Mth.sin(ageInTicks * 0.35F));
            float sweep = Mth.lerp(spread, FOLDED_SWEEP, SPREAD_SWEEP);
            // The right wing reaches to -x, so a positive turn about z raises its tip; the left wing's is the other way.
            pose(wings, "right").setRotation(0.0F, sweep, lift);
            pose(wings, "left").setRotation(0.0F, -sweep, -lift);
            draw(body.back, wings, poseStack, skin, packedLight, overlay);
        }
        if (shows(look, HollowMutation.CARAPACE)) {
            draw(body.back, shell, poseStack, skin, packedLight, overlay);
        }
        if (shows(look, HollowMutation.SPIDER_LEGS)) {
            for (int pair = 0; pair < 2; pair++) {
                float step = Mth.cos(limbSwing * 0.9F + pair * Mth.PI) * SCUTTLE * Math.min(1.0F, limbSwingAmount) + 0.04F * sway;
                pose(spider, "right" + pair).yRot += step;
                pose(spider, "left" + pair).yRot += step;
            }
            draw(body.hips, spider, poseStack, skin, packedLight, overlay);
        }
        if (shows(look, HollowMutation.FISTS)) {
            draw(body.rightArm, rightArm, poseStack, skin, packedLight, overlay);
            draw(body.leftArm, leftArm, poseStack, skin, packedLight, overlay);
        }
        if (shows(look, HollowMutation.HOUND_LEGS)) {
            draw(body.rightLeg, rightLeg, poseStack, skin, packedLight, overlay);
            draw(body.leftLeg, leftLeg, poseStack, skin, packedLight, overlay);
        }
        for (ModelPart tail : new ModelPart[] {venomTail, lizardTail}) {
            if (shows(look, tail == venomTail ? HollowMutation.VENOM_TAIL : HollowMutation.CAST_TAIL)) {
                tail.resetPose();
                tail.yRot = TAIL_SWAY * sway;
                tail.xRot += 0.4F * Math.min(1.0F, limbSwingAmount);
                pose(tail, "mid").yRot = 2.0F * TAIL_SWAY * Mth.sin(ageInTicks * 0.09F - 0.6F);
                draw(body.tail, tail, poseStack, skin, packedLight, overlay);
            }
        }
    }

    private static boolean shows(int look, HollowMutation part) {
        return (look & part.lookBit()) != 0;
    }

    /** A child of this group, back in the pose it was made in. */
    private static ModelPart pose(ModelPart group, String child) {
        ModelPart part = group.getChild(child);
        part.resetPose();
        return part;
    }

    private static void draw(Place place, ModelPart group, PoseStack poseStack, VertexConsumer skin, int light, int overlay) {
        poseStack.pushPose();
        place.enter(poseStack);
        group.render(poseStack, skin, light, overlay);
        poseStack.popPose();
    }

    static boolean showsFists(AbstractClientPlayer player) {
        return shows(ClientSouls.appearance(player).hollowLook(), HollowMutation.FISTS);
    }

    /** A Brute's fist over the first-person arm, posed as that arm is, if its owner wears them. */
    static void renderFist(AbstractClientPlayer player, ModelPart arm, boolean right, PoseStack poseStack,
                           MultiBufferSource buffer, int light) {
        ModelPart fist = right ? rightFist : leftFist;
        if (fist != null && showsFists(player)) {
            draw(new Place(arm), fist, poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                    OverlayTexture.NO_OVERLAY);
        }
    }
}
