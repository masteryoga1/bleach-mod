package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Starrk;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Starrk's own look over an NPC's: dark hair to his neck in a few locks, his jacket's high collar, open in front, and the jaw
 * of bone that lies round his throat there. Built in head and body space as {@link GrimmjowModel}'s parts are, no face of
 * theirs in the plane of one it lies over, on him or on his uniform's shells, so none flickers. Asleep he lies on his back,
 * a hand on his belly and an arm up by his head, his blade put away, his eyes shut but for the left as he greets a soul.
 *
 * <p>Released, collar and jaw give way to a furred coat and an eyepiece, and in each bare hand is a pistol, once the hold of
 * his release is over: low at his sides, level as he fires one or along his row of lights, or, for wolves, dim at his hip,
 * that hand thrown up and then low and open, till it is on the grip again.
 */
final class StarrkModel extends NamedEspadaRenderer.LookModel {
    static final String HAIR = "hair", COLLAR = "collar", JAW = "jaw", LID = "lid", EYEPIECE = "eyepiece",
            FUR = "fur", SKIRT = "skirt", GUN = "gun";
    private static final ResourceLocation BARE = BleachMod.id("textures/entity/starrk_released.png");
    /** The size the bone is drawn at, its teeth so fine; and how thick his body and limbs are beside an NPC's, no shorter. */
    private static final float FINE_SCALE = 0.5F, LEAN = 0.92F;
    /** His hair's locks: where each grows from, then how far it leans back and to his right. Three are at his nape. */
    private static final float[][] LOCKS = {{-2.8F, -4.6F, 4.2F, 0.55F, 0.2F}, {0.2F, -5.0F, 4.4F, 0.65F, 0.0F},
            {3.0F, -4.4F, 4.2F, 0.5F, -0.25F}, {-4.4F, -6.6F, -2.8F, -0.08F, 0.12F}, {4.4F, -6.8F, -2.6F, -0.1F, -0.15F}};
    /** How far on his back he is, 0 to 1, in the body drawn now. */
    private float laid;
    /** What he has on released alone, and his pistols, his right and his left. */
    private final List<ModelPart> coat, guns;

    StarrkModel(ModelPart root) {
        super(root);
        ModelPart collar = body.getChild(COLLAR), jaw = body.getChild(JAW);
        // Both hang from his body, drawn lean: so much wider, they stand clear of it.
        collar.xScale = collar.zScale = 1.0F / LEAN;
        jaw.yScale = FINE_SCALE;
        jaw.xScale = jaw.zScale = FINE_SCALE / LEAN;
        coat = List.of(head.getChild(EYEPIECE), body.getChild(FUR), rightLeg.getChild(SKIRT), leftLeg.getChild(SKIRT));
        guns = List.of(rightArm.getChild(GUN), leftArm.getChild(GUN), body.getChild(GUN + -1), body.getChild(GUN + 1));
        guns.forEach(gun -> gun.xScale = gun.yScale = gun.zScale = FINE_SCALE);
        guns.get(1).yScale = guns.get(3).yScale = 0.86F * FINE_SCALE;
    }

    /** The collar's planes stand past a turned head's corners but for a sliver, the jaw under his chin, over his jacket. A
     * pistol's barrel runs on from his fist, and {@link Starrk#ceroMuzzle} is worked out from it. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), body = root.getChild("body");
        PartDefinition hair = root.getChild("head").addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.5F, 0.5F, 9.0F, 5.0F, 4.0F), PartPose.ZERO);
        CubeListBuilder lock = CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F);
        for (int side : new int[] {-1, 1}) {
            root.getChild("head").addOrReplaceChild(LID + side, CubeListBuilder.create().texOffs(48, 0)
                    .addBox(2.0F * side - 1.0F, -4.0F, -4.1F, 2.0F, 1.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        }
        for (float[] at : LOCKS) {
            hair.addOrReplaceChild(HAIR + at[0], lock, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 36).addBox(-6.0F, -3.6F, -5.5F, 12.0F, 4.0F, 11.0F,
                EnumSet.complementOf(EnumSet.of(Direction.UP, Direction.DOWN))), PartPose.ZERO);
        body.addOrReplaceChild(JAW, CubeListBuilder.create().texOffs(0, 21)
                .addBox(-9.5F, -0.6F, -9.8F, 19.0F, 6.0F, 9.0F), PartPose.ZERO);
        root.getChild("head").addOrReplaceChild(EYEPIECE, CubeListBuilder.create().texOffs(52, 0)
                .addBox(0.6F, -5.0F, -4.8F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild(FUR, CubeListBuilder.create()
                .texOffs(0, 51).addBox(-5.5F, -2.7F, 1.3F, 11.0F, 5.0F, 3.0F)
                .texOffs(28, 51).addBox(-6.6F, -2.3F, -3.8F, 4.0F, 3.0F, 6.0F)
                .texOffs(48, 51).addBox(-5.3F, 0.6F, -4.1F, 3.0F, 10.0F, 1.0F)
                .mirror().addBox(2.3F, 0.6F, -4.1F, 3.0F, 10.0F, 1.0F)
                .texOffs(28, 51).addBox(2.6F, -2.3F, -3.8F, 4.0F, 3.0F, 6.0F), PartPose.ZERO);
        for (boolean left : new boolean[] {false, true}) {
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(SKIRT, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 62).addBox(left ? -2.2F : -4.8F, -0.6F, -3.5F, 7.0F, 11.0F, 7.0F,
                    EnumSet.complementOf(EnumSet.of(Direction.UP))), PartPose.ZERO);
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(GUN, gun(0),
                    PartPose.offset(left ? 1.0F : -1.0F, 9.0F, 0.0F));
            body.addOrReplaceChild(GUN + (left ? 1 : -1), gun(26), PartPose.offset(left ? 8.0F : -8.0F, 12.0F, 3.0F));
        }
        return LayerDefinition.create(mesh, 64, 128);
    }

    /** A pistol, painted so far down the sheet: as it is in his hand, or the same and dim, 26 lower. */
    private static CubeListBuilder gun(int down) {
        return CubeListBuilder.create()
                .texOffs(28, 70 + down).addBox(-1.5F, -4.0F, -8.4F, 3.0F, 22.0F, 3.0F)
                .texOffs(40, 70 + down).addBox(-2.0F, -5.0F, -7.4F, 4.0F, 10.0F, 5.0F)
                .texOffs(0, 80 + down).addBox(-1.5F, -3.5F, -3.5F, 3.0F, 4.0F, 8.0F)
                .texOffs(46, 36 + down).addBox(-2.0F, 16.4F, -8.9F, 4.0F, 2.0F, 4.0F);
    }

    /** Lean, in all he wears: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = LEAN;
        }
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        his.rightArm.xRot = Mth.lerp(laid, his.rightArm.xRot, -0.5F);
        his.rightArm.yRot = Mth.lerp(laid, his.rightArm.yRot, -0.5F);
        his.leftArm.zRot = Mth.lerp(laid, his.leftArm.zRot, -2.4F);
        for (int side = npc.isReleased() ? -1 : 3; side <= 1; side += 2) {
            ModelPart arm = side > 0 ? his.leftArm : his.rightArm;
            if (npc instanceof Starrk he && (he.act() == Starrk.CALLS || side > 0 && he.act() == Starrk.ONE_GUN)) {
                arm.setRotation(-2.9F, 0.0F, 0.3F * side);
            } else if (npc instanceof Starrk he && (he.aiming() || he.sweeping())) {
                boolean fires = he.aiming() && side > 0 == (he.act() == Starrk.AIMS_LEFT);
                arm.setRotation(his.head.xRot - Mth.HALF_PI + (fires ? 0.0F : 0.16F), his.head.yRot, 0.0F);
            } else if (npc instanceof Starrk he && he.atHip(side > 0)) {
                arm.setRotation(he.calling() ? -0.2F : 0.3F, 0.0F, (he.calling() ? -0.6F : -0.16F) * side);
            } else {
                arm.setRotation(0.3F * arm.xRot - 0.2F, 0.0F, -0.16F * side);
            }
        }
    }

    @Override
    protected ResourceLocation skin(NamedEspada npc, ResourceLocation own) {
        return npc.isReleased() ? BARE : own;
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        head.getChild(LID + -1).visible = npc instanceof Starrk his && his.asleep();
        head.getChild(LID + 1).visible = npc instanceof Starrk his && his.act() == Starrk.ASLEEP;
        for (int nape = 0; nape < 3; nape++) {
            // Along his nape as he lies on it.
            head.getChild(HAIR).getChild(HAIR + LOCKS[nape][0]).xRot = LOCKS[nape][3] * (1.0F - laid);
        }
        body.getChild(COLLAR).visible = body.getChild(JAW).visible = !npc.isReleased();
        coat.forEach(part -> part.visible = npc.isReleased());
        guns.forEach(gun -> gun.visible = npc.isReleased() && npc instanceof Starrk his && his.act() != Starrk.JOINS
                && !sits(npc) && his.atHip(guns.indexOf(gun) % 2 > 0) == guns.indexOf(gun) > 1);
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return super.holds(npc) && !(npc instanceof Starrk his && his.asleep());
    }

    @Override
    protected float tilt(NamedEspada npc, float partialTick) {
        laid = npc instanceof Starrk his ? his.laid(partialTick) : 0.0F;
        return laid;
    }

    /** Beaten, both his pistols gone. */
    @Override
    protected boolean sits(NamedEspada npc) {
        return npc instanceof Starrk his && his.act() == Starrk.SITS;
    }

    /** As much as his hair is deeper than his head, which lies on what he lies on; or down on the floor, on his coat. */
    @Override
    protected float lift(NamedEspada npc) {
        return sits(npc) ? -0.55F : npc instanceof Starrk his ? 0.06F * his.laid(1.0F) : 0.0F;
    }

    @Override
    protected int shown() {
        return (int) Stream.concat(coat.stream(), guns.stream()).filter(part -> part.visible).count();
    }
}
