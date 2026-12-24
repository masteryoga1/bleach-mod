package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.NamedEspada;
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
 * Baraggan's own look over an NPC's: the crown of bone on his brow, his face and his moustache, his hair swept back, the dark
 * fur on his shoulders, a sun on a chain at his belt, a gold band on each arm and his long coat's skirts. Built in head,
 * body, arm and leg space as {@link GrimmjowModel}'s parts are, no face of theirs in the plane of one it lies over, on him or
 * on his uniform's shells, so none flickers. He is drawn broader than an NPC ({@link #dress}).
 *
 * <p>Released, he is a king of bone: his skin and this look have a texture of their own, on which his face is a skull's,
 * his crown is gold and his hair, his belt and his coat's skirts are clear, and the bands are at his wrists. A robe hangs
 * from his waist to the floor, over which he glides, no leg of his drawn; and he has a necklace, and a chain from his right
 * wrist. Until the hold of his release is over he is drawn as he was ({@link #crowned}). Beaten, he throws Gran Caída and
 * goes from the hem up, robe, bones, skull and crown, each by {@link Baraggan}'s ticks of it.
 */
final class BaragganModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", CROWN = "crown", HAIR = "hair", FUR = "fur", BELT = "belt", BAND = "band",
            SKIRT = "skirt", AXE = "axe", ROBE = "robe", NECKLACE = "necklace", CHAIN = "chain", GRAN_CAIDA = "gran_caida";
    private static final ResourceLocation BONES = BleachMod.id("textures/entity/baraggan_released.png"),
            BONES_LOOK = BleachMod.id("textures/entity/baraggan_released_look.png");
    /** The size his face and his crown are drawn at: a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** How thick his body and his limbs are beside an NPC's, no taller. */
    private static final float BROAD = 1.1F;
    /** How far up he glides released, in blocks; where the floor then is, and his robe begins, in his body's space. */
    private static final float LIFT = 0.1F, GROUND = 24.0F + LIFT * 16.0F, WAIST = 8.4F;
    /** The crown's five points, fine: where each stands on its band, how long it is and how far it turns about his head. */
    private static final float[][] POINTS = {{-9.6F, -4.4F, 3.0F, 1.1F}, {-5.6F, -9.6F, 4.0F, 0.2F},
            {0.0F, -10.0F, 6.0F, 0.0F}, {5.6F, -9.6F, 4.0F, -0.2F}, {9.6F, -4.4F, 3.0F, -1.1F}};
    /** His hair's locks at his nape: where each grows from, then how far it leans back and to his right. */
    private static final float[][] LOCKS = {{-2.9F, -4.2F, 4.9F, 0.5F, 0.25F}, {0.0F, -4.8F, 5.1F, 0.6F, 0.0F},
            {2.9F, -4.2F, 4.9F, 0.5F, -0.25F}};
    /** How far down he is drawn seated, his coat then on the stone, and how many ticks he is getting up from there. */
    private static final float SEAT = 0.5F, UP_TICKS = 10.0F;
    private final ModelPart axe, granCaida, robe, chain;
    private final List<ModelPart> bands, kings;

    BaragganModel(ModelPart root) {
        super(root);
        for (ModelPart fine : List.of(head.getChild(FACE), head.getChild(CROWN))) {
            fine.xScale = fine.yScale = fine.zScale = FINE_SCALE;
        }
        axe = body.getChild(AXE);
        granCaida = body.getChild(GRAN_CAIDA);
        axe.xScale = axe.yScale = granCaida.xScale = granCaida.yScale = 1.0F / BROAD;
        robe = body.getChild(ROBE);
        chain = rightArm.getChild(CHAIN);
        bands = List.of(rightArm.getChild(BAND), leftArm.getChild(BAND));
        kings = List.of(robe, body.getChild(NECKLACE), chain);
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it, and the moustache stands off it, an end hanging at each
     * side of his chin. The crown is a band about the front of his head, its points up from that. The fur lies behind his
     * neck, on each shoulder and down each side of his chest. Each half of his coat's skirts hangs from its own leg, open
     * before on his hakama, so that he strides through no cloth.
     * The axe, which held in a hand would point up, is turned straight out of his chest, 1.1 blocks up, to 3.9 from his
     * middle; its blades, half rolled, fill half a block over and under it. Gran Caída is held as high over the floor, and as
     * long: a point between two narrow blades, each swept on to a point of its own, rolled further to fill as much.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH))
                .texOffs(32, 0).addBox(-6.0F, -5.4F, -10.6F, 12.0F, 3.0F, 3.0F)
                .texOffs(32, 6).addBox(-8.0F, -4.8F, -10.2F, 4.0F, 7.0F, 2.0F)
                .mirror().addBox(4.0F, -4.8F, -10.2F, 4.0F, 7.0F, 2.0F), PartPose.ZERO);
        PartDefinition crown = head.addOrReplaceChild(CROWN, CubeListBuilder.create()
                .texOffs(0, 16).addBox(-10.0F, -16.4F, -10.4F, 20.0F, 4.0F, 12.0F), PartPose.ZERO);
        for (float[] at : POINTS) {
            crown.addOrReplaceChild(CROWN + at[0], CubeListBuilder.create()
                    .texOffs(44, 6).addBox(-1.5F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F)
                    .texOffs(52, 6).addBox(-0.5F, -3.0F - at[2], -0.5F, 1.0F, at[2], 1.0F),
                    PartPose.offsetAndRotation(at[0], -16.2F, at[1], 0.0F, at[3], 0.0F));
        }
        PartDefinition hair = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5F, -8.6F, -3.4F, 9.0F, 4.0F, 8.0F)
                .texOffs(34, 32).addBox(-3.5F, -8.1F, 3.3F, 7.0F, 7.0F, 2.0F), PartPose.ZERO);
        CubeListBuilder lock = CubeListBuilder.create().texOffs(54, 32).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F);
        for (float[] at : LOCKS) {
            hair.addOrReplaceChild(HAIR + at[0], lock, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
        body.addOrReplaceChild(FUR, CubeListBuilder.create()
                .texOffs(0, 45).addBox(-5.5F, -1.6F, 1.4F, 11.0F, 5.0F, 3.0F)
                .texOffs(28, 45).addBox(-6.5F, -1.3F, -3.7F, 4.0F, 3.0F, 6.0F)
                .texOffs(48, 45).addBox(-5.1F, 1.2F, -3.9F, 3.0F, 6.0F, 1.0F)
                .mirror().addBox(2.1F, 1.2F, -3.9F, 3.0F, 6.0F, 1.0F)
                .texOffs(28, 45).addBox(2.5F, -1.3F, -3.7F, 4.0F, 3.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild(BELT, CubeListBuilder.create()
                .texOffs(0, 54).addBox(-5.5F, 8.6F, -3.5F, 11.0F, 1.0F, 7.0F)
                .texOffs(36, 54).addBox(-2.5F, 6.6F, -4.0F, 5.0F, 5.0F, 1.0F), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        for (boolean left : new boolean[] {false, true}) {
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(BAND, CubeListBuilder.create()
                    .texOffs(28, 62).addBox(left ? -2.5F : -4.5F, 3.5F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(SKIRT, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 62).addBox(left ? -2.2F : -4.8F, -0.6F, -3.5F, 7.0F, 11.0F, 7.0F, open), PartPose.ZERO);
        }
        body.addOrReplaceChild(AXE, CubeListBuilder.create().texOffs(64, 0).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 56.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 6.4F, 0.0F, -Mth.HALF_PI, 0.0F, 0.0F))
                .addOrReplaceChild("blades", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-5.0F, 50.0F, -0.5F, 10.0F, 9.0F, 1.0F)
                        .texOffs(72, 10).addBox(5.0F, 46.4F, -0.5F, 6.0F, 16.0F, 1.0F)
                        .mirror().addBox(-11.0F, 46.4F, -0.5F, 6.0F, 16.0F, 1.0F),
                        PartPose.rotation(0.0F, Mth.HALF_PI / 2.0F, 0.0F));
        body.addOrReplaceChild(GRAN_CAIDA, CubeListBuilder.create()
                .texOffs(64, 0).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 56.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, GROUND - 17.6F, 0.0F, -Mth.HALF_PI, 0.0F, 0.0F))
                .addOrReplaceChild("blades", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(1.0F, 45.4F, -0.5F, 8.0F, 17.0F, 1.0F)
                        .mirror().addBox(-9.0F, 45.4F, -0.5F, 8.0F, 17.0F, 1.0F),
                        PartPose.rotation(0.0F, Mth.PI / 3.0F, 0.0F));
        body.addOrReplaceChild(ROBE, CubeListBuilder.create()
                .texOffs(0, 80).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 9.0F, 8.0F)
                .texOffs(40, 80).addBox(-7.0F, 9.0F, -5.0F, 14.0F, 8.0F, 10.0F),
                PartPose.offset(0.0F, WAIST, 0.0F));
        body.addOrReplaceChild(NECKLACE, CubeListBuilder.create().texOffs(0, 100)
                .addBox(-3.0F, 0.4F, -4.1F, 6.0F, 7.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        root.getChild("right_arm").addOrReplaceChild(CHAIN, CubeListBuilder.create().texOffs(12, 100)
                .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.0F, 1.0F), PartPose.offset(-4.4F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 96, 112);
    }

    /** Broad: every layer takes its parts' scale from these, and no other type shares them. Under his robe no leg shows. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = BROAD;
        }
        his.setAllVisible(gone(npc) < Baraggan.UNBONED);
        his.head.visible = his.hat.visible = gone(npc) < Baraggan.HEADLESS;
        his.rightLeg.visible = his.leftLeg.visible = his.rightPants.visible = his.leftPants.visible = !crowned(npc);
    }

    /** How many ticks he has been going, beaten, or 0. */
    private static int gone(NamedEspada npc) {
        return does(npc, Baraggan.GONE) ? ((Baraggan) npc).lasted : 0;
    }

    /** How far down on his seat he is drawn: 1 as he sits, then less until he has got up. */
    private static float down(NamedEspada npc) {
        return does(npc, Baraggan.SEATED) ? 1.0F : !does(npc, Baraggan.RISES) ? 0.0F
                : Math.max(0.0F, 1.0F - ((Baraggan) npc).lasted / UP_TICKS);
    }

    @Override
    protected boolean sits(NamedEspada npc) {
        return down(npc) > 0.0F;
    }

    /** Whether he is drawn released: once the hold of his release is over, for in it he is seen as he was. */
    private static boolean crowned(NamedEspada npc) {
        return npc.isReleased() && !does(npc, Baraggan.CHANGES);
    }

    @Override
    protected ResourceLocation skin(NamedEspada npc, ResourceLocation own) {
        return crowned(npc) ? BONES : own;
    }

    @Override
    protected ResourceLocation texture(NamedEspada npc) {
        return crowned(npc) ? BONES_LOOK : super.texture(npc);
    }

    @Override
    protected float lift(NamedEspada npc) {
        return crowned(npc) ? LIFT : -SEAT * down(npc);
    }

    private static boolean does(NamedEspada npc, byte act) {
        return npc instanceof Baraggan his && his.act() == act;
    }

    /** Whether his axe is held straight out. */
    private static boolean out(NamedEspada npc) {
        return does(npc, Baraggan.BACK) || does(npc, Baraggan.TURNS) || does(npc, Baraggan.GONE);
    }

    /** Both arms straight out, on the haft; his free one, its hand open; both spread, drawing breath; bent low, choking. */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (out(npc)) {
            his.rightArm.setRotation(crowned(npc) ? -1.05F : -1.2F, -0.45F, 0.0F);
            his.leftArm.setRotation(his.rightArm.xRot, 0.45F, 0.0F);
        } else if (does(npc, Baraggan.TOUCHES)) {
            his.leftArm.setRotation(his.head.xRot - Mth.HALF_PI, his.head.yRot, 0.0F);
        } else if (does(npc, Baraggan.DRAWS)) {
            his.head.xRot = -0.35F;
            his.rightArm.setRotation(0.2F, 0.0F, 0.6F);
            his.leftArm.setRotation(0.2F, 0.0F, -0.6F);
        } else if (does(npc, Baraggan.CHOKES)) {
            his.head.xRot = his.body.xRot = 0.5F;
            his.head.y = 4.2F;
            his.body.y = 3.2F;
            his.rightArm.y = his.leftArm.y = 5.2F;
            his.rightLeg.z = his.leftLeg.z = 4.0F;
            his.rightArm.setRotation(-0.9F, -0.65F, 0.0F);
            his.leftArm.setRotation(-0.9F, 0.65F, 0.0F);
        } else if (sits(npc)) { // Vanilla has laid them out before him.
            his.rightLeg.xRot *= down(npc);
            his.leftLeg.xRot *= down(npc);
        }
    }

    /** Released, his hand is empty but for the turn: Gran Caída is seen then alone. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return !crowned(npc) && !out(npc) && !does(npc, Baraggan.CHOKES) && !sits(npc);
    }

    /**
     * Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. Bowed
     * as he chokes, his robe still hangs straight from his waist, to the same floor, as the chain does from his wrist.
     * Thrown, his axe goes straight on the way it points, thinner all the way.
     */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        float gone = gone(npc) == 0 ? 0.0F : gone(npc) + ageInTicks - npc.tickCount;
        float flown = Mth.clamp((gone - Baraggan.THROWN) / (Baraggan.SPENT - Baraggan.THROWN), 0.0F, 1.0F);
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        head.getChild(FACE).visible = head.getChild(HAIR).visible = gone < Baraggan.HEADLESS;
        body.visible = rightArm.visible = leftArm.visible = gone < Baraggan.UNBONED;
        axe.visible = out(npc) && !crowned(npc);
        granCaida.visible = out(npc) && crowned(npc) && flown < 1.0F;
        granCaida.z = (float) -Baraggan.THROW * 16.0F / BROAD * flown;
        granCaida.xScale = (1.0F - flown) / BROAD;
        granCaida.zScale = 1.0F - flown;
        body.getChild(FUR).visible = gone < Baraggan.UNROBED;
        kings.forEach(part -> part.visible = crowned(npc) && body.getChild(FUR).visible);
        bands.forEach(band -> band.y = crowned(npc) ? 3.2F : 0.0F);
        robe.xRot = -body.xRot;
        robe.yScale = (GROUND - body.y - WAIST * Mth.cos(body.xRot)) / (GROUND - WAIST)
                * Mth.clamp((Baraggan.UNROBED - gone) / (Baraggan.UNROBED - Baraggan.SPENT), 0.0F, 1.0F);
        chain.setRotation(-rightArm.xRot, 0.0F, -rightArm.zRot);
    }

    /** His axe, held out; that he sits; and released his robe, his necklace, his chain and, held out, Gran Caída. */
    @Override
    protected int shown() {
        return (int) Stream.concat(kings.stream(), Stream.of(axe, granCaida)).filter(part -> part.visible).count()
                + (riding ? 1 : 0);
    }
}
