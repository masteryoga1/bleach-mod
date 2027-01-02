package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Mob;

/** One of the tournament's {@link Contender}s: a body like one of the town's people, and a Hollow's with the hide and the mask that players make up. */
public final class CupFighterRenderer extends TownRenderer<CupFighter> {
    /** Those that have been drawn since the game started, for the client smoke test. */
    private static final Set<Contender> DRAWN = EnumSet.noneOf(Contender.class);

    public CupFighterRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new Hide<>(this, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), CupFighter::contender));
    }

    static Set<Contender> drawn() {
        return Collections.unmodifiableSet(DRAWN);
    }

    /** As with a Quincy of the Wandenreich, nobody else tells the model that a bow is drawn. */
    @Override
    public void render(CupFighter fighter, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        TownModel<CupFighter> model = getModel();
        model.rightArmPose = fighter.isUsingItem() ? HumanoidModel.ArmPose.BOW_AND_ARROW : fighter.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        DRAWN.add(fighter.contender());
        super.render(fighter, yaw, partialTick, pose, buffers, light);
    }

    /** What makes a Hollow of one: its hide and claws, its mask, and what it bears behind. */
    static final class Hide<T extends Mob & TownLook.Wearer> extends RenderLayer<T, TownModel<T>> {
        private final PlayerModel<T> body;
        private final Function<T, Contender> who;

        Hide(RenderLayerParent<T, TownModel<T>> parent, PlayerModel<T> body, Function<T, Contender> who) {
            super(parent);
            this.body = body;
            this.who = who;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int light, T fighter, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            if (!(who.apply(fighter).gear() instanceof Contender.Gear.Mask mask) || fighter.isInvisible()) {
                return;
            }
            HollowDesign.Look look = mask.look();
            OwnHollowArt.Brush brush = new OwnHollowArt.Brush(pose, buffer, light, LivingEntityRenderer.getOverlayCoords(fighter, 0.0F));
            TownModel<T> worn = getParentModel();
            worn.copyPropertiesTo(body);
            body.leftPants.copyFrom(worn.leftLeg);
            body.rightPants.copyFrom(worn.rightLeg);
            body.leftSleeve.copyFrom(worn.leftArm);
            body.rightSleeve.copyFrom(worn.rightArm);
            body.jacket.copyFrom(worn.body);
            OwnHollowArt.body(brush, look, SoulAppearance.NONE, body);
            pose.pushPose();
            worn.head.translateAndRotate(pose);
            OwnHollowArt.mask(brush, look, SoulAppearance.NONE);
            pose.popPose();
            OwnHollowLayer.behind(brush, look, HollowPartsLayer.Frame.of(worn), fighter, 0, false, limbSwingAmount, ageInTicks);
        }
    }
}
