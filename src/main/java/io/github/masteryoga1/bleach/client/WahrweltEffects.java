package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/**
 * Wahrwelt's sky, all round it and under it: a violet dusk that is black overhead, and before the sun, over the castle as
 * one comes up to it, the shadow, with the Quincy's five rays about it. Its light is the Schatten Bereich's.
 */
public final class WahrweltEffects extends SchattenEffects {
    /** The id Wahrwelt's dimension type names as its effects. */
    public static final ResourceLocation ID = BleachMod.id("wahrwelt");
    /** The sky's colours from straight down to overhead, each with its height in degrees: the third is the biome's fog. */
    private static final float[][] SKY = {{-90.0F, 0.051F, 0.035F, 0.086F}, {-30.0F, 0.102F, 0.071F, 0.157F}, {0.0F, 0.227F, 0.165F, 0.306F},
            {14.0F, 0.290F, 0.176F, 0.341F}, {40.0F, 0.106F, 0.063F, 0.176F}, {90.0F, 0.020F, 0.012F, 0.043F}};

    public WahrweltEffects() {
        super(BleachMod.id("textures/environment/wahrwelt_sun.png"), 46.0F, 56.0F, SKY);
    }

    /** Registers its sky; on the mod bus, on the client only. */
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ID, new WahrweltEffects());
    }
}
