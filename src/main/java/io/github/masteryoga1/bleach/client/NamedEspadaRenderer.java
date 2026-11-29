package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/**
 * Draws a named Espada as {@link ArrancarNpcRenderer} draws any Arrancar NPC, in a skin of his own,
 * {@code textures/entity/<his type>.png}. What his class fixes ({@link NamedEspada.Look}: his hole, his number's spot,
 * his uniform's cut) the NPC's layers and the armour layer already draw, as they ask the creature itself; what no NPC
 * shares, such as Grimmjow's jaw of bone, a model of his own draws over it all ({@link LookModel}), posed as his body
 * is. His class is known on every client, as his type is, so nothing is sent for any of it.
 */
public class NamedEspadaRenderer extends ArrancarNpcRenderer {
    /** How many bodies drawn in a look of their own are kept by entity id for the smoke test, the latest ones. */
    private static final int DRAWN_KEPT = 16;
    /** The ids of the latest bodies drawn in a look of their own, the earliest first. */
    private static final Set<Integer> DRAWN = new LinkedHashSet<>();

    private final ResourceLocation skin;

    public NamedEspadaRenderer(EntityRendererProvider.Context context, EntityType<? extends NamedEspada> type,
                               LookModel look) {
        super(context);
        skin = BleachMod.id("textures/entity/" + EntityType.getKey(type).getPath() + ".png");
        addLayer(new LookLayer(this, look));
    }

    @Override
    public ResourceLocation getTextureLocation(ArrancarNpc npc) {
        return skin;
    }

    /**
     * Whether the body with this entity id is among the latest drawn in a look of its own: the smoke test reads it to
     * see each body drawn so.
     */
    public static boolean drawn(int id) {
        return DRAWN.contains(id);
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

        /** Shows the parts this body wears now, once the model is posed as his own is this frame. */
        protected abstract void wear(NamedEspada npc);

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
            look.wear(espada);
            look.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(look.texture(espada))),
                    packedLight, LivingEntityRenderer.getOverlayCoords(npc, 0.0F));
            // Kept to the latest few, so a long game's summons never grow it.
            if (DRAWN.add(npc.getId()) && DRAWN.size() > DRAWN_KEPT) {
                DRAWN.remove(DRAWN.iterator().next());
            }
        }
    }
}
