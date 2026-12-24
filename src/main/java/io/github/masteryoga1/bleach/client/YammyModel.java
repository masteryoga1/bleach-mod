package io.github.masteryoga1.bleach.client;

import com.google.common.collect.Iterables;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import java.util.ArrayList;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

/**
 * Yammy's own look over an NPC's: his face, the lower jaw of teeth along his chin, his skull's ridges, the bushy hair at its
 * sides and the thin tail of it behind, and his blade sheathed at his left hip, in his hand only while his release holds him.
 * Built in head and body space as {@link GrimmjowModel}'s parts are. His chest and his limbs are drawn thicker than an NPC's
 * ({@link #dress}); his size is his own creature's.
 *
 * <p>As Ira ({@link Yammy#great}) the man from the hips up rises from the front of a long low body on eight legs a side, a
 * tail behind it: his jaw shut, the marks under his eyes two flames, plates over his skull, tubes on his back and at his
 * elbows, knobs down his forearms, his hair's tail longer, his own legs and his sheath gone. In both, breathing in for his
 * Gonzui, his jaw drops from a dark mouth and his head goes a little forward.
 *
 * <p>In his last rage ({@link Yammy#raging}) all that is gone again but his face and his jaw, and he goes hunched on two
 * short legs and the knuckles of long arms, fur over his shoulders, two great horns on his back, four on his head, a tail.
 */
final class YammyModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", RIDGE = "ridge", TAIL = "tail", BLADE = "blade",
            IRA_FACE = "ira_face", GROWN = "grown", HULL = "hull", LEG = "leg_", PIECE = "piece", BEAST = "beast",
            JAW = "jaw";
    /** The size his face and his jaw are drawn at: a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** Breathing in: how far his jaw is dropped, about its end by his ears, and how far his head is forward. */
    private static final float AGAPE = 0.5F, CRANED = 1.5F;
    /** How thick his chest, his arms and his legs are beside an NPC's, across and through, no longer. */
    private static final float BROAD = 1.15F, DEEP = 1.3F, ARM = 1.3F;
    /** The three tufts of hair at each side, front to back: how high and how far back each hangs, its lean and its flare. */
    private static final float[][] TUFTS =
            {{-5.0F, -1.2F, -0.15F, 0.2F}, {-5.7F, 0.9F, 0.1F, 0.35F}, {-4.9F, 2.8F, 0.35F, 0.25F}};
    /** Bent over his fist: how far his legs are braced and his back is bent; and so how low his hips come. */
    private static final float BRACE = 0.95F, BEND = 1.45F, HIP = 16.5F;
    /**
     * As Ira: how far his trunk leans over his fist, and how far once his legs give, those then bowed out flat and he sunk so
     * far, in blocks at a size of 1, that his low body lies on the floor; and how far his arms hang clear of it.
     */
    private static final float LEAN = 0.5F, SLUMP = 0.95F, BOW = 1.39F, SINK = 0.44F, CLEAR = 0.4F;
    /**
     * Ira's legs; the height they hang from, how far to each side, and how far in they draw as they give, or the hind ones
     * would lie clear of his body's thin end. And one's whole stride, 3.25 blocks walked: at his size it swings so far each
     * way that a foot on the floor goes back as fast as he goes on, and it comes forward lifted 0.3 of a block.
     */
    private static final int LEGS = 16;
    private static final float TOP = 13.0F, SIDE = 6.5F, TUCK = 2.5F, STRIDE = 13.0F, SWING = 0.27F, LIFT = 1.1F;
    /** Where the five tubes stand on his back, in twos and one: how far to a side, and how far down. */
    private static final float[][] TUBES = {{-3.0F, 2.5F}, {3.0F, 2.5F}, {-2.2F, 6.0F}, {2.2F, 6.0F}, {0.0F, 9.5F}};
    /** How each piece of his tail is bent from the one before. */
    private static final float[] DROOP = {-0.12F, 0.1F, 0.12F};
    /**
     * As Ira rearing: how far his low body tips back, about the floor under its last pair of legs but one, so that its front
     * goes up 2 blocks; and how far, for each turn of that, he throws up his arms. And one drawn back to throw a Bala.
     */
    private static final float REAR = 0.35F, HAUNCH = 19.0F, FLING = 3.7F, COCKED = 4.0F;
    /** In his last rage: how thick each leg is, how far to its side, and how far his head is bowed as he is bent. */
    private static final float THICK = 1.4F, APART = 3.3F, BOWED = 1.0F;
    /**
     * Then too: how much larger his arms are; how broad and how deep his back is, and how much longer, so 15 from his hips to
     * its end and 12.5 to his shoulders; how high those hips; and how far he leans, on his knuckles and bent.
     */
    private static final float HEAVY = 1.5F, WIDE = 1.5F, THROUGH = 1.8F, LONG = 1.25F, BACK = 15.0F, SHOULDER = 12.5F,
            HIPS = 14.4F, HUNCH = 0.6F, STOOP = 1.0F;
    /** From his shoulder to his elbow and on to his knuckles, and from his hip to his ankle. */
    private static final float UPPER = 11.25F, FORE = 9.0F, SHANK = 8.0F;
    /** His stride, 6.2 blocks at his pace; as {@link #SWING} and {@link #LIFT} are Ira's; how far a fist goes each way. */
    private static final float LOPE = 22.0F, SPAN = 0.65F, RAISED = 2.5F, PAWED = 4.4F;
    /** The man's own face and jaw, his sheath, his hair's tail; and the low body, a part of no part of his. */
    private final ModelPart face, blade, tail, hull;
    /** All that he shows as Ira: that body, its legs, his other face and what he has grown. */
    private final List<ModelPart> ira = new ArrayList<>();
    /** And his last rage's, which that list ends with: what hangs from his head, his body, his arms and his legs. */
    private final List<ModelPart> beast = new ArrayList<>();
    /** Whether the body posed last was bent over his fist, and how far down it was, on his back or as Ira. */
    private boolean bent;
    private float down;

    YammyModel(ModelPart root) {
        super(root);
        blade = body.getChild(BLADE);
        tail = head.getChild(TAIL);
        hull = root.getChild(HULL);
        face = head.getChild(FACE);
        ira.addAll(List.of(hull, head.getChild(IRA_FACE)));
        List.of(head, body, rightArm, leftArm).forEach(part -> ira.add(part.getChild(GROWN)));
        for (int i = 0; i < LEGS; i++) {
            ira.add(hull.getChild(LEG + i));
        }
        List.of(head, body, rightArm, leftArm, rightLeg, leftLeg).forEach(part -> beast.add(part.getChild(BEAST)));
        ira.addAll(beast);
        // However broad his back is, what hangs from it is as it is made.
        beast.get(1).xScale = 1.0F / WIDE;
        beast.get(1).yScale = 1.0F / LONG;
        beast.get(1).zScale = 1.0F / THROUGH;
        for (ModelPart fine : List.of(face, head.getChild(IRA_FACE))) {
            fine.xScale = fine.yScale = fine.zScale = FINE_SCALE;
        }
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it, and the jaw stands off it, its teeth before his mouth.
     * The tufts of his hair stand out from his ears, ragged below, and its tail hangs clear of his jacket's back.
     *
     * <p>Of Ira: three plates over his skull's ridges. The low body, eight rings 12 wide and 7 high, every other one wider
     * and the last thinner, its top over his hips, where his trunk ends in it, its belly 2 blocks up at his size. Each leg,
     * from within it down to the floor, half of it out past its side, three toes along its outer edge. And his tail, three
     * pieces, each in the end of the one before, and a club.
     *
     * <p>Of his last rage, from four nets: the mantle; a tuft of fur, which is a thigh, a forearm and a piece of his tail; a
     * fist, which is a foot too; and a piece of a horn.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO)
                .addOrReplaceChild(JAW, CubeListBuilder.create().texOffs(0, 16).addBox(-9.0F, -2.5F, -8.0F, 18.0F, 5.0F,
                        8.0F), PartPose.offset(0.0F, -2.3F, -1.6F));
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
        head.addOrReplaceChild(IRA_FACE, CubeListBuilder.create()
                .texOffs(64, 20).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO)
                .addOrReplaceChild(JAW, CubeListBuilder.create().texOffs(64, 49).addBox(-9.0F, -2.5F, -8.0F, 18.0F, 5.0F,
                        8.0F), PartPose.offset(0.0F, -2.7F, -1.4F));
        head.addOrReplaceChild(GROWN, CubeListBuilder.create().texOffs(84, 26)
                .addBox(-1.5F, -10.6F, -5.2F, 3.0F, 3.0F, 10.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F))
                .addBox(-4.5F, -9.6F, -5.2F, 3.0F, 3.0F, 10.0F, new CubeDeformation(-0.15F, 0.0F, -0.4F))
                .addBox(1.5F, -9.6F, -5.2F, 3.0F, 3.0F, 10.0F, new CubeDeformation(-0.15F, 0.0F, -0.4F)), PartPose.ZERO);
        PartDefinition back = root.getChild("body").addOrReplaceChild(GROWN, CubeListBuilder.create(), PartPose.ZERO);
        for (float[] at : TUBES) {
            back.addOrReplaceChild(GROWN + at[0] + at[1], CubeListBuilder.create().texOffs(110, 3)
                    .addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                    PartPose.offsetAndRotation(at[0], at[1], 1.0F, -1.0F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            CubeListBuilder arm = CubeListBuilder.create().texOffs(118, 5)
                    .addBox(left ? 0.0F : -2.0F, 2.6F, 1.8F, 2.0F, 2.0F, 3.0F)
                    .addBox(left ? 0.0F : -2.0F, 5.2F, 1.8F, 2.0F, 2.0F, 3.0F).texOffs(118, 3);
            for (int i = 0; i < 6; i++) {
                arm.addBox(left ? 2.6F : -3.6F, 4.4F + 1.9F * (i / 2), 2.0F * (i % 2) - 1.5F, 1.0F, 1.0F, 1.0F);
            }
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(GROWN, arm, PartPose.ZERO);
        }
        CubeListBuilder rings = CubeListBuilder.create().texOffs(64, 0);
        for (int i = 0; i < 8; i++) {
            float wide = i % 2 == 0 ? 0.4F : 0.0F, thin = 0.5F * Math.max(0, i - 4);
            rings.addBox(-6.0F, 10.0F, 4.0F * i - 7.0F, 12.0F, 7.0F, 4.0F,
                    new CubeDeformation(wide - thin, wide - 0.6F * thin, wide));
        }
        PartDefinition hull = root.addOrReplaceChild(HULL, rings, PartPose.ZERO), last = hull;
        for (int i = 0; i < LEGS; i++) {
            boolean left = i % 2 == 1;
            CubeListBuilder leg = CubeListBuilder.create().mirror(left).texOffs(96, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 11.0F,
                    3.0F, new CubeDeformation(0.0F, 0.0F, -0.25F)).texOffs(110, 0);
            for (int toe = 0; toe < 3; toe++) {
                float out = 1.3F + 0.5F * (toe % 2);
                leg.addBox(left ? out : -2.0F - out, 9.0F, 0.9F * toe - 1.4F, 2.0F, 2.0F, 1.0F,
                        new CubeDeformation(0.0F, 0.0F, -0.12F));
            }
            hull.addOrReplaceChild(LEG + i, leg, PartPose.offset(left ? SIDE : -SIDE, TOP, 4.0F * (i / 2) - 5.0F));
        }
        // With its club his tail is a little over 14 long, so that it ends inside the box a client culls him by.
        for (int i = 0; i < DROOP.length; i++) {
            last = last.addOrReplaceChild(PIECE, CubeListBuilder.create().texOffs(64, 11).addBox(-3.0F, -2.5F, 0.0F, 6.0F,
                    5.0F, 4.0F, new CubeDeformation(-0.35F * i, -0.3F * i, 0.0F)), i == 0 ? PartPose.offsetAndRotation(0.0F,
                    TOP, 16.0F * Yammy.TAIL_END - 16.4F, DROOP[0], 0.0F, 0.0F)
                    : PartPose.offsetAndRotation(0.0F, 0.0F, 3.1F, DROOP[i], 0.0F, 0.0F));
        }
        last.addOrReplaceChild(PIECE, CubeListBuilder.create().texOffs(84, 14)
                .addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 5.0F)
                .addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 5.0F, new CubeDeformation(1.2F, -1.0F, -1.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.1F, 0.05F, 0.0F, 0.0F));
        PartDefinition horns = head.addOrReplaceChild(BEAST, CubeListBuilder.create(), PartPose.ZERO), mantle = root
                .getChild("body").addOrReplaceChild(BEAST, CubeListBuilder.create().texOffs(0, 42)
                        .addBox(-7.0F, -2.0F, -4.5F, 14.0F, 8.0F, 9.0F), PartPose.ZERO);
        for (boolean left : new boolean[] {false, true}) {
            float side = left ? 1.0F : -1.0F;
            chain(horns, PIECE + side, 40, 3.0F, 6.0F, 2, -0.2F, 0.3F, -0.6F * side,
                    PartPose.offsetAndRotation(3.2F * side, -6.0F, -1.5F, -0.55F, 0.0F, 1.2F * side));
            chain(horns, PIECE + 2.0F * side, 40, 3.0F, 6.0F, 1, -0.8F, 0.0F, 0.0F,
                    PartPose.offsetAndRotation(1.6F * side, -6.5F, -3.0F, 0.3F, 0.0F, 0.2F * side));
            chain(mantle, PIECE + side, 40, 3.0F, 6.0F, 4, 0.9F, 0.4F, -0.15F * side,
                    PartPose.offsetAndRotation(4.5F * side, 1.5F, 3.0F, -0.9F, 0.0F, 0.6F * side));
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(BEAST, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(side - 2.5F, -3.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.2F))
                    .texOffs(20, 0).addBox(side - 2.5F, 2.0F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.3F, 0.0F, 0.3F)),
                    PartPose.offset(0.0F, UPPER / HEAVY, 0.0F));
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(BEAST, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.2F)), PartPose.ZERO)
                    .addOrReplaceChild(PIECE, CubeListBuilder.create().texOffs(20, 0).addBox(-2.5F, -2.4F, -3.2F, 5.0F, 4.0F,
                            5.0F, new CubeDeformation(0.1F, 0.0F, 0.4F)), PartPose.offset(0.0F, SHANK, 0.0F));
        }
        chain(mantle, TAIL, 0, 5.0F, 8.0F, 3, 0.0F, 0.3F, 0.0F, PartPose.offset(0.0F, 13.5F, 1.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * Stands so many pieces of the net at (u, 0) on this part, posed so, each on the end of the one before and turned from
     * it by so much forward and aside; the first so much thicker than its net, each next one thinner.
     */
    private static void chain(PartDefinition from, String name, int u, float wide, float high, int pieces, float more,
                              float bend, float aside, PartPose pose) {
        for (int i = 0; i < pieces; i++) {
            float thick = more - 0.45F * i;
            from = from.addOrReplaceChild(i == 0 ? name : PIECE, CubeListBuilder.create().texOffs(u, 0).addBox(-wide / 2.0F,
                    -high, -wide / 2.0F, wide, high, wide, new CubeDeformation(thick, 0.0F, thick)), pose);
            pose = PartPose.offsetAndRotation(0.0F, 1.0F - high, 0.0F, bend, 0.0F, aside);
        }
    }

    private static boolean great(NamedEspada npc) {
        return npc instanceof Yammy yammy && yammy.great();
    }

    private static boolean raging(NamedEspada npc) {
        return npc instanceof Yammy yammy && yammy.raging();
    }

    @Override
    protected ResourceLocation skin(NamedEspada npc, ResourceLocation own) {
        return raging(npc) ? own.withPath("textures/entity/yammy_last.png") : own;
    }

    @Override
    protected ResourceLocation texture(NamedEspada npc) {
        return raging(npc) ? super.texture(npc).withPath("textures/entity/yammy_last_look.png") : super.texture(npc);
    }

    /** Broad, in all he wears: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.body.xScale = raging(npc) ? WIDE : BROAD;
        his.body.yScale = raging(npc) ? LONG : 1.0F;
        his.rightLeg.xScale = his.leftLeg.xScale = his.rightLeg.zScale = his.leftLeg.zScale = raging(npc) ? THICK : BROAD;
        his.leftLeg.x = raging(npc) ? APART : 1.9F;
        his.rightLeg.x = -his.leftLeg.x;
        his.body.zScale = raging(npc) ? THROUGH : DEEP;
        his.rightArm.xScale = his.leftArm.xScale = his.rightArm.zScale = his.leftArm.zScale = raging(npc) ? HEAVY : ARM;
        his.rightArm.yScale = his.leftArm.yScale = raging(npc) ? HEAVY : 1.0F;
        his.rightLeg.visible = his.leftLeg.visible = his.rightPants.visible = his.leftPants.visible = !great(npc);
    }

    /**
     * With his fist in the floor, bent over it, that arm turned to its ring. His skin has no outer layer to turn too. As Ira
     * he bends the same at the hips, where his trunk ends in the low body, but less; and once his legs give, his arms slack.
     */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        boolean raging = raging(npc), great = great(npc) && !raging;
        Vec3 ring = npc instanceof Yammy yammy && yammy.act() == (raging ? Yammy.BENT : Yammy.DRIVEN) ? yammy.ring() : null;
        bent = ring != null;
        if (raging) {
            rage((Yammy) npc, his, ring, age);
            return;
        }
        float up = great && npc instanceof Yammy yammy ? REAR * yammy.reared(age - npc.tickCount) : 0.0F;
        hull.xRot = -up;
        hull.y = 24.0F - 24.0F * Mth.cos(up) - HAUNCH * Mth.sin(up);
        hull.z = HAUNCH - HAUNCH * Mth.cos(up) + 24.0F * Mth.sin(up);
        // Rearing, his trunk goes back with that body, his hips borne up on it.
        float bend = great ? bent ? LEAN : SLUMP * down - up : bent ? BEND : 0.0F;
        // Vanilla poses neither of these, and every body of his type shares them.
        his.head.z = his.body.z = hull.z - 12.0F * (Mth.sin(up) + Mth.sin(bend));
        his.head.z -= npc instanceof Yammy yammy && yammy.act() == Yammy.BREATH ? CRANED : 0.0F;
        if (great || bent) {
            his.head.y = his.body.y = (great ? hull.y + 12.0F * Mth.cos(up) : HIP) - 12.0F * Mth.cos(bend);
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
        his.leftArm.xRot -= FLING * up;
        his.rightArm.xRot -= FLING * up + (npc instanceof Yammy yammy && yammy.act() == Yammy.THROWN ? COCKED : 0.0F);
        // On his back, his arms flung out.
        float out = great ? CLEAR : 1.4F * down;
        his.rightArm.zRot += out;
        his.leftArm.zRot -= out;
        if (!great) {
            return;
        }
        // By the ground he has covered and not the clock, so that he stands still: each pair a twelfth of a stride behind the
        // one before it, its two half a stride apart. His legs give fast at first, or their feet would go through the floor.
        float partial = age - npc.tickCount, going = Math.min(1.0F, 2.5F * npc.walkAnimation.speed(partial));
        float gone = Mth.sqrt(down);
        for (int i = 0; i < LEGS; i++) {
            ModelPart leg = hull.getChild(LEG + i);
            float at = npc.walkAnimation.position(partial) + STRIDE * (2.0F - (i / 2) / 12.0F + 0.5F * (i % 2));
            leg.xRot = SWING * going * Mth.triangleWave(at, STRIDE);
            leg.y = TOP - LIFT * going * Math.max(0.0F, -Mth.triangleWave(at + STRIDE / 4.0F, STRIDE));
            leg.x = (i % 2 == 0 ? -1.0F : 1.0F) * (SIDE - TUCK * gone);
            leg.zRot = (i % 2 == 0 ? BOW : -BOW) * gone;
        }
        ModelPart piece = hull;
        for (int i = 0; i < DROOP.length; i++) {
            piece = piece.getChild(PIECE);
            piece.yRot = 0.07F * Mth.sin(0.05F * age - 0.7F * i);
        }
        // Rearing, his tail lies level yet and his legs hang plumb, the hindmost drawn up as far as he sinks on them.
        hull.getChild(PIECE).xRot = DROOP[0] + up;
        for (int i = 0; i < LEGS; i++) {
            ModelPart leg = hull.getChild(LEG + i);
            leg.xRot += up;
            leg.y -= Math.max(0.0F, 11.0F - 11.0F * Mth.cos(up) + (leg.z - HAUNCH) * Mth.sin(up));
        }
    }

    /**
     * In his last rage: leant from his hips, his feet and his knuckles on the floor, a leg and the other side's arm going
     * together by the ground he covers; his right fist up as he tells it, or back to throw; or bent, both in the ring.
     */
    private void rage(Yammy yammy, PlayerModel<ArrancarNpc> his, Vec3 ring, float age) {
        float lean = bent ? STOOP : HUNCH, partial = age - yammy.tickCount;
        float going = Math.min(1.0F, 2.5F * yammy.walkAnimation.speed(partial));
        his.body.xRot = lean;
        his.head.y = his.body.y = HIPS - BACK * Mth.cos(lean);
        his.head.z = his.body.z = -BACK * Mth.sin(lean);
        his.head.xRot = bent ? BOWED : his.head.xRot;
        for (int i = 0; i < 2; i++) {
            float side = 2.0F * i - 1.0F, at = yammy.walkAnimation.position(partial) + 0.5F * LOPE * i, on = at + 0.5F * LOPE;
            ModelPart leg = i == 0 ? his.rightLeg : his.leftLeg, arm = i == 0 ? his.rightArm : his.leftArm;
            leg.xRot = SPAN * going * Mth.triangleWave(at, LOPE);
            leg.y = HIPS + SHANK - SHANK * Mth.cos(leg.xRot) - going * lifted(at);
            // Level, though the leg it is on is thicker than it is long.
            beast.get(4 + i).getChild(PIECE).xRot = (float) -Mth.atan2(THICK * Mth.sin(leg.xRot), Mth.cos(leg.xRot));
            arm.x = 7.5F * side;
            arm.y = HIPS - SHOULDER * Mth.cos(lean);
            arm.z = -SHOULDER * Mth.sin(lean);
            if (ring != null) {
                Vec3 off = ring.subtract(yammy.position()).yRot(yammy.yBodyRot * Mth.DEG_TO_RAD);
                float unit = 16.0F / yammy.getScale();
                reach(arm, beast.get(2 + i), side, 4.0F * side + unit * (float) off.x, 24.0F, -unit * (float) off.z);
            } else if (i == 0 && yammy.act() == Yammy.FIST) {
                reach(arm, beast.get(2), side, -12.0F, -11.0F, -9.0F);
            } else if (i == 0 && yammy.act() == Yammy.THROWN) {
                reach(arm, beast.get(2), side, -12.0F, 2.0F, 9.0F);
            } else {
                reach(arm, beast.get(2 + i), side, 11.8F * side, 24.0F - going * lifted(on),
                        arm.z + PAWED * going * Mth.triangleWave(on, LOPE));
            }
        }
        beast.get(1).getChild(TAIL).setRotation(-2.2F - lean, 0.0F, 0.1F * Mth.sin(0.05F * age));
    }

    /** How far off the floor a foot or a fist of his last rage is, so far into its stride. */
    private static float lifted(float at) {
        return RAISED * Math.max(0.0F, -Mth.triangleWave(at + LOPE / 4.0F, LOPE));
    }

    /** Turns this arm at its shoulder and at its elbow, which goes out to his side, so that its knuckles are here. */
    private static void reach(ModelPart arm, ModelPart fore, float side, float x, float y, float z) {
        float dx = x - arm.x - HEAVY * side, dy = y - arm.y, dz = z - arm.z;
        float far = Mth.clamp(Mth.sqrt(dx * dx + dy * dy + dz * dz), UPPER - FORE + 0.1F, UPPER + FORE - 0.01F);
        float bend = (float) Math.acos((far * far - UPPER * UPPER - FORE * FORE) / (2.0F * UPPER * FORE));
        float out = (float) Math.asin(FORE * Mth.sin(bend) / far);
        arm.xRot = (float) Math.asin(Mth.clamp(dz / (far * Mth.cos(out)), -1.0F, 1.0F));
        arm.yRot = 0.0F;
        arm.zRot = (float) (Mth.atan2(-dx, dy) - Mth.atan2(side * Mth.sin(out), Mth.cos(out) * Mth.cos(arm.xRot)));
        fore.zRot = side * bend;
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
        boolean great = great(npc);
        ira.forEach(part -> part.visible = great && beast.contains(part) == raging(npc));
        head.getChild(IRA_FACE).visible = great;
        face.visible = !great;
        tail.yScale = great ? 1.35F : 1.0F;
        face.getChild(JAW).xRot = head.getChild(IRA_FACE).getChild(JAW).xRot =
                npc instanceof Yammy yammy && yammy.act() == Yammy.BREATH ? AGAPE : 0.0F;
    }

    /** Ira's parts; and for the smoke test bent over his fist counts as one more, down as two. */
    @Override
    protected int shown() {
        return (int) ira.stream().filter(part -> part.visible).count() + (down == 1.0F ? 2 : bent ? 1 : 0);
    }
}
