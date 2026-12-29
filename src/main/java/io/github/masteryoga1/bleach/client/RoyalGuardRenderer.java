package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** One of the Royal Guard, each in a body of its own ({@link RoyalGuardModel}). */
public final class RoyalGuardRenderer extends HumanoidMobRenderer<RoyalGuard, RoyalGuardModel> {
    /** Those drawn since the game started, for the smoke test. */
    static final Set<RoyalGuard.Person> DRAWN = EnumSet.noneOf(RoyalGuard.Person.class);

    private final Map<RoyalGuard.Person, RoyalGuardModel> bodies = new EnumMap<>(RoyalGuard.Person.class);
    private final Map<RoyalGuard.Person, ResourceLocation> skins = new EnumMap<>(RoyalGuard.Person.class);

    public RoyalGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new RoyalGuardModel(context.bakeLayer(BleachModelLayers.ROYAL_GUARD.get(RoyalGuard.Person.KIRINJI)),
                RoyalGuard.Person.KIRINJI), 0.5F);
        for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
            bodies.put(person, new RoyalGuardModel(context.bakeLayer(BleachModelLayers.ROYAL_GUARD.get(person)), person));
            skins.put(person, BleachMod.id("textures/entity/" + person.key() + ".png"));
        }
    }

    @Override
    public void render(RoyalGuard guard, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        model = bodies.get(guard.person());
        super.render(guard, yaw, partialTick, poseStack, buffer, light);
        DRAWN.add(guard.person());
    }

    @Override
    public ResourceLocation getTextureLocation(RoyalGuard guard) {
        return skins.get(guard.person());
    }
}
