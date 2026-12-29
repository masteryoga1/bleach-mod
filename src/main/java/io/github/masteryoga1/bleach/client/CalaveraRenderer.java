package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Calavera;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** One of the Exequias' soldiers: a player's mesh, white cloth and a skull. */
public final class CalaveraRenderer extends HumanoidMobRenderer<Calavera, PlayerModel<Calavera>> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/calavera.png");

    public CalaveraRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(Calavera calavera) {
        return TEXTURE;
    }
}
