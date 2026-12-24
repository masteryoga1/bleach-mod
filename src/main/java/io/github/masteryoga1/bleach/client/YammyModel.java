package io.github.masteryoga1.bleach.client;

import com.google.common.collect.Iterables;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

/**
 * Yammy's own look over an NPC's: his face, the lower jaw of teeth along his chin, his skull's ridges, the bushy hair at its
 * sides and the thin tail of it behind, and his blade sheathed at his left hip, in his hand only while his release holds him.
 * Built in head and body space as {@link GrimmjowModel}'s parts are. His chest and his limbs are drawn thicker than an NPC's
 * ({@link #dress}); his size is his own creature's.
 *
 * <p>As Ira ({@link Yammy#great}) all of the man from the hips up rises from the front of one long low body on two thick legs
 * a side, plates of bone over his head and down his arms, his own legs and his sheath gone.
 */
final class YammyModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", RIDGE = "ridge", TAIL = "tail", BLADE = "blade",
            PLATE = "plate", HULL = "hull", LEG = "leg_";
    /** The size his face and his jaw are drawn at: a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** How thick his chest, his arms and his legs are beside an NPC's, across and through, no longer. */
    private static final float BROAD = 1.15F, DEEP = 1.3F, ARM = 1.3F;
    /** The three tufts of hair at each side, front to back: how high and how far back each hangs, its lean and its flare. */
    private static final float[][] TUFTS =
            {{-5.0F, -1.2F, -0.15F, 0.2F}, {-5.7F, 0.9F, 0.1F, 0.35F}, {-4.9F, 2.8F, 0.35F, 0.25F}};
    /** Bent over his fist: how far his legs are braced and his back is bent; and so how low his hips come. */
    private static final float BRACE = 0.95F, BEND = 1.45F, HIP = 16.5F;
    /**
     * As Ira: how far his trunk leans over his fist, and how far once his legs give, those then bowed out and he sunk so far,
     * in blocks at a size of 1, that his low body lies on the floor; and how far his arms hang clear of it.
     */
    private static final float LEAN = 0.5F, SLUMP = 0.95F, BOW = 1.5F, SINK = 0.44F, CLEAR = 0.3F;
    /** His sheath; the low body, a part of no part of his; and all that he shows as Ira, that among it. */
    private final ModelPart blade, hull;
    private final List<ModelPart> ira;
    /** Whether the body posed last was bent over his fist, and how far down it was, on his back or as Ira. */
    private boolean bent;
    private float down;

    YammyModel(ModelPart root) {
        super(root);
        blade = body.getChild(BLADE);
        hull = root.getChild(HULL);
        ira = List.of(hull, head.getChild(PLATE), rightArm.getChild(PLATE), leftArm.getChild(PLATE));
        ModelPart face = head.getChild(FACE);
        face.xScale = face.yScale = face.zScale = FINE_SCALE;
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it, and the jaw stands off it, its teeth before his mouth.
     * The tufts of his hair stand out from his ears, ragged below, and its tail hangs clear of his jacket's back.
     *
     * <p>Of Ira: a cap of bone over his skull's ridges, down to his brows, with a crest; a plate about each forearm; and the
     * low body, 14 wide, 7 high and 18 long, its top over his hips, where his trunk ends in it, its belly 2 blocks up at his
     * size, each leg from within it down to the floor.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH))
                .texOffs(0, 16).addBox(-9.0F, -4.8F, -9.6F, 18.0F, 5.0F, 8.0F), PartPose.ZERO);
        CubeListBuilder tuft = CubeListBuilder.create().texOffs(0, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F);
        for (float side : new float[] {-1.0F, 1.0F}) {
            for (float[] at : TUFTS) {
                head.addOrReplaceChild(HAIR + side + at[1], tuft,
                        PartPose.offsetAndRotation(3.6F * side, at[0], at[1], at[2], 0.0F, -at[3] * side));
            }
        }
        head.addOrReplaceChild(RIDGE, CubeListBuilder.create().texOffs(36, 30)
                .addBox(-0.5F, -8.7F, -3.6F, 1.0F, 1.0F, 7.0F).addBox(-2.7F, -8.5F, -3.2F, 1.0F, 1.0F, 7.0F)
                .addBox(1.7F, -8.5F, -3.2F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);
        head.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(26, 30)
                .addBox(-0.5F, 0.0F, 0.0F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 3.8F, 0.12F, 0.0F, 0.0F));
        root.getChild("body").addOrReplaceChild(BLADE, CubeListBuilder.create()
                .texOffs(0, 42).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 11.0F)
                .texOffs(24, 42).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 1.0F)
                .texOffs(32, 42).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(5.7F, 9.0F, -2.4F, -0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild(PLATE, CubeListBuilder.create()
                .texOffs(84, 26).addBox(-5.0F, -9.4F, -5.0F, 10.0F, 3.0F, 10.0F)
                .texOffs(64, 40).addBox(-2.0F, -10.9F, -5.6F, 4.0F, 2.0F, 11.0F), PartPose.ZERO);
        PartDefinition hull = root.addOrReplaceChild(HULL, CubeListBuilder.create()
                .texOffs(64, 0).addBox(-7.0F, 10.0F, -6.0F, 14.0F, 7.0F, 18.0F), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            boolean left = i % 2 == 1;
            hull.addOrReplaceChild(LEG + i, CubeListBuilder.create().mirror(left)
                    .texOffs(64, 26).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F),
                    PartPose.offset(left ? 5.0F : -5.0F, 15.0F, i < 2 ? -3.0F : 9.0F));
            if (i < 2) {
                root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(PLATE, CubeListBuilder.create()
                        .mirror(left).texOffs(94, 40).addBox(left ? -1.0F : -3.0F, 4.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.3F)), PartPose.ZERO);
            }
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static boolean great(NamedEspada npc) {
        return npc instanceof Yammy yammy && yammy.great();
    }

    /** Broad, in all he wears: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.body.xScale = his.rightLeg.xScale = his.leftLeg.xScale = his.rightLeg.zScale = his.leftLeg.zScale = BROAD;
        his.body.zScale = DEEP;
        his.rightArm.xScale = his.leftArm.xScale = his.rightArm.zScale = his.leftArm.zScale = ARM;
        his.rightLeg.visible = his.leftLeg.visible = his.rightPants.visible = his.leftPants.visible = !great(npc);
    }

    /**
     * With his fist in the floor, bent over it, that arm turned to its ring. His skin has no outer layer to turn too. As Ira
     * he bends the same at the hips, where his trunk ends in the low body, but less; and once his legs give, his arms slack.
     */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Vec3 ring = npc instanceof Yammy yammy && yammy.act() == Yammy.DRIVEN ? yammy.ring() : null;
        boolean great = great(npc);
        bent = ring != null;
        float bend = great ? bent ? LEAN : SLUMP * down : bent ? BEND : 0.0F;
        // Vanilla poses neither of these, and every body of his type shares them.
        his.head.z = his.body.z = -12.0F * Mth.sin(bend);
        if (bend > 0.0F) {
            his.head.y = his.body.y = (great ? 12.0F : HIP) - 12.0F * Mth.cos(bend);
            his.body.xRot = bend;
            his.rightArm.y = his.leftArm.y = his.body.y + 2.0F * Mth.cos(bend);
            his.rightArm.z = his.leftArm.z = his.body.z + 2.0F * Mth.sin(bend);
        }
        if (bent) {
            his.rightLeg.y = his.leftLeg.y = HIP;
            his.rightLeg.xRot = BRACE;
            his.leftLeg.xRot = -BRACE;
            his.leftArm.xRot = great ? 0.0F : 1.0F;
            // How far to his left and before him the ring is, in the model's sixteenths of a block, his size taken out.
            Vec3 off = ring.subtract(npc.position()).yRot(npc.yBodyRot * Mth.DEG_TO_RAD).scale(16.0 / npc.getScale());
            his.rightArm.setRotation(-0.35F, (float) Mth.atan2(his.rightArm.x - off.x, his.rightArm.z + off.z), 0.0F);
        }
        // On his back, his arms flung out.
        float out = great ? CLEAR : 1.4F * down;
        his.rightArm.zRot += out;
        his.leftArm.zRot -= out;
        // The low body's legs step with the man's hidden ones, slower and in turn, corner with corner.
        for (int i = 0; i < 4; i++) {
            ModelPart leg = hull.getChild(LEG + i);
            leg.xRot = 0.25F * (i % 3 == 0 ? his.rightLeg : his.leftLeg).xRot;
            leg.zRot = (i % 2 == 0 ? BOW : -BOW) * down;
        }
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return Iterables.concat(super.bodyParts(), List.of(hull));
    }

    /** As Ira he is not tipped over: he sits down where he stands ({@link #lift}). */
    @Override
    protected float tilt(NamedEspada npc, float partialTick) {
        down = npc instanceof Yammy yammy ? yammy.tipped(partialTick) : 0.0F;
        return great(npc) ? 0.0F : down;
    }

    @Override
    protected float lift(NamedEspada npc) {
        return npc instanceof Yammy yammy && yammy.great()
                ? -SINK * yammy.tipped(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) : 0.0F;
    }

    /** Only his blade, as he draws it to release it: his fists are what he uses. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return npc instanceof Yammy yammy && yammy.act() == Yammy.DRAWN;
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        blade.visible = !npc.isReleased();
        ira.forEach(part -> part.visible = great(npc));
    }

    /** Ira's parts; and for the smoke test bent over his fist counts as one more, down as two. */
    @Override
    protected int shown() {
        return (int) ira.stream().filter(part -> part.visible).count() + (down == 1.0F ? 2 : bent ? 1 : 0);
    }
}
