package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellBeing;
import io.github.masteryoga1.bleach.entity.Togabito;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A sinner of Hell in its kind's skin, the chain it swings, and the ground closing over it once it is felled. */
public final class TogabitoRenderer extends MobRenderer<Togabito, TogabitoModel> {
    private static final Map<Togabito.Kind, ResourceLocation> SKINS = new EnumMap<>(Togabito.Kind.class);
    /** The kinds drawn since the game started, for the smoke test. */
    static final Set<Togabito.Kind> DRAWN = EnumSet.noneOf(Togabito.Kind.class);

    static {
        for (Togabito.Kind kind : Togabito.Kind.values()) {
            SKINS.put(kind, BleachMod.id("textures/entity/togabito/" + kind.key() + ".png"));
        }
    }

    public TogabitoRenderer(EntityRendererProvider.Context context) {
        super(context, new TogabitoModel(context.bakeLayer(BleachModelLayers.TOGABITO)), 0.5F);
    }

    @Override
    public void render(Togabito sinner, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        super.render(sinner, entityYaw, partialTick, poseStack, buffer, packedLight);
        Vec3 lash = sinner.lash();
        if (lash != null) {
            float yaw = Mth.rotLerp(partialTick, sinner.yBodyRotO, sinner.yBodyRot);
            Vec3 hand = new Vec3(-0.35, sinner.getBbHeight() * 0.74, 0.65).yRot(-yaw * Mth.DEG_TO_RAD);
            HellChain.draw(poseStack, buffer, hand, lash, packedLight);
        }
        DRAWN.add(sinner.kind());
    }

    /** Felled, it stays upright and goes straight down into the ground. */
    @Override
    protected void setupRotations(Togabito sinner, PoseStack poseStack, float bob, float yBodyRot, float partialTick,
                                  float scale) {
        if (sinner.deathTime > 0) {
            float gone = Math.min(1.0F, (sinner.deathTime + partialTick) / HellBeing.SINK_TICKS);
            poseStack.translate(0.0F, -gone * gone * (sinner.getBbHeight() + 0.2F) / scale, 0.0F);
        }
        super.setupRotations(sinner, poseStack, bob, yBodyRot, partialTick, scale);
    }

    @Override
    protected float getFlipDegrees(Togabito sinner) {
        return 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(Togabito sinner) {
        return SKINS.get(sinner.kind());
    }
}
