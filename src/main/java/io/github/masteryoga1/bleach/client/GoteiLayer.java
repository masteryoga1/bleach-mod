package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The token of a post in the Gotei 13 over its holder's Shihakushō ({@link GoteiLook#token}): a lieutenant's badge, a plate
 * of pale wood with the division's number, tied high on the left arm by a band. A captain's token is not drawn yet. Only
 * souls who can see spirits see it.
 */
public final class GoteiLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ResourceLocation BADGES = BleachMod.id("textures/entity/lieutenant_badges.png");

    /** How many plates' nets lie in a row of the texture, and how far one is from the next, across and down. */
    private static final int PLATES_IN_ROW = 9, PLATE_ACROSS = 7, PLATE_DOWN = 8;

    /** Tokens drawn since the game started, one for each wearer in each frame, for the smoke test. */
    private static int drawn;

    private final ToIntFunction<T> look;
    private final ModelPart badge;

    /** @param look the number of the post a creature shows right now, as {@link GoteiLook} has it, or 0 for none */
    public GoteiLayer(RenderLayerParent<T, M> parent, EntityModelSet models, ToIntFunction<T> look) {
        super(parent);
        this.look = look;
        badge = models.bakeLayer(BleachModelLayers.LIEUTENANT_BADGE);
    }

    /**
     * The badge's mesh, in the left arm's space: the band about the sleeve, and a plate for each division on its outer
     * side, of which one is drawn. The game cuts the garb's sleeve for a wide arm, slim arms too, 1.0 larger all round, and
     * Blut Vene's shell is 1.25 larger, so the band is 1.1 and the plate 1.2. The texture has four pixels to one of the
     * model's.
     */
    static LayerDefinition createBadge() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("band", CubeListBuilder.create().texOffs(4 * PLATE_ACROSS, PLATE_DOWN)
                .addBox(-1.0F, 0.5F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(1.1F, 0.0F, 1.1F)), PartPose.ZERO);
        for (Division division : Division.values()) {
            int place = division.ordinal();
            root.addOrReplaceChild(division.getSerializedName(), CubeListBuilder.create()
                    .texOffs(place % PLATES_IN_ROW * PLATE_ACROSS, place / PLATES_IN_ROW * PLATE_DOWN)
                    .addBox(3.95F, -0.5F, -1.625F, 0.25F, 4.0F, 3.25F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 16);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T wearer, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        int number = look.applyAsInt(wearer);
        if (number == 0 || wearer.isInvisible()) {
            return;
        }
        DivisionPosts.Post post = GoteiLook.token(number, wearer.getItemBySlot(EquipmentSlot.CHEST),
                wearer instanceof Player player ? BankaiLook.worn(player) : BankaiLook.NONE);
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (post == null || post.seat() != ShinigamiProgress.Gotei.LIEUTENANT || viewer == null
                || !SoulLogic.seesSpirits(viewer)) {
            return;
        }
        drawn++;
        for (Division division : Division.values()) {
            badge.getChild(division.getSerializedName()).visible = division == post.division();
        }
        // Layers run after the body is posed, so the arm already swings. Drawn as armour is, which the game brings a little
        // nearer the camera, as the sleeve beneath would else hide it from afar.
        badge.copyFrom(getParentModel().leftArm);
        badge.render(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(BADGES)), packedLight,
                OverlayTexture.NO_OVERLAY);
    }

    /** How many tokens have been drawn since the game started, one for each wearer in each frame. */
    public static int drawnFrames() {
        return drawn;
    }
}
