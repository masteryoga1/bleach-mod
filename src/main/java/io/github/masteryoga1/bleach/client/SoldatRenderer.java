package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Soldat;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** A soldier of the Wandenreich: a living Quincy in its uniform, the face behind a white mask. */
public final class SoldatRenderer extends QuincyNpcRenderer<Soldat> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/soldat.png");
    /** The kinds drawn since the game started, for the smoke test. */
    static final Set<Soldat.Kind> DRAWN = EnumSet.noneOf(Soldat.Kind.class);

    public SoldatRenderer(EntityRendererProvider.Context context) {
        super(context, SKIN);
    }

    /** Each drawing of one asks this. */
    @Override
    public ResourceLocation getTextureLocation(Soldat soldier) {
        DRAWN.add(soldier.kind());
        return super.getTextureLocation(soldier);
    }
}
