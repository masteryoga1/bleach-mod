package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** One of Xcution, each in a body of its own ({@link XcutionModel}). */
public final class XcutionRenderer extends HumanoidMobRenderer<XcutionMember, XcutionModel> {
    /** Those drawn since the game started, for the smoke test. */
    static final Set<XcutionMember.Person> DRAWN = EnumSet.noneOf(XcutionMember.Person.class);

    private final Map<XcutionMember.Person, XcutionModel> bodies = new EnumMap<>(XcutionMember.Person.class);
    private final Map<XcutionMember.Person, ResourceLocation> skins = new EnumMap<>(XcutionMember.Person.class);

    public XcutionRenderer(EntityRendererProvider.Context context) {
        super(context, new XcutionModel(context.bakeLayer(BleachModelLayers.XCUTION.get(XcutionMember.Person.GINJO)),
                XcutionMember.Person.GINJO), 0.5F);
        for (XcutionMember.Person person : XcutionMember.Person.values()) {
            bodies.put(person, new XcutionModel(context.bakeLayer(BleachModelLayers.XCUTION.get(person)), person));
            skins.put(person, BleachMod.id("textures/entity/" + person.key() + ".png"));
        }
        addLayer(new TakenFullbringLayer(this, context.getModelSet()));
    }

    @Override
    public void render(XcutionMember member, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        model = bodies.get(member.person());
        super.render(member, yaw, partialTick, poseStack, buffer, light);
        DRAWN.add(member.person());
    }

    @Override
    public ResourceLocation getTextureLocation(XcutionMember member) {
        return skins.get(member.person());
    }
}
