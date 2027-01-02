package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.SnowKid;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** A pupil of the town in a snowball fight: as in the streets, but in its side's scarf, and down behind a wall now and then. */
public final class SnowKidRenderer extends TownRenderer<SnowKid> {
    /** How much lower one is drawn that crouches. */
    private static final Vec3 LOWER = new Vec3(0.0, -0.125, 0.0);

    public SnowKidRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new SnowScarfLayer<>(this, SnowKid::side));
    }

    @Override
    public void render(SnowKid kid, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        getModel().crouching = kid.isCrouching();
        super.render(kid, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public Vec3 getRenderOffset(SnowKid kid, float partialTick) {
        return kid.isCrouching() ? LOWER.scale(kid.getScale()) : super.getRenderOffset(kid, partialTick);
    }
}
