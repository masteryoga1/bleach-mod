package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.Sternritter;
import javax.annotation.Nullable;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A left hand that stands on its wrist, its palm before it with an eye in it: Pernida's true shape, a finger struck off it, and
 * what it raises out of the stone. Each finger has three joints.
 */
public final class PernidaHandModel extends Model {
    /** The forefinger, the thumb, the middle finger, the ring finger and the little one: the last are struck off first. */
    private static final String[] FINGERS = {"forefinger", "thumb", "middle_finger", "ring_finger", "little_finger"};
    /** Where each stands on the palm, how far aside it leans, and how long its joints are. */
    private static final float[] ASIDE = {-4.5F, -6.0F, -1.5F, 1.5F, 4.5F}, UP = {-12.0F, -4.5F, -12.0F, -12.0F, -12.0F},
            LEANS = {-0.10F, -0.95F, -0.02F, 0.06F, 0.16F}, LONG = {4.0F, 3.4F, 4.4F, 4.0F, 3.2F};
    private static final int JOINTS = 3;

    private final ModelPart root, wrist, cloak, palm;
    private final ModelPart[][] fingers = new ModelPart[FINGERS.length][JOINTS];

    public PernidaHandModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        cloak = root.getChild("cloak");
        wrist = root.getChild("wrist");
        palm = wrist.getChild("palm");
        for (int i = 0; i < FINGERS.length; i++) {
            ModelPart from = palm.getChild(FINGERS[i]);
            for (int j = 0; j < JOINTS; j++) {
                fingers[i][j] = from;
                from = j < JOINTS - 1 ? from.getChild("joint") : from;
            }
        }
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(0, 27).addBox(-5.0F, -5.0F, -3.0F, 10.0F, 5.0F, 6.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition wrist = root.addOrReplaceChild("wrist", CubeListBuilder.create().texOffs(0, 17)
                .addBox(-4.0F, -6.0F, -2.0F, 8.0F, 6.0F, 4.0F), PartPose.offset(0.0F, 21.0F, 0.0F));
        PartDefinition palm = wrist.addOrReplaceChild("palm", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6.0F, -12.0F, -2.5F, 12.0F, 12.0F, 5.0F), PartPose.offset(0.0F, -5.0F, 0.0F));
        for (int i = 0; i < FINGERS.length; i++) {
            PartDefinition from = palm;
            for (int j = 0; j < JOINTS; j++) {
                from = from.addOrReplaceChild(j == 0 ? FINGERS[i] : "joint", CubeListBuilder.create().texOffs(36, 7 * j)
                                .addBox(-1.5F, -LONG[i], -1.5F, 3.0F, LONG[i], 3.0F),
                        j == 0 ? PartPose.offset(ASIDE[i], UP[i], 0.0F) : PartPose.offset(0.0F, -LONG[i] + 0.3F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Sets how it stands: how far it leans over its palm, how far its fingers are bent (0 straight, 1 a fist) and spread, and how
     * many it has; each of them stirs a little by itself.
     */
    void stand(float lean, float bent, float spread, float stir, int count, boolean cloaked, float age) {
        cloak.visible = cloaked;
        // With no cloak about it, it stands on the ground itself.
        wrist.y = cloaked ? 21.0F : 24.0F;
        wrist.xRot = lean * 0.45F;
        wrist.zRot = 0.0F;
        palm.xRot = lean * 0.55F;
        for (int i = 0; i < FINGERS.length; i++) {
            fingers[i][0].visible = i < count;
            float curl = bent * 1.45F + 0.05F + stir * Mth.sin(age * 0.11F + i * 1.3F);
            for (int j = 0; j < JOINTS; j++) {
                fingers[i][j].xRot = i == 1 ? curl * 0.45F : curl;
                fingers[i][j].zRot = j == 0 ? LEANS[i] * (0.8F + spread) : i == 1 ? bent * 0.5F : 0.0F;
            }
        }
    }

    /** Bends one finger by itself. */
    private void point(int finger, float share) {
        for (ModelPart joint : fingers[finger]) {
            joint.xRot = Mth.lerp(share, joint.xRot, 0.0F);
        }
    }

    /** Sets it as one of the Sternritter that is this hand and does this now. */
    void setup(@Nullable Sternritter.Art art, float age, int count, float ageInTicks, float headPitch) {
        float pitch = headPitch * Mth.DEG_TO_RAD * 0.4F;
        if (art == null) {
            stand(0.12F + pitch, 0.04F, 0.2F, 0.07F, count, true, ageInTicks);
            return;
        }
        float told = Mth.clamp(age / Math.min(8.0F, art.tell()), 0.0F, 1.0F), done = Mth.clamp((age - art.tell()) / 3.0F, 0.0F, 1.0F);
        float share = told * (1.0F - Mth.clamp((age - (art.ticks() - 6.0F)) / 6.0F, 0.0F, 1.0F));
        float lean = 0.12F + pitch, bent = 0.04F, spread = 0.2F, stir = 0.07F, points = 0.0F;
        switch (art.pose()) {
            case POINT -> {
                lean = Mth.lerp(share, lean, 1.15F + pitch);
                bent = Mth.lerp(share, bent, 0.85F);
                points = share;
            }
            case SWING -> {
                lean = Mth.lerp(share, lean, Mth.lerp(done, -0.7F, 1.6F));
                spread = Mth.lerp(share, spread, 1.2F);
            }
            case GROUND -> {
                lean = Mth.lerp(share, lean, 1.0F);
                bent = Mth.lerp(share, bent, 0.45F);
                spread = Mth.lerp(share, spread, 1.6F);
            }
            case SPREAD -> {
                lean += share * 0.3F * Mth.sin(ageInTicks * 0.9F);
                spread = Mth.lerp(share, spread, 1.8F);
                stir = Mth.lerp(share, stir, 0.5F);
            }
            case LIFT -> {
                lean = Mth.lerp(share, lean, Mth.lerp(done, 0.5F, -0.25F));
                bent = Mth.lerp(share, bent, Mth.lerp(done, 0.9F, 0.3F));
                spread = Mth.lerp(share, spread, 1.0F);
            }
        }
        stand(lean, bent, spread, stir, count, true, ageInTicks * (stir > 0.2F ? 8.0F : 1.0F));
        point(0, points);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, int colour) {
        root.render(poseStack, consumer, packedLight, packedOverlay, colour);
    }
}
