package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Captain;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * One who leads a division, each in a body of its own ({@link CaptainModel}), in the Shihakushō, a haori or a lieutenant's
 * badge, and with a blade at the hip until it is drawn.
 */
public final class CaptainRenderer extends HumanoidMobRenderer<Captain, CaptainModel> {
    private final Map<Captain.Person, CaptainModel> bodies = new EnumMap<>(Captain.Person.class);
    private final Map<Captain.Person, ResourceLocation> skins = new EnumMap<>(Captain.Person.class);

    /** Zaraki's, with his eyepatch off. */
    private static final ResourceLocation UNPATCHED = BleachMod.id("textures/entity/captain/zaraki_unpatched.png");

    public CaptainRenderer(EntityRendererProvider.Context context) {
        super(context, new CaptainModel(context.bakeLayer(BleachModelLayers.CAPTAINS.get(Captain.Person.YAMAMOTO)),
                Captain.Person.YAMAMOTO), 0.5F);
        for (Captain.Person person : Captain.Person.values()) {
            bodies.put(person, new CaptainModel(context.bakeLayer(BleachModelLayers.CAPTAINS.get(person)), person));
            skins.put(person, BleachMod.id("textures/entity/captain/" + person.key() + ".png"));
        }
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        addLayer(new SayaLayer<>(this, captain -> captain.getMainHandItem().isEmpty() ? SheathLook.ASAUCHI : null));
        addLayer(new GoteiLayer<>(this, context.getModelSet(), Captain::goteiLook));
        addLayer(new CaptainWingsLayer(this));
    }

    @Override
    public void render(Captain captain, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        model = bodies.get(captain.person());
        super.render(captain, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Captain captain) {
        return captain.person() == Captain.Person.ZARAKI && captain.released() ? UNPATCHED : skins.get(captain.person());
    }
}
