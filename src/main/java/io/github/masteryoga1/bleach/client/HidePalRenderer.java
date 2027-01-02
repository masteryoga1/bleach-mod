package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.HidePal;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.phys.Vec3;

/** One who plays hide-and-seek where no player does: as in the tournament, but it sneaks as a player does, and who seeks wears a mask. */
public final class HidePalRenderer extends TownRenderer<HidePal> {
    /** How much lower a player is drawn that sneaks. */
    private static final Vec3 LOWER = new Vec3(0.0, -0.125, 0.0);

    public HidePalRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new CupFighterRenderer.Hide<>(this, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), HidePal::who));
        addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
    }

    @Override
    public void render(HidePal pal, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        getModel().crouching = pal.isCrouching();
        super.render(pal, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public Vec3 getRenderOffset(HidePal pal, float partialTick) {
        return pal.isCrouching() ? LOWER.scale(pal.getScale()) : super.getRenderOffset(pal, partialTick);
    }
}
