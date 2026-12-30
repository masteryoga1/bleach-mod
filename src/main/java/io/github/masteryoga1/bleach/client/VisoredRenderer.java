package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** One of the Visored, each in a body of its own ({@link VisoredModel}). */
public final class VisoredRenderer extends HumanoidMobRenderer<VisoredMember, VisoredModel> {
    private final Map<VisoredMember.Person, VisoredModel> bodies = new EnumMap<>(VisoredMember.Person.class);
    private final Map<VisoredMember.Person, ResourceLocation> skins = new EnumMap<>(VisoredMember.Person.class);

    public VisoredRenderer(EntityRendererProvider.Context context) {
        super(context, new VisoredModel(context.bakeLayer(BleachModelLayers.VISORED.get(VisoredMember.Person.SHINJI)),
                VisoredMember.Person.SHINJI), 0.5F);
        for (VisoredMember.Person person : VisoredMember.Person.values()) {
            bodies.put(person, new VisoredModel(context.bakeLayer(BleachModelLayers.VISORED.get(person)), person));
            skins.put(person, BleachMod.id("textures/entity/" + person.key() + ".png"));
        }
        addLayer(new FightMaskLayer(this, context.getModelSet()));
    }

    @Override
    public void render(VisoredMember member, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        model = bodies.get(member.person());
        super.render(member, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VisoredMember member) {
        return skins.get(member.person());
    }
}
