package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.story.Nemurazu;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The giant owl: round as a barrel, a mask of bone with two great eyes whose lids are heavy, and wings that fold about him. */
public final class NemurazuModel extends HierarchicalModel<Nemurazu> {
    private final ModelPart root, body, head, lidRight, lidLeft, beak, tail, footRight, footLeft;
    private final ModelPart[] wings = new ModelPart[2], tips = new ModelPart[2];
    /** How his wings are now and how he leans, which goes over softly into what is next. */
    private float open, wrap, lean, lids;

    public NemurazuModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        lidRight = head.getChild("lid_right");
        lidLeft = head.getChild("lid_left");
        beak = head.getChild("beak");
        tail = body.getChild("tail");
        footRight = root.getChild("foot_right");
        footLeft = root.getChild("foot_left");
        wings[0] = body.getChild("wing_right");
        wings[1] = body.getChild("wing_left");
        tips[0] = wings[0].getChild("tip");
        tips[1] = wings[1].getChild("tip");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 26).addBox(-8.0F, -17.0F, -7.0F, 16.0F, 18.0F, 14.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -12.0F, -6.5F, 16.0F, 12.0F, 13.0F)
                .texOffs(60, 0).addBox(-7.0F, -11.0F, -7.5F, 14.0F, 11.0F, 1.0F), PartPose.offset(0.0F, -16.0F, -0.5F));
        head.addOrReplaceChild("tuft_right", CubeListBuilder.create().texOffs(72, 14).addBox(-1.5F, -6.0F, -1.0F, 3.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(-6.0F, -11.0F, -4.0F, -0.15F, 0.0F, -0.45F));
        head.addOrReplaceChild("tuft_left", CubeListBuilder.create().texOffs(72, 14).mirror().addBox(-1.5F, -6.0F, -1.0F, 3.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(6.0F, -11.0F, -4.0F, -0.15F, 0.0F, 0.45F));
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(60, 14).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 4.0F, 2.0F), PartPose.offset(0.0F, -5.0F, -7.3F));
        // They hang from their upper edge, and are drawn as long as the eyes are shut.
        head.addOrReplaceChild("lid_right", CubeListBuilder.create().texOffs(84, 14).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 6.0F, 1.0F), PartPose.offset(-3.5F, -9.5F, -7.35F));
        head.addOrReplaceChild("lid_left", CubeListBuilder.create().texOffs(84, 14).mirror().addBox(-3.0F, 0.0F, -0.5F, 6.0F, 6.0F, 1.0F), PartPose.offset(3.5F, -9.5F, -7.35F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(64, 60).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 9.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 6.5F, 0.9F, 0.0F, 0.0F));
        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? -1.0F : 1.0F;
            PartDefinition wing = body.addOrReplaceChild(side == 0 ? "wing_right" : "wing_left", CubeListBuilder.create().texOffs(0, 60).mirror(side == 1).addBox(side == 0 ? -12.0F : 0.0F, 0.0F, -1.0F, 12.0F, 16.0F, 2.0F), PartPose.offset(out * 8.0F, -16.0F, 0.0F));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(30, 60).mirror(side == 1).addBox(side == 0 ? -15.0F : 0.0F, 0.0F, -0.9F, 15.0F, 14.0F, 2.0F), PartPose.offset(out * 12.0F, 0.0F, 0.0F));
            root.addOrReplaceChild(side == 0 ? "foot_right" : "foot_left", CubeListBuilder.create().texOffs(62, 24).mirror(side == 1).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F).texOffs(76, 24).addBox(-3.0F, 3.0F, -5.0F, 6.0F, 1.0F, 6.0F), PartPose.offset(out * 4.0F, 20.0F, -1.0F));
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Nemurazu owl, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - Mth.floor(ageInTicks), at = owl.shown(partial);
        NemurazuRenderer.Pose pose = NemurazuRenderer.pose(owl, partial);
        open = pose.open();
        wrap = pose.wrap();
        lean = pose.lean();
        lids = pose.lids();
        // Now and then he blinks, slowly.
        float blink = Mth.clamp(1.0F - Math.abs(ageInTicks % 97.0F - 6.0F) / 5.0F, 0.0F, 1.0F);
        float shut = Math.max(0.02F, Math.max(lids, owl.lids() > 0.05F ? blink : 0.0F));
        lidRight.yScale = lidLeft.yScale = shut;
        body.xRot = lean;
        head.xRot = -lean * 0.85F;
        float flap = Mth.sin(ageInTicks * 0.42F);
        boolean swoops = owl.doing() == Nemurazu.Doing.SWOOPS, shakes = owl.doing() == Nemurazu.Doing.SHEDS;
        float breath = Mth.sin(ageInTicks * (owl.isAsleep() ? 0.07F : owl.doing() == Nemurazu.Doing.RESTS ? 0.35F : 0.1F));
        if (!owl.flies()) {
            body.xScale = body.zScale = 1.0F + 0.02F * breath;
            head.y += 0.4F * breath;
            head.zRot = Mth.sin(ageInTicks * 0.05F) * 0.08F;
        }
        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? 1.0F : -1.0F;
            // Shut, they lie along his sides to the back, the tips folded under; open, they beat; wrapped, they meet before him.
            float shutTurn = 1.45F, wrapTurn = -1.42F;
            wings[side].yRot = out * Mth.lerp(wrap, Mth.lerp(open, shutTurn, 0.15F), wrapTurn);
            tips[side].yRot = out * Mth.lerp(wrap, Mth.lerp(open, -2.9F, 0.12F), side == 0 ? -1.62F : -1.5F);
            float beat = swoops ? 0.15F : shakes ? Mth.sin(ageInTicks * 1.7F) * 0.35F + 0.5F : 0.35F + flap * 0.65F;
            wings[side].zRot = out * open * beat;
            tips[side].zRot = out * open * (swoops ? 0.05F : shakes ? 0.1F : Mth.sin(ageInTicks * 0.42F - 0.8F) * 0.45F);
        }
        if (owl.doing() == Nemurazu.Doing.SWELLS) {
            float swollen = Mth.clamp(at / Nemurazu.SWELLS, 0.0F, 1.0F), big = 1.0F + 0.28F * swollen;
            body.xScale = body.zScale = big;
            body.zRot = Mth.sin(ageInTicks * 2.2F) * 0.03F * swollen;
            head.xRot -= 0.3F * swollen;
            beak.xRot = -0.1F;
        } else if (owl.doing() == Nemurazu.Doing.RESTS && at < 10.0F) {
            // It has just come out of him.
            beak.xRot = -0.5F * (1.0F - at / 10.0F);
        }
        if (owl.isAsleep() || owl.doing() == Nemurazu.Doing.NODS) {
            // His head sinks, and comes up again with a start, unless he sleeps.
            float nod = owl.isAsleep() ? 1.0F : 0.5F + 0.5F * Mth.sin(at * 0.16F);
            head.xRot += 0.35F * nod;
            head.y += 1.5F * nod;
        }
        head.yRot = owl.flies() ? 0.0F : Mth.sin(ageInTicks * 0.03F) * 0.25F * (1.0F - wrap) * (owl.isAsleep() ? 0.0F : 1.0F);
        // In his feathers only his eyes look out over them.
        head.y += 6.0F * wrap;
        tail.xRot = 0.9F - 0.6F * open;
        footRight.visible = footLeft.visible = !owl.isAsleep();
        footRight.xRot = footLeft.xRot = open * 0.7F;
        if (owl.isAsleep()) {
            body.y += 3.0F;
        }
    }
}
