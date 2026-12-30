package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Gerard;
import io.github.masteryoga1.bleach.entity.Haschwalth;
import io.github.masteryoga1.bleach.entity.LilleBarro;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.entity.Yhwach;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A Sternritter's body: a player's, with the hair of its own on its head, holding itself as its art asks. */
public final class SternritterModel<T extends Sternritter> extends PlayerModel<T> {
    /** Its medallion, in the hand it holds out with it. */
    private final ModelPart medallion;
    /** Lille Barro's left eye, open; null on the others. */
    @Nullable
    private final ModelPart openEye;
    /** Gerard's sword, as it is and as it shines; null on the others. */
    @Nullable
    private final ModelPart sword, shining;
    /** Yhwach's eyes as The Almighty opens them, and shut; null on the others. */
    @Nullable
    private final ModelPart almighty, lids;

    public SternritterModel(ModelPart root) {
        super(root, false);
        medallion = rightArm.getChild("medallion");
        openEye = head.hasChild("open_eye") ? head.getChild("open_eye") : null;
        sword = rightArm.hasChild("sword") ? rightArm.getChild("sword") : null;
        shining = rightArm.hasChild("shining") ? rightArm.getChild("shining") : null;
        almighty = head.hasChild("almighty") ? head.getChild("almighty") : null;
        lids = head.hasChild("lids") ? head.getChild("lids") : null;
    }

    /** Bazz-B's mohawk, from the brow to the nape. */
    public static LayerDefinition bazzB() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-1.0F, -13.0F, -4.5F, 2.0F, 5.0F, 10.0F));
    }

    /** Bambietta's hair, down her back and before her shoulders. */
    public static LayerDefinition bambietta() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -7.0F, 2.5F, 9.0F, 15.0F, 2.0F)
                .texOffs(24, 64).addBox(-5.0F, -7.0F, -2.5F, 1.0F, 13.0F, 4.0F).addBox(4.0F, -7.0F, -2.5F, 1.0F, 13.0F, 4.0F));
    }

    /** Äs Nödt's hair, straight down his back and past his face, and the row of spikes on his mask. */
    public static LayerDefinition asNodt() {
        CubeListBuilder hair = CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -8.5F, 2.5F, 9.0F, 18.0F, 2.0F)
                .texOffs(24, 64).addBox(-5.0F, -8.0F, -3.0F, 1.0F, 15.0F, 5.0F).addBox(4.0F, -8.0F, -3.0F, 1.0F, 15.0F, 5.0F);
        for (int i = 0; i < 5; i++) {
            hair.texOffs(40, 64).addBox(-3.75F + 1.75F * i, -2.5F, -5.5F, 0.5F, 0.5F, 1.5F);
        }
        return body(hair);
    }

    /** Mask De Masculine's mask: a star's plate on the brow, and the two horns of its laces behind. */
    public static LayerDefinition maskDeMasculine() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-3.5F, -9.5F, -5.0F, 7.0F, 6.0F, 1.0F)
                .texOffs(18, 64).addBox(-5.5F, -9.0F, -1.0F, 1.0F, 4.0F, 2.0F).addBox(4.5F, -9.0F, -1.0F, 1.0F, 4.0F, 2.0F)
                .texOffs(0, 72).addBox(-1.0F, -4.0F, 4.0F, 2.0F, 8.0F, 1.0F));
    }

    /** Candice's hair, long and wild down her back and before her shoulders, and the two crooked locks that stand on her head. */
    public static LayerDefinition candice() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-5.0F, -8.0F, 2.5F, 10.0F, 17.0F, 2.0F)
                .texOffs(24, 64).addBox(-5.0F, -7.5F, -3.0F, 1.0F, 13.0F, 5.0F).addBox(4.0F, -7.5F, -3.0F, 1.0F, 13.0F, 5.0F)
                .texOffs(0, 84).addBox(-3.0F, -10.0F, -2.0F, 1.0F, 2.0F, 1.0F).addBox(2.0F, -10.0F, -2.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(4, 84).addBox(-5.0F, -11.0F, -2.0F, 3.0F, 1.0F, 1.0F).addBox(2.0F, -11.0F, -2.0F, 3.0F, 1.0F, 1.0F));
    }

    /** Askin's hair, swept back from his brow to his neck, and the one strand that hangs before his face. */
    public static LayerDefinition askin() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -8.5F, 2.0F, 9.0F, 10.0F, 3.0F)
                .texOffs(24, 64).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 2.0F, 7.0F)
                .texOffs(0, 78).addBox(0.5F, -7.0F, -5.0F, 1.0F, 5.0F, 1.0F));
    }

    /** Gremmy's tousled hair, and the hood that lies on his shoulders. */
    public static LayerDefinition gremmy() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(36, 64).addBox(-4.5F, -6.0F, 0.5F, 9.0F, 5.0F, 4.0F)
                .texOffs(0, 76).addBox(-5.0F, -1.5F, 1.0F, 10.0F, 3.0F, 5.0F));
    }

    /** Lille Barro's bicorn, his left eye open, the fur on his right shoulder, and his rifle Diagramm along his right arm. */
    public static LayerDefinition lilleBarro() {
        MeshDefinition mesh = mesh(CubeListBuilder.create().texOffs(0, 64).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 76).addBox(-7.0F, -14.0F, -1.0F, 14.0F, 5.0F, 2.0F));
        mesh.getRoot().getChild("head").addOrReplaceChild("open_eye", CubeListBuilder.create().texOffs(12, 84)
                .addBox(0.0F, -6.0F, -4.05F, 4.0F, 4.0F, 0.0F), PartPose.ZERO);
        mesh.getRoot().getChild("right_arm").addOrReplaceChild("rifle", CubeListBuilder.create()
                .texOffs(40, 64).addBox(-4.0F, -3.5F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.7F))
                .texOffs(0, 84).addBox(-2.0F, 2.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(32, 76).addBox(-1.5F, 10.0F, -3.5F, 1.0F, 13.0F, 1.0F)
                .texOffs(8, 84).addBox(-1.5F, 5.0F, -5.0F, 1.0F, 5.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 96);
    }

    /** The hood Pernida hides under. */
    public static LayerDefinition pernida() {
        return body(CubeListBuilder.create().texOffs(0, 64).addBox(-5.0F, -9.5F, -5.0F, 10.0F, 10.0F, 10.0F));
    }

    /** Gerard's long hair, the wings at his temples, the shield on his left arm and his sword Hoffnung, twice: once all light. */
    public static LayerDefinition gerard() {
        MeshDefinition mesh = mesh(CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -8.5F, 2.5F, 9.0F, 14.0F, 2.0F)
                .texOffs(24, 64).addBox(-5.2F, -10.0F, -1.0F, 1.0F, 5.0F, 4.0F).addBox(4.2F, -10.0F, -1.0F, 1.0F, 5.0F, 4.0F));
        PartDefinition right = mesh.getRoot().getChild("right_arm");
        for (int i = 0; i < 2; i++) {
            right.addOrReplaceChild(i == 0 ? "sword" : "shining", CubeListBuilder.create()
                    .texOffs(i == 0 ? 24 : 32, 96).addBox(-1.0F, 1.0F, -0.5F, 2.0F, 17.0F, 1.0F, new CubeDeformation(i == 0 ? 0.0F : 0.25F))
                    .texOffs(24, 88).addBox(-2.5F, 0.0F, -1.0F, 5.0F, 1.0F, 2.0F)
                    .texOffs(24, 92).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 9.0F, 0.0F, -1.25F, 0.0F, 0.0F));
        }
        mesh.getRoot().getChild("left_arm").addOrReplaceChild("shield", CubeListBuilder.create().texOffs(0, 96)
                .addBox(3.3F, 0.0F, -5.0F, 1.0F, 12.0F, 10.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 128);
    }

    /** Haschwalth's long straight hair, the white cloak down his back, his broadsword, and the shield Freund Schild on his left arm. */
    public static LayerDefinition haschwalth() {
        MeshDefinition mesh = mesh(CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -8.5F, 2.5F, 9.0F, 18.0F, 2.0F)
                .texOffs(24, 64).addBox(-5.0F, -8.0F, -3.5F, 1.0F, 14.0F, 6.0F).addBox(4.0F, -8.0F, -3.5F, 1.0F, 14.0F, 6.0F));
        mesh.getRoot().getChild("body").addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(40, 96)
                .addBox(-5.5F, 0.0F, 0.0F, 11.0F, 22.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.2F, 2.4F, 0.09F, 0.0F, 0.0F));
        mesh.getRoot().getChild("right_arm").addOrReplaceChild("broadsword", CubeListBuilder.create()
                .texOffs(24, 96).addBox(-1.5F, 1.0F, -0.5F, 3.0F, 19.0F, 1.0F)
                .texOffs(24, 88).addBox(-3.0F, 0.0F, -1.0F, 6.0F, 1.0F, 2.0F)
                .texOffs(24, 92).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 9.0F, 0.0F, -1.25F, 0.0F, 0.0F));
        mesh.getRoot().getChild("left_arm").addOrReplaceChild("shield", CubeListBuilder.create().texOffs(0, 96)
                .addBox(3.3F, 1.0F, -4.0F, 1.0F, 13.0F, 8.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 128);
    }

    /** Yhwach's long black hair and his moustache, his eyes open and shut, the dark cloak with its collar, and his broadsword. */
    public static LayerDefinition yhwach() {
        MeshDefinition mesh = mesh(CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -8.5F, 2.5F, 9.0F, 18.0F, 2.0F)
                .texOffs(24, 64).addBox(-5.0F, -8.0F, -2.5F, 1.0F, 13.0F, 5.0F).addBox(4.0F, -8.0F, -2.5F, 1.0F, 13.0F, 5.0F)
                .texOffs(0, 88).addBox(-2.5F, -3.0F, -4.8F, 5.0F, 1.0F, 1.0F));
        PartDefinition head = mesh.getRoot().getChild("head"), body = mesh.getRoot().getChild("body");
        head.addOrReplaceChild("almighty", CubeListBuilder.create().texOffs(0, 92).addBox(-4.0F, -5.0F, -4.06F, 8.0F, 2.0F, 0.0F), PartPose.ZERO);
        head.addOrReplaceChild("lids", CubeListBuilder.create().texOffs(0, 96).addBox(-4.0F, -5.0F, -4.05F, 8.0F, 2.0F, 0.0F), PartPose.ZERO);
        body.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(40, 96)
                .addBox(-5.5F, 0.0F, 0.0F, 11.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.2F, 2.4F, 0.09F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 118).addBox(-5.0F, -1.0F, -2.8F, 10.0F, 3.0F, 6.0F), PartPose.ZERO);
        mesh.getRoot().getChild("right_arm").addOrReplaceChild("broadsword", CubeListBuilder.create()
                .texOffs(24, 96).addBox(-1.0F, 1.0F, -0.5F, 2.0F, 20.0F, 1.0F)
                .texOffs(24, 88).addBox(-3.0F, 0.0F, -1.0F, 6.0F, 1.0F, 2.0F)
                .texOffs(24, 92).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 9.0F, 0.0F, -1.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 128);
    }

    /** A player's mesh on a sheet half as tall again, this hair on its head. */
    private static LayerDefinition body(CubeListBuilder hair) {
        return LayerDefinition.create(mesh(hair), 64, 96);
    }

    private static MeshDefinition mesh(CubeListBuilder hair) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        mesh.getRoot().getChild("head").addOrReplaceChild("hair", hair, PartPose.ZERO);
        mesh.getRoot().getChild("right_arm").addOrReplaceChild("medallion", CubeListBuilder.create().texOffs(40, 80)
                .addBox(-3.5F, 10.0F, -2.5F, 5.0F, 1.0F, 5.0F), PartPose.ZERO);
        return mesh;
    }

    @Override
    public void setupAnim(T knight, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean asleep = knight instanceof Yhwach king && king.asleep();
        riding |= asleep;
        super.setupAnim(knight, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (asleep) {
            head.xRot = 0.4F + 0.03F * Mth.sin(ageInTicks * 0.05F);
            hat.copyFrom(head);
        }
        Sternritter.Art art = knight.art();
        medallion.visible = art == Sternritter.MEDALLION || art == Sternritter.STOLEN;
        if (openEye != null) {
            openEye.visible = knight instanceof LilleBarro lille && lille.eyeOpen();
        }
        if (sword != null && shining != null) {
            shining.visible = knight instanceof Gerard gerard && gerard.shining();
            sword.visible = !shining.visible;
        }
        if (almighty != null && lids != null && knight instanceof Yhwach king) {
            almighty.visible = king.sees();
            lids.visible = king.asleep() || king.silvered();
        }
        if (art == null) {
            return;
        }
        float age = knight.artAge() + (ageInTicks - Mth.floor(ageInTicks));
        float told = Mth.clamp(age / Math.min(8.0F, art.tell()), 0.0F, 1.0F);
        float done = Mth.clamp((age - art.tell()) / 3.0F, 0.0F, 1.0F);
        float back = 1.0F - Mth.clamp((age - (art.ticks() - 6.0F)) / 6.0F, 0.0F, 1.0F);
        float share = told * back;
        switch (art.pose()) {
            case POINT -> hold(rightArm, share, -Mth.HALF_PI + head.xRot, head.yRot, 0.0F);
            case SWING -> hold(rightArm, share, Mth.lerp(done, -2.7F, -0.7F), Mth.lerp(done, 0.5F, -0.9F), 0.0F);
            case GROUND -> {
                hold(rightArm, share, -0.6F, -0.3F, 0.0F);
                hold(leftArm, share, -0.6F, 0.3F, 0.0F);
            }
            case SPREAD -> {
                // Gerard rushes behind his shield instead, and Haschwalth weighs behind his.
                boolean rush = art == Gerard.RUSH || art == Haschwalth.BALANCE;
                hold(rightArm, share, rush ? 0.5F : 0.1F, 0.0F, rush ? 0.2F : 1.35F);
                hold(leftArm, share, rush ? -1.5F : 0.1F, rush ? 0.9F : 0.0F, rush ? 0.0F : -1.35F);
            }
            case LIFT -> {
                hold(rightArm, share, Mth.lerp(done, -1.3F, -2.9F), 0.0F, 0.1F);
                hold(leftArm, share, 0.0F, 0.0F, -0.15F);
            }
        }
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }

    private static void hold(ModelPart arm, float share, float x, float y, float z) {
        arm.xRot = Mth.lerp(share, arm.xRot, x);
        arm.yRot = Mth.lerp(share, arm.yRot, y);
        arm.zRot = Mth.lerp(share, arm.zRot, z);
    }
}
