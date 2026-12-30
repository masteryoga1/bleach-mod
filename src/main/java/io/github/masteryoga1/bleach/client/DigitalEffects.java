package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/** The sky of Yukio's world, all round it and under it: a screen's dark green-blue, and over the north one great invader. */
public final class DigitalEffects extends SchattenEffects {
    /** The id his world's dimension type names as its effects. */
    public static final ResourceLocation ID = BleachMod.id("digital_space");
    /** The sky's colours from straight down to overhead, each with its height in degrees: the third is the biome's fog. */
    private static final float[][] SKY = {{-90.0F, 0.016F, 0.031F, 0.078F}, {-30.0F, 0.035F, 0.071F, 0.133F}, {0.0F, 0.094F, 0.133F, 0.224F},
            {10.0F, 0.071F, 0.227F, 0.259F}, {35.0F, 0.035F, 0.086F, 0.149F}, {90.0F, 0.012F, 0.024F, 0.063F}};

    public DigitalEffects() {
        super(BleachMod.id("textures/environment/digital_invader.png"), 30.0F, 27.0F, SKY);
    }

    /** Registers its sky; on the mod bus, on the client only. */
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ID, new DigitalEffects());
    }
}
