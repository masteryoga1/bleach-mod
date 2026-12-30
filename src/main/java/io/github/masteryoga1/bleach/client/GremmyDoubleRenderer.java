package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GremmyDouble;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Gremmy's second self, whom nothing but his bar tells from the first. */
public final class GremmyDoubleRenderer extends QuincyNpcRenderer<GremmyDouble> {
    public GremmyDoubleRenderer(EntityRendererProvider.Context context) {
        super(context, BleachMod.id("textures/entity/gremmy.png"), body(context.bakeLayer(BleachModelLayers.GREMMY)));
    }

    /** The first one's body, with no medallion in its hand. */
    private static PlayerModel<GremmyDouble> body(ModelPart root) {
        root.getChild("right_arm").getChild("medallion").visible = false;
        return new PlayerModel<>(root, false);
    }
}
