package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.TownLook.Stance;
import io.github.masteryoga1.bleach.entity.TownLook;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Somebody of Karakura Town, by their {@link TownLook}. */
public class TownRenderer<T extends Mob & TownLook.Wearer> extends MobRenderer<T, TownModel<T>> {
    /** How far out a line is, in blocks. */
    private static final double LINE = 4.5;
    private final Map<TownLook, ResourceLocation> skins = new EnumMap<>(TownLook.class);

    public TownRenderer(EntityRendererProvider.Context context) {
        super(context, new TownModel<>(context.bakeLayer(BleachModelLayers.TOWN)), 0.45F);
        for (TownLook look : TownLook.values()) {
            skins.put(look, BleachMod.id("textures/entity/town/" + look.key() + ".png"));
        }
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** The line is seen when its fisher is not. */
    @Override
    public boolean shouldRender(T one, Frustum seen, double x, double y, double z) {
        return super.shouldRender(one, seen, x, y, z) || one.look().stance() == Stance.FISHES && one.shouldRender(x, y, z)
                && seen.isVisible(one.getBoundingBox().expandTowards(Vec3.directionFromRotation(0.0F, one.getYRot()).scale(LINE).add(0.0, -1.5, 0.0)).inflate(0.5));
    }

    /** Whoever fishes has a line out, straight ahead. */
    @Override
    public void render(T one, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(one, yaw, partialTick, pose, buffers, light);
        if (one.look().stance() == Stance.FISHES && !one.isInvisible()) {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, one.getYRot()).scale(LINE).add(0.0, -1.12 + 0.02 * Mth.sin((one.tickCount + partialTick) * 0.1F), 0.0);
            Vec3 tip = new Vec3(-0.26, 1.55, 0.68).yRot(-Mth.rotLerp(partialTick, one.yBodyRotO, one.yBodyRot) * Mth.DEG_TO_RAD);
            SpiritFloatRenderer.still(entityRenderDispatcher, tip, ahead, pose, buffers, light);
        }
    }

    /** As a player is drawn: a little smaller than their boxes. */
    @Override
    protected void scale(T one, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected void setupRotations(T one, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(one, poseStack, bob, yBodyRot, partialTick, scale);
        DanceGuests.place(one, poseStack, partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(T one) {
        return skins.get(one.look());
    }
}
