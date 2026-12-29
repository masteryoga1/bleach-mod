package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Bestia;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;

/**
 * Draws a named Espada as {@link ArrancarNpcRenderer} draws any Arrancar NPC, in a skin of his own,
 * {@code textures/entity/<his type>.png}. What his class fixes ({@link NamedEspada.Look}: his hole, his number's spot,
 * his uniform's cut) the NPC's layers and the armour layer already draw, as they ask the creature itself; what no NPC
 * shares, such as Grimmjow's jaw of bone, a model of his own draws over it all ({@link LookModel}), posed as his body
 * is. Released, he holds nothing that shows unless that model says so ({@link LookModel#holds}), and it may stand his body
 * raised ({@link LookModel#lift}). His class is known on every client, as his type is, and his form is synced, so nothing
 * more is sent for any of it. A form of his may have a skin of its own ({@link LookModel#skin}).
 */
public class NamedEspadaRenderer extends ArrancarNpcRenderer {
    /** How many bodies drawn in a look of their own are kept by entity id for the smoke test, the latest ones. */
    static final int DRAWN_KEPT = 16;
    /** How each of the latest bodies drawn in a look of their own was last drawn, by id, the longest unseen first. */
    private static final Map<Integer, Drawn> DRAWN = new LinkedHashMap<>(16, 0.75F, true);
    /** The form each of the latest bodies was in when what it holds was last drawn, by id, the longest unseen first. */
    private static final Map<Integer, Byte> HELD = new LinkedHashMap<>(16, 0.75F, true);
    /** An arm turned up past this, in radians from hanging (half a turn is straight up), is drawn raised. */
    private static final float RAISED = -2.5F;

    /** Whether what is drawn now is an image he left ({@link SonidoImageRenderer}), which bears no name. */
    static boolean drawingImage;

    private final ResourceLocation skin;
    private final LookModel look;

    public NamedEspadaRenderer(EntityRendererProvider.Context context, EntityType<? extends NamedEspada> type,
                               LookModel look) {
        super(context);
        skin = BleachMod.id("textures/entity/" + EntityType.getKey(type).getPath() + ".png");
        this.look = look;
        // His body's own model, so that his look may pose it before it is drawn: every layer asks for it as it draws.
        model = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false) {
            @Override
            public void setupAnim(ArrancarNpc npc, float walked, float stride, float age, float yaw, float pitch) {
                super.setupAnim(npc, walked, stride, age, yaw, pitch);
                if (npc instanceof NamedEspada espada) {
                    look.pose(espada, this, age);
                    if (npc instanceof Bestia sister) { // All that is hung on the arm she gave goes with it.
                        leftArm.xScale = leftArm.yScale = leftArm.zScale = sister.armless() ? 0.0F : 1.0F;
                    }
                    rightSleeve.copyFrom(rightArm);
                    leftSleeve.copyFrom(leftArm);
                    rightPants.copyFrom(rightLeg);
                    leftPants.copyFrom(leftLeg);
                }
            }
        };
        layers.replaceAll(layer -> layer instanceof ItemInHandLayer<?, ?> ? new HeldLayer(this, layer) : layer);
        addLayer(new LookLayer(this, look));
    }

    @Override
    public ResourceLocation getTextureLocation(ArrancarNpc npc) {
        return npc instanceof NamedEspada espada ? look.skin(espada, skin) : skin;
    }

    /** His look says first which parts of his body show, as his body is drawn before the look is. */
    @Override
    public void render(ArrancarNpc npc, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (npc instanceof NamedEspada espada) {
            look.dress(espada, model);
        }
        super.render(npc, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** Bodiless ({@link NamedEspada#bodiless}), nothing of him is: neither his body and all it bears nor his shadow. */
    @Override
    public boolean shouldRender(ArrancarNpc npc, Frustum view, double x, double y, double z) {
        return !(npc instanceof NamedEspada espada && espada.bodiless()) && super.shouldRender(npc, view, x, y, z);
    }

    @Override
    protected boolean shouldShowName(ArrancarNpc npc) {
        return !drawingImage && super.shouldShowName(npc);
    }

    /** Raised or tipped on his back as far as his look says, with all drawn on him but his name. Up is -y in model space. */
    @Override
    protected void scale(ArrancarNpc npc, PoseStack poseStack, float partialTick) {
        super.scale(npc, poseStack, partialTick);
        if (npc instanceof NamedEspada espada) {
            model.riding |= look.sits(espada); // Told afresh for each body before this, and posed by after it.
            poseStack.translate(0.0F, -look.lift(espada), 0.0F);
            float tilt = look.tilt(espada, partialTick);
            if (tilt != 0.0F) {
                // About his middle, a block up, so about his box's: it sinks to half the depth of his head.
                poseStack.translate(0.0F, 0.75F * tilt - 1.0F, 0.0F);
                poseStack.mulPose(Axis.XP.rotation(-Mth.HALF_PI * tilt));
                poseStack.translate(0.0F, 1.0F, 0.0F);
            }
        }
    }

    /** An NPC's, or as wide as his box where that is wider: the great body of a release. */
    @Override
    protected float getShadowRadius(ArrancarNpc npc) {
        return Math.max(super.getShadowRadius(npc), npc.getBbWidth() * 0.5F);
    }

    /**
     * The form the body with this entity id was last drawn in, in a look of its own, or -1 if it is not among the
     * latest drawn so: the smoke test reads it to see each body drawn, and in which form.
     */
    public static byte drawnIn(int id) {
        Drawn drawn = DRAWN.get(id);
        return drawn == null ? -1 : drawn.form();
    }

    /** How many parts it showed that he does not show at first ({@link LookModel#shown}), or -1: for the smoke test too. */
    public static int shownIn(int id) {
        Drawn drawn = DRAWN.get(id);
        return drawn == null ? -1 : drawn.shown();
    }

    /** Whether that drawing had both his arms raised over his head ({@link #armPose}): for the smoke test too. */
    public static boolean raisedIn(int id) {
        return armsRaisedIn(id) == 2;
    }

    /** How many it had raised so, those of his look's own too ({@link LookModel#raised}), or -1: for the smoke test. */
    static int armsRaisedIn(int id) {
        Drawn drawn = DRAWN.get(id);
        return drawn == null ? -1 : drawn.raised();
    }

    /** The form the body was in as what it holds was drawn, or -1 if its hand was last drawn empty: for the smoke test. */
    public static byte heldIn(int id) {
        return HELD.getOrDefault(id, (byte) -1);
    }

    /** Keeps how this body was drawn, the longest unseen dropped past the few kept, so no long game's summons grow it. */
    private static <V> void keep(Map<Integer, V> drawn, int id, V value) {
        if (drawn.put(id, value) == null && drawn.size() > DRAWN_KEPT) {
            drawn.remove(drawn.keySet().iterator().next());
        }
    }

    /** As his look says ({@link LookModel#holds}). */
    @Override
    protected boolean showsHeld(ArrancarNpc npc) {
        return !(npc instanceof NamedEspada espada) || look.holds(espada);
    }

    /**
     * An arm raised over his head while an art of his holds it so ({@link NamedEspada#raisesArm}), or before his chest while
     * his look folds his hands: vanilla's arm behind a shield, whose hands meet when both are posed so; or out before him
     * while it hauls.
     */
    @Override
    protected HumanoidModel.ArmPose armPose(ArrancarNpc npc, boolean main) {
        return !(npc instanceof NamedEspada espada) ? super.armPose(npc, main)
                : espada.raisesArm(main) ? HumanoidModel.ArmPose.THROW_SPEAR
                : look.folds(espada) ? HumanoidModel.ArmPose.BLOCK
                : look.hauls(espada) ? HumanoidModel.ArmPose.BOW_AND_ARROW : super.armPose(npc, main);
    }

    /**
     * The parts of one named Espada's look that no NPC shares, hung from a humanoid's parts that hold no box of their
     * own ({@link #bare}), so that posed as his body is this frame it draws only them.
     */
    public abstract static class LookModel extends HumanoidModel<ArrancarNpc> {
        protected LookModel(ModelPart root) {
            super(root);
        }

        /** A humanoid's mesh with no boxes: the parts a look's own hang from, in head and body space. */
        protected static MeshDefinition bare() {
            MeshDefinition mesh = new MeshDefinition();
            for (String part : List.of("head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg")) {
                mesh.getRoot().addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
            }
            return mesh;
        }

        /** The skin his body is drawn in, under all he wears: his own, unless a form of his has another. */
        protected ResourceLocation skin(NamedEspada npc, ResourceLocation own) {
            return own;
        }

        /** Shows the parts this body wears in his form now, once the model is posed as his own is this frame. */
        protected abstract void wear(NamedEspada npc, float ageInTicks);

        /** Shows or hides parts of his own body, whose model every body of his type shares, before each is drawn. */
        protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        }

        /**
         * Turns his own body's arms as no vanilla pose does, and moves the look's own parts that hang from none of his, once
         * his body is posed and before any of him is drawn.
         */
        protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        }

        /** How many arms of the look's own the last {@link #pose} turned up past this: none, for a look with none. */
        protected int raised(float past) {
            return 0;
        }

        /** Whether what he holds shows: by default never released, his arms hanging free with their claws. */
        protected boolean holds(NamedEspada npc) {
            return !npc.isReleased();
        }

        /** Whether his hands are laid together before his chest now. */
        protected boolean folds(NamedEspada npc) {
            return false;
        }

        /** Whether he hauls at something with both his hands now, out before him. */
        protected boolean hauls(NamedEspada npc) {
            return false;
        }

        /** How far over the ground he is drawn, in blocks at his size of 1: none, unless what he stands on is drawn too. */
        protected float lift(NamedEspada npc) {
            return 0.0F;
        }

        /** Whether he is posed sitting, as a rider is, his hips no lower than as he stands: not at all. */
        protected boolean sits(NamedEspada npc) {
            return false;
        }

        /** How far over on his back he is drawn, 0 to 1: not at all. Asked each frame before he is posed. */
        protected float tilt(NamedEspada npc, float partialTick) {
            return 0.0F;
        }

        /** Draws what of his look is seen through, over all the rest of it: nothing, unless he has such a part. */
        protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        }

        /**
         * How many parts the last {@link #wear} showed of those he does not show as he is first met, sealed and with no
         * foe (his release's, say), for the smoke test to read.
         */
        protected abstract int shown();

        /** The texture his parts are drawn on: by default {@code textures/entity/<his type>_look.png}. */
        protected ResourceLocation texture(NamedEspada npc) {
            return BleachMod.id("textures/entity/" + EntityType.getKey(npc.getType()).getPath() + "_look.png");
        }
    }

    /** His own look's parts, over all the rest (the skin, the uniform, the hole and the number) unless he is invisible. */
    private static final class LookLayer extends RenderLayer<ArrancarNpc, PlayerModel<ArrancarNpc>> {
        private final LookModel look;

        LookLayer(RenderLayerParent<ArrancarNpc, PlayerModel<ArrancarNpc>> parent, LookModel look) {
            super(parent);
            this.look = look;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ArrancarNpc npc, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(npc instanceof NamedEspada espada) || npc.isInvisible()) {
                return;
            }
            getParentModel().copyPropertiesTo(look);
            look.wear(espada, ageInTicks);
            int overlay = LivingEntityRenderer.getOverlayCoords(npc, 0.0F);
            look.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(look.texture(espada))),
                    packedLight, overlay);
            look.glaze(espada, poseStack, buffer, packedLight, overlay);
            ModelPart right = getParentModel().rightArm, left = getParentModel().leftArm;
            int raised = (right.visible && right.xRot < RAISED ? 1 : 0) + (left.visible && left.xRot < RAISED ? 1 : 0)
                    + look.raised(RAISED);
            keep(DRAWN, npc.getId(), new Drawn(espada.form(), look.shown(), raised));
        }
    }

    /** How a body was last drawn in his look: in which form, how many parts {@link LookModel#shown}, how many arms raised. */
    private record Drawn(byte form, int shown, int raised) {
    }

    /** Draws what he holds only while {@link #showsHeld} says it shows, noting his form each time for the smoke test. */
    private final class HeldLayer extends RenderLayer<ArrancarNpc, PlayerModel<ArrancarNpc>> {
        private final RenderLayer<ArrancarNpc, PlayerModel<ArrancarNpc>> held;

        HeldLayer(RenderLayerParent<ArrancarNpc, PlayerModel<ArrancarNpc>> parent,
                  RenderLayer<ArrancarNpc, PlayerModel<ArrancarNpc>> held) {
            super(parent);
            this.held = held;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ArrancarNpc npc, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!showsHeld(npc)) {
                HELD.remove(npc.getId());
                return;
            }
            held.render(poseStack, buffer, packedLight, npc, limbSwing, limbSwingAmount, partialTick, ageInTicks,
                    netHeadYaw, headPitch);
            if (npc instanceof NamedEspada espada) {
                keep(HELD, npc.getId(), espada.form());
            }
        }
    }
}
